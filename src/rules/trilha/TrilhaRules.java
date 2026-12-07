package rules.trilha;

import config.GameConfig;
import java.util.ArrayList;
import java.util.List;
import pieces.Piece;
import table.Board;
import table.Player;

/**
 * Regras de posicionamento, movimento, moinho e captura da Trilha.
 */
public final class TrilhaRules {
    public record BoardPoint(int row, int column) { }
    public record BoardSegment(BoardPoint start, BoardPoint end) { }

    private static final int[][][] MILLS = {
        {{0,0},{0,3},{0,6}}, {{1,1},{1,3},{1,5}}, {{2,2},{2,3},{2,4}},
        {{3,0},{3,1},{3,2}}, {{3,4},{3,5},{3,6}}, {{4,2},{4,3},{4,4}},
        {{5,1},{5,3},{5,5}}, {{6,0},{6,3},{6,6}},
        {{0,0},{3,0},{6,0}}, {{1,1},{3,1},{5,1}}, {{2,2},{3,2},{4,2}},
        {{0,3},{1,3},{2,3}}, {{4,3},{5,3},{6,3}}, {{2,4},{3,4},{4,4}},
        {{1,5},{3,5},{5,5}}, {{0,6},{3,6},{6,6}}
    };
    private static final List<BoardSegment> BOARD_SEGMENTS = createBoardSegments();

    private final GameConfig config;

    public TrilhaRules(GameConfig config) {
        this.config = config;
    }

    public static boolean isNode(int row, int column) {
        for (int[][] mill : MILLS)
            for (int[] node : mill)
                if (node[0] == row && node[1] == column) return true;
        return false;
    }

    public static List<BoardSegment> getBoardSegments() {
        return BOARD_SEGMENTS;
    }

    public static boolean hasAlignment(Board board, Player player, int target) {
        if (target < 1) return false;
        for (int[][] mill : MILLS) {
            for (int start = 0; start + target <= mill.length; start++) {
                boolean aligned = true;
                for (int offset = 0; offset < target; offset++) {
                    int[] node = mill[start + offset];
                    Piece piece = board.getPiece(node[0], node[1]);
                    if (piece == null || piece.getPlayer().getPlayerCode() != player.getPlayerCode()) {
                        aligned = false;
                        break;
                    }
                }
                if (aligned) return true;
            }
        }
        return false;
    }

    private static List<BoardSegment> createBoardSegments() {
        List<BoardSegment> segments = new ArrayList<>();
        for (int[][] mill : MILLS) {
            for (int index = 0; index < mill.length - 1; index++) {
                int[] start = mill[index];
                int[] end = mill[index + 1];
                segments.add(new BoardSegment(
                        new BoardPoint(start[0], start[1]),
                        new BoardPoint(end[0], end[1])));
            }
        }
        return List.copyOf(segments);
    }

    public boolean canPlace(Board board, int row, int column) {
        return board.isInsideBoard(row, column) && isNode(row, column) && board.getPiece(row, column) == null;
    }

    public boolean isPlayable(Board board, int row, int column) {
        return board.isInsideBoard(row, column) && isNode(row, column);
    }

    public boolean isLegalMove(Board board, Player player, int originRow, int originColumn,
            int destinationRow, int destinationColumn) {
        if (!board.isInsideBoard(originRow, originColumn) || !board.isInsideBoard(destinationRow, destinationColumn))
            return false;
        Piece piece = board.getPiece(originRow, originColumn);
        if (piece == null || piece.getPlayer().getPlayerCode() != player.getPlayerCode()
                || board.getPiece(destinationRow, destinationColumn) != null || !isNode(destinationRow, destinationColumn))
            return false;
        boolean adjacent = usesMovementRule("ADJACENT")
                && areAdjacent(originRow, originColumn, destinationRow, destinationColumn);
        boolean mayFly = usesMovementRule("FLY_WITH_3_PIECES")
                && board.countPieces(player) <= config.rules.winCondition.quantity;
        return adjacent || mayFly;
    }

    public boolean hasAnyLegalMove(Board board, Player player) {
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++)
                for (int destinationRow = 0; destinationRow < board.getBoardSizeLine(); destinationRow++)
                    for (int destinationColumn = 0; destinationColumn < board.getBoardSizeCol(); destinationColumn++)
                        if (isLegalMove(board, player, row, column, destinationRow, destinationColumn)) return true;
        return false;
    }

    public boolean isMill(Board board, int row, int column, String playerColor) {
        for (int[][] mill : MILLS) {
            boolean containsNode = false;
            boolean allOwned = true;
            for (int[] node : mill) {
                if (node[0] == row && node[1] == column) containsNode = true;
                Piece piece = board.getPiece(node[0], node[1]);
                if (piece == null || !piece.getPlayer().getColor().equalsIgnoreCase(playerColor)) allOwned = false;
            }
            if (containsNode && allOwned) return true;
        }
        return false;
    }

    public boolean canCapture(Board board, Piece target, String capturerColor) {
        if (target == null || target.getPlayer().getColor().equalsIgnoreCase(capturerColor)) return false;
        if (!usesCaptureRule("PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS")) return true;
        String victimColor = target.getPlayer().getColor();
        return !isMill(board, target.getCoordinateX(), target.getCoordinateY(), victimColor)
                || allPiecesInMills(board, victimColor);
    }

    private boolean allPiecesInMills(Board board, String playerColor) {
        boolean found = false;
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece piece = board.getPiece(row, column);
                if (piece == null || !piece.getPlayer().getColor().equalsIgnoreCase(playerColor)) continue;
                found = true;
                if (!isMill(board, row, column, playerColor)) return false;
            }
        return found;
    }

    private boolean areAdjacent(int rowA, int columnA, int rowB, int columnB) {
        for (int[][] mill : MILLS)
            for (int index = 0; index < 2; index++) {
                int[] a = mill[index], b = mill[index + 1];
                if ((a[0] == rowA && a[1] == columnA && b[0] == rowB && b[1] == columnB)
                        || (b[0] == rowA && b[1] == columnA && a[0] == rowB && a[1] == columnB)) return true;
            }
        return false;
    }

    private boolean usesMovementRule(String rule) {
        return config.rules.movementRule.stream().anyMatch(rule::equalsIgnoreCase);
    }

    private boolean usesCaptureRule(String rule) {
        return config.rules.captureRule.stream().anyMatch(rule::equalsIgnoreCase);
    }
}
