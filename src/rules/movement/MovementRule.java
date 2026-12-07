package rules.movement;

import pieces.Piece;
import table.Board;

/**
 * Estrategia que verifica se uma peca pode alcancar uma posicao no tabuleiro.
 */
@FunctionalInterface
public interface MovementRule {
    /**
     * Decide se a peca pode se mover ate o destino conforme esta estrategia.
     *
     * @param piece peca que esta tentando se mover
     * @param destinationRow linha de destino
     * @param destinationColumn coluna de destino
     * @param board estado atual usado para verificar bloqueios e ocupacao
     * @return {@code true} quando a estrategia permite o movimento
     */
    boolean allows(Piece piece, int destinationRow, int destinationColumn, Board board);
}
