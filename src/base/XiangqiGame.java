package base;
import java.util.Scanner;

import controller.XiangqiBoardFactory;
import controller.XiangqiSession;
import table.Board;
import table.Player;
import config.GameConfig;
import ui.terminal.BoardPrinter;

/**
 * Interface de terminal do Xiangqi; delega estado e validacao ao tabuleiro e controlador.
 */
public class XiangqiGame implements Game {
    private final GameConfig config;
    /**
     * Cria o adaptador de terminal do Xiangqi para a configuracao informada.
     */
    public XiangqiGame(GameConfig config) { this.config = config; }

    /**
     * Executa o ciclo interativo deste jogo no terminal.
     */
    @Override
    public void start(Scanner scanner) {
        Board gameBoard = initializeGame(scanner);
        XiangqiSession session = new XiangqiSession(gameBoard, new Player[]{gameBoard.getPlayer1(), gameBoard.getPlayer2()}, config);
        while (!session.isGameOver()) {
            Player jogadorAtual = session.getTurn();
            System.out.println("\n========================================");
            System.out.println(" TURNO: " + jogadorAtual.getPlayerName() + " (" + jogadorAtual.getColor() + ")");
            System.out.println(" TEMPO RESTANTE: " + (session.getTime() < 0 ? "sem limite" : session.getTime() + " segundos"));
            System.out.println("========================================");

            BoardPrinter.print(gameBoard);
            int[] origin = readPosition(scanner, "origem");
            int[] destination = readPosition(scanner, "destino");
            String error = session.tryMove(origin[0], origin[1], destination[0], destination[1]);
            if (error != null) System.out.println(error);
        }
        printGameOver(session);
    }

    private int[] readPosition(Scanner scanner, String role) {
        String prompt = "Escolha a peca de " + role + " (ex.: a2):";
        System.out.println(prompt);
        String input = scanner.nextLine();
        while (!isPositionFormatValid(input)) {
            String article = "origem".equals(role) ? "a" : "o";
            System.out.println("\n[!] Entrada invalida para " + article + " " + role
                    + "! Formato esperado: uma letra e um numero (ex.: a2).");
            System.out.println(prompt);
            input = scanner.nextLine();
        }
        String normalized = input.trim().toLowerCase(java.util.Locale.ROOT);
        return new int[] {
                Character.getNumericValue(normalized.charAt(1)),
                normalized.charAt(0) - 'a'
        };
    }

    private boolean isPositionFormatValid(String input) {
        String position = input.trim();
        return position.length() == 2
                && Character.isLetter(position.charAt(0))
                && Character.isDigit(position.charAt(1));
    }

    private Board initializeGame(Scanner scanner) {
        System.out.println("Bem-vindo ao Xiangqi!");
        System.out.println("Os jogadores devem buscar aplicar um Xeque-Mate no General adversario (帥), deixando-o encurralado ou eliminando-o.");
        System.out.println("O jogo pode acabar quando seu tempo de jogada terminar, entao pense o mais rapido possivel na sua jogada!\n");

        Player[] players = new Player[config.players.count];
        for (int i = 0; i < players.length; i++) {
            System.out.println("Digite o nome do jogador " + (i + 1) + ": ");
            String name = scanner.nextLine();
            players[i] = new Player(name, i + 1, config.players.symbols.get(i));
        }

        Board gameBoard = XiangqiBoardFactory.create(config, players);
        BoardPrinter.print(gameBoard);
        Player firstPlayer = players[config.players.symbols.indexOf(config.turn.firstPlayer)];
        System.out.println("\nO jogador " + firstPlayer.getPlayerName() + " inicia.\n");
        return gameBoard;
    }

    private void printGameOver(XiangqiSession session) {
        Player loser = session.getTurn();
        Player winner = session.getOpponent();
        switch (session.getEndReason()) {
            case TIME_EXPIRED:
                System.out.println("\n[Fim de Jogo] O tempo acabou!");
                System.out.println(loser.getPlayerName() + " perdeu a partida!");
                break;
            case ONLY_DEFENSIVE_PIECES:
                System.out.println("\n[Fim de Jogo] Empate: restam apenas pecas defensivas, insuficientes pra um xeque-mate!");
                break;
            case CHECKMATE:
                System.out.println("\n[Fim de Jogo] Xeque-mate! O General esta em xeque e nao existe jogada legal para salva-lo.");
                System.out.println(loser.getPlayerName() + " perdeu a partida!");
                System.out.println(winner.getPlayerName() + " venceu a partida!");
                break;
            case STALEMATE:
                System.out.println("\n[Fim de Jogo] Afogamento! O jogador nao esta em xeque, mas nao possui movimentos legais.");
                System.out.println(loser.getPlayerName() + " perdeu a partida!");
                System.out.println(winner.getPlayerName() + " venceu a partida!");
                break;
        }
    }
}
