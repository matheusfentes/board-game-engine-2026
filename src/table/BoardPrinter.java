package table;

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
    public static void print(Board board, String gameType) {
        if ("Trilha".equalsIgnoreCase(gameType)) printTrilha(board);
        else printGrid(board);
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

    private static void printTrilha(Board board) {
        System.out.println("\nTabuleiro da Trilha (linha a-g, coluna 1-7)");
        System.out.print("    ");
        for (int column = 0; column < board.getBoardSizeCol(); column++)
            System.out.print((column + 1) + "   ");
        System.out.println();
        for (int row = 0; row < board.getBoardSizeLine(); row++) {
            System.out.print((char) ('a' + row) + "   ");
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                if (!board.getRuleSet().isTrilhaNode(row, column)) System.out.print("    ");
                else {
                    Piece piece = board.getPiece(row, column);
                    System.out.print((piece == null ? "+" : piece.getSymbol()) + "   ");
                }
            }
            System.out.println();
        }
    }
}
