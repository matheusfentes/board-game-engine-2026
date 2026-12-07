package rules.win;

import java.util.*;
import pieces.Piece;
import table.Board;
import table.Player;

public final class WinConditionRegistry {
    private static final Map<String, WinCondition> CONDITIONS = new LinkedHashMap<>();

    static {
        register("CONNECT_N", WinConditionRegistry::hasAlignment);
        register("ALIGNMENT", WinConditionRegistry::hasAlignment);
        register("ELIMINATION", (board, player, minOpponentPieces) -> {
            int opponentCount = 0;
            for (int r = 0; r < board.getBoardSizeLine(); r++) {
                for (int c = 0; c < board.getBoardSizeCol(); c++) {
                    Piece p = board.getPiece(r, c);
                    if (p != null && !p.getPlayer().equals(player)) {
                        opponentCount++;
                    }
                }
            }
            return opponentCount <= minOpponentPieces;
        });
        
        register("CAPTURE_ROYAL", (board, player, ignored) -> {
            for (int r = 0; r < board.getBoardSizeLine(); r++) {
                for (int c = 0; c < board.getBoardSizeCol(); c++) {
                    Piece p = board.getPiece(r, c);
                    if (p != null && !p.getPlayer().equals(player)
                            && p.getPlainSymbol().toUpperCase(Locale.ROOT).startsWith("R")) {
                        return false;
                    }
                }
            }
            return true;
        });
    }

    private WinConditionRegistry() { }

    public static void register(String id, WinCondition condition) {
        CONDITIONS.put(Objects.requireNonNull(id).toUpperCase(Locale.ROOT), Objects.requireNonNull(condition));
    }

    public static boolean supports(String id) {
        if (id == null) return false;
        String key = id.toUpperCase(Locale.ROOT);
        return isNoLegalMoveCondition(key)
                || CONDITIONS.containsKey(key);
    }

    /**
     * Informa se a condicao depende da disponibilidade de jogadas do proximo jogador.
     */
    public static boolean isNoLegalMoveCondition(String id) {
        if (id == null) return false;
        String key = id.toUpperCase(Locale.ROOT);
        return key.equals("OPPONENT_HAS_NO_LEGAL_MOVE")
                || key.equals("CHECKMATE_OR_NO_LEGAL_MOVE");
    }

    public static boolean isSatisfied(String id, Board board, Player player, int parameter) {
        WinCondition condition = CONDITIONS.get(id.toUpperCase(Locale.ROOT));
        return condition != null && condition.isSatisfied(board, player, parameter);
    }

    private static boolean hasAlignment(Board board, Player player, int target) {
        int rows = board.getBoardSizeLine();
        int cols = board.getBoardSizeCol();
        int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Piece start = board.getPiece(r, c);
                if (start == null || !start.getPlayer().equals(player)) continue;

                for (int[] d : dirs) {
                    int count = 1;
                    int nr = r + d[0];
                    int nc = c + d[1];
                    while (nr >= 0 && nr < rows && nc >= 0 && nc < cols) {
                        Piece next = board.getPiece(nr, nc);
                        if (next != null && next.getPlayer().equals(player)) {
                            count++;
                            if (count >= target) return true;
                            nr += d[0];
                            nc += d[1];
                        } else {
                            break;
                        }
                    }
                }
            }
        }
        return false;
    }
}
