package client;


import chess.ChessGame;
import com.google.gson.Gson;
import jakarta.websocket.*;
import model.GameData;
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
    ChessGame game;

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
                this.game = gameMessage.game().game();
                ConsoleOutput.renderChessBoard(game.getBoard(), color);
            }
        }
    }
}
