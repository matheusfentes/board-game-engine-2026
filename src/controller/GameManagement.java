package controller;

import java.util.Scanner;

import pieces.Piece;
import table.Board;
import table.Player;
import table.RuleSet;
import config.GameConfig;

/**
 * Controla turno, relógio, jogadas e condições de término do Xiangqi.
 */
public class GameManagement {
    private long startTimeMillis;
    private Player currentTurn;
    private Board gameBoard;
    private Player[] gamePlayers;
    private int[] playerRemainingSeconds;
    private GameConfig config;

    /**
     * Cria o controlador e inicializa o relógio e o jogador inicial.
     */
    public GameManagement(Board board, Player[] players, GameConfig config) {
        this.startTimeMillis = System.currentTimeMillis();
        this.gameBoard = board;
        this.gamePlayers = players;
        this.config = config;
        this.playerRemainingSeconds = new int[players.length];
        java.util.Arrays.fill(this.playerRemainingSeconds, config.turn.timeLimitSeconds);
      for (Player player : this.gamePlayers) {
          if (player.getColor().equalsIgnoreCase(config.turn.firstPlayer)) {
                this.currentTurn = player;
                break;
            }
        }
    }

    /**
     * Solicita nomes e monta o tabuleiro inicial do Xiangqi.
     */
    public static Board initializeGame(Scanner sc, RuleSet restriction, GameConfig config) {
        System.out.println("Bem-vindo ao Xiangqi!");
        System.out.println("Os jogadores devem buscar aplicar um Xeque-Mate no General adversário (帥), deixando-o encurralado ou eliminando-o.");
        System.out.println("O jogo pode acabar quando seu tempo de jogada terminar, então pense o mais rápido possível na sua jogada!\n");

        System.out.println("Digite o nome do jogador 1: ");
        String name1 = sc.nextLine();
        System.out.println("Digite o nome do jogador 2: ");
        String name2 = sc.nextLine();

        Player player1 = new Player(name1, 1, config.players.symbols.get(0));
        Player player2 = new Player(name2, 2, config.players.symbols.get(1));
        Board gameBoard = new Board(player1, player2, restriction, config);

        gameBoard.printBoard();

        System.out.println("\nO jogador " + name1 + " inicia, pois recebeu a cor vermelha, associada a boa sorte!\n");

        return gameBoard;
    }
    /**
     * Localiza o índice do participante ativo para consultar o relógio.
     */
    private int getCurrentTurnIndex() {
        for (int i = 0; i < this.gamePlayers.length; i++) {
          if (this.gamePlayers[i].getPlayerCode() == this.currentTurn.getPlayerCode()) {
                return i;
            }
        }
        return 0;
    }
    /**
     * Avalia as condições de tempo, empate e falta de jogadas.
     */
    public boolean isGameOver() {
      if (config.turn.timeLimitSeconds > 0 && this.getTime() <= 0) {
            System.out.println("\n[Fim de Jogo] O tempo acabou!");
            System.out.println(this.currentTurn.getPlayerName() + " perdeu a partida!");
            return true;
        }
        if ("ONLY_DEFENSIVE_PIECES_REMAIN".equals(config.rules.drawCondition.type)
                && this.gameBoard.hasOnlyDefensivePiecesRemaining()) {
            System.out.println("\n[Fim de Jogo] Empate: restam apenas pecas defensivas, insuficientes pra um xeque-mate!");
            return true;
        }
        if ("CHECKMATE_OR_NO_LEGAL_MOVE".equals(config.rules.winCondition.type)
                && !this.gameBoard.hasAnyLegalMove(this.currentTurn.getColor())) {
            boolean checkmate = RuleSet.isPlayerInCheck(this.currentTurn.getColor(), this.gameBoard);
          if (checkmate) {
                System.out.println("\n[Fim de Jogo] Xeque-mate!");
            } else {
                System.out.println("\n[Fim de Jogo] O jogador nao tem movimentos legais!");
            }
            System.out.println(this.currentTurn.getPlayerName() + " perdeu a partida!");
          for (Player player : this.gamePlayers) {
              if (player.getPlayerCode() != this.currentTurn.getPlayerCode()) {
                    System.out.println(player.getPlayerName() + " venceu a partida!");
                    break;
                }
            }
            return true;
        }

        return false;
    }
    /**
     * Tenta executar uma jogada e mostra no terminal a mensagem de rejeicao.
     */
    public boolean executeMove(int originX, int originY, int destX, int destY) {
        String error = tryMove(originX, originY, destX, destY);
        if (error != null) System.out.println(error);
        return error == null;
    }

    /**
     * Valida e tenta executar uma jogada sem escrever diretamente na interface.
     *
     * @param originX linha de origem
     * @param originY coluna de origem
     * @param destX linha de destino
     * @param destY coluna de destino
     * @return {@code null} se a jogada foi aplicada; caso contrario, mensagem de erro
     */
    public String tryMove(int originX, int originY, int destX, int destY) {
      if (config.turn.timeLimitSeconds > 0) {
            int idx = getCurrentTurnIndex();
            long elapsedSeconds = (System.currentTimeMillis() - this.startTimeMillis) / 1000;
            this.playerRemainingSeconds[idx] -= (int) elapsedSeconds;
            this.startTimeMillis = System.currentTimeMillis();
          if (this.playerRemainingSeconds[idx] <= 0) {
                this.playerRemainingSeconds[idx] = 0;
                return "O tempo do jogador acabou.";
            }
        }

        Piece piece = this.gameBoard.getPiece(originX, originY);
      if (piece == null) {
            return "Não há peça na casa selecionada.";
        }
      if (!piece.getPlayer().getColor().equalsIgnoreCase(this.currentTurn.getColor())) {
            return "Selecione uma peça de " + this.currentTurn.getPlayerName() + ".";
        }
        boolean moveSuccess = this.gameBoard.movePiece(originX, originY, destX, destY);

      if (moveSuccess) {
            this.switchTurn();
            return null;
        } else {
            return "Movimento inválido para essa peça.";
        }
    }
    /**
     * Alterna para o participante seguinte.
     */
    public void switchTurn() {
        this.currentTurn=this.gamePlayers[(getCurrentTurnIndex()+1)%this.gamePlayers.length];
    }
    /**
     * Calcula o tempo restante; retorna -1 quando não ha limite.
     */
    public int getTime() {
        if (config.turn.timeLimitSeconds == 0) return -1;
        int idx = getCurrentTurnIndex();
        long elapsedSeconds = (System.currentTimeMillis() - this.startTimeMillis) / 1000;
        int remaining = this.playerRemainingSeconds[idx] - (int) elapsedSeconds;
        return Math.max(0, remaining);
    }
    /**
     * Retorna o participante que deve jogar.
     */
    public Player getTurn() { 
        return this.currentTurn; 
    }

    /**
     * Retorna o tabuleiro administrado por esta partida.
     */
    public Board getGameBoard() { 
        return this.gameBoard; 
    }
}
