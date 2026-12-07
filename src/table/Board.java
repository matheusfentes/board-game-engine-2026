package table;
import pieces.*;
import config.GameConfig;
import java.util.function.Predicate;

/**
 * Mantem o tabuleiro e oferece operacoes de consulta e alteracao validadas.
 */
public class Board {
    private int boardSizeLine;
    private int boardSizeCol;
    private Piece[][] board;
    private Player player1;
    private Player player2;
    private RuleSet restriction;
    private GameConfig config;

    /**
     * Cria o tabuleiro e distribui as pecas descritas na configuracao.
     */
    public Board(Player player1, Player player2, RuleSet restriction, GameConfig config) {
        this.config = config;
        this.boardSizeLine = config.board.rows;
        this.boardSizeCol = config.board.columns;
        this.board = new Piece[this.boardSizeLine][this.boardSizeCol];
        this.player1 = player1;
        this.player2 = player2;
        this.restriction = restriction;
        initializeBoard();
    }

    /**
     * Cria a matriz do tabuleiro e aplica as posicoes iniciais configuradas.
     */
    private void initializeBoard() {
        if ("Trilha".equalsIgnoreCase(config.game) || config.initialPosition == null) return;
        for (GameConfig.PlacementConfig placement : config.initialPosition) {
            Player owner = placement.player.equalsIgnoreCase(player1.getColor()) ? player1 : player2;
            GameConfig.PieceConfig type = config.pieces.stream()
                .filter(p -> p.name.equalsIgnoreCase(placement.piece)).findFirst().orElseThrow();
            Piece piece = createPiece(type, owner, placement.row, placement.column);
            board[placement.row][placement.column] = piece;
        }
    }

   private Piece createPiece(GameConfig.PieceConfig p, Player owner, int row, int column) {
        if (!"Xiangqi".equalsIgnoreCase(config.game) && !PieceFactoryRegistry.supports(p.name)) {
            String symbol = (p.symbol != null && !p.symbol.isBlank()) ? p.symbol : owner.getColor();
            return new Piece(symbol, restriction, owner, row, column, p.movementRule);
        }
        return PieceFactoryRegistry.create(p.name, p.symbol, restriction, owner, row, column, p.movementRule);
    }

    /**
     * Verifica se a posicao esta dentro dos limites do tabuleiro.
     */
    public boolean isInsideBoard(int x, int y) {
        return x >= 0 && x < this.boardSizeLine && y >= 0 && y < this.boardSizeCol;
    }

    /**
     * Valida as regras e move uma peca entre duas posicoes.
     */
    public boolean movePiece(int originX, int originY, int destinationX, int destinationY) {
        if (!isLegalMove(originX, originY, destinationX, destinationY)) {
            return false;
        }

        Piece piece = this.board[originX][originY];
        Piece destinationPiece = this.board[destinationX][destinationY];
        this.board[destinationX][destinationY] = piece;
        this.board[originX][originY] = null;
        piece.setCoordinates(destinationX, destinationY);
        if (destinationPiece != null) {
            destinationPiece.capturedPiece();
        }
        return true;
    }

    /**
     * Verifica limites, ocupacao, movimento e captura para uma jogada.
     */
    public boolean isLegalMove(int originX, int originY, int destinationX, int destinationY) {
        if (!isInsideBoard(originX, originY) || !isInsideBoard(destinationX, destinationY)
                || (originX == destinationX && originY == destinationY)) {
            return false;
        }
        Piece piece = this.board[originX][originY];
        Piece destinationPiece = this.board[destinationX][destinationY];
        if ("Trilha".equalsIgnoreCase(config.game)) {
            if (piece == null || destinationPiece != null || !restriction.isTrilhaNode(destinationX, destinationY)) return false;
            boolean adjacent = restriction.usesMovementRule("ADJACENT")
                    && restriction.areTrilhaNodesAdjacent(originX, originY, destinationX, destinationY);
            boolean mayFly = restriction.usesMovementRule("FLY_WITH_3_PIECES")
                    && countPieces(piece.getPlayer()) <= config.rules.winCondition.quantity;
            return adjacent || mayFly;
        }
        if (piece == null || destinationPiece instanceof General) {
            return false;
        }

        if (restriction.usesCaptureRule("OPPONENT_ONLY") && destinationPiece != null
                && destinationPiece.getPlayer().getColor().equalsIgnoreCase(piece.getPlayer().getColor())) {
            return false;
        }

        if (piece instanceof Cannon && restriction.usesCaptureRule("CANNON_REQUIRES_ONE_SCREEN")
                && (originX == destinationX || originY == destinationY)) {
            int screens = RuleSet.countObstacles(originX, originY, destinationX, destinationY, this);
            if (destinationPiece == null ? screens != 0 : screens != 1) return false;
        }

        int originalX = piece.getCoordinateX();
        int originalY = piece.getCoordinateY();
        if (!piece.moveTo(destinationX, destinationY, this)) {
            piece.setCoordinates(originalX, originalY);
            return false;
        }
        this.board[destinationX][destinationY] = piece;
        this.board[originX][originY] = null;
        boolean enforceGeneralSafety = restriction.usesMovementRule("GENERAL_MUST_STAY_SAFE");
        boolean inCheck = enforceGeneralSafety && RuleSet.isPlayerInCheck(piece.getPlayer().getColor(), this);
        boolean generalsFacing = enforceGeneralSafety && RuleSet.areGeneralsFacingEachOther(this);
        this.board[originX][originY] = piece;
        this.board[destinationX][destinationY] = destinationPiece;
        piece.setCoordinates(originalX, originalY);

        return !(inCheck || generalsFacing);
    }

    /**
     * Informa se o participante possui ao menos uma jogada legal.
     */
    public boolean hasAnyLegalMove(String playerColor) {
        return hasAnyLegalMove(piece -> piece.getPlayer().getColor().equalsIgnoreCase(playerColor));
    }

    /**
     * Exibe no terminal o tabuleiro atual com seus eixos de coordenadas.
     */
    public void printBoard() {
        BoardPrinter.print(this, config.game);
    }

    /**
     * Coloca uma peca em um ponto livre e valido da Trilha.
     */
    public boolean placeTrilhaPiece(Player player, int row, int column) {
        if (!"Trilha".equalsIgnoreCase(config.game) || player == null
                || !restriction.isTrilhaNode(row, column) || board[row][column] != null) return false;
        board[row][column] = new Piece(player.getColor(), restriction, player, row, column);
        return true;
    }

    /**
     * Posiciona uma peca diretamente em uma casa valida do tabuleiro.
     */
    public boolean placePiece(int row, int column, Piece piece) {
        if (!isInsideBoard(row, column)) return false;
        board[row][column] = piece;
        if (piece != null) piece.setCoordinates(row, column);
        return true;
    }

    /**
     * Remove e retorna a peca que ocupa a posicao indicada.
     */
    public Piece removePiece(int row, int column) {
        if (!isInsideBoard(row, column)) return null;
        Piece removed = board[row][column];
        board[row][column] = null;
        if (removed != null) removed.capturedPiece();
        return removed;
    }

    /**
     * Conta quantas pecas do participante restam no tabuleiro.
     */
    public int countPieces(Player player) {
        int count = 0;
        for (Piece[] row : board) {
            for (Piece piece : row) {
                if (piece != null && piece.getPlayer().getPlayerCode() == player.getPlayerCode()) count++;
            }
        }
        return count;
    }

    /**
     * Informa se o participante da Trilha ainda pode mover.
     */
    public boolean hasAnyTrilhaLegalMove(Player player) {
        return hasAnyLegalMove(piece -> piece.getPlayer().getPlayerCode() == player.getPlayerCode());
    }

    /**
     * Informa se o participante possui ao menos uma jogada legal.
     */
    private boolean hasAnyLegalMove(Predicate<Piece> belongsToPlayer) {
        for (int row = 0; row < boardSizeLine; row++) {
            for (int column = 0; column < boardSizeCol; column++) {
                Piece piece = board[row][column];
                if (piece == null || !belongsToPlayer.test(piece)) continue;
                for (int destinationRow = 0; destinationRow < boardSizeLine; destinationRow++) {
                    for (int destinationColumn = 0; destinationColumn < boardSizeCol; destinationColumn++) {
                        if (isLegalMove(row, column, destinationRow, destinationColumn)) return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Informa se restam apenas pecas defensivas no Xiangqi.
     */
    public boolean hasOnlyDefensivePiecesRemaining() {
        for (int x = 0; x < this.boardSizeLine; x++) {
            for (int y = 0; y < this.boardSizeCol; y++) {
                Piece piece = this.board[x][y];
                if (piece != null
                        && !(piece instanceof General)
                        && !(piece instanceof Guard)
                        && !(piece instanceof Elephant)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Consulta uma peca; retorna nulo para casa vazia ou coordenada invalida.
     */
    public Piece getPiece(int x, int y) {
        if (!isInsideBoard(x, y)) {
            return null;
        }
        return this.board[x][y];
    }

    /**
     * Retorna o primeiro participante associado ao tabuleiro.
     */
    public Player getPlayer1() { return this.player1; }

    /**
     * Retorna o segundo participante associado ao tabuleiro.
     */
    public Player getPlayer2() { return this.player2; }

    /**
     * Retorna o conjunto de regras associado ao tabuleiro.
     */
    public RuleSet getRuleSet() { return this.restriction; }

    /**
     * Retorna a quantidade de linhas do tabuleiro.
     */
    public int getBoardSizeLine() { return this.boardSizeLine; }

    /**
     * Retorna a quantidade de colunas do tabuleiro.
     */
    public int getBoardSizeCol() { return this.boardSizeCol; }
}