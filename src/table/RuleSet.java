package table;
import pieces.Piece;
import config.GameConfig;

/**
 * Consulta as regras configuradas e executa verificacoes comuns aos jogos.
 */
public class RuleSet {
    private final GameConfig config;
    private static final int[][][] TRILHA_MILLS = {
        {{0,0},{0,3},{0,6}}, {{1,1},{1,3},{1,5}}, {{2,2},{2,3},{2,4}},
        {{3,0},{3,1},{3,2}}, {{3,4},{3,5},{3,6}}, {{4,2},{4,3},{4,4}},
        {{5,1},{5,3},{5,5}}, {{6,0},{6,3},{6,6}},
        {{0,0},{3,0},{6,0}}, {{1,1},{3,1},{5,1}}, {{2,2},{3,2},{4,2}},
        {{0,3},{1,3},{2,3}}, {{4,3},{5,3},{6,3}}, {{2,4},{3,4},{4,4}},
        {{1,5},{3,5},{5,5}}, {{0,6},{3,6},{6,6}}
    };

    /**
     * Cria o acesso as regras declaradas na configuracao.
     */
    public RuleSet(GameConfig config) { this.config = config; }

    /**
     * Informa se a regra de movimento esta ativa na configuracao.
     */
    public boolean usesMovementRule(String rule) {
        return config.rules.movementRule.contains(rule);
    }

    /**
     * Informa se a regra de captura esta ativa na configuracao.
     */
    public boolean usesCaptureRule(String rule) {
        return config.rules.captureRule.contains(rule);
    }

    /**
     * Verifica se a posicao corresponde a um ponto valido da Trilha.
     */
    public boolean isTrilhaNode(int row, int column) {
        for (int[][] mill : TRILHA_MILLS) for (int[] node : mill)
            if (node[0] == row && node[1] == column) return true;
        return false;
    }

    /**
     * Verifica se dois pontos da Trilha compartilham uma ligacao.
     */
    public boolean areTrilhaNodesAdjacent(int rowA, int colA, int rowB, int colB) {
      for (int[][] mill : TRILHA_MILLS) {
            for (int i = 0; i < 2; i++) {
                int[] a = mill[i], b = mill[i + 1];
                if ((a[0] == rowA && a[1] == colA && b[0] == rowB && b[1] == colB)
                        || (b[0] == rowA && b[1] == colA && a[0] == rowB && a[1] == colB)) return true;
            }
        }
        return false;
    }

    /**
     * Verifica se a posicao completa uma linha de tres pecas do jogador.
     */
    public boolean isTrilhaMill(Board board, int row, int column, String playerColor) {
      for (int[][] mill : TRILHA_MILLS) {
            boolean containsNode = false, allOwned = true;
          for (int[] node : mill) {
                if (node[0] == row && node[1] == column) containsNode = true;
                Piece piece = board.getPiece(node[0], node[1]);
                if (piece == null || !piece.getPlayer().getColor().equalsIgnoreCase(playerColor)) allOwned = false;
            }
            if (containsNode && allOwned) return true;
        }
        return false;
    }

    /**
     * Verifica se a peca pertence a uma trilha protegida.
     */
    public boolean isTrilhaPieceProtected(Board board, Piece target, String opponentColor) {
        return isTrilhaMill(board, target.getCoordinateX(), target.getCoordinateY(), opponentColor);
    }

    /**
     * Valida o dono e a protecao da peca escolhida para captura.
     */
    public boolean canCaptureTrilhaPiece(Board board, Piece target, String capturerColor) {
        if (target==null||target.getPlayer().getColor().equalsIgnoreCase(capturerColor)) return false;
        String victimColor=target.getPlayer().getColor();
        return !usesCaptureRule("PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS")
                || !isTrilhaPieceProtected(board,target,victimColor)
                || allTrilhaPiecesInMills(board,victimColor);
    }

    /**
     * Informa se todas as pecas do jogador estao em trilhas.
     */
    public boolean allTrilhaPiecesInMills(Board board, String playerColor) {
        boolean found = false;
        for (int row = 0; row < board.getBoardSizeLine(); row++) {
            for (int col = 0; col < board.getBoardSizeCol(); col++) {
                Piece piece = board.getPiece(row, col);
              if (piece != null && piece.getPlayer().getColor().equalsIgnoreCase(playerColor)) {
                    found = true;
                    if (!isTrilhaPieceProtected(board, piece, playerColor)) return false;
                }
            }
        }
        return found;
    }
    /**
     * Informa se a posicao esta alem do rio para o lado indicado.
     */
    public static boolean hasCrossedRiver(int x, String playerColor) {
      if (playerColor.equalsIgnoreCase("Red")) {
            return x <= 4;
        } else {
            return x >= 5;
        }
    }
    /**
     * Conta pecas entre posicoes alinhadas; retorna -1 se nao estiverem alinhadas.
     */
    public static int countObstacles(int originX, int originY, int destX, int destY, Board board) {
        if (originX != destX && originY != destY) return -1;
        int count = 0;
        int stepX = Integer.compare(destX, originX);
        int stepY = Integer.compare(destY, originY);

        int currentX = originX + stepX;
        int currentY = originY + stepY;

      while (currentX != destX || currentY != destY) {
          if (board.getPiece(currentX, currentY) != null) {
                count++;
            }
            currentX += stepX;
            currentY += stepY;
        }

        return count;
    }
    /**
     * Verifica se os Generais se encaram sem pecas entre eles.
     */
    public static boolean areGeneralsFacingEachOther(Board board) {
        Piece red=findGeneral(board,"Red"), black=findGeneral(board,"Black");
        if (red==null||black==null||red.getCoordinateY()!=black.getCoordinateY()) return false;
        return countObstacles(black.getCoordinateX(),black.getCoordinateY(),
                red.getCoordinateX(),red.getCoordinateY(),board)==0;
    }
    /**
     * Verifica se uma peca adversaria ataca o General do participante.
     */
    public static boolean isPlayerInCheck(String playerColor, Board board) {
        Piece general=findGeneral(board,playerColor);
        if (general==null) return false;
        for (int x = 0; x < board.getBoardSizeLine(); x++) {
            for (int y = 0; y < board.getBoardSizeCol(); y++) {
                Piece enemyPiece = board.getPiece(x, y);
              if (enemyPiece != null && !enemyPiece.getPlayer().getColor().equalsIgnoreCase(playerColor)) {
                    int origX = enemyPiece.getCoordinateX();
                    int origY = enemyPiece.getCoordinateY();
                    boolean attacksGeneral = enemyPiece.moveTo(general.getCoordinateX(), general.getCoordinateY(), board);
                    if (attacksGeneral && enemyPiece instanceof pieces.Cannon
                            && board.getRuleSet().usesCaptureRule("CANNON_REQUIRES_ONE_SCREEN")) {
                        attacksGeneral = countObstacles(origX, origY, general.getCoordinateX(),
                                general.getCoordinateY(), board) == 1;
                    }
                    enemyPiece.setCoordinates(origX, origY);
                  if (attacksGeneral) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * Localiza o General do lado indicado no tabuleiro.
     */
    private static Piece findGeneral(Board board,String color) {
        for (int row=0;row<board.getBoardSizeLine();row++) for (int column=3;column<=5;column++) {
            Piece piece=board.getPiece(row,column);
            if (piece instanceof pieces.General && piece.getPlayer().getColor().equalsIgnoreCase(color)) return piece;
        }
        return null;
    }

}
