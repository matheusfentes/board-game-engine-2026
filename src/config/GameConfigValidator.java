package config;

import java.util.*;

import pieces.PieceFactoryRegistry;
import rules.capture.CaptureRuleRegistry;
import rules.draw.DrawConditionRegistry;
import rules.movement.MovementRuleRegistry;
import rules.win.WinConditionRegistry;

/**
 * Valida restricoes que dependem de mais de um campo da configuracao.
 */
final class GameConfigValidator {
    private final GameConfig config;

    private GameConfigValidator(GameConfig config) {
        this.config = config;
    }

    static void validar(GameConfig config) {
        new GameConfigValidator(config).validarConfiguracao();
    }

    private void validarConfiguracao() {
        GameConfig.required(config.game, "game");
        if (config.board == null) throw GameConfig.invalid("board e obrigatorio");
        config.board.validar();
        if (config.position == null) throw GameConfig.invalid("position e obrigatorio");
        config.position.validar();
        if (config.players == null) throw GameConfig.invalid("players e obrigatorio");
        config.players.validar();

        boolean isFixedLegacy = "Xiangqi".equalsIgnoreCase(config.game) || "Trilha".equalsIgnoreCase(config.game);
        if (isFixedLegacy && (config.pieces == null || config.pieces.isEmpty()))
            throw GameConfig.invalid("pieces deve conter ao menos uma peca para este jogo");

        if (config.pieces != null) {
            for (int i = 0; i < config.pieces.size(); i++) {
                if (config.pieces.get(i) == null) throw GameConfig.invalid("pieces[" + i + "] nao pode ser nulo");
                config.pieces.get(i).validar(i);
            }
        }

        if (config.turn == null) throw GameConfig.invalid("turn e obrigatorio");
        config.turn.validar(config.players);
        if (config.rules == null) throw GameConfig.invalid("rules e obrigatorio");
        config.rules.validar();

        if ("Xiangqi".equalsIgnoreCase(config.game)) {
            validarXiangqi();
        } else if ("Trilha".equalsIgnoreCase(config.game)) {
            validarTrilha();
        } else {
            validarGenericGridGame();
        }
    }

    private void validarXiangqi() {
        if (config.board.rows != 10 || config.board.columns != 9)
            throw GameConfig.invalid("Xiangqi exige board.rows=10 e board.columns=9");
        if (!"ROW_COLUMN".equals(config.position.type) || !Integer.valueOf(0).equals(config.position.indexBase))
            throw GameConfig.invalid("Xiangqi exige position.type=ROW_COLUMN e position.indexBase=0");
        if (config.players.count != 2 || !config.players.symbols.contains("Red")
                || !config.players.symbols.contains("Black"))
            throw GameConfig.invalid("Xiangqi exige exatamente os jogadores Red e Black");

        Set<String> pieceNames = new HashSet<>();
        for (int i = 0; i < config.pieces.size(); i++) {
            GameConfig.PieceConfig piece = config.pieces.get(i);
            String key = piece.name.toLowerCase(Locale.ROOT);
            if (!PieceFactoryRegistry.supports(key))
                throw GameConfig.invalid("pieces[" + i + "].name nao e uma peca Xiangqi suportada: " + piece.name);
            GameConfig.required(piece.symbol, "pieces[" + i + "].symbol");
            GameConfig.required(piece.movementRule, "pieces[" + i + "].movementRule");
            if (!MovementRuleRegistry.supports(piece.movementRule))
                throw GameConfig.invalid("Regra de movimento '" + piece.movementRule + "' nao reconhecida para "
                        + piece.name);
            if (!pieceNames.add(key)) throw GameConfig.invalid("peca duplicada: " + piece.name);
        }
        if (config.initialPosition == null || config.initialPosition.isEmpty())
            throw GameConfig.invalid("Xiangqi exige initialPosition");
        validarInitialPosition();
        config.rules.validarXiangqi();
    }

    private void validarTrilha() {
        if (config.board.rows != 7 || config.board.columns != 7)
            throw GameConfig.invalid("Trilha exige board.rows=7 e board.columns=7");
        if (!"BOARD_NODE".equals(config.position.type))
            throw GameConfig.invalid("Trilha exige position.type=BOARD_NODE");
        if (config.players.count != 2 || !config.players.symbols.equals(List.of("X", "O")))
            throw GameConfig.invalid("Trilha exige dois jogadores, com symbols [\"X\", \"O\"]");
        if (config.pieces.size() != 1)
            throw GameConfig.invalid("Trilha exige uma definicao de peca por jogador");
        GameConfig.PieceConfig piece = config.pieces.get(0);
        if (!"Piece".equalsIgnoreCase(piece.name) || !piece.perPlayer)
            throw GameConfig.invalid("Trilha exige Piece com perPlayer=true");
        if (piece.quantity * config.players.count > 24)
            throw GameConfig.invalid("pieces[0].quantity excede os 24 pontos disponiveis da Trilha");
        if (config.rules.winCondition.quantity > piece.quantity)
            throw GameConfig.invalid("rules.winCondition.quantity nao pode exceder pieces[0].quantity");
        if (config.turn.timeLimitSeconds != 0)
            throw GameConfig.invalid("Trilha nao usa turn.timeLimitSeconds; omita ou use 0");
        if (config.initialPosition != null && !config.initialPosition.isEmpty())
            throw GameConfig.invalid("Trilha inicia sem pecas; remova initialPosition");
        config.rules.validarTrilha();
    }

    private void validarGenericGridGame() {
        if (config.players.count != 2)
            throw GameConfig.invalid("O jogo exige exatamente dois jogadores");
        if (!"ROW_COLUMN".equals(config.position.type))
            throw GameConfig.invalid("O jogo em grade exige position.type=ROW_COLUMN");
        if (!Set.of("EMPTY_POSITION", "DROP", "FIXED").contains(config.rules.placement))
            throw GameConfig.invalid("rules.placement nao suportado: " + config.rules.placement);

        if ("FIXED".equals(config.rules.placement)) {
            if (config.pieces == null || config.pieces.isEmpty())
                throw GameConfig.invalid("placement FIXED exige definicao de pieces");
            if (config.initialPosition == null || config.initialPosition.isEmpty())
                throw GameConfig.invalid("placement FIXED exige initialPosition");
            validarInitialPosition();
        } else if (config.initialPosition != null && !config.initialPosition.isEmpty()) {
            validarInitialPosition();
        }

        if ("CHECKMATE_OR_NO_LEGAL_MOVE".equalsIgnoreCase(config.rules.winCondition.type)
                && (!"FIXED".equals(config.rules.placement)
                        || config.initialPosition == null || config.initialPosition.isEmpty())) {
            throw GameConfig.invalid("CHECKMATE_OR_NO_LEGAL_MOVE exige placement FIXED e initialPosition");
        }

        if (config.pieces != null) {
            for (int i = 0; i < config.pieces.size(); i++) {
                GameConfig.PieceConfig piece = config.pieces.get(i);
                if (piece.movementRule != null && !MovementRuleRegistry.supports(piece.movementRule)) {
                    throw GameConfig.invalid("Regra de movimento '" + piece.movementRule
                            + "' nao suportada em pieces[" + i + "]");
                }
                if (piece.captureMovementRule != null
                        && !MovementRuleRegistry.supports(piece.captureMovementRule)) {
                    throw GameConfig.invalid("Regra de movimento de captura '" + piece.captureMovementRule
                            + "' nao suportada em pieces[" + i + "]");
                }
                if (piece.captureRule != null)
                    validarRuleList(piece.captureRule, "pieces[" + i + "].captureRule");
                if (piece.promotion != null) {
                    GameConfig.required(piece.promotion.symbol, "pieces[" + i + "].promotion.symbol");
                    GameConfig.required(piece.promotion.movementRule, "pieces[" + i + "].promotion.movementRule");
                    if (!MovementRuleRegistry.supports(piece.promotion.movementRule))
                        throw GameConfig.invalid("Regra de movimento de promocao nao suportada: "
                                + piece.promotion.movementRule);
                    if (piece.promotion.captureMovementRule != null
                            && !MovementRuleRegistry.supports(piece.promotion.captureMovementRule))
                        throw GameConfig.invalid("Regra de captura da promocao nao suportada: "
                                + piece.promotion.captureMovementRule);
                    if (piece.promotion.captureRule != null)
                        validarRuleList(piece.promotion.captureRule,
                                "pieces[" + i + "].promotion.captureRule");
                }
            }
        }

        for (String moveRule : config.rules.movementRule) {
            boolean isPlacementMove = Set.of("DROP", "PLACE_ANY_EMPTY")
                    .contains(moveRule.toUpperCase(Locale.ROOT));
            if (!isPlacementMove && !MovementRuleRegistry.supports(moveRule))
                throw GameConfig.invalid("Regra de movimento nao suportada: " + moveRule);
        }

        for (String capRule : config.rules.captureRule) {
            if (!CaptureRuleRegistry.supports(capRule))
                throw GameConfig.invalid("Regra de captura nao suportada: " + capRule);
        }

        if (!WinConditionRegistry.supports(config.rules.winCondition.type))
            throw GameConfig.invalid("Condicao de vitoria nao suportada: " + config.rules.winCondition.type);
        if (Set.of("CONNECT_N", "ALIGNMENT")
                .contains(config.rules.winCondition.type.toUpperCase(Locale.ROOT))) {
            if (config.rules.winCondition.quantity < 2
                    || config.rules.winCondition.quantity > Math.max(config.board.rows, config.board.columns))
                throw GameConfig.invalid("winCondition quantity invalido para o tamanho do tabuleiro");
        }

        if (config.rules.additionalWinCondition != null) {
            config.rules.additionalWinCondition.validar("rules.additionalWinCondition");
            if (!WinConditionRegistry.supports(config.rules.additionalWinCondition.type))
                throw GameConfig.invalid("Condicao adicional de vitoria nao suportada: "
                        + config.rules.additionalWinCondition.type);
        }

        if (!DrawConditionRegistry.supports(config.rules.drawCondition.type))
            throw GameConfig.invalid("Condicao de empate nao suportada: " + config.rules.drawCondition.type);
    }

    private void validarInitialPosition() {
        Set<String> squares = new HashSet<>();
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < config.initialPosition.size(); i++) {
            GameConfig.PlacementConfig placement = config.initialPosition.get(i);
            if (placement == null)
                throw GameConfig.invalid("initialPosition[" + i + "] nao pode ser nulo");
            placement.validar(i, config);
            String square = placement.row + ":" + placement.column;
            if (!squares.add(square))
                throw GameConfig.invalid("posicao inicial duplicada: " + square);
            String key = placement.player.toLowerCase(Locale.ROOT) + ":"
                    + placement.piece.toLowerCase(Locale.ROOT);
            counts.merge(key, 1, Integer::sum);
        }
        if (config.pieces == null) return;
        for (GameConfig.PieceConfig piece : config.pieces) {
            int expected = piece.quantity;
            if (!piece.perPlayer) {
                int total = 0;
                for (String player : config.players.symbols)
                    total += counts.getOrDefault(player.toLowerCase(Locale.ROOT) + ":"
                            + piece.name.toLowerCase(Locale.ROOT), 0);
                if (total != expected)
                    throw GameConfig.invalid("quantidade total de posicoes iniciais de " + piece.name
                            + " deve ser " + expected);
            } else {
                for (String player : config.players.symbols) {
                    int actual = counts.getOrDefault(player.toLowerCase(Locale.ROOT) + ":"
                            + piece.name.toLowerCase(Locale.ROOT), 0);
                    if (actual != expected)
                        throw GameConfig.invalid("quantidade de posicoes iniciais de " + piece.name
                                + " para " + player + " deve ser " + expected);
                }
            }
        }
    }

    private static void validarRuleList(List<String> values, String field) {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < values.size(); i++) {
            String rule = values.get(i);
            GameConfig.required(rule, field + "[" + i + "]");
            if (!CaptureRuleRegistry.supports(rule))
                throw GameConfig.invalid(field + " nao suportada: " + rule);
            if (!seen.add(rule.toUpperCase(Locale.ROOT)))
                throw GameConfig.invalid(field + " contem regra duplicada: " + rule);
        }
    }
}
