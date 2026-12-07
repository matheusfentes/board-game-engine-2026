package controller;

import config.GameConfig;
import pieces.Piece;
import rules.trilha.TrilhaRules;
import table.Board;
import table.Player;

/**
 * Controla fases, turnos, capturas e resultado da Trilha em todas as interfaces.
 */
public final class TrilhaSession extends AbstractGameSession {
    private final TrilhaPhase phase;
    private final TrilhaRules rules;
    private final TrilhaOutcome outcome;

    /**
     * Cria uma sessao da Trilha com os participantes e o primeiro turno configurados.
     */
    public TrilhaSession(GameConfig config, Player[] players) {
         super(config, createEmptyBoard(config, players), players);
        this.phase = new TrilhaPhase(getParticipantCount(), config.pieces.get(0).quantity);
        this.rules = new TrilhaRules(config);
        this.outcome = new TrilhaOutcome(config, board, rules);
    }

    /**
     * Retorna o tabuleiro associado a sessao.
     */
    public Board getBoard() { return board; }
    /**
     * Retorna o participante que possui o turno atual.
     */
    public Player getActivePlayer() { return getActiveParticipant(); }
    /**
     * Retorna o adversario do participante ativo.
     */
    public Player getOpponent() { return getOtherParticipant(); }
    /**
     * Informa se o participante ativo ainda esta colocando pecas.
     */
    public boolean isPlacing() { return phase.isPlacing(getActiveParticipantIndex()); }
    /**
     * Retorna quantas pecas faltam ao participante ativo nesta fase.
     */
    public int getPiecesRemainingToPlace() { return phase.piecesRemaining(getActiveParticipantIndex()); }
    /**
     * Informa se uma trilha formada aguarda captura adversaria.
     */
    public boolean isCapturePending() { return phase.isCapturePending(); }
    /**
     * Calcula se a partida terminou e retorna o resultado, se houver.
     */
    public boolean isOver() { return terminalStatus()!=null; }
    public boolean isPlayable(int row, int column) { return rules.isPlayable(board, row, column); }

    public boolean isLegalDestination(int originRow, int originColumn, int destinationRow, int destinationColumn) {
        return !isPlacing() && !phase.isCapturePending()
                && rules.isLegalMove(board, getActivePlayer(), originRow, originColumn, destinationRow, destinationColumn);
    }

    /**
     * Retorna uma mensagem sobre a fase ou o resultado atual da partida.
     */
    public String getStatus() {
        String terminal=terminalStatus();
        if (terminal!=null) return terminal;
        if (phase.isCapturePending()) return "Trilha formada: selecione uma peca adversaria para capturar.";
        if (isPlacing()) return "Colocacao — turno de "+getActivePlayer().getPlayerName()+". Escolha uma casa vazia.";
        return "Movimento — turno de "+getActivePlayer().getPlayerName()+". Selecione uma peca.";
    }

    /**
     * Valida e executa a colocacao de uma peca da Trilha.
     *
     * @param row linha do ponto escolhido, iniciada em zero
     * @param column coluna do ponto escolhido, iniciada em zero
     * @return texto vazio em caso de sucesso ou mensagem de validacao
     */
    public String place(int row,int column) {
        if (isOver()) return "A partida ja terminou.";
        if (!isPlacing()) return "A fase de colocacao ja terminou.";
        Player active=getActivePlayer(), opponent=getOpponent();
        if (!rules.canPlace(board,row,column)) return "Ponto invalido ou ocupado. Tente novamente.";
        board.placePiece(row, column, new Piece(active.getColor(), active, row, column));
        phase.recordPlacement(getActiveParticipantIndex());
        afterAction(row,column,active,opponent);
        return "";
    }

    /**
     * Valida e executa o movimento de uma peca da Trilha.
     *
     * @param originRow linha da peca selecionada
     * @param originColumn coluna da peca selecionada
     * @param destinationRow linha do destino
     * @param destinationColumn coluna do destino
     * @return texto vazio em caso de sucesso ou mensagem de validacao
     */
    public String move(int originRow,int originColumn,int destinationRow,int destinationColumn) {
        if (isOver()) return "A partida ja terminou.";
        if (phase.isCapturePending()) return "Resolva a captura pendente antes de mover.";
        if (isPlacing()) return "Coloque todas as pecas antes de iniciar os movimentos.";
        Piece source=board.getPiece(originRow,originColumn);
        if (source==null||source.getPlayer().getPlayerCode()!=getActivePlayer().getPlayerCode())
            return "Selecione uma peca sua.";
        if (!rules.isLegalMove(board, getActivePlayer(), originRow, originColumn, destinationRow, destinationColumn))
            return "Movimento invalido. Escolha um ponto vazio adjacente ou use o voo quando permitido.";
        board.movePiece(originRow,originColumn,destinationRow,destinationColumn);
        afterAction(destinationRow,destinationColumn,getActivePlayer(),getOpponent());
        return "";
    }

    /**
     * Valida e conclui uma captura pendente da Trilha.
     *
     * @param row linha da peca adversaria escolhida
     * @param column coluna da peca adversaria escolhida
     * @return texto vazio em caso de sucesso ou mensagem de validacao
     */
    public String capture(int row,int column) {
        if (!phase.isCapturePending()) return "Nao ha captura pendente.";
        Piece target=board.getPiece(row,column);
        if (!rules.canCapture(board,target,getActivePlayer().getColor()))
            return "Escolha uma peca adversaria que possa ser capturada.";
        board.removePiece(row,column);
        phase.completeCapture();
        finishTurn(true);
        return "";
    }

    /**
     * Verifica se a acao formou trilha e decide se ha captura pendente.
     */
    private void afterAction(int row,int column,Player active,Player opponent) {
        boolean formedMill=rules.isMill(board,row,column,active.getColor());
        if (formedMill&&config.rules.captureRule.stream().anyMatch("AFTER_MILL"::equalsIgnoreCase)
                &&board.countPieces(opponent)>0) {
            phase.beginCapture();
            return;
        }
        finishTurn(false);
    }

    /**
     * Atualiza turnos sem captura e alterna o jogador.
     */
    private void finishTurn(boolean captured) {
        outcome.recordTurn(captured, getParticipantAt(0), getParticipantAt(1));
        advanceParticipant();
    }

    /**
     * Calcula se a partida terminou e retorna o resultado, se houver.
     */
    private String terminalStatus() {
        return outcome.status(getActivePlayer(), getOpponent(), phase.isCapturePending(), isPlacing());
    }
}
