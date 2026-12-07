package table;

import pieces.Piece;

/**
 * Guarda o estado das casas e oferece operacoes basicas de consulta e mutacao.
 */
public class Board {
    private final int boardSizeLine;
    private final int boardSizeCol;
    private final Piece[][] board;
    private final Player player1;
    private final Player player2;

    /**
     * Cria um tabuleiro vazio com dimensoes e participantes definidos.
     */
    public Board(Player player1, Player player2, int rows, int columns) {
        if (rows <= 0 || columns <= 0) throw new IllegalArgumentException("As dimensoes do tabuleiro devem ser positivas.");
        this.boardSizeLine = rows;
        this.boardSizeCol = columns;
        this.board = new Piece[rows][columns];
        this.player1 = player1;
        this.player2 = player2;
    }

    public boolean isInsideBoard(int row, int column) {
        return row >= 0 && row < boardSizeLine && column >= 0 && column < boardSizeCol;
    }

    /**
     * Move uma peca entre casas; validacoes de jogada pertencem as regras do jogo.
     */
    public boolean movePiece(int originRow, int originColumn, int destinationRow, int destinationColumn) {
        if (!isInsideBoard(originRow, originColumn) || !isInsideBoard(destinationRow, destinationColumn)
                || (originRow == destinationRow && originColumn == destinationColumn)) return false;
        Piece moving = board[originRow][originColumn];
        if (moving == null) return false;
        Piece captured = board[destinationRow][destinationColumn];
        board[originRow][originColumn] = null;
        board[destinationRow][destinationColumn] = moving;
        moving.setCoordinates(destinationRow, destinationColumn);
        if (captured != null) captured.capturedPiece();
        return true;
    }

    /**
     * Coloca uma peca na casa indicada sem validar as regras do jogo.
     */
    public boolean placePiece(int row, int column, Piece piece) {
        if (!isInsideBoard(row, column)) return false;
        board[row][column] = piece;
        if (piece != null) piece.setCoordinates(row, column);
        return true;
    }

    /**
     * Remove e retorna a peca da casa indicada.
     */
    public Piece removePiece(int row, int column) {
        if (!isInsideBoard(row, column)) return null;
        Piece removed = board[row][column];
        board[row][column] = null;
        if (removed != null) removed.capturedPiece();
        return removed;
    }

    public int countPieces(Player player) {
        int count = 0;
        for (Piece[] row : board)
            for (Piece piece : row)
                if (piece != null && piece.getPlayer().getPlayerCode() == player.getPlayerCode()) count++;
        return count;
    }

    public Piece getPiece(int row, int column) {
        return isInsideBoard(row, column) ? board[row][column] : null;
    }

    public Player getPlayer1() { return player1; }
    public Player getPlayer2() { return player2; }
    public int getBoardSizeLine() { return boardSizeLine; }
    public int getBoardSizeCol() { return boardSizeCol; }
}
