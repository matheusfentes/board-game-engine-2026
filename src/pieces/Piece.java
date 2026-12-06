package pieces;

import table.Board;
import table.Player;
import table.RuleSet;
import rules.MovementRuleRegistry;

/**
 * Representacao base de uma peça, seu dono, posição, símbolo e movimento.
 */
public class Piece {
    protected String pieceName;
    protected RuleSet restriction;
    protected Player playerPiece; 
    protected int coordinateX;
    protected int coordinateY;
    /**
     * Identificador ou opção declarada no JSON.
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
     * Cria a peça base com dono, posição, símbolo e regras associadas.
     */
    public Piece(String pieceName, RuleSet rules, Player playerPiece, int coordinateX, int coordinateY) {
        this(pieceName, rules, playerPiece, coordinateX, coordinateY, null);
    }

    /**
     * Cria a peça base com dono, posição, símbolo e regras associadas.
     */
    public Piece(String pieceName, RuleSet rules, Player playerPiece, int coordinateX, int coordinateY, String movementRule) {
        this.pieceName = pieceName;
        this.restriction = rules;
        this.playerPiece = playerPiece;
        this.coordinateX = coordinateX;
        this.coordinateY = coordinateY;
        this.movementRule = movementRule;
    }

    /**
     * Consulta a regra de movimento sem alterar o tabuleiro.
     */
    public boolean moveTo(int x, int y, Board gameBoard) {
        if (movementRule == null || !MovementRuleRegistry.allows(movementRule, this, x, y, gameBoard)) return false;
        this.coordinateX = x;
        this.coordinateY = y;
        return true;
    }

    /**
     * Marca a peça como capturada.
     */
    public void capturedPiece() {
        this.coordinateX = -1;
        this.coordinateY = -1;
    }

    /**
     * Atualiza a posição da peça durante uma operação do tabuleiro.
     */
    public void setCoordinates(int x, int y) {
        this.coordinateX = x;
        this.coordinateY = y;
    }
    /**
     * Retorna a linha atual da peça.
     */
    public int getCoordinateX() { return this.coordinateX; }

    /**
     * Retorna a coluna atual da peça.
     */
    public int getCoordinateY() { return this.coordinateY; }

    /**
     * Retorna o participante dono da peça.
     */
    public Player getPlayer() { return this.playerPiece; }

    /**
     * Retorna o símbolo sem codigos de cor do terminal.
     */
    public String getPlainSymbol() { return this.pieceName; }

    /**
     * Retorna as regras associadas a peça.
     */
    public RuleSet getRestriction() { return this.restriction; }
    
    /**
     * Retorna o símbolo colorido para exibição no terminal.
     */
    public String getSymbol() { 
        if (this.playerPiece == null) return this.pieceName;
        String color = this.playerPiece.getColor();
        if ("Red".equalsIgnoreCase(color) || "X".equalsIgnoreCase(color)) return ANSI_RED + this.pieceName + ANSI_RESET;
        if ("Black".equalsIgnoreCase(color) || "O".equalsIgnoreCase(color)) return ANSI_BLACK_SIDE + this.pieceName + ANSI_RESET;
        return this.pieceName;
    }

}
