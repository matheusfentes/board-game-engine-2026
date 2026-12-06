package pieces;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa o canhao; sua movimentacao vem da estratégia configurada.
 */
public class Cannon extends Piece {
    /**
     * Cria um canhao com símbolo, dono, posição e estratégia configurada.
     */
    public Cannon(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
