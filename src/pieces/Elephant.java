package pieces;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa o elefante; sua movimentacao vem da estratégia configurada.
 */
public class Elephant extends Piece {
    /**
     * Cria um elefante com símbolo, dono, posição e estratégia configurada.
     */
    public Elephant(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
