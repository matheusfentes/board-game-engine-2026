package controller;

import base.LineGame;
import config.GameConfig;
import java.util.List;
import pieces.Piece;
import rules.trilha.TrilhaRules;
import table.Board;
import table.Player;

/**
 * Adapta cliques e consultas da interface Swing aos controladores dos jogos.
 */
public final class SwingGameSessionAdapter {
    /**
     * Identifica qual controlador de jogo esta sendo adaptado pela interface.
     */
    private enum Kind { XIANGQI, TRILHA, LINE }

    private final GameConfig config;
    private final Kind kind;
    private final Player[] players;
    private final Board board;
    private final XiangqiSession xiangqi;
    private final TrilhaSession trilha;
    private final LineGameSession line;
    private int selectedRow = -1, selectedColumn = -1;

    /**
     * Cria o adaptador grafico e a sessao correspondente ao tipo de jogo.
     */
    public SwingGameSessionAdapter(GameConfig config) {
        this.config = config;
        String game = config.game.toLowerCase(java.util.Locale.ROOT);
        kind = game.equals("xiangqi") ? Kind.XIANGQI : game.equals("trilha") ? Kind.TRILHA : Kind.LINE;
        if (kind == Kind.LINE) {
            players = null;
            board = null;
            xiangqi = null;
            trilha = null;
            line = new LineGame(config).newSession();
            return;
        }

        players = new Player[config.players.count];
        for (int i = 0; i < players.length; i++)
            players[i] = new Player("Jogador " + config.players.symbols.get(i), i + 1, config.players.symbols.get(i));
        line = null;
        if (kind == Kind.XIANGQI) {
            board = XiangqiBoardFactory.create(config, players);
            xiangqi = new XiangqiSession(board, players, config);
            trilha = null;
        } else {
            trilha = new TrilhaSession(config, players);
            board = trilha.getBoard();
            xiangqi = null;
        }
    }

    /**
     * Retorna a quantidade de linhas do tabuleiro.
     */
    public int getRows() { return kind == Kind.LINE ? line.getRows() : board.getBoardSizeLine(); }

    /**
     * Retorna a quantidade de colunas do tabuleiro.
     */
    public int getColumns() { return kind == Kind.LINE ? line.getColumns() : board.getBoardSizeCol(); }

    /**
     * Informa se a partida usa queda de pecas por coluna.
     */
    public boolean isDropGame() { return kind == Kind.LINE && line.isDropGame(); }

    public boolean isMillBoard() {
        return GameConfig.BoardConfig.MILL_BOARD.equals(config.board.type);
    }

    /**
     * Informa se a coordenada pertence a uma casa valida para este jogo.
     */
    public boolean isPlayable(int row, int column) {
        if (row < 0 || row >= getRows() || column < 0 || column >= getColumns()) return false;
        if (!isMillBoard()) return true;
        return kind == Kind.LINE ? line.isPlayable(row, column) : TrilhaRules.isNode(row, column);
    }

    public List<TrilhaRules.BoardSegment> getMillSegments() {
        return isMillBoard() ? TrilhaRules.getBoardSegments() : List.of();
    }

    /**
     * Retorna o texto que deve aparecer na casa indicada.
     */
    public String getCellText(int row, int column) {
        if (kind == Kind.LINE) return line.getCell(row, column);
        Piece piece = board.getPiece(row, column);
        return piece == null ? null : piece.getPlainSymbol();
    }

    /**
     * Retorna o identificador do dono da peca na casa, se houver.
     */
    public String getCellOwner(int row, int column) {
        if (kind == Kind.LINE) return line.getCellOwner(row, column);
        Piece piece = board.getPiece(row, column);
        return piece == null ? null : piece.getPlayer().getColor();
    }

    /**
     * Informa se a casa indicada esta selecionada.
     */
    public boolean isSelected(int row, int column) { return row == selectedRow && column == selectedColumn; }

    /**
     * Informa se a casa e destino legal para a peca selecionada.
     */
    public boolean isLegalDestination(int row, int column) {
        if (selectedRow < 0 || !isPlayable(row, column)) return false;
        if (kind == Kind.LINE) return line.isLegalDestination(selectedRow, selectedColumn, row, column);
        if (kind == Kind.TRILHA && (trilha.isPlacing() || trilha.isCapturePending())) return false;
        return kind == Kind.XIANGQI
                ? xiangqi.isLegalDestination(selectedRow, selectedColumn, row, column)
                : trilha.isLegalDestination(selectedRow, selectedColumn, row, column);
    }

    /**
     * Retorna o identificador do participante que joga neste turno.
     */
    public String getCurrentPlayer() {
        if (kind == Kind.LINE) return line.getCurrentPlayer();
        Player active = kind == Kind.XIANGQI ? xiangqi.getTurn() : trilha.getActivePlayer();
        return active.getPlayerName() + " (" + active.getColor() + ")";
    }

    /**
     * Retorna os segundos restantes do jogador atual ou -1 se nao houver limite.
     */
    public int getTimeRemainingSeconds() {
        if (kind == Kind.LINE) return line.getTimeRemainingSeconds();
        return kind == Kind.XIANGQI ? xiangqi.getTime() : -1;
    }

    /**
     * Informa se a partida atingiu uma condicao de encerramento.
     */
    public boolean isOver() {
        if (kind == Kind.LINE) return line.isOver();
        if (kind == Kind.TRILHA) return trilha.isOver();
        return xiangqi.isGameOver();
    }

    /**
     * Localiza o indice visual do participante pelo identificador de dono.
     */
    public int getOwnerIndex(String owner) {
        if (owner == null) return -1;
        if (kind == Kind.LINE) return config.players.symbols.indexOf(owner);
        for (int i = 0; i < players.length; i++) if (players[i].getColor().equalsIgnoreCase(owner)) return i;
        return -1;
    }

    /**
     * Retorna uma mensagem sobre a fase ou o resultado atual da partida.
     */
    public String getStatus() {
        if (kind == Kind.LINE) return line.getStatus();
        if (kind == Kind.TRILHA) return trilha.getStatus();
        String terminal = xiangqi.getStatus();
        return terminal != null ? terminal : "Turno — " + getCurrentPlayer() + ". Selecione uma peca.";
    }

    /**
     * Encaminha um clique ao controlador e retorna o resultado da acao.
     */
    public String click(int row, int column) {
        if (kind == Kind.LINE) return clickLine(row, column);
        if (kind == Kind.XIANGQI) return clickXiangqi(row, column);
        return clickTrilha(row, column);
    }

    /**
     * Trata cliques em jogos genericos em grade (colocacao ou movimentacao/captura).
     */
    private String clickLine(int row, int column) {
        if (line.isOver()) return "A partida ja terminou.";
        if (!isPlayable(row, column)) return "Essa casa nao e um ponto jogavel do tabuleiro.";
        if (!line.isOriginSelectionRequired()) {
            return line.play(isDropGame() ? -1 : row, column);
        }
        String owner = line.getCellOwner(row, column);
        if (selectedRow < 0) {
            if (owner == null) return "Selecione uma casa que contenha uma peca.";
            if (!owner.equals(line.getCurrentPlayer())) return "Essa peca pertence ao adversario.";
            selectedRow = row;
            selectedColumn = column;
            return "Peca selecionada.";
        }
        if (row == selectedRow && column == selectedColumn) {
            clearSelection();
            return "Selecao cancelada.";
        }
        if (owner != null && owner.equals(line.getCurrentPlayer())) {
            selectedRow = row;
            selectedColumn = column;
            return "Peca selecionada.";
        }
        String error = line.move(selectedRow, selectedColumn, row, column);
        if (error.isEmpty()) {
            clearSelection();
            return "Jogada realizada.";
        }
        return error;
    }

    /**
     * Interpreta a selecao de peca e o destino clicado no Xiangqi.
     */
    private String clickXiangqi(int row, int column) {
        if (xiangqi.isGameOver()) return "A partida ja terminou.";
        Piece clicked = board.getPiece(row, column);
        if (selectedRow < 0) {
            if (clicked == null) return "Selecione uma casa que contenha uma peca.";
            if (!clicked.getPlayer().getColor().equalsIgnoreCase(xiangqi.getTurn().getColor())) return "Essa peca pertence ao adversario.";
            selectedRow = row;
            selectedColumn = column;
            return "Peca selecionada.";
        }
        if (row == selectedRow && column == selectedColumn) {
            clearSelection();
            return "Selecao cancelada.";
        }
        if (clicked != null && clicked.getPlayer().getColor().equalsIgnoreCase(xiangqi.getTurn().getColor())) {
            selectedRow = row;
            selectedColumn = column;
            return "Peca selecionada.";
        }
        String error = xiangqi.tryMove(selectedRow, selectedColumn, row, column);
        if (error == null) {
            clearSelection();
            return "Jogada realizada.";
        }
        return error;
    }

    /**
     * Interpreta a acao clicada conforme a fase atual da Trilha.
     */
    private String clickTrilha(int row, int column) {
        if (trilha.isOver()) return "A partida ja terminou.";
        if (!isPlayable(row, column)) return "Essa casa nao e um ponto valido da Trilha.";
        if (trilha.isCapturePending()) return trilha.capture(row, column);
        if (trilha.isPlacing()) return trilha.place(row, column);

        Piece clicked = board.getPiece(row, column);
        Player active = trilha.getActivePlayer();
        if (selectedRow < 0) {
            if (clicked == null || clicked.getPlayer().getPlayerCode() != active.getPlayerCode()) return "Selecione uma peca sua.";
            selectedRow = row;
            selectedColumn = column;
            return "Peca selecionada.";
        }
        if (clicked != null && clicked.getPlayer().getPlayerCode() == active.getPlayerCode()) {
            if (row == selectedRow && column == selectedColumn) {
                clearSelection();
                return "Selecao cancelada.";
            }
            selectedRow = row;
            selectedColumn = column;
            return "Peca selecionada.";
        }
        String error = trilha.move(selectedRow, selectedColumn, row, column);
        if (error.isEmpty()) {
            clearSelection();
            return "Jogada realizada.";
        }
        return error;
    }

    /**
     * Limpa a selecao de coordenada da interface.
     */
    private void clearSelection() { selectedRow = -1; selectedColumn = -1; }
}