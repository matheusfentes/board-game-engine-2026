package pieces;
import table.Board;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa o General; sua movimentacao vem da estratégia configurada.
 */
public class General extends Piece {
    /**
     * Cria um general com símbolo, dono, posição e estratégia configurada.
     */
    public General(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
