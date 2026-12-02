package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import model.AuthData;
import model.GameData;
import service.exceptions.BadArgumentException;
import service.exceptions.UnauthorizedException;
import websocket.messages.GameMessage;
import websocket.messages.Notification;

import javax.xml.crypto.Data;
import java.util.Objects;

public class WebSocketService {

    private AuthDAO authDAO;
    private GameDAO gameDAO;

    public WebSocketService(AuthDAO authDAO, GameDAO gameDAO){
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    public Notification leaveGame(String authToken, int gameID) throws DataAccessException, UnauthorizedException, BadArgumentException{
        AuthData authData = authDAO.getAuth(authToken);
        if(authData == null){
            throw new UnauthorizedException("Error: unauthorized");
        }
        String username = authData.username();
        GameData game = gameDAO.getGame(gameID);
        if(game == null){
            throw new BadArgumentException("Error: bad request");
        }
        GameData newInfo;
        if(Objects.equals(game.whiteUsername(), username)){
            newInfo = new GameData(gameID, null, game.blackUsername(), game.gameName(), game.game());
        }
        else if(Objects.equals(game.blackUsername(), username)){
            newInfo = new GameData(gameID, game.whiteUsername(), null, game.gameName(), game.game());
        }
        else{
            return new Notification("Observer " + username + " has left the game.");
        }
        gameDAO.updateGame(newInfo);
        return new Notification("Player " + username + " has left the game.");
    }

    public Notification joinNotification(String authToken, int gameID) throws DataAccessException, BadArgumentException {
        AuthData authData = authDAO.getAuth(authToken);
        if(authData == null){
            throw new UnauthorizedException("Error: unauthorized");
        }
        String username = authData.username();
        GameData game = gameDAO.getGame(gameID);
        if(game == null){
            throw new BadArgumentException("Error: bad request");
        }
        String color = "observer";
        if(Objects.equals(game.whiteUsername(), username)){
            color = "white";
        }
        if(Objects.equals(game.blackUsername(), username)){
            color = "black";
        }
        return new Notification("User " + username + " joined game as " + color);
    }

    public GameMessage loadGame(String authToken, int gameID) throws DataAccessException, UnauthorizedException, BadArgumentException {
        AuthData authData = authDAO.getAuth(authToken);
        if(authData == null){
            throw new UnauthorizedException("Error: unauthorized");
        }
        GameData game = gameDAO.getGame(gameID);
        if(game == null){
            throw new BadArgumentException("Error: bad request");
        }
        return new GameMessage(game);
    }

    public GameMessage makeMove(String authToken, int gameID, ChessMove move) throws BadArgumentException, DataAccessException,
            InvalidMoveException, UnauthorizedException {
        AuthData authData = authDAO.getAuth(authToken);
        if(authData == null){
            throw new UnauthorizedException("Error: unauthorized");
        }
        GameData game = gameDAO.getGame(gameID);
        if(game == null){
            throw new BadArgumentException("Error: bad request");
        }
        ChessGame.TeamColor color = getPlayerColor(gameID, authData.username());
        if(color == null){
            throw new UnauthorizedException("Error: observers cannot make moves");
        }
        ChessGame chessGame = game.game();
        if(color != chessGame.getTeamTurn()){
            throw new UnauthorizedException("Error: out of turn");
        }
        if(chessGame.isOver()){
            throw new UnauthorizedException("Error: game is over");
        }
        chessGame.makeMove(move);
        gameDAO.updateGame(new GameData(gameID, game.whiteUsername(), game.blackUsername(), game.gameName(), chessGame));
        return new GameMessage(game);
    }

    public String getMoveNotificationString(String authToken, int gameID) throws BadArgumentException, DataAccessException, UnauthorizedException {
        AuthData authData = authDAO.getAuth(authToken);
        if(authData == null){
            throw new UnauthorizedException("Error: unauthorized");
        }
        GameData game = gameDAO.getGame(gameID);
        if(game == null){
            throw new BadArgumentException("Error: bad request");
        }
        ChessGame.TeamColor color = getPlayerColor(gameID, authData.username());
        String username;
        if(color == ChessGame.TeamColor.BLACK){
            color = ChessGame.TeamColor.WHITE;
            username = game.whiteUsername();
        }
        else{
            color = ChessGame.TeamColor.BLACK;
            username = game.blackUsername();
        }
        if(game.game().isInCheckmate(color)){
            return username + " is now in checkmate!";
        }
        else if(game.game().isInCheck(color)){
            return username + " is now in check.";
        }
        else if(game.game().isInStalemate(color)){
            return username + " is now in stalemate.";
        }
        else{
            return null;
        }
    }

    public Notification resign(String authToken, int gameID) throws BadArgumentException, DataAccessException, UnauthorizedException {
        AuthData authData = authDAO.getAuth(authToken);
        if(authData == null){
            throw new UnauthorizedException("Error: unauthorized");
        }
        String username = authData.username();
        GameData game = gameDAO.getGame(gameID);
        if(game == null){
            throw new BadArgumentException("Error: bad request");
        }
        ChessGame chessGame = game.game();
        if(chessGame.isOver()){
            throw new BadArgumentException("Error: This game is already over!");
        }
        String opponent = "";
        if(Objects.equals(game.whiteUsername(), username)){
            chessGame.endGame();
            opponent = game.blackUsername();
        }
        else if(Objects.equals(game.blackUsername(), username)){
            chessGame.endGame();
            opponent = game.whiteUsername();
        }
        else{
            throw new UnauthorizedException("Error: observers cannot resign");
        }
        GameData newInfo = new GameData(game.gameID(), game.whiteUsername(), game.blackUsername(), game.gameName(), chessGame);
        gameDAO.updateGame(newInfo);
        return new Notification("Player " + username + " has resigned the game. " + opponent + " wins!");
    }

    public ChessGame.TeamColor getPlayerColor(int gameID, String username) throws BadArgumentException, DataAccessException {
        GameData game = gameDAO.getGame(gameID);
        if(game == null){
            throw new BadArgumentException("Error: bad request");
        }
        if(game.blackUsername() != null && game.blackUsername().equals(username)){
            return ChessGame.TeamColor.BLACK;
        }
        else if(game.whiteUsername() != null && game.whiteUsername().equals(username)){
            return ChessGame.TeamColor.WHITE;
        }
        else{
            return null;
        }

    }


}
