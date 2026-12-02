package model;

import chess.ChessGame;
import chess.ChessPiece;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import websocket.messages.GameMessage;

public class GameDeserializer {

    public static ChessGame deserialize(String gameJson){
        var deserializer = createDeserializer();
        return deserializer.fromJson(gameJson, ChessGame.class);
    }

    public static GameMessage deserializeData(String dataJson){
        var deserializer = createDeserializer();
        return deserializer.fromJson(dataJson, GameMessage.class);
    }

    private static Gson createDeserializer(){
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeAdapter(ChessPiece.class, (JsonDeserializer<ChessPiece>)(el, type, ctx) -> {
            ChessPiece chessPiece = null;
            if(el.isJsonObject()){
                ChessPiece.PieceType pieceType = ctx.deserialize(el.getAsJsonObject().get("type"), ChessPiece.PieceType.class);
                ChessGame.TeamColor color = ctx.deserialize(el.getAsJsonObject().get("pieceColor"), ChessGame.TeamColor.class);
                chessPiece = new ChessPiece(color, pieceType);
            }
            return chessPiece;
        });
        return gsonBuilder.create();
    }
}
