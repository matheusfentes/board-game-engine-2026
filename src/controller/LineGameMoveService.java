package controller;

import config.GameConfig;
import java.util.List;
import pieces.Piece;
import table.Board;
import table.Player;

/**
 * Coordena a validacao e a execucao de movimentos do LineGame.
 */
final class LineGameMoveService {
    static final class MoveResult {
        final String error;
        final boolean captured;
        final boolean turnEnded;

        private MoveResult(String error, boolean captured, boolean turnEnded) {
            this.error = error;
            this.captured = captured;
            this.turnEnded = turnEnded;
        }

        static MoveResult invalid(String error) { return new MoveResult(error, false, false); }
        static MoveResult successful(boolean captured, boolean turnEnded) {
            return new MoveResult(null, captured, turnEnded);
        }
    }

    private final Board board;
    private final String placement;
    private final LineGamePieceRules pieceRules;
    private final LineGameRoyalSafety royalSafety;
    private Piece chainPiece;

    LineGameMoveService(GameConfig config, Board board) {
        this.board = board;
        this.placement = config.rules.placement;
        this.pieceRules = new LineGamePieceRules(config, board);
        this.royalSafety = new LineGameRoyalSafety(config, board, pieceRules);
    }

    Piece createInitialPiece(GameConfig.PlacementConfig placement, Player owner) {
        return pieceRules.createInitialPiece(placement, owner);
    }

    boolean isChaining() { return chainPiece != null; }
    boolean usesRoyalSafety() { return royalSafety.isEnabled(); }
    boolean isRoyalUnderAttack(String playerSymbol) { return royalSafety.isRoyalUnderAttack(playerSymbol); }

    boolean isLegalDestination(int fromRow, int fromColumn, int toRow, int toColumn, String currentPlayer) {
        if (!isPseudoLegalDestination(fromRow, fromColumn, toRow, toColumn, currentPlayer)) return false;
        Piece piece = board.getPiece(fromRow, fromColumn);
        return !royalSafety.isEnabled() || !royalSafety.wouldLeaveRoyalInCheck(piece, toRow, toColumn);
    }

    MoveResult move(int fromRow, int fromColumn, int toRow, int toColumn, String currentPlayer) {
        if (!board.isInsideBoard(fromRow, fromColumn) || !board.isInsideBoard(toRow, toColumn))
            return MoveResult.invalid("Posicao fora do tabuleiro.");
        if (fromRow == toRow && fromColumn == toColumn)
            return MoveResult.invalid("Origem e destino sao iguais.");

        Piece piece = board.getPiece(fromRow, fromColumn);
        if (piece == null) return MoveResult.invalid("Nao ha peca na casa de origem.");
        if (!piece.getPlayer().getColor().equals(currentPlayer))
            return MoveResult.invalid("Essa peca pertence ao adversario.");
        if (chainPiece != null && piece != chainPiece)
            return MoveResult.invalid("Continue capturando com a mesma peca.");

        Piece target = board.getPiece(toRow, toColumn);
        if (royalSafety.isEnabled() && royalSafety.isRoyal(target))
            return MoveResult.invalid("Movimento invalido: o Rei nao pode ser capturado diretamente; vence por xeque-mate.");
        if (royalSafety.isEnabled() && target == null && royalSafety.jumpCapturesRoyal(piece, toRow, toColumn))
            return MoveResult.invalid("Movimento invalido: o Rei nao pode ser capturado diretamente; vence por xeque-mate.");
        if (!isPseudoLegalDestination(fromRow, fromColumn, toRow, toColumn, currentPlayer)) {
            if (target != null && hasJumpCaptureRule(piece))
                return MoveResult.invalid("Destino ocupado: para capturar, salte sobre a peca adversaria e pouse numa casa vazia depois dela.");
            return MoveResult.invalid("Movimento invalido para as regras desta peca.");
        }
        if (royalSafety.isEnabled() && royalSafety.wouldLeaveRoyalInCheck(piece, toRow, toColumn))
            return MoveResult.invalid("Movimento invalido: seu Rei ficaria em xeque.");

        boolean captured = false;
        boolean usedJump = false;
        if (chainPiece != null) {
            if (!pieceRules.canJumpCapture(piece, toRow, toColumn))
                return MoveResult.invalid("Voce deve realizar outro salto de captura.");
            if (!captureJumpedPiece(fromRow, fromColumn, toRow, toColumn))
                return MoveResult.invalid("Nao ha peca adversaria no trajeto do salto.");
            captured = true;
            usedJump = true;
        } else if (target != null) {
            if (!pieceRules.canCaptureAt(piece, toRow, toColumn)
                    || (!pieceRules.canCaptureMoveTo(piece, toRow, toColumn)
                    && !pieceRules.hasScreenCaptureRule(piece, toRow, toColumn)))
                return MoveResult.invalid("Captura invalida nessa posicao.");
            target.capturedPiece();
            captured = true;
        } else if (pieceRules.canJumpCapture(piece, toRow, toColumn)) {
            if (!captureJumpedPiece(fromRow, fromColumn, toRow, toColumn))
                return MoveResult.invalid("Nao ha peca adversaria no trajeto do salto.");
            captured = true;
            usedJump = true;
        } else if (!pieceRules.canMoveTo(piece, toRow, toColumn)) {
            return MoveResult.invalid("Movimento invalido para essa peca.");
        }

        board.removePiece(fromRow, fromColumn);
        board.placePiece(toRow, toColumn, piece);
        pieceRules.promoteIfNeeded(piece);

        if (usedJump && (pieceRules.usesCaptureRule(piece, "JUMP_OVER_CHAIN")
                || pieceRules.usesCaptureRule(piece, "FLYING_KING_CAPTURE_CHAIN"))
                && pieceRules.hasAnyJump(piece)) {
            chainPiece = piece;
            return MoveResult.successful(captured, false);
        }

        chainPiece = null;
        return MoveResult.successful(captured, true);
    }

    boolean hasAnyLegalAction(String playerSymbol) {
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++) {
                Piece piece = board.getPiece(row, column);
                if (piece == null || !piece.getPlayer().getColor().equals(playerSymbol)) continue;
                for (int toRow = 0; toRow < board.getBoardSizeLine(); toRow++)
                    for (int toColumn = 0; toColumn < board.getBoardSizeCol(); toColumn++)
                        if (isLegalDestination(row, column, toRow, toColumn, playerSymbol)) return true;
            }
        return false;
    }

    private boolean isPseudoLegalDestination(int fromRow, int fromColumn, int toRow, int toColumn,
            String currentPlayer) {
        if (!"FIXED".equalsIgnoreCase(placement)
                || !board.isInsideBoard(fromRow, fromColumn) || !board.isInsideBoard(toRow, toColumn)
                || (fromRow == toRow && fromColumn == toColumn)) return false;
        Piece piece = board.getPiece(fromRow, fromColumn);
        if (piece == null || !piece.getPlayer().getColor().equals(currentPlayer)) return false;
        if (chainPiece != null && piece != chainPiece) return false;
        Piece target = board.getPiece(toRow, toColumn);
        if (royalSafety.isEnabled()
                && (royalSafety.isRoyal(target) || royalSafety.jumpCapturesRoyal(piece, toRow, toColumn))) return false;

        if (chainPiece != null) return pieceRules.canJumpCapture(piece, toRow, toColumn);
        if (target != null)
            return pieceRules.canCaptureAt(piece, toRow, toColumn)
                    && (pieceRules.canCaptureMoveTo(piece, toRow, toColumn)
                    || pieceRules.hasScreenCaptureRule(piece, toRow, toColumn));
        return pieceRules.canJumpCapture(piece, toRow, toColumn)
                || pieceRules.canMoveTo(piece, toRow, toColumn);
    }

    private boolean captureJumpedPiece(int fromRow, int fromColumn, int toRow, int toColumn) {
        int stepRow = Integer.compare(toRow - fromRow, 0);
        int stepColumn = Integer.compare(toColumn - fromColumn, 0);
        for (int row = fromRow + stepRow, column = fromColumn + stepColumn;
                row != toRow || column != toColumn; row += stepRow, column += stepColumn) {
            if (board.getPiece(row, column) == null) continue;
            board.removePiece(row, column);
            return true;
        }
        return false;
    }

    private boolean hasJumpCaptureRule(Piece piece) {
        List<String> rules = pieceRules.captureRulesFor(piece);
        return rules.stream().anyMatch(rule -> "JUMP_OVER".equalsIgnoreCase(rule)
                || "JUMP_OVER_CHAIN".equalsIgnoreCase(rule)
                || "FLYING_KING_CAPTURE_CHAIN".equalsIgnoreCase(rule));
    }
}
