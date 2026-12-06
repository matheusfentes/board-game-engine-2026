package pieces;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa a torre; sua movimentacao vem da estratégia configurada.
 */
public class Tower extends Piece {
    /**
     * Cria uma torre com símbolo, dono, posição e estratégia configurada.
     */
    public Tower(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
