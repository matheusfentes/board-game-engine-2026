package pieces;

import rules.movement.MovementRuleRegistry;
import table.Board;
import table.Player;

/**
 * Representacao base de uma peca, seu dono, posicao, simbolo e movimento.
 */
public class Piece {
    protected String pieceName;
    protected Player playerPiece; 
    protected int coordinateX;
    protected int coordinateY;
    /**
     * Identificador ou opcao declarada no JSON.
     */
    protected String movementRule;
    /**
     * Sequencia ANSI que restaura a cor padrao do terminal depois do simbolo.
     */
    public static final String ANSI_RESET = "\u001B[0m";
    /**
     * Sequencia ANSI usada para colorir as pecas do lado vermelho.
     */
    public static final String ANSI_RED = "\u001B[1;31m";
    /**
     * Sequencia ANSI clara usada para contrastar pecas do lado preto.
     */
    public static final String ANSI_BLACK_SIDE = "\u001B[97m";

    /**
     * Cria a peca base com dono, posicao, simbolo e regras associadas.
     */
    public Piece(String pieceName, Player playerPiece, int coordinateX, int coordinateY) {
        this(pieceName, playerPiece, coordinateX, coordinateY, null);
    }

    /**
     * Cria a peca base com dono, posicao, simbolo e regras associadas.
     */
    public Piece(String pieceName, Player playerPiece, int coordinateX, int coordinateY, String movementRule) {
        this.pieceName = pieceName;
        this.playerPiece = playerPiece;
        this.coordinateX = coordinateX;
        this.coordinateY = coordinateY;
        this.movementRule = movementRule;
    }

    /**
     * Consulta a regra de movimento sem alterar o tabuleiro.
     */
    public boolean moveTo(int x, int y, Board gameBoard) {
        if (!canMoveTo(x, y, gameBoard)) return false;
        this.coordinateX = x;
        this.coordinateY = y;
        return true;
    }

    /**
     * Consulta a estrategia de movimento sem alterar a posicao.
     */
    public boolean canMoveTo(int x, int y, Board gameBoard) {
        return movementRule != null && MovementRuleRegistry.allows(movementRule, this, x, y, gameBoard);
    }

    /**
     * Marca a peca como capturada.
     */
    public void capturedPiece() {
        this.coordinateX = -1;
        this.coordinateY = -1;
    }

    /**
     * Atualiza a posicao da peca durante uma operacao do tabuleiro.
     */
    public void setCoordinates(int x, int y) {
        this.coordinateX = x;
        this.coordinateY = y;
    }

    /** Atualiza simbolo e movimento quando uma peca e promovida. */
    public void promote(String symbol, String promotedMovementRule) {
        this.pieceName = symbol;
        this.movementRule = promotedMovementRule;
    }
    /**
     * Retorna a linha atual da peca.
     */
    public int getCoordinateX() { return this.coordinateX; }

    /**
     * Retorna a coluna atual da peca.
     */
    public int getCoordinateY() { return this.coordinateY; }

    /**
     * Retorna o participante dono da peca.
     */
    public Player getPlayer() { return this.playerPiece; }

    /**
     * Retorna o simbolo sem codigos de cor do terminal.
     */
    public String getPlainSymbol() { return this.pieceName; }

    public String getMovementRule() { return movementRule; }
    
    /**
     * Retorna o simbolo colorido para exibicao no terminal.
     */
    public String getSymbol() { 
        if (this.playerPiece == null) return this.pieceName;
        String color = this.playerPiece.getColor();
        if ("Red".equalsIgnoreCase(color) || "X".equalsIgnoreCase(color)) return ANSI_RED + this.pieceName + ANSI_RESET;
        if ("Black".equalsIgnoreCase(color) || "O".equalsIgnoreCase(color)) return ANSI_BLACK_SIDE + this.pieceName + ANSI_RESET;
        return this.pieceName;
    }

}
