package table;

/**
 * Identidade de um participante: nome, código interno e símbolo ou lado.
 */
public class Player {
    private String playerName;
    private int playerCode;
    private String color;

    /**
     * Cria um participante com nome, código e símbolo ou lado.
     */
    public Player(String playerName, int playerCode, String color) {
        this.playerName = playerName;
        this.playerCode = playerCode;
        this.color = color;
    }
    /**
     * Retorna o nome de exibição do participante.
     */
    public String getPlayerName(){ return this.playerName; }
    /**
     * Retorna o símbolo ou lado associado ao participante.
     */
    public String getColor() { return this.color; }
    /**
     * Retorna o código interno do participante.
     */
    public int getPlayerCode() { return this.playerCode; }
}
