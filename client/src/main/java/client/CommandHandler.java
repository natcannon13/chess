package client;

import chess.*;
import model.GameData;

import java.util.Arrays;
import java.util.List;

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
                return resignPrompt();
            case "move":
                return makeMove(Arrays.copyOfRange(splitCommand, 1, splitCommand.length));
            case "redraw":
                return redraw();
            case "highlight":
                return highlight(Arrays.copyOfRange(splitCommand, 1, splitCommand.length));
            default:
                ConsoleOutput.invalidCommand();
                ConsoleOutput.printPrompt(Repl.State.IN_GAME);
                return Repl.State.IN_GAME;
        }
    }

    public Repl.State handleResign(String commandInput){
        switch(commandInput.toLowerCase()){
            case "n":
                ConsoleOutput.printPrompt(Repl.State.IN_GAME);
                return Repl.State.IN_GAME;
            case "y":
                return resign();
            default:
                ConsoleOutput.printError("Invalid response.");
                ConsoleOutput.printResignConfirmation();
                return Repl.State.RESIGN_CONFIRMATION;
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

    private Repl.State resignPrompt(){
        ConsoleOutput.printResignConfirmation();
        return Repl.State.RESIGN_CONFIRMATION;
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

    private Repl.State makeMove(String[] args){
        if(args.length < 2 || args.length > 3){
            ConsoleOutput.printArgumentError();
            ConsoleOutput.printPrompt(Repl.State.IN_GAME);
            return Repl.State.IN_GAME;
        }
        ChessPosition start = resolvePosition(args[0]);
        ChessPosition end = resolvePosition(args[1]);
        if(start == null || end == null){
            ConsoleOutput.printError("Invalid Move. Check that your positions are valid and exactly two characters.");
            ConsoleOutput.printPrompt(Repl.State.IN_GAME);
            return Repl.State.IN_GAME;
        }
        ChessMove move;
        if(args.length == 3){
            ChessPiece.PieceType type = resolvePromotionPiece(args[2]);
            if(type == null){
                ConsoleOutput.printError("Invalid promotion piece. Type the first letter of the piece.");
                ConsoleOutput.printPrompt(Repl.State.IN_GAME);
                return Repl.State.IN_GAME;
            }
            move = new ChessMove(start, end, type);
        }
        else{
            move = new ChessMove(start, end, null);
        }
        try{
            communicator.makeMove(move, serverFacade.getAuthToken());
        }
        catch (Exception e){
            ConsoleOutput.connectionError();
        }
        return Repl.State.IN_GAME;
    }

    private Repl.State redraw(){
        communicator.redraw();
        ConsoleOutput.printPrompt(Repl.State.IN_GAME);
        return Repl.State.IN_GAME;
    }

    private Repl.State highlight(String[] args){
        if(args.length != 1){
            ConsoleOutput.printArgumentError();
            ConsoleOutput.printPrompt(Repl.State.IN_GAME);
            return Repl.State.IN_GAME;
        }
        communicator.highlight(resolvePosition(args[0]));
        ConsoleOutput.printPrompt(Repl.State.IN_GAME);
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

    private ChessPosition resolvePosition(String notation){
        if(notation.length() != 2){
            return null;
        }
        notation = notation.toLowerCase();
        int x, y;
        switch (notation.charAt(0)) {
            case 'a' -> x = 1;
            case 'b' -> x = 2;
            case 'c' -> x = 3;
            case 'd' -> x = 4;
            case 'e' -> x = 5;
            case 'f' -> x = 6;
            case 'g' -> x = 7;
            case 'h' -> x = 8;
            default -> x = 9;
        }
        try {
            y = Integer.parseInt(notation.substring(1));
        }
        catch (Exception e){
            return null;
        }
        if(x == 9 || y == 0 || y == 9){
            return null;
        }
        return new ChessPosition(y, x);
    }

    private ChessPiece.PieceType resolvePromotionPiece(String notation){
        ChessPiece.PieceType type;
        switch (notation){
            case "k" -> type = ChessPiece.PieceType.KNIGHT;
            case "r" -> type = ChessPiece.PieceType.ROOK;
            case "q" -> type = ChessPiece.PieceType.QUEEN;
            case "b" -> type = ChessPiece.PieceType.BISHOP;
            default -> type = null;
        }
        return type;
    }
}
