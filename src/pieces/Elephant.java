package pieces;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa o elefante; sua movimentacao vem da estrategia configurada.
 */
public class Elephant extends Piece {
    /**
     * Cria um elefante com simbolo, dono, posicao e estrategia configurada.
     */
    public Elephant(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
