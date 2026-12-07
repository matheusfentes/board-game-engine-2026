package controller;

import config.GameConfig;
import rules.trilha.TrilhaRules;
import table.Board;
import table.Player;

/**
 * Calcula empate e condicoes de vitoria da Trilha.
 */
final class TrilhaOutcome {
    private final GameConfig config;
    private final Board board;
    private final TrilhaRules rules;
    private int noCaptureTurns;
    private String drawMessage;

    TrilhaOutcome(GameConfig config, Board board, TrilhaRules rules) {
        this.config = config;
        this.board = board;
        this.rules = rules;
    }

    void recordTurn(boolean captured, Player firstPlayer, Player secondPlayer) {
        int threshold = config.rules.winCondition.quantity;
        if (!captured && board.countPieces(firstPlayer) == threshold
                && board.countPieces(secondPlayer) == threshold) {
            noCaptureTurns++;
            if (noCaptureTurns >= config.rules.drawCondition.turns)
                drawMessage = "EMPATE: sem captura por " + noCaptureTurns + " turnos com "
                        + threshold + " pecas restantes por jogador.";
        } else {
            noCaptureTurns = 0;
        }
    }

    String status(Player active, Player opponent, boolean capturePending, boolean placing) {
        if (drawMessage != null) return drawMessage;
        if (capturePending || placing) return null;
        if (board.countPieces(active) < config.rules.winCondition.quantity)
            return "VITORIA: " + opponent.getPlayerName() + " (menos pecas que o limite).";
        if (config.rules.additionalWinCondition != null
                && "OPPONENT_HAS_NO_LEGAL_MOVE".equals(config.rules.additionalWinCondition.type)
                && !rules.hasAnyLegalMove(board, active))
            return "VITORIA: " + opponent.getPlayerName() + " (adversario sem jogadas legais).";
        return null;
    }
}
