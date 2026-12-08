package rules.capture;

import java.util.*;
import pieces.Piece;
import rules.BoardGeometry;
import table.Board;

public final class CaptureRuleRegistry {
    private static final Map<String, CaptureRule> RULES = new LinkedHashMap<>();

    static {
        register("NONE", (attacker, r, c, board) -> false);
        register("OPPONENT_ONLY", (attacker, r, c, board) -> {
            Piece target = board.getPiece(r, c);
            return target != null && !target.getPlayer().equals(attacker.getPlayer());
        });
        register("CANNON_REQUIRES_ONE_SCREEN", (attacker, r, c, board) -> {
            Piece target = board.getPiece(r, c);
            if (target == null || target.getPlayer().equals(attacker.getPlayer())) return false;
            int fromR = attacker.getCoordinateX(), fromC = attacker.getCoordinateY();
            if ((fromR == r && fromC == c) || (fromR != r && fromC != c)) return false;
            return BoardGeometry.countObstacles(fromR, fromC, r, c, board) == 1;
        });
        CaptureRule jumpLogic = (attacker, r, c, board) -> {
            int dr = r - attacker.getCoordinateX();
            int dc = c - attacker.getCoordinateY();
            if (Math.abs(dr) != 2 && Math.abs(dc) != 2) return false;
            if (dr != 0 && dc != 0 && Math.abs(dr) != Math.abs(dc)) return false;
            if (board.getPiece(r, c) != null) return false;

            int midR = attacker.getCoordinateX() + Integer.compare(dr, 0);
            int midC = attacker.getCoordinateY() + Integer.compare(dc, 0);
            Piece jumped = board.getPiece(midR, midC);
            return jumped != null && !jumped.getPlayer().equals(attacker.getPlayer());
        };
        register("JUMP_OVER", jumpLogic);
        register("JUMP_OVER_CHAIN", jumpLogic);
        register("FLYING_KING_CAPTURE_CHAIN", (attacker, r, c, board) -> {
            int dr = r - attacker.getCoordinateX();
            int dc = c - attacker.getCoordinateY();
            if (Math.abs(dr) < 2 || Math.abs(dr) != Math.abs(dc) || board.getPiece(r, c) != null) return false;

            int stepR = Integer.compare(dr, 0);
            int stepC = Integer.compare(dc, 0);
            boolean jumpedOpponent = false;
            for (int row = attacker.getCoordinateX() + stepR, column = attacker.getCoordinateY() + stepC;
                    row != r; row += stepR, column += stepC) {
                Piece obstacle = board.getPiece(row, column);
                if (obstacle == null) continue;
                if (jumpedOpponent || obstacle.getPlayer().equals(attacker.getPlayer())) return false;
                jumpedOpponent = true;
            }
            return jumpedOpponent;
        });
    }

    private CaptureRuleRegistry() { }

    public static void register(String id, CaptureRule rule) {
        RULES.put(Objects.requireNonNull(id).toUpperCase(Locale.ROOT), Objects.requireNonNull(rule));
    }

    public static boolean supports(String id) {
        return id != null && RULES.containsKey(id.toUpperCase(Locale.ROOT));
    }

    public static boolean allows(String id, Piece attacker, int row, int column, Board board) {
        CaptureRule rule = RULES.get(id.toUpperCase(Locale.ROOT));
        return rule != null && rule.allows(attacker, row, column, board);
    }

    public static Set<String> identifiers() {
        return Collections.unmodifiableSet(RULES.keySet());
    }
}
