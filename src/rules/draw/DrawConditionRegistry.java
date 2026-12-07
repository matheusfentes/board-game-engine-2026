package rules.draw;

import java.util.*;
import table.Board;

public final class DrawConditionRegistry {
    private static final Map<String, DrawCondition> CONDITIONS = new LinkedHashMap<>();

    static {
        register("BOARD_FULL", (board, turnsWithoutCapture, threshold) -> {
            for (int r = 0; r < board.getBoardSizeLine(); r++) {
                for (int c = 0; c < board.getBoardSizeCol(); c++) {
                    if (board.getPiece(r, c) == null) return false;
                }
            }
            return true;
        });
        register("NO_CAPTURE_FOR_TURNS_AT_THRESHOLD", (board, turnsWithoutCapture, threshold) -> turnsWithoutCapture >= threshold);
        register("NONE", (board, turnsWithoutCapture, threshold) -> false);
    }

    private DrawConditionRegistry() { }

    public static void register(String id, DrawCondition condition) {
        CONDITIONS.put(Objects.requireNonNull(id).toUpperCase(Locale.ROOT), Objects.requireNonNull(condition));
    }

    public static boolean supports(String id) {
        return id != null && CONDITIONS.containsKey(id.toUpperCase(Locale.ROOT));
    }

    public static boolean isSatisfied(String id, Board board, int turnsWithoutCapture, int threshold) {
        DrawCondition condition = CONDITIONS.get(id.toUpperCase(Locale.ROOT));
        return condition != null && condition.isSatisfied(board, turnsWithoutCapture, threshold);
    }
}