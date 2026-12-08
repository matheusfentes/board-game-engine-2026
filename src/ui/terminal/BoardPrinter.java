package ui.terminal;

import controller.LineGameSession;
import config.GameConfig;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import pieces.Piece;
import rules.trilha.TrilhaRules;
import table.Board;
import table.Coordinates;

/**
 * Responsavel por exibir no terminal as representacoes dos tabuleiros.
 */
public final class BoardPrinter {
    private BoardPrinter() { }

    /**
     * Imprime o tabuleiro de Xiangqi.
     *
     * @param board tabuleiro que sera exibido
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

    /**
     * Imprime um tabuleiro usando a representacao selecionada em board.type.
     */
    public static void printConfigured(String boardType, Board board) {
        if (GameConfig.BoardConfig.MILL_BOARD.equals(boardType)) {
            printMillBoard(board);
            return;
        }
        if (GameConfig.BoardConfig.SQUARE_GRID.equals(boardType)) {
            printCoordinateGrid(board.getBoardSizeLine(), board.getBoardSizeCol(), (row, column) -> {
                Piece piece = board.getPiece(row, column);
                return piece == null ? null : piece.getPlainSymbol();
            });
            return;
        }
        throw new IllegalArgumentException("Tipo de tabuleiro nao suportado: " + boardType);
    }

    public static void printConfigured(String boardType, LineGameSession session) {
        if (GameConfig.BoardConfig.MILL_BOARD.equals(boardType)) {
            printMillBoard("Tabuleiro MILL_BOARD", session.getRows(), session.getColumns(),
                    session::isPlayable, TrilhaRules.getBoardSegments(), session::getCell);
            return;
        }
        if (GameConfig.BoardConfig.SQUARE_GRID.equals(boardType)) {
            printCoordinateGrid(session.getRows(), session.getColumns(), session::getCell);
            return;
        }
        throw new IllegalArgumentException("Tipo de tabuleiro nao suportado: " + boardType);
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

    private static void printMillBoard(Board board) {
        printMillBoard("Tabuleiro da Trilha", board.getBoardSizeLine(), board.getBoardSizeCol(),
                TrilhaRules::isNode, TrilhaRules.getBoardSegments(), (row, column) -> {
                    Piece piece = board.getPiece(row, column);
                    return piece == null ? null : piece.getPlainSymbol();
                });
    }

    private static void printMillBoard(String title, int rows, int columns,
            BiPredicate<Integer, Integer> isPlayable, List<TrilhaRules.BoardSegment> segments,
            BiFunction<Integer, Integer, String> cellText) {
        int canvasRows = rows * 2 - 1;
        int canvasColumns = columns * 4 - 3;
        char[][] canvas = new char[canvasRows][canvasColumns];
        for (char[] row : canvas) java.util.Arrays.fill(row, ' ');

        for (TrilhaRules.BoardSegment segment : segments) {
            int startRow = segment.start().row() * 2;
            int startColumn = segment.start().column() * 4;
            int endRow = segment.end().row() * 2;
            int endColumn = segment.end().column() * 4;
            drawAsciiSegment(canvas, startRow, startColumn, endRow, endColumn);
        }

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (!isPlayable.test(row, column)) continue;
                String value = cellText.apply(row, column);
                String symbol = value == null ? "+" : value;
                canvas[row * 2][column * 4] = symbol.isEmpty() ? '+' : symbol.charAt(0);
            }
        }

        System.out.println("\n" + title + " (linha a-" + Coordinates.columnName(rows - 1).toLowerCase(java.util.Locale.ROOT)
                + ", coluna 1-" + columns + ")");
        System.out.print("    ");
        for (int column = 0; column < columns; column++)
            System.out.print((column + 1) + "   ");
        System.out.println();
        for (int row = 0; row < canvasRows; row++) {
            System.out.print(row % 2 == 0
                    ? Coordinates.columnName(row / 2).toLowerCase(java.util.Locale.ROOT) + "   "
                    : "    ");
            System.out.println(new String(canvas[row]));
        }
    }

    private static void drawAsciiSegment(char[][] canvas, int startRow, int startColumn, int endRow, int endColumn) {
        int rowDifference = endRow - startRow;
        int columnDifference = endColumn - startColumn;
        int steps = Math.max(Math.abs(rowDifference), Math.abs(columnDifference));
        if (steps == 0) return;
        char symbol = rowDifference == 0 ? '-' : columnDifference == 0 ? '|'
                : rowDifference * columnDifference > 0 ? '\\' : '/';
        for (int step = 1; step < steps; step++) {
            int row = (int) Math.round(startRow + (double) rowDifference * step / steps);
            int column = (int) Math.round(startColumn + (double) columnDifference * step / steps);
            if (canvas[row][column] == ' ') canvas[row][column] = symbol;
        }
    }
}
