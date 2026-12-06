package base;

import config.GameConfig;
import table.Coordinates;
import java.util.Scanner;

/**
 * Implementa jogos configuraveis de alinhamento, com colocacao livre ou queda por coluna.
 */
public final class LineGame implements Game {
    private final GameConfig config;
    /**
     * Cria um jogo de alinhamento com a configuração previamente validada.
     */
    public LineGame(GameConfig config) { this.config = config; }
    /**
     * Cria uma nova sessão independente para uma partida.
     */
    public Session newSession() { return new Session(config); }
    /** {@inheritDoc} */
    @Override public void start(Scanner scanner) {
        Session session = newSession();
      while (!session.isOver()) {
            session.printBoard();
            System.out.println("Turno: " + session.currentPlayer());
            System.out.print(config.rules.placement.equals("DROP")
                    ? "Coluna (A-" + Coordinates.columnName(config.board.columns - 1) + "): "
                    : "Casa (ex.: A1): ");
            String input = scanner.nextLine().trim();
            int row, column;
          if (session.isDropGame()) {
                row=-1;
                column=Coordinates.parseColumn(input);
            } else {
                int[] position=Coordinates.parse(input);
                row=position==null?-1:position[0];
                column=position==null?-1:position[1];
            }
            String message=session.play(row,column);
            if (!message.isEmpty()) System.out.println(message);
        }
        session.printBoard(); System.out.println(session.status());
    }

    /**
     * Estado isolado de uma partida LineGame e API validada compartilhada por terminal e GUI.
     */
    public static final class Session {
        private final GameConfig config;
        private final String[][] cells;
        private int turn;
        private String winner;
        private boolean draw;
      Session(GameConfig config) {
            this.config = config;
            cells = new String[config.board.rows][config.board.columns];
            turn = config.players.symbols.indexOf(config.turn.firstPlayer);
        }
        /**
         * Retorna o número de linhas do tabuleiro.
         */
        public int rows() { return cells.length; }
        /**
         * Retorna o número de colunas do tabuleiro.
         */
        public int columns() { return cells[0].length; }
        /**
         * Informa se a partida usa queda de peças por coluna.
         */
        public boolean isDropGame() { return config.rules.placement.equals("DROP"); }
        /**
         * Consulta o símbolo armazenado em uma casa sem expor a matriz interna.
         */
        public String cell(int row, int col) { return cells[row][col]; }
        /**
         * Retorna o identificador do participante que joga neste turno.
         */
        public String currentPlayer() { return config.players.symbols.get(turn); }
        /**
         * Informa se a partida atingiu uma condição de encerramento.
         */
        public boolean isOver() { return winner != null || draw; }
        /**
         * Retorna o identificador do participante que joga neste turno.
         */
        public String status() { return winner != null ? winner + " venceu!" : draw ? "Empate: tabuleiro cheio." : "Turno de " + currentPlayer(); }
        /**
         * Valida e aplica uma jogada; retorna mensagem vazia em caso de sucesso.
         *
         * @param row linha escolhida; em jogos de queda deve ser {@code -1}
         * @param column coluna escolhida, iniciada em zero
         * @return mensagem vazia se a jogada foi aplicada ou erro legível
         */
        public String play(int row, int column) {
            if (isOver()) return "A partida já terminou.";
            if (column < 0 || column >= columns()) return "Coluna fora do tabuleiro.";
          if (config.rules.placement.equals("DROP")) {
                if (row != -1) return "Informe apenas a coluna.";
                row = rows() - 1;
                while (row >= 0 && cells[row][column] != null) row--;
                if (row < 0) return "Coluna cheia.";
            }
            if (row < 0 || row >= rows()) return "Linha fora do tabuleiro.";
            if (cells[row][column] != null) return "A casa já está ocupada.";
            cells[row][column] = currentPlayer();
            if (connects(row, column)) winner = currentPlayer();
            else {
                boolean full = true;
                for (String[] boardRow : cells) for (String value : boardRow) if (value == null) full = false;
                if (full) draw = true; else turn = (turn + 1) % config.players.count;
            }
            return "";
        }
        /**
         * Verifica se a jogada completou a sequencia configurada.
         */
        private boolean connects(int row, int col) {
            int[][] axes = {{1,0},{0,1},{1,1},{1,-1}};
          for (int[] axis : axes) {
                int count = 1;
              for (int sign : new int[]{-1,1}) {
                    int r=row+axis[0]*sign, c=col+axis[1]*sign;
                  while (r>=0&&r<rows()&&c>=0&&c<columns()&&currentPlayer().equals(cells[r][c])) { count++; r+=axis[0]*sign; c+=axis[1]*sign; }
                }
                if (count >= config.rules.winCondition.quantity) return true;
            }
            return false;
        }
        /**
         * Exibe no terminal o tabuleiro atual com seus eixos de coordenadas.
         */
        public void printBoard() {
            int cellWidth=2;
            for (int row=0;row<rows();row++) for (int col=0;col<columns();col++)
                cellWidth=Math.max(cellWidth,cells[row][col]==null?1:cells[row][col].length());
            int rowWidth=Integer.toString(rows()).length();
            System.out.print(" ".repeat(rowWidth+2));
            for (int col=0;col<columns();col++) System.out.printf("%-"+cellWidth+"s ",Coordinates.columnName(col));
            System.out.println();
            for (int row=0;row<rows();row++) {
                System.out.printf("%"+rowWidth+"d  ",row+1);
                for (int col=0;col<columns();col++) {
                    String value=cells[row][col]==null?".":cells[row][col];
                    System.out.printf("%-"+cellWidth+"s ",value);
                }
                System.out.println();
            }
        }
    }
}
