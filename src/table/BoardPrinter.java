package table;

import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import pieces.Piece;

/**
 * Responsavel por exibir no terminal as representacoes dos tabuleiros.
 */
public final class BoardPrinter {
    private BoardPrinter() { }

    /**
     * Imprime o tabuleiro no formato apropriado ao jogo.
     *
     * @param board tabuleiro que sera exibido
     * @param gameType identificador do tipo de jogo
     */
    public static void print(Board board) { printGrid(board); }

    /**
     * Imprime uma grade com coordenadas alfanumericas e conteudo fornecido pelo chamador.
     *
     * @param rows quantidade de linhas
     * @param columns quantidade de colunas
     * @param cellText consulta o texto de uma casa pelos indices iniciados em zero
     */
    public static void printCoordinateGrid(int rows, int columns, BiFunction<Integer, Integer, String> cellText) {
        int cellWidth = 2;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                String value = cellText.apply(row, column);
                cellWidth = Math.max(cellWidth, value == null ? 1 : value.length());
            }
        }
        int rowWidth = Integer.toString(rows).length();
        System.out.print(" ".repeat(rowWidth + 2));
        for (int column = 0; column < columns; column++)
            System.out.printf("%-" + cellWidth + "s ", Coordinates.columnName(column));
        System.out.println();
        for (int row = 0; row < rows; row++) {
            System.out.printf("%" + rowWidth + "d  ", row + 1);
            for (int column = 0; column < columns; column++) {
                String value = cellText.apply(row, column);
                System.out.printf("%-" + cellWidth + "s ", value == null ? "." : value);
            }
            System.out.println();
        }
    }

    private static void printGrid(Board board) {
        System.out.println("\n    a  b  c  d  e  f  g  h  i (Y)");
        for (int row = 0; row < board.getBoardSizeLine(); row++) {
            System.out.print(row + "   ");
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece piece = board.getPiece(row, column);
                System.out.print(piece == null ? ".  " : piece.getSymbol() + " ");
            }
            System.out.println();
            if (row == 4) System.out.println("    -------------------------");
        }
        System.out.println("(X)");
    }

    public static void printTrilha(Board board, BiPredicate<Integer, Integer> isNode) {
        System.out.println("\nTabuleiro da Trilha (linha a-g, coluna 1-7)");
        System.out.print("    ");
        for (int column = 0; column < board.getBoardSizeCol(); column++)
            System.out.print((column + 1) + "   ");
        System.out.println();
        for (int row = 0; row < board.getBoardSizeLine(); row++) {
            System.out.print((char) ('a' + row) + "   ");
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                if (!isNode.test(row, column)) System.out.print("    ");
                else {
                    Piece piece = board.getPiece(row, column);
                    System.out.print((piece == null ? "+" : piece.getSymbol()) + "   ");
                }
            }
            System.out.println();
        }
    }
}
