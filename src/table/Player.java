package table;

/**
 * Identidade de um participante: nome, codigo interno e simbolo ou lado.
 */
public class Player {
    private String playerName;
    private int playerCode;
    private String color;

    /**
     * Cria um participante com nome, codigo e simbolo ou lado.
     */
    public Player(String playerName, int playerCode, String color) {
        this.playerName = playerName;
        this.playerCode = playerCode;
        this.color = color;
    }
    /**
     * Retorna o nome de exibicao do participante.
     */
    public String getPlayerName(){ return this.playerName; }
    /**
     * Retorna o simbolo ou lado associado ao participante.
     */
    public String getColor() { return this.color; }
    /**
     * Retorna o codigo interno do participante.
     */
    public int getPlayerCode() { return this.playerCode; }
}
