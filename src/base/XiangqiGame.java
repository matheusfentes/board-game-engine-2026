package base;
import java.util.Scanner;

import controller.GameManagement;
import table.Board;
import table.Player;
import table.RuleSet;
import config.GameConfig;

/**
 * Interface de terminal do Xiangqi; delega estado e validação ao tabuleiro e controlador.
 */
public class XiangqiGame implements Game {
    private final GameConfig config;
    /**
     * Cria o adaptador de terminal do Xiangqi para a configuração informada.
     */
    public XiangqiGame(GameConfig config) { this.config = config; }

    /** {@inheritDoc} */
    @Override
    /**
     * Executa o ciclo interativo deste jogo no terminal.
     */
    public void start(Scanner scanner) {
        RuleSet gameRule = new RuleSet(config);
        Board gameBoard = GameManagement.initializeGame(scanner, gameRule, config);
        GameManagement gameManager = new GameManagement(gameBoard, new Player[]{gameBoard.getPlayer1(), gameBoard.getPlayer2()}, config);
      while (!gameManager.isGameOver()) {
            Player jogadorAtual = gameManager.getTurn();
            System.out.println("\n========================================");
            System.out.println(" TURNO: " + jogadorAtual.getPlayerName() + " (" + jogadorAtual.getColor() + ")");
            System.out.println(" TEMPO RESTANTE: " + (gameManager.getTime() < 0 ? "sem limite" : gameManager.getTime() + " segundos"));
            System.out.println("========================================");

            gameBoard.printBoard();
            System.out.println("Escolha a peca de origem (ex.: a2):"); 
            String origin = scanner.nextLine();

            while (origin.trim().length() != 2 
                    || !Character.isLetter(origin.trim().charAt(0)) 
                    || !Character.isDigit(origin.trim().charAt(1))) {
                System.out.println("\n[!] Entrada invalida para a origem! Formato esperado: uma letra e um numero (ex.: a2).");
                System.out.println("Escolha a peca de origem (ex.: a2):");
                origin = scanner.nextLine();
            }
            System.out.println("Escolha a peca de destino (ex.: a3):");
            String destination = scanner.nextLine();

            while (destination.trim().length() != 2 
                    || !Character.isLetter(destination.trim().charAt(0)) 
                    || !Character.isDigit(destination.trim().charAt(1))) {
                System.out.println("\n[!] Entrada invalida para o destino! Formato esperado: uma letra e um numero (ex.: a3).");
                System.out.println("Escolha a peca de destino (ex.: a3):");
                destination = scanner.nextLine();
            }
            origin = origin.trim().toLowerCase();
            destination = destination.trim().toLowerCase();

            int originY = origin.charAt(0) - 'a';
            int originX = Character.getNumericValue(origin.charAt(1));

            int destinationY = destination.charAt(0) - 'a';
            int destinationX = Character.getNumericValue(destination.charAt(1));
            gameManager.executeMove(originX, originY, destinationX, destinationY);
        }
    }
}
