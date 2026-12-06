package base;
import java.util.Scanner;

/**
 * Contrato comum para iniciar um jogo pela Engine.
 */
public interface Game {
    /**
     * Executa o ciclo interativo deste jogo no terminal.
     *
     * @param scanner fonte usada para ler as entradas do jogador
     */
    void start(Scanner scanner);
}
