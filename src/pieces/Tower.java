package pieces;
import table.Player;

/**
 * Tipo concreto que representa a torre; sua movimentacao vem da estrategia configurada.
 */
public class Tower extends Piece {
    /**
     * Cria uma torre com simbolo, dono, posicao e estrategia configurada.
     */
    public Tower(String symbol, Player owner, int row, int column, String movementRule) {
        super(symbol, owner, row, column, movementRule);
    }
}
