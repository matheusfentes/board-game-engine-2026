package pieces;
import table.Board;
import table.Player;

/**
 * Tipo concreto que representa o General; sua movimentacao vem da estrategia configurada.
 */
public class General extends Piece {
    /**
     * Cria um general com simbolo, dono, posicao e estrategia configurada.
     */
    public General(String symbol, Player owner, int row, int column, String movementRule) {
        super(symbol, owner, row, column, movementRule);
    }
}
