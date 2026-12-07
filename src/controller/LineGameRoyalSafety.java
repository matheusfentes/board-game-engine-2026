package controller;

import config.GameConfig;
import pieces.Piece;
import table.Board;

/**
 * Avalia xeque, captura de Rei e seguranca real das jogadas do LineGame.
 */
final class LineGameRoyalSafety {
    private final GameConfig config;
    private final Board board;
    private final LineGamePieceRules pieceRules;

    LineGameRoyalSafety(GameConfig config, Board board, LineGamePieceRules pieceRules) {
        this.config = config;
        this.board = board;
        this.pieceRules = pieceRules;
    }

    boolean isEnabled() {
        if (!"CHECKMATE_OR_NO_LEGAL_MOVE".equalsIgnoreCase(config.rules.winCondition.type)) return false;
        for (String player : config.players.symbols) {
            boolean foundRoyal = false;
            for (int row = 0; row < board.getBoardSizeLine() && !foundRoyal; row++)
                for (int column = 0; column < board.getBoardSizeCol(); column++) {
                    Piece piece = board.getPiece(row, column);
                    if (isRoyal(piece) && piece.getPlayer().getColor().equalsIgnoreCase(player)) {
                        foundRoyal = true;
                        break;
                    }
                }
            if (!foundRoyal) return false;
        }
        return true;
    }

    boolean isRoyal(Piece piece) {
        return piece != null && piece.getPlainSymbol().toUpperCase(java.util.Locale.ROOT).startsWith("R");
    }

    boolean jumpCapturesRoyal(Piece attacker, int row, int column) {
        if (board.getPiece(row, column) != null || !pieceRules.canJumpCapture(attacker, row, column)) return false;
        int jumpedRow = attacker.getCoordinateX()
                + Integer.compare(row - attacker.getCoordinateX(), 0);
        int jumpedColumn = attacker.getCoordinateY()
                + Integer.compare(column - attacker.getCoordinateY(), 0);
        return isRoyal(board.getPiece(jumpedRow, jumpedColumn));
    }

    boolean wouldLeaveRoyalInCheck(Piece movingPiece, int toRow, int toColumn) {
        int fromRow = movingPiece.getCoordinateX();
        int fromColumn = movingPiece.getCoordinateY();
        Piece destinationPiece = board.getPiece(toRow, toColumn);
        Piece jumpedPiece = null;
        int jumpedRow = -1;
        int jumpedColumn = -1;
        if (destinationPiece == null && pieceRules.canJumpCapture(movingPiece, toRow, toColumn)) {
            jumpedRow = fromRow + Integer.compare(toRow - fromRow, 0);
            jumpedColumn = fromColumn + Integer.compare(toColumn - fromColumn, 0);
            jumpedPiece = board.getPiece(jumpedRow, jumpedColumn);
        }

        board.placePiece(fromRow, fromColumn, null);
        if (jumpedPiece != null) board.placePiece(jumpedRow, jumpedColumn, null);
        board.placePiece(toRow, toColumn, movingPiece);
        boolean inCheck = isRoyalUnderAttack(movingPiece.getPlayer().getColor());
        board.placePiece(toRow, toColumn, destinationPiece);
        board.placePiece(fromRow, fromColumn, movingPiece);
        if (jumpedPiece != null) board.placePiece(jumpedRow, jumpedColumn, jumpedPiece);
        return inCheck;
    }

    boolean isRoyalUnderAttack(String playerSymbol) {
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece royal = board.getPiece(row, column);
                if (!isRoyal(royal) || !royal.getPlayer().getColor().equalsIgnoreCase(playerSymbol)) continue;
                for (int attackRow = 0; attackRow < board.getBoardSizeLine(); attackRow++)
                    for (int attackColumn = 0; attackColumn < board.getBoardSizeCol(); attackColumn++) {
                        Piece attacker = board.getPiece(attackRow, attackColumn);
                        if (attacker == null || attacker.getPlayer().getColor().equalsIgnoreCase(playerSymbol)) continue;
                        if (pieceRules.canCaptureAt(attacker, row, column)
                                && (pieceRules.canCaptureMoveTo(attacker, row, column)
                                || pieceRules.hasScreenCaptureRule(attacker, row, column))) return true;
                        if (canJumpCaptureThrough(attacker, row, column)) return true;
                    }
            }
        return false;
    }

    private boolean canJumpCaptureThrough(Piece attacker, int victimRow, int victimColumn) {
        for (int landingRow = 0; landingRow < board.getBoardSizeLine(); landingRow++)
            for (int landingColumn = 0; landingColumn < board.getBoardSizeCol(); landingColumn++) {
                if (!pieceRules.canJumpCapture(attacker, landingRow, landingColumn)) continue;
                int jumpedRow = attacker.getCoordinateX()
                        + Integer.compare(landingRow - attacker.getCoordinateX(), 0);
                int jumpedColumn = attacker.getCoordinateY()
                        + Integer.compare(landingColumn - attacker.getCoordinateY(), 0);
                if (jumpedRow == victimRow && jumpedColumn == victimColumn) return true;
            }
        return false;
    }
}
