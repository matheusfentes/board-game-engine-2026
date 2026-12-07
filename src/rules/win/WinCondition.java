package rules.win;

import table.Board;
import table.Player;

@FunctionalInterface
public interface WinCondition {
    boolean isSatisfied(Board board, Player player, int parameter);
}
