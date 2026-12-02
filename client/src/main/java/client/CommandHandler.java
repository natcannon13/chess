package client;

import chess.ChessBoard;
import chess.ChessGame;
import jakarta.websocket.WebSocketContainer;
import model.GameData;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class CommandHandler {

    private ServerFacade serverFacade;
    private WebSocketCommunicator communicator;
    private String serverUrl;

    public CommandHandler(String serverUrl){
        this.serverUrl = serverUrl;
        serverFacade = new ServerFacade(serverUrl);
    }

    public Repl.State handlePreLogin(String commandInput){
        String[] splitCommand = split(commandInput);
        switch (splitCommand[0]){
            case "help":
                ConsoleOutput.helpPreLogin();
                return Repl.State.SIGNED_OUT;
            case "register":
                return register(Arrays.copyOfRange(splitCommand, 1, splitCommand.length));
            case "login":
                return login(Arrays.copyOfRange(splitCommand, 1, splitCommand.length));
            case "quit":
                return Repl.State.QUIT;
            default:
                ConsoleOutput.invalidCommand();
                return Repl.State.SIGNED_OUT;
        }
    }

    public Repl.State handlePostLogin(String commandInput){
        String[] splitCommand = split(commandInput);
        switch (splitCommand[0]){
            case "help":
                ConsoleOutput.helpPostLogin();
                return Repl.State.SIGNED_IN;
            case "create":
                return create(Arrays.copyOfRange(splitCommand, 1, splitCommand.length));
            case "list":
                return list();
            case "join":
                return join(Arrays.copyOfRange(splitCommand, 1, splitCommand.length));
            case "observe":
                return observe(Arrays.copyOfRange(splitCommand, 1, splitCommand.length));
            case "logout":
                return logout();
            case "quit":
                return Repl.State.QUIT;
            default:
                ConsoleOutput.invalidCommand();
                return Repl.State.SIGNED_IN;
        }
    }

    public Repl.State handleGameCommands(String commandInput){
        String[] splitCommand = split(commandInput);
        switch(splitCommand[0]){
            case "help":
                ConsoleOutput.helpInGame();
                ConsoleOutput.printPrompt(Repl.State.IN_GAME);
                return Repl.State.IN_GAME;
            case "leave":
                return leave();
            case "resign":
                return resign();
            default:
                ConsoleOutput.invalidCommand();
                ConsoleOutput.printPrompt(Repl.State.IN_GAME);
                return Repl.State.IN_GAME;
        }
    }

    private String[] split(String input){
        return input.split("\\s+");
    }

    private Repl.State register(String[] args){
        if(args.length != 3){
            ConsoleOutput.printArgumentError();
            return Repl.State.SIGNED_OUT;
        }
        try{
            String username = serverFacade.register(args[0], args[1], args[2]);
            ConsoleOutput.printRegister(username);
            ConsoleOutput.printLogin(username);
            return Repl.State.SIGNED_IN;
        } catch(Exception e){
            ConsoleOutput.printError(e.getMessage());
            return Repl.State.SIGNED_OUT;
        }
    }

    private Repl.State login(String[] args){
        if(args.length != 2){
            ConsoleOutput.printArgumentError();
            return Repl.State.SIGNED_OUT;
        }
        try{
            String username = serverFacade.login(args[0], args[1]);
            ConsoleOutput.printLogin(username);
            return Repl.State.SIGNED_IN;
        } catch (Exception e) {
            ConsoleOutput.printError(e.getMessage());
            return Repl.State.SIGNED_OUT;
        }
    }

    private Repl.State logout(){
        try{
            serverFacade.logout();
            ConsoleOutput.printLogout();
            return Repl.State.SIGNED_OUT;
        } catch (Exception e) {
            ConsoleOutput.printError(e.getMessage());
            return Repl.State.SIGNED_IN;
        }
    }

    private Repl.State create(String[] args){
        if(args.length != 1){
            ConsoleOutput.printArgumentError();
            return Repl.State.SIGNED_IN;
        }
        try{
            int id = serverFacade.createGame(args[0]);
            ConsoleOutput.printGameCreated(id);
        } catch (Exception e) {
            ConsoleOutput.printError(e.getMessage());
        }
        return Repl.State.SIGNED_IN;
    }

    private Repl.State list(){
        try{
            List<GameData> games = serverFacade.listGames();
            ConsoleOutput.printGameList(games);
        } catch (Exception e) {
            ConsoleOutput.printError(e.getMessage());
        }
        return Repl.State.SIGNED_IN;
    }

    private Repl.State observe(String[] args){
        if(args.length != 2){
            ConsoleOutput.printArgumentError();
            return Repl.State.SIGNED_IN;
        }
        ChessGame.TeamColor color = resolveColor(args[1]);
        if (color == null) {
            ConsoleOutput.printArgumentError();
            return Repl.State.SIGNED_IN;
        }

        try {
            communicator = new WebSocketCommunicator(serverUrl);
            communicator.setColor(color);
            communicator.join(serverFacade.getAuthToken(), Integer.parseInt(args[0]));
        } catch(Exception e){
            String msg = e.getMessage();
            if(msg.contains("For input string:")){
                ConsoleOutput.printArgumentError();
            }
            else {
                ConsoleOutput.printError(msg);
            }
        }
        return Repl.State.IN_GAME;
    }

    private Repl.State leave(){
        try{
            communicator.leave(serverFacade.getAuthToken());
            communicator = null;
        } catch (Exception e) {
            ConsoleOutput.printError(e.getMessage());
        }
        return Repl.State.SIGNED_IN;
    }

    private Repl.State resign(){
        try{
            communicator.resign(serverFacade.getAuthToken());
        } catch (Exception e) {
            ConsoleOutput.printError(e.getMessage());
        }
        ConsoleOutput.printPrompt(Repl.State.IN_GAME);
        return Repl.State.IN_GAME;

    }

    private Repl.State join(String[] args){
        if(args.length != 2){
            ConsoleOutput.printArgumentError();
            return Repl.State.SIGNED_IN;
        }
        ChessGame.TeamColor color = resolveColor(args[1]);
        if(color == null){
            ConsoleOutput.printArgumentError();
            return Repl.State.SIGNED_IN;
        }
        try{
            serverFacade.join(color, Integer.parseInt(args[0]));
            try{
                communicator = new WebSocketCommunicator(serverUrl);
                communicator.setColor(color);
                communicator.join(serverFacade.getAuthToken(), Integer.parseInt(args[0]));
            }
            catch (Exception e){
                ConsoleOutput.printError(e.getMessage());
                return Repl.State.SIGNED_IN;
            }
        } catch (Exception e) {
            String msg = e.getMessage();
            if(msg.contains("For input string:")){
                ConsoleOutput.printArgumentError();
            }
            else {
                ConsoleOutput.printError(msg);
            }
            return Repl.State.SIGNED_IN;
        }
        return Repl.State.IN_GAME;
    }

    private ChessGame.TeamColor resolveColor(String color){
        if(color.toLowerCase().equals("black")){
            return ChessGame.TeamColor.BLACK;
        }
        else if(color.toLowerCase().equals("white")){
            return ChessGame.TeamColor.WHITE;
        }
        else{
            return null;
        }
    }
}
