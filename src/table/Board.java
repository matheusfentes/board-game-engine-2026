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
     * Cria o tabuleiro e distribui as peças descritas na configuração.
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
     * Cria a matriz do tabuleiro e aplica as posições iniciais configuradas.
     */
    private void initializeBoard() {
        if ("Trilha".equalsIgnoreCase(config.game)) return;
      for (GameConfig.PlacementConfig placement : config.initialPosition) {
            Player owner = placement.player.equalsIgnoreCase(player1.getColor()) ? player1 : player2;
            GameConfig.PieceConfig type = config.pieces.stream()
                .filter(p -> p.name.equalsIgnoreCase(placement.piece)).findFirst().orElseThrow();
            Piece piece = createPiece(type, owner, placement.row, placement.column);
            board[placement.row][placement.column] = piece;
        }
    }

    /**
     * Localiza a fábrica e cria a peça correspondente ao tipo declarado no JSON.
     */
    private Piece createPiece(GameConfig.PieceConfig p, Player owner, int row, int column) {
        return switch (p.name.toLowerCase(java.util.Locale.ROOT)) {
            case "piece" -> new Piece(owner.getColor(), restriction, owner, row, column);
            default -> PieceFactoryRegistry.create(p.name,p.symbol,restriction,owner,row,column,p.movementRule);
        };
    }
    /**
     * Verifica se a posição esta dentro dos limites do tabuleiro.
     */
    public boolean isInsideBoard(int x, int y) {
        return x >= 0 && x < this.boardSizeLine && y >= 0 && y < this.boardSizeCol;
    }
    /**
     * Valida as regras e move uma peça entre duas posições.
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

      if (piece instanceof Cannon && restriction.usesCaptureRule("CANNON_REQUIRES_ONE_SCREEN")) {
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

      if (inCheck || generalsFacing) {
            return false;
        } else {
            return true;
        }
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
      if ("Trilha".equalsIgnoreCase(config.game)) {
            printTrilhaBoard();
            return;
        }
        System.out.println("\n    a  b  c  d  e  f  g  h  i (Y)");
        for (int x = 0; x < this.boardSizeLine; x++) {
            System.out.print(x + "   ");
            for (int y = 0; y < this.boardSizeCol; y++) {
                Piece p = this.board[x][y];
              if (p == null) {
                    System.out.print(".  ");
                } else {
                    System.out.print(p.getSymbol() + " ");
                }
            }
            System.out.println();
          if (x == 4) {
                System.out.println("    -------------------------");
            }
        }
        System.out.println("(X)");
    }

    /**
     * Exibe os pontos e ligacoes do tabuleiro de Trilha no terminal.
     */
    private void printTrilhaBoard() {
        System.out.println("\nTabuleiro da Trilha (linha a-g, coluna 1-7)");
        System.out.print("    ");
        for (int col = 0; col < boardSizeCol; col++) System.out.print((col + 1) + "   ");
        System.out.println();
        for (int row = 0; row < boardSizeLine; row++) {
            System.out.print((char) ('a' + row) + "   ");
            for (int col = 0; col < boardSizeCol; col++) {
                if (!restriction.isTrilhaNode(row, col)) System.out.print("    ");
                else {
                    Piece piece = board[row][col];
                    System.out.print((piece == null ? "+" : piece.getSymbol()) + "   ");
                }
            }
            System.out.println();
        }
    }

    /**
     * Coloca uma peça em um ponto livre e válido da Trilha.
     */
    public boolean placeTrilhaPiece(Player player, int row, int column) {
        if (!"Trilha".equalsIgnoreCase(config.game) || player == null
                || !restriction.isTrilhaNode(row, column) || board[row][column] != null) return false;
        board[row][column] = new Piece(player.getColor(), restriction, player, row, column);
        return true;
    }

    /**
     * Remove e retorna a peça que ocupa a posição indicada.
     */
    public Piece removePiece(int row, int column) {
        if (!isInsideBoard(row, column)) return null;
        Piece removed = board[row][column];
        board[row][column] = null;
        if (removed != null) removed.capturedPiece();
        return removed;
    }

    /**
     * Conta quantas peças do participante restam no tabuleiro.
     */
    public int countPieces(Player player) {
        int count = 0;
        for (Piece[] row : board) for (Piece piece : row)
            if (piece != null && piece.getPlayer().getPlayerCode() == player.getPlayerCode()) count++;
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
        for (int row=0;row<boardSizeLine;row++) for (int column=0;column<boardSizeCol;column++) {
            Piece piece=board[row][column];
            if (piece==null||!belongsToPlayer.test(piece)) continue;
            for (int destinationRow=0;destinationRow<boardSizeLine;destinationRow++)
                for (int destinationColumn=0;destinationColumn<boardSizeCol;destinationColumn++)
                    if (isLegalMove(row,column,destinationRow,destinationColumn)) return true;
        }
        return false;
    }

    /**
     * Informa se restam apenas peças defensivas no Xiangqi.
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
     * Consulta uma peça; retorna nulo para casa vazia ou coordenada inválida.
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
    public Player getPlayer1(){ return this.player1; }
    /**
     * Retorna o segundo participante associado ao tabuleiro.
     */
    public Player getPlayer2(){ return this.player2; }
    /**
     * Retorna o conjunto de regras associado ao tabuleiro.
     */
    public RuleSet getRuleSet(){ return this.restriction; }
    /**
     * Retorna a quantidade de linhas do tabuleiro.
     */
    public int getBoardSizeLine(){ return this.boardSizeLine; }
    /**
     * Retorna a quantidade de colunas do tabuleiro.
     */
    public int getBoardSizeCol(){ return this.boardSizeCol; }
}
