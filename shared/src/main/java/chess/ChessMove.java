package chess;

import java.util.Objects;

/**
 * Represents moving a chess piece on a chessboard
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessMove {

    private final ChessPosition startPosition;
    private final ChessPosition endPosition;
    private final ChessPiece.PieceType promotionPiece;

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChessMove chessMove = (ChessMove) o;
        boolean equalsStart = Objects.equals(startPosition, chessMove.startPosition);
        boolean equalsEnd = Objects.equals(endPosition, chessMove.endPosition);
        boolean equalsPromotion = promotionPiece == chessMove.promotionPiece;
        return equalsStart && equalsEnd && equalsPromotion;
    }

    @Override
    public int hashCode() {
        return Objects.hash(startPosition, endPosition, promotionPiece);
    }

    public ChessMove(ChessPosition startPosition, ChessPosition endPosition,
                     ChessPiece.PieceType promotionPiece) {
        this.startPosition = startPosition;
        this.endPosition = endPosition;
        this.promotionPiece = promotionPiece;
    }

    public String toString(){
        String move = notatePosition(startPosition) + " to " + notatePosition(endPosition);
        if(promotionPiece != null){
            move = move + ", promoting a pawn to " + promotionPiece.toString();
        }
        return move;
    }

    private String notatePosition(ChessPosition position){
        String notation;
        switch (position.getColumn()){
            case 1 -> notation = "a";
            case 2 -> notation = "b";
            case 3 -> notation = "c";
            case 4 -> notation = "d";
            case 5 -> notation = "e";
            case 6 -> notation = "f";
            case 7 -> notation = "g";
            case 8 -> notation = "h";
            default -> notation = "";
        }
        return notation + position.getRow();
    }

    /**
     * @return ChessPosition of starting location
     */
    public ChessPosition getStartPosition() {
        return startPosition;
    }

    /**
     * @return ChessPosition of ending location
     */
    public ChessPosition getEndPosition() {
        return endPosition;
    }

    /**
     * Gets the type of piece to promote a pawn to if pawn promotion is part of this
     * chess move
     *
     * @return Type of piece to promote a pawn to, or null if no promotion
     */
    public ChessPiece.PieceType getPromotionPiece() {
        return promotionPiece;
    }

}
