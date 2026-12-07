package pieces;
import table.Player;

/**
 * Tipo concreto que representa o canhao; sua movimentacao vem da estrategia configurada.
 */
public class Cannon extends Piece {
    /**
     * Cria um canhao com simbolo, dono, posicao e estrategia configurada.
     */
    public Cannon(String symbol, Player owner, int row, int column, String movementRule) {
        super(symbol, owner, row, column, movementRule);
    }
}
