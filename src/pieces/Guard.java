package pieces;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa a guarda; sua movimentacao vem da estrategia configurada.
 */
public class Guard extends Piece {
    /**
     * Cria um guarda com simbolo, dono, posicao e estrategia configurada.
     */
    public Guard(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
