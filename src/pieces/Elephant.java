package pieces;
import table.Player;

/**
 * Tipo concreto que representa o elefante; sua movimentacao vem da estrategia configurada.
 */
public class Elephant extends Piece {
    /**
     * Cria um elefante com simbolo, dono, posicao e estrategia configurada.
     */
    public Elephant(String symbol, Player owner, int row, int column, String movementRule) {
        super(symbol, owner, row, column, movementRule);
    }
}
