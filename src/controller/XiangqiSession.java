package controller;

import pieces.Piece;
import rules.xiangqi.XiangqiRules;
import table.Board;
import table.Player;
import config.GameConfig;

/**
 * Coordena relogio, turnos e condicoes de termino do Xiangqi.
 */
public class XiangqiSession extends AbstractGameSession {
    public enum EndReason { TIME_EXPIRED, ONLY_DEFENSIVE_PIECES, CHECKMATE, STALEMATE }

    private final TurnClock clock;
    private final XiangqiRules rules;

    /**
     * Cria a sessao e inicializa o relogio e o jogador inicial.
     */
    public XiangqiSession(Board board, Player[] players, GameConfig config) {
        super(config, board, players);
        this.clock = new TurnClock(config.turn.timeLimitSeconds, getParticipantCount());
        this.rules = new XiangqiRules(config);
    }

    /**
     * Determina a condicao terminal sem produzir saida de interface.
     */
    public EndReason getEndReason() {
        if (clock.isExpired(getActiveParticipantIndex()))
            return EndReason.TIME_EXPIRED;
        if ("ONLY_DEFENSIVE_PIECES_REMAIN".equals(config.rules.drawCondition.type)
                && rules.hasOnlyDefensivePiecesRemaining(board))
            return EndReason.ONLY_DEFENSIVE_PIECES;
        if ("CHECKMATE_OR_NO_LEGAL_MOVE".equals(config.rules.winCondition.type)
                && !rules.hasAnyLegalMove(board, getActiveParticipant().getColor())) {
            return rules.isPlayerInCheck(getActiveParticipant().getColor(), board)
                    ? EndReason.CHECKMATE : EndReason.STALEMATE;
        }
        return null;
    }

    /**
     * Retorna o resultado atual em texto.
     */
    public String getStatus() {
        EndReason reason = getEndReason();
        if (reason == null) return null;
        if (reason == EndReason.TIME_EXPIRED)
            return "TEMPO ESGOTADO: " + getOtherParticipant().getPlayerName() + " venceu por tempo.";
        if (reason == EndReason.ONLY_DEFENSIVE_PIECES) return "EMPATE: restam apenas pecas defensivas.";

        Player loser = getActiveParticipant();
        Player winner = getOtherParticipant();
        if (reason == EndReason.CHECKMATE)
            return "XEQUE-MATE: " + loser.getPlayerName() + " esta em xeque e nao possui movimentos legais. "
                    + winner.getPlayerName() + " venceu a partida.";
        return "AFOGAMENTO: " + loser.getPlayerName() + " nao esta em xeque, mas nao possui movimentos legais. "
                + winner.getPlayerName() + " venceu a partida.";
    }

    public boolean isGameOver() { return getEndReason() != null; }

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
        if (clock.isExpired(getActiveParticipantIndex())) return "O tempo do jogador acabou.";

        Piece piece = board.getPiece(originX, originY);
        if (piece == null) {
            return "Jogada nao realizada: a casa de origem esta vazia. Selecione uma casa que contenha uma peca sua.";
        }
        if (!piece.getPlayer().getColor().equalsIgnoreCase(getActiveParticipant().getColor())) {
            return "Jogada nao realizada: essa peca pertence ao adversario. Selecione uma peca de "
                    + getActiveParticipant().getPlayerName() + ".";
        }
        if (!board.isInsideBoard(destX, destY))
            return "Jogada nao realizada: o destino esta fora dos limites do tabuleiro.";
        if (originX == destX && originY == destY)
            return "Jogada nao realizada: escolha uma casa diferente da origem.";
        Piece destination = board.getPiece(destX, destY);
        if (destination != null && destination.getPlayer().getColor().equalsIgnoreCase(getActiveParticipant().getColor()))
            return "Jogada nao realizada: a casa de destino ja contem uma peca sua. Escolha uma casa livre ou capture uma peca adversaria.";
        boolean moveSuccess = rules.movePiece(board, originX, originY, destX, destY);

        if (moveSuccess) {
            switchTurn();
            return null;
        } else {
            if (rules.isPlayerInCheck(getActiveParticipant().getColor(), board))
                return "Jogada nao realizada: seu General esta em xeque. Mova o General, capture a peca atacante ou bloqueie o ataque para sair do xeque.";
            return "Jogada nao realizada: esse movimento nao e permitido. Confira o movimento da peca, casas bloqueadas, regras de captura do canhao e se o General ficaria em xeque. O tabuleiro nao foi alterado.";
        }
    }
    /**
     * Alterna para o participante seguinte.
     */
    public void switchTurn() {
        clock.finishTurn(getActiveParticipantIndex());
        advanceParticipant();
    }
    /**
     * Calcula o tempo restante; retorna -1 quando nao ha limite.
     */
    public int getTime() {
        return clock.remainingSeconds(getActiveParticipantIndex());
    }
    /**
     * Retorna o participante que deve jogar.
     */
    public Player getTurn() { return getActiveParticipant(); }

    public Player getOpponent() { return getOtherParticipant(); }

    public boolean isLegalDestination(int originRow, int originColumn, int destinationRow, int destinationColumn) {
        return rules.isLegalMove(board, originRow, originColumn, destinationRow, destinationColumn);
    }

    /**
     * Retorna o tabuleiro administrado por esta partida.
     */
    public Board getGameBoard() { return board; }
}
