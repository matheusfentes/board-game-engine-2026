package rules;

import pieces.Piece;
import table.Board;

/**
 * Estrategia que verifica se uma peça pode alcançar uma posição no tabuleiro.
 */
@FunctionalInterface
public interface MovementRule {
    /**
     * Decide se a peça pode se mover ate o destino conforme esta estratégia.
     *
     * @param piece peça que esta tentando se mover
     * @param destinationRow linha de destino
     * @param destinationColumn coluna de destino
     * @param board estado atual usado para verificar bloqueios e ocupacao
     * @return {@code true} quando a estratégia permite o movimento
     */
    boolean allows(Piece piece, int destinationRow, int destinationColumn, Board board);
}
