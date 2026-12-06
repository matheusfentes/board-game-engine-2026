package pieces;
import table.Player;
import table.RuleSet;

/**
 * Tipo concreto que representa o peao; sua movimentacao vem da estrategia configurada.
 */
public class Pawn extends Piece {
    /**
     * Cria um peao com simbolo, dono, posicao e estrategia configurada.
     */
    public Pawn(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule) {
        super(symbol, rules, owner, row, column, movementRule);
    }
}
