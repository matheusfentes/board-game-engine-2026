package rules.xiangqi;

import config.GameConfig;
import pieces.Cannon;
import pieces.Elephant;
import pieces.General;
import pieces.Guard;
import pieces.Piece;
import rules.BoardGeometry;
import rules.capture.CaptureRuleRegistry;
import table.Board;

/**
 * Regras de movimento, seguranca do General e termino especificas do Xiangqi.
 */
public final class XiangqiRules {
    private final GameConfig config;

    public XiangqiRules(GameConfig config) {
        this.config = config;
    }

    public static boolean hasCrossedRiver(int row, String playerColor) {
        return "Red".equalsIgnoreCase(playerColor) ? row <= 4 : row >= 5;
    }

    public boolean isLegalMove(Board board, int originRow, int originColumn,
            int destinationRow, int destinationColumn) {
        if (!board.isInsideBoard(originRow, originColumn) || !board.isInsideBoard(destinationRow, destinationColumn)
                || (originRow == destinationRow && originColumn == destinationColumn)) return false;

        Piece piece = board.getPiece(originRow, originColumn);
        Piece target = board.getPiece(destinationRow, destinationColumn);
        if (piece == null || target instanceof General) return false;
        if (target != null && target.getPlayer().getColor().equalsIgnoreCase(piece.getPlayer().getColor())) return false;

        if (piece instanceof Cannon && usesCaptureRule("CANNON_REQUIRES_ONE_SCREEN")) {
            if (!"ORTHOGONAL".equalsIgnoreCase(piece.getMovementRule())) return false;
            int screens = BoardGeometry.countObstacles(originRow, originColumn, destinationRow, destinationColumn, board);
            if (target == null ? screens != 0 : screens != 1) return false;
            if (originRow != destinationRow && originColumn != destinationColumn) return false;
        } else if (!piece.canMoveTo(destinationRow, destinationColumn, board)) {
            return false;
        }

        if (target != null && !canCapture(piece, destinationRow, destinationColumn, board)) return false;
        if (!usesMovementRule("GENERAL_MUST_STAY_SAFE")) return true;

        Piece captured = board.getPiece(destinationRow, destinationColumn);
        board.placePiece(originRow, originColumn, null);
        board.placePiece(destinationRow, destinationColumn, piece);
        boolean unsafe = isPlayerInCheck(piece.getPlayer().getColor(), board)
                || areGeneralsFacingEachOther(board);
        board.placePiece(destinationRow, destinationColumn, captured);
        board.placePiece(originRow, originColumn, piece);
        return !unsafe;
    }

    public boolean movePiece(Board board, int originRow, int originColumn, int destinationRow, int destinationColumn) {
        return isLegalMove(board, originRow, originColumn, destinationRow, destinationColumn)
                && board.movePiece(originRow, originColumn, destinationRow, destinationColumn);
    }

    public boolean hasAnyLegalMove(Board board, String playerColor) {
        for (int row = 0; row < board.getBoardSizeLine(); row++) {
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece piece = board.getPiece(row, column);
                if (piece == null || !piece.getPlayer().getColor().equalsIgnoreCase(playerColor)) continue;
                for (int destinationRow = 0; destinationRow < board.getBoardSizeLine(); destinationRow++)
                    for (int destinationColumn = 0; destinationColumn < board.getBoardSizeCol(); destinationColumn++)
                        if (isLegalMove(board, row, column, destinationRow, destinationColumn)) return true;
            }
        }
        return false;
    }

    public boolean hasOnlyDefensivePiecesRemaining(Board board) {
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece piece = board.getPiece(row, column);
                if (piece != null && !(piece instanceof General)
                        && !(piece instanceof Guard) && !(piece instanceof Elephant)) return false;
            }
        return true;
    }

    public boolean isPlayerInCheck(String playerColor, Board board) {
        Piece general = findGeneral(board, playerColor);
        if (general == null) return false;
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece attacker = board.getPiece(row, column);
                if (attacker == null || attacker.getPlayer().getColor().equalsIgnoreCase(playerColor)) continue;
                if (attacker instanceof Cannon && usesCaptureRule("CANNON_REQUIRES_ONE_SCREEN")) {
                    if ("ORTHOGONAL".equalsIgnoreCase(attacker.getMovementRule())
                            && CaptureRuleRegistry.allows("CANNON_REQUIRES_ONE_SCREEN", attacker,
                                    general.getCoordinateX(), general.getCoordinateY(), board)) return true;
                } else if (canCapture(attacker, general.getCoordinateX(), general.getCoordinateY(), board)
                        && attacker.canMoveTo(general.getCoordinateX(), general.getCoordinateY(), board)) return true;
            }
        return false;
    }

    public boolean areGeneralsFacingEachOther(Board board) {
        Piece red = findGeneral(board, "Red");
        Piece black = findGeneral(board, "Black");
        return red != null && black != null && red.getCoordinateY() == black.getCoordinateY()
                && BoardGeometry.countObstacles(black.getCoordinateX(), black.getCoordinateY(),
                        red.getCoordinateX(), red.getCoordinateY(), board) == 0;
    }

    private boolean canCapture(Piece attacker, int row, int column, Board board) {
        for (String rule : config.rules.captureRule)
            if (CaptureRuleRegistry.allows(rule, attacker, row, column, board)) return true;
        return false;
    }

    private boolean usesMovementRule(String rule) {
        return config.rules.movementRule.stream().anyMatch(rule::equalsIgnoreCase);
    }

    private boolean usesCaptureRule(String rule) {
        return config.rules.captureRule.stream().anyMatch(rule::equalsIgnoreCase);
    }

    private static Piece findGeneral(Board board, String color) {
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece piece = board.getPiece(row, column);
                if (piece instanceof General && piece.getPlayer().getColor().equalsIgnoreCase(color)) return piece;
            }
        return null;
    }
}
