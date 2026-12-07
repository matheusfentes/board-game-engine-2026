package pieces;
import table.Player;

/**
 * Tipo concreto que representa o cavalo; sua movimentacao vem da estrategia configurada.
 */
public class Horse extends Piece {
    /**
     * Cria um cavalo com simbolo, dono, posicao e estrategia configurada.
     */
    public Horse(String symbol, Player owner, int row, int column, String movementRule) {
        super(symbol, owner, row, column, movementRule);
    }
}
