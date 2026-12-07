package rules.capture;

import pieces.Piece;
import table.Board;

@FunctionalInterface
public interface CaptureRule {
    boolean allows(Piece attacker, int destinationRow, int destinationColumn, Board board);
}
