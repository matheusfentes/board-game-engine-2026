package pieces;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa o cavalo; sua movimentacao vem da estrategia configurada.
 */
public class Horse extends Piece {
    /**
     * Cria um cavalo com simbolo, dono, posicao e estrategia configurada.
     */
    public Horse(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
