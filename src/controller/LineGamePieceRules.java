package controller;

import config.GameConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import pieces.Piece;
import rules.capture.CaptureRuleRegistry;
import rules.movement.MovementRuleRegistry;
import table.Board;
import table.Player;

/**
 * Resolve e aplica os perfis de movimento, captura e promocao das pecas do LineGame.
 */
final class LineGamePieceRules {
    private static final class PieceProfile {
        private final String symbol;
        private String movementRule;
        private String captureMovementRule;
        private List<String> captureRules;
        private GameConfig.PromotionConfig promotion;

        private PieceProfile(String symbol, String movementRule, String captureMovementRule,
                List<String> captureRules, GameConfig.PromotionConfig promotion) {
            this.symbol = symbol;
            this.movementRule = movementRule;
            this.captureMovementRule = captureMovementRule;
            this.captureRules = captureRules;
            this.promotion = promotion;
        }
    }

    private final GameConfig config;
    private final Board board;
    private final Map<String, GameConfig.PieceConfig> definitions =
            new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<Piece, PieceProfile> profiles = new HashMap<>();

    LineGamePieceRules(GameConfig config, Board board) {
        this.config = config;
        this.board = board;
        if (config.pieces != null)
            for (GameConfig.PieceConfig definition : config.pieces)
                definitions.putIfAbsent(definition.name, definition);
    }

    Piece createInitialPiece(GameConfig.PlacementConfig placement, Player owner) {
        PieceProfile profile = resolveProfile(placement.piece, owner.getColor());
        Piece piece = new Piece(profile.symbol, owner, placement.row, placement.column, profile.movementRule);
        profiles.put(piece, profile);
        return piece;
    }

    List<String> captureRulesFor(Piece piece) {
        PieceProfile profile = profiles.get(piece);
        return profile == null || profile.captureRules == null
                ? config.rules.captureRule : profile.captureRules;
    }

    boolean usesCaptureRule(Piece piece, String rule) {
        return captureRulesFor(piece).stream().anyMatch(rule::equalsIgnoreCase);
    }

    boolean canJumpCapture(Piece attacker, int row, int column) {
        for (String rule : captureRulesFor(attacker))
            if (("JUMP_OVER".equalsIgnoreCase(rule) || "JUMP_OVER_CHAIN".equalsIgnoreCase(rule)
                    || "FLYING_KING_CAPTURE_CHAIN".equalsIgnoreCase(rule))
                    && CaptureRuleRegistry.allows(rule, attacker, row, column, board)) return true;
        return false;
    }

    boolean hasAnyJump(Piece piece) {
        for (int row = 0; row < board.getBoardSizeLine(); row++)
            for (int column = 0; column < board.getBoardSizeCol(); column++)
                if (canJumpCapture(piece, row, column)) return true;
        return false;
    }

    boolean canMoveTo(Piece piece, int row, int column) {
        PieceProfile profile = profiles.get(piece);
        String movementRule = profile == null ? null : profile.movementRule;
        List<String> rules = movementRule == null ? config.rules.movementRule : List.of(movementRule);
        for (String rule : rules)
            if (MovementRuleRegistry.allows(rule, piece, row, column, board)) return true;
        return false;
    }

    boolean canCaptureMoveTo(Piece piece, int row, int column) {
        PieceProfile profile = profiles.get(piece);
        String captureMovementRule = profile == null ? null : profile.captureMovementRule;
        return captureMovementRule == null
                ? canMoveTo(piece, row, column)
                : MovementRuleRegistry.allows(captureMovementRule, piece, row, column, board);
    }

    void promoteIfNeeded(Piece piece) {
        PieceProfile profile = profiles.get(piece);
        if (profile == null || profile.promotion == null) return;
        GameConfig.PromotionConfig promotion = profile.promotion;
        int promotionRow = piece.getPlayer().getPlayerCode() == 1
                ? board.getBoardSizeLine() - 1 : 0;
        if (piece.getCoordinateX() != promotionRow) return;

        piece.promote(promotion.symbol, promotion.movementRule);
        profile.movementRule = promotion.movementRule;
        profile.captureMovementRule = promotion.captureMovementRule;
        profile.captureRules = promotion.captureRule;
        profile.promotion = null;
    }

    boolean canCaptureAt(Piece attacker, int row, int column) {
        for (String rule : captureRulesFor(attacker)) {
            if ("JUMP_OVER".equalsIgnoreCase(rule) || "JUMP_OVER_CHAIN".equalsIgnoreCase(rule)
                    || "FLYING_KING_CAPTURE_CHAIN".equalsIgnoreCase(rule)) continue;
            if (CaptureRuleRegistry.allows(rule, attacker, row, column, board)) return true;
        }
        return false;
    }

    boolean hasScreenCaptureRule(Piece attacker, int row, int column) {
        PieceProfile profile = profiles.get(attacker);
        String movementRule = profile == null ? null : profile.movementRule;
        boolean movesOrthogonally = "ORTHOGONAL".equalsIgnoreCase(movementRule)
                || (movementRule == null && config.rules.movementRule.stream()
                .anyMatch(rule -> "ORTHOGONAL".equalsIgnoreCase(rule)));
        return movesOrthogonally && usesCaptureRule(attacker, "CANNON_REQUIRES_ONE_SCREEN")
                && CaptureRuleRegistry.allows("CANNON_REQUIRES_ONE_SCREEN", attacker, row, column, board);
    }

    private PieceProfile resolveProfile(String pieceName, String playerSymbol) {
        GameConfig.PieceConfig definition = definitions.get(pieceName);
        String symbol = definition != null && definition.symbol != null && !definition.symbol.isBlank()
                ? definition.symbol : playerSymbol;
        String movementRule = definition != null && definition.movementRule != null
                ? definition.movementRule : config.rules.movementRule.get(0);
        return new PieceProfile(symbol, movementRule,
                definition == null ? null : definition.captureMovementRule,
                definition == null ? null : definition.captureRule,
                definition == null ? null : definition.promotion);
    }
}
