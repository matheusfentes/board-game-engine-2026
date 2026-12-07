package controller;

import base.LineGame;
import config.GameConfig;
import pieces.Piece;
import table.Board;
import table.Player;
import table.RuleSet;

/**
 * Adapta cliques e consultas da interface Swing aos controladores dos jogos.
 */
public final class SwingGameSession {
    /**
     * Identifica qual controlador de jogo esta sendo adaptado pela interface.
     */
    private enum Kind { XIANGQI, TRILHA, LINE }

    private final GameConfig config;
    private final Kind kind;
    private final Player[] players;
    private final Board board;
    private final GameManagement xiangqi;
    private final TrilhaSession trilha;
    private final LineGame.Session line;
    private int selectedRow = -1, selectedColumn = -1;

    /**
     * Cria o adaptador grafico e a sessao correspondente ao tipo de jogo.
     */
    public SwingGameSession(GameConfig config) {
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
            board = new Board(players[0], players[1], new RuleSet(config), config);
            xiangqi = new GameManagement(board, players, config);
            trilha = null;
        } else {
            trilha = new TrilhaSession(config, players);
            board = trilha.board();
            xiangqi = null;
        }
    }

    /**
     * Retorna a quantidade de linhas do tabuleiro.
     */
    public int rows() { return kind == Kind.LINE ? line.rows() : board.getBoardSizeLine(); }

    /**
     * Retorna a quantidade de colunas do tabuleiro.
     */
    public int columns() { return kind == Kind.LINE ? line.columns() : board.getBoardSizeCol(); }

    /**
     * Informa se a partida usa queda de pecas por coluna.
     */
    public boolean isDropGame() { return kind == Kind.LINE && line.isDropGame(); }

    /**
     * Informa se a coordenada pertence a uma casa valida para este jogo.
     */
    public boolean isPlayable(int row, int column) {
        if (row < 0 || row >= rows() || column < 0 || column >= columns()) return false;
        return kind != Kind.TRILHA || board.getRuleSet().isTrilhaNode(row, column);
    }

    /**
     * Retorna o texto que deve aparecer na casa indicada.
     */
    public String cellText(int row, int column) {
        if (kind == Kind.LINE) return line.cell(row, column);
        Piece piece = board.getPiece(row, column);
        return piece == null ? null : piece.getPlainSymbol();
    }

    /**
     * Retorna o identificador do dono da peca na casa, se houver.
     */
    public String cellOwner(int row, int column) {
        if (kind == Kind.LINE) return line.cellOwner(row, column);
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
        return board.isLegalMove(selectedRow, selectedColumn, row, column);
    }

    /**
     * Retorna o identificador do participante que joga neste turno.
     */
    public String currentPlayer() {
        if (kind == Kind.LINE) return line.currentPlayer();
        Player active = kind == Kind.XIANGQI ? xiangqi.getTurn() : trilha.activePlayer();
        return active.getPlayerName() + " (" + active.getColor() + ")";
    }

    /**
     * Informa se a partida atingiu uma condicao de encerramento.
     */
    public boolean isOver() {
        if (kind == Kind.LINE) return line.isOver();
        if (kind == Kind.TRILHA) return trilha.isOver();
        return xiangqiStatus() != null;
    }

    /**
     * Localiza o indice visual do participante pelo identificador de dono.
     */
    public int ownerIndex(String owner) {
        if (owner == null) return -1;
        if (kind == Kind.LINE) return config.players.symbols.indexOf(owner);
        for (int i = 0; i < players.length; i++) if (players[i].getColor().equalsIgnoreCase(owner)) return i;
        return -1;
    }

    /**
     * Retorna uma mensagem sobre a fase ou o resultado atual da partida.
     */
    public String status() {
        if (kind == Kind.LINE) return line.status();
        if (kind == Kind.TRILHA) return trilha.status();
        String terminal = xiangqiStatus();
        return terminal != null ? terminal : "Turno — " + currentPlayer() + ". Selecione uma peca.";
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
        if (!line.requiresOriginSelection()) {
            return line.play(isDropGame() ? -1 : row, column);
        }
        String owner = line.cellOwner(row, column);
        if (selectedRow < 0) {
            if (owner == null) return "Selecione uma casa que contenha uma peca.";
            if (!owner.equals(line.currentPlayer())) return "Essa peca pertence ao adversario.";
            selectedRow = row;
            selectedColumn = column;
            return "Peca selecionada.";
        }
        if (row == selectedRow && column == selectedColumn) {
            clearSelection();
            return "Selecao cancelada.";
        }
        if (owner != null && owner.equals(line.currentPlayer())) {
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
        if (xiangqiStatus() != null) return "A partida ja terminou.";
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
        Player active = trilha.activePlayer();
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
     * Calcula mensagens de termino especificas do Xiangqi.
     */
    private String xiangqiStatus() {
        if (config.turn.timeLimitSeconds > 0 && xiangqi.getTime() <= 0) return "VITORIA: adversario por tempo.";
        if ("ONLY_DEFENSIVE_PIECES_REMAIN".equals(config.rules.drawCondition.type) && board.hasOnlyDefensivePiecesRemaining())
            return "EMPATE: restam apenas pecas defensivas.";
        if ("CHECKMATE_OR_NO_LEGAL_MOVE".equals(config.rules.winCondition.type)
                && !board.hasAnyLegalMove(xiangqi.getTurn().getColor())) {
            String loser = xiangqi.getTurn().getPlayerName();
            String winner = xiangqi.getTurn().getPlayerCode() == players[0].getPlayerCode()
                    ? players[1].getPlayerName() : players[0].getPlayerName();
            if (RuleSet.isPlayerInCheck(xiangqi.getTurn().getColor(), board))
                return "XEQUE-MATE: " + loser + " esta em xeque e nao possui movimentos legais. "
                        + winner + " venceu a partida.";
            return "AFOGAMENTO: " + loser + " nao esta em xeque, mas nao possui movimentos legais. "
                    + winner + " venceu a partida.";
        }
        return null;
    }

    /**
     * Limpa a selecao de coordenada da interface.
     */
    private void clearSelection() { selectedRow = -1; selectedColumn = -1; }
}