package client;


import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import com.google.gson.Gson;
import jakarta.websocket.*;
import model.GameData;
import websocket.commands.UserGameCommand;
import websocket.commands.UserMoveCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.GameMessage;
import websocket.messages.Notification;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketCommunicator extends Endpoint {

    Session session;
    ChessGame.TeamColor color;
    GameData game;


    public WebSocketCommunicator(String url){
        try{
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            this.session.addMessageHandler(String.class, this::handleMessage);
        } catch (DeploymentException | IOException | URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }


    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
    }

    public void handleMessage(String message){
        Gson json = new Gson();
        ServerMessage msg = json.fromJson(message, ServerMessage.class);
        switch(msg.getServerMessageType()){
            case ERROR -> {
                ErrorMessage error = json.fromJson(message, ErrorMessage.class);
                ConsoleOutput.printError(error.errorMessage());
            }
            case NOTIFICATION -> {
                Notification notification = json.fromJson(message, Notification.class);
                ConsoleOutput.notify(notification.message());
            }
            case LOAD_GAME -> {
                GameMessage gameMessage = json.fromJson(message, GameMessage.class);
                this.game = gameMessage.game();
                ConsoleOutput.renderChessBoard(game.game().getBoard(), color, null);
            }
        }
        ConsoleOutput.printPrompt(Repl.State.IN_GAME);
    }

    public void join(String authToken, int gameID){
        UserGameCommand joinCommand = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        try{
            this.session.getBasicRemote().sendText(new Gson().toJson(joinCommand));
        }
        catch(Exception e){
            ConsoleOutput.printError(e.getMessage());
        }
    }

    public void leave(String authToken){
        UserGameCommand leaveCommand = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, game.gameID());
        try{
            this.session.getBasicRemote().sendText(new Gson().toJson(leaveCommand));
        }
        catch (Exception e){
            ConsoleOutput.printError(e.getMessage());
        }
    }

    public void resign(String authToken){
        UserGameCommand resignCommand = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, game.gameID());
        try{
            this.session.getBasicRemote().sendText(new Gson().toJson(resignCommand));
        } catch (Exception e){
            ConsoleOutput.printError(e.getMessage());
        }
    }

    public void makeMove(ChessMove move, String authToken){
        UserMoveCommand moveCommand = new UserMoveCommand(authToken, game.gameID(), move);
        try{
            this.session.getBasicRemote().sendText(new Gson().toJson(moveCommand));
        } catch (Exception e){
            ConsoleOutput.printError(e.getMessage());
        }
    }

    public void redraw(){
        ConsoleOutput.renderChessBoard(game.game().getBoard(), color, null);
    }

    public void highlight(ChessPosition position){
        ConsoleOutput.renderChessBoard(game.game().getBoard(), color, position);
    }

    public void setColor(ChessGame.TeamColor color){
        this.color = color;
    }
}
