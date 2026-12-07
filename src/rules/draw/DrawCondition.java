package rules.draw;

import table.Board;

@FunctionalInterface
public interface DrawCondition {
    boolean isSatisfied(Board board, int turnsWithoutCapture, int threshold);
}