package rules;

import table.Board;

/**
 * Operacoes geometricas compartilhadas por regras de movimento e captura.
 */
public final class BoardGeometry {
    private BoardGeometry() { }

    /**
     * Conta as pecas entre duas posicoes alinhadas; retorna -1 se nao estiverem alinhadas.
     */
    public static int countObstacles(int originRow, int originColumn, int destinationRow,
            int destinationColumn, Board board) {
        if (originRow != destinationRow && originColumn != destinationColumn) return -1;
        int stepRow = Integer.compare(destinationRow, originRow);
        int stepColumn = Integer.compare(destinationColumn, originColumn);
        int count = 0;
        for (int row = originRow + stepRow, column = originColumn + stepColumn;
                row != destinationRow || column != destinationColumn;
                row += stepRow, column += stepColumn) {
            if (board.getPiece(row, column) != null) count++;
        }
        return count;
    }
}
