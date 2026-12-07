package controller;

import config.GameConfig;
import pieces.Piece;
import rules.draw.DrawConditionRegistry;
import rules.win.WinConditionRegistry;
import table.Board;
import table.Player;

/**
 * Coordena os turnos e resultados de uma partida generica em grade.
 */
public final class LineGameSession extends AbstractGameSession {
    private final LineGameMoveService moves;
    private final TurnClock clock;
    private int turnsWithoutCapture;
    private String winner;
    private boolean draw;

    public LineGameSession(GameConfig config) {
        this(config, createPlayers(config));
    }

    private LineGameSession(GameConfig config, Player[] players) {
        super(config, createEmptyBoard(config, players), players);
        this.clock = new TurnClock(config.turn.timeLimitSeconds, getParticipantCount());
        this.moves = new LineGameMoveService(config, board);
        populateInitialPieces();
    }

    private static Player[] createPlayers(GameConfig config) {
        String s1 = config.players.symbols.get(0);
        String s2 = config.players.symbols.get(1);
        return new Player[] { new Player(s1, 1, s1), new Player(s2, 2, s2) };
    }

    private void populateInitialPieces() {
        if (config.initialPosition == null) return;
        for (GameConfig.PlacementConfig placement : config.initialPosition) {
            Player owner = getParticipantForColor(placement.player);
            Piece piece = moves.createInitialPiece(placement, owner);
            board.placePiece(placement.row, placement.column, piece);
        }
    }

    public boolean isDropGame() { return "DROP".equalsIgnoreCase(config.rules.placement); }
    public boolean isOriginSelectionRequired() { return "FIXED".equalsIgnoreCase(config.rules.placement); }

    public String getCell(int row, int column) {
        Piece piece = board.getPiece(row, column);
        return piece == null ? null : piece.getPlainSymbol();
    }

    public String getCellOwner(int row, int column) {
        Piece piece = board.getPiece(row, column);
        return piece == null ? null : piece.getPlayer().getColor();
    }

    public boolean isLegalDestination(int fromRow, int fromColumn, int toRow, int toColumn) {
        return moves.isLegalDestination(fromRow, fromColumn, toRow, toColumn, getCurrentPlayer());
    }

    public String getCurrentPlayer() { return getActiveParticipant().getColor(); }
    public boolean isOver() {
        return winner != null || draw || isTimeExpired();
    }

    private boolean isTimeExpired() {
        return clock.isExpired(getActiveParticipantIndex());
    }

    public int getTimeRemainingSeconds() {
        return clock.remainingSeconds(getActiveParticipantIndex());
    }

    public String getStatus() {
        if (isTimeExpired())
            return "TEMPO ESGOTADO: " + getCurrentPlayer() + " perdeu; "
                    + getOtherParticipant().getColor() + " venceu.";
        if (winner != null) {
            if (moves.usesRoyalSafety() && moves.isRoyalUnderAttack(getCurrentPlayer()))
                return "XEQUE-MATE! " + winner + " venceu.";
            return winner + " venceu!";
        }
        if (draw) return "Empate atingido pela regra configurada.";
        if (moves.isChaining()) return "Turno de " + getCurrentPlayer() + " (continue a captura em cadeia)";
        if (moves.usesRoyalSafety() && moves.isRoyalUnderAttack(getCurrentPlayer()))
            return "XEQUE! Turno de " + getCurrentPlayer() + ".";
        return "Turno de " + getCurrentPlayer();
    }

    public String play(int row, int column) {
        if (isOver()) return "A partida ja terminou.";
        if (isOriginSelectionRequired()) return "Este jogo exige mover uma peca existente.";
        if (column < 0 || column >= getColumns()) return "Coluna fora do tabuleiro.";

        if (isDropGame()) {
            if (row != -1) return "Informe apenas a coluna.";
            row = getRows() - 1;
            while (row >= 0 && board.getPiece(row, column) != null) row--;
            if (row < 0) return "Coluna cheia.";
        }

        if (row < 0 || row >= getRows()) return "Linha fora do tabuleiro.";
        if (board.getPiece(row, column) != null) return "A casa ja esta ocupada.";

        Player active = getActiveParticipant();
        Piece placed = new Piece(active.getColor(), active, row, column);
        board.placePiece(row, column, placed);
        turnsWithoutCapture++;
        evaluateEndOfTurn(active);
        return "";
    }

    public String move(int fromRow, int fromColumn, int toRow, int toColumn) {
        if (isOver()) return "A partida ja terminou.";
        Player active = getActiveParticipant();
        LineGameMoveService.MoveResult result = moves.move(fromRow, fromColumn, toRow, toColumn, getCurrentPlayer());
        if (result.error != null) return result.error;
        turnsWithoutCapture = result.captured ? 0 : turnsWithoutCapture + 1;
        if (result.turnEnded) evaluateEndOfTurn(active);
        return "";
    }

    private void evaluateEndOfTurn(Player active) {
        String winType = config.rules.winCondition.type;
        int winParameter = config.rules.winCondition.quantity;
        if (WinConditionRegistry.isSatisfied(winType, board, active, winParameter)) {
            winner = active.getColor();
            return;
        }
        if (config.rules.additionalWinCondition != null) {
            String additionalType = config.rules.additionalWinCondition.type;
            int additionalParameter = config.rules.additionalWinCondition.quantity;
            if (WinConditionRegistry.isSatisfied(additionalType, board, active, additionalParameter)) {
                winner = active.getColor();
                return;
            }
        }

        String drawType = config.rules.drawCondition.type;
        int drawThreshold = config.rules.drawCondition.turns;
        if (DrawConditionRegistry.isSatisfied(drawType, board, turnsWithoutCapture, drawThreshold)) {
            draw = true;
            return;
        }

        clock.finishTurn(getActiveParticipantIndex());
        advanceParticipant();
        if (isOriginSelectionRequired() && !moves.hasAnyLegalAction(getCurrentPlayer())) winner = active.getColor();
    }
}
