package controller;

import config.GameConfig;
import pieces.Piece;
import rules.draw.DrawConditionRegistry;
import rules.trilha.TrilhaRules;
import rules.win.WinConditionRegistry;
import table.Board;
import table.Player;

/**
 * Coordena os turnos e resultados de uma partida generica em grade.
 */
public final class LineGameSession extends AbstractGameSession {
    private final LineGameMoveService moves;
    private final TurnClock clock;
    private final boolean millBoard;
    private final boolean hasPlacementInventory;
    private final int[] remainingPiecesByParticipant;
    private int sharedPiecesRemaining;
    private int turnsWithoutCapture;
    private String winner;
    private boolean draw;

    public LineGameSession(GameConfig config) {
        this(config, createPlayers(config));
    }

    private LineGameSession(GameConfig config, Player[] players) {
        super(config, createEmptyBoard(config, players), players);
        this.clock = new TurnClock(config.turn.timeLimitSeconds, getParticipantCount());
        this.millBoard = GameConfig.BoardConfig.MILL_BOARD.equals(config.board.type);
        this.hasPlacementInventory = !"FIXED".equalsIgnoreCase(config.rules.placement)
                && config.pieces != null && !config.pieces.isEmpty();
        this.remainingPiecesByParticipant = new int[getParticipantCount()];
        this.moves = new LineGameMoveService(config, board);
        if (hasPlacementInventory) initializePlacementInventory();
        populateInitialPieces();
        resolveInitialPlacementExhaustion();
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

    private void initializePlacementInventory() {
        for (GameConfig.PieceConfig piece : config.pieces) {
            if (piece.perPlayer) {
                for (int participant = 0; participant < getParticipantCount(); participant++) {
                    String color = getParticipantAt(participant).getColor();
                    remainingPiecesByParticipant[participant] += piece.quantity
                            - countInitialPieces(piece.name, color);
                }
            } else {
                sharedPiecesRemaining += piece.quantity - countInitialPieces(piece.name, null);
            }
        }
    }

    private int countInitialPieces(String pieceName, String playerColor) {
        if (config.initialPosition == null) return 0;
        int count = 0;
        for (GameConfig.PlacementConfig placement : config.initialPosition) {
            if (pieceName.equalsIgnoreCase(placement.piece)
                    && (playerColor == null || playerColor.equalsIgnoreCase(placement.player))) count++;
        }
        return count;
    }

    private int getRemainingPieces(int participantIndex) {
        return remainingPiecesByParticipant[participantIndex] + sharedPiecesRemaining;
    }

    private int getParticipantIndex(Player participant) {
        for (int index = 0; index < getParticipantCount(); index++) {
            if (getParticipantAt(index).getColor().equalsIgnoreCase(participant.getColor())) return index;
        }
        throw new IllegalArgumentException("Participante nao pertence a esta partida.");
    }

    private void usePlacementPiece(int participantIndex) {
        if (remainingPiecesByParticipant[participantIndex] > 0) {
            remainingPiecesByParticipant[participantIndex]--;
        } else {
            sharedPiecesRemaining--;
        }
    }

    private boolean hasEmptyCell() {
        for (int row = 0; row < getRows(); row++)
            for (int column = 0; column < getColumns(); column++)
                if (isPlayable(row, column) && board.getPiece(row, column) == null) return true;
        return false;
    }

    private void resolveInitialPlacementExhaustion() {
        if (!hasPlacementInventory || !hasEmptyCell()
                || getRemainingPieces(getActiveParticipantIndex()) > 0) return;
        winner = getOtherParticipant().getColor();
    }

    public boolean isDropGame() { return "DROP".equalsIgnoreCase(config.rules.placement); }
    public boolean isOriginSelectionRequired() { return "FIXED".equalsIgnoreCase(config.rules.placement); }
    public boolean isMillBoard() { return millBoard; }
    public boolean isPlayable(int row, int column) {
        return row >= 0 && row < getRows() && column >= 0 && column < getColumns()
                && (!millBoard || TrilhaRules.isNode(row, column));
    }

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
        String status;
        if (isTimeExpired())
            status = "TEMPO ESGOTADO: " + getCurrentPlayer() + " perdeu; "
                    + getOtherParticipant().getColor() + " venceu.";
        else if (winner != null) {
            if (moves.usesRoyalSafety() && moves.isRoyalUnderAttack(getCurrentPlayer()))
                status = "XEQUE-MATE! " + winner + " venceu.";
            else status = winner + " venceu!";
        } else if (draw) status = "Empate atingido pela regra configurada.";
        else if (moves.isChaining()) status = "Turno de " + getCurrentPlayer() + " (continue a captura em cadeia)";
        else if (moves.usesRoyalSafety() && moves.isRoyalUnderAttack(getCurrentPlayer()))
            status = "XEQUE! Turno de " + getCurrentPlayer() + ".";
        else status = "Turno de " + getCurrentPlayer();
        if (hasPlacementInventory && !isOver())
            status += " | Pecas restantes para colocar: " + getRemainingPieces(getActiveParticipantIndex());
        return status;
    }

    public String play(int row, int column) {
        if (isOver()) return "A partida ja terminou.";
        if (isOriginSelectionRequired()) return "Este jogo exige mover uma peca existente.";
        int activeParticipant = getActiveParticipantIndex();
        if (column < 0 || column >= getColumns()) return "Coluna fora do tabuleiro.";

        if (isDropGame()) {
            if (row != -1) return "Informe apenas a coluna.";
            row = getRows() - 1;
            while (row >= 0 && board.getPiece(row, column) != null) row--;
            if (row < 0) return "Coluna cheia.";
        }

        if (row < 0 || row >= getRows()) return "Linha fora do tabuleiro.";
        if (!isPlayable(row, column)) return "Essa casa nao e um ponto jogavel do tabuleiro.";
        if (board.getPiece(row, column) != null) return "A casa ja esta ocupada.";
        if (hasPlacementInventory && getRemainingPieces(activeParticipant) == 0)
            return "Nao restam pecas para colocar.";

        Player active = getActiveParticipant();
        Piece placed = new Piece(active.getColor(), active, row, column);
        board.placePiece(row, column, placed);
        if (hasPlacementInventory) usePlacementPiece(activeParticipant);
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
        if (isWinConditionSatisfied(winType, active, winParameter)) {
            winner = active.getColor();
            return;
        }
        if (WinConditionRegistry.isNoLegalMoveCondition(winType) && !hasAnyLegalAction(getOtherParticipant())) {
            winner = active.getColor();
            return;
        }
        if (config.rules.additionalWinCondition != null) {
            String additionalType = config.rules.additionalWinCondition.type;
            int additionalParameter = config.rules.additionalWinCondition.quantity;
            if (isWinConditionSatisfied(additionalType, active, additionalParameter)) {
                winner = active.getColor();
                return;
            }
            if (WinConditionRegistry.isNoLegalMoveCondition(additionalType)
                    && !hasAnyLegalAction(getOtherParticipant())) {
                winner = active.getColor();
                return;
            }
        }

        String drawType = config.rules.drawCondition.type;
        int drawThreshold = config.rules.drawCondition.turns;
        boolean drawConditionSatisfied = millBoard && "BOARD_FULL".equalsIgnoreCase(drawType)
                ? !hasEmptyCell()
                : DrawConditionRegistry.isSatisfied(drawType, board, turnsWithoutCapture, drawThreshold);
        if (drawConditionSatisfied) {
            draw = true;
            return;
        }

        if (hasPlacementInventory && hasEmptyCell()
                && getRemainingPieces(getParticipantIndex(getOtherParticipant())) == 0) {
            winner = active.getColor();
            return;
        }

        clock.finishTurn(getActiveParticipantIndex());
        advanceParticipant();
    }

    private boolean hasAnyLegalAction(Player player) {
        if (isOriginSelectionRequired()) return moves.hasAnyLegalAction(player.getColor());
        if (hasPlacementInventory && getRemainingPieces(getParticipantIndex(player)) == 0) return false;

        for (int row = 0; row < getRows(); row++)
            for (int column = 0; column < getColumns(); column++)
                if (isPlayable(row, column) && board.getPiece(row, column) == null) return true;
        return false;
    }

    private boolean isWinConditionSatisfied(String type, Player player, int parameter) {
        if (millBoard
                && ("CONNECT_N".equalsIgnoreCase(type) || "ALIGNMENT".equalsIgnoreCase(type)))
            return TrilhaRules.hasAlignment(board, player, parameter);
        return WinConditionRegistry.isSatisfied(type, board, player, parameter);
    }
}
