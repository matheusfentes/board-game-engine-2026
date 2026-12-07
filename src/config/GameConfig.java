package config;

import java.util.*;

import exception.InvalidConfigurationException;

/**
 * Modelo dos campos JSON da configuracao de uma partida.
 */
public class GameConfig {
    public String game;
    public BoardConfig board;
    public PositionConfig position;
    public PlayersConfig players;
    public List<PieceConfig> pieces;
    public TurnConfig turn;
    public RulesConfig rules;
    public List<PlacementConfig> initialPosition;

    /**
     * Valida os campos comuns e as regras especificas do jogo configurado.
     */
    public void validar() {
        GameConfigValidator.validar(this);
    }

    public static void required(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw invalid(field + " e obrigatorio e nao pode ser vazio");
    }

    public static InvalidConfigurationException invalid(String message) {
        return new InvalidConfigurationException("Configuracao invalida: " + message);
    }

    public static class BoardConfig {
        public static final String SQUARE_GRID = "SQUARE_GRID";
        public static final String MILL_BOARD = "MILL_BOARD";

        public String type;
        public int rows;
        public int columns;

        public void validar() {
            required(type, "board.type");
            if (!Set.of(SQUARE_GRID, MILL_BOARD).contains(type))
                throw invalid("board.type nao suportado: " + type);
            if (rows < 1) throw invalid("board.rows deve ser positivo");
            if (columns < 1) throw invalid("board.columns deve ser positivo");
        }
    }

    public static class PositionConfig {
        public String type;
        public Integer indexBase;

        public void validar() {
            required(type, "position.type");
            if (indexBase != null && indexBase < 0) throw invalid("position.indexBase nao pode ser negativo");
        }
    }

    public static class PlayersConfig {
        public int count;
        public List<String> symbols;

        public void validar() {
            if (count < 2) throw invalid("players.count deve ser no minimo 2");
            if (symbols == null || symbols.size() != count)
                throw invalid("players.symbols deve ter exatamente players.count simbolos");
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < symbols.size(); i++) {
                String symbol = symbols.get(i);
                required(symbol, "players.symbols[" + i + "]");
                if (!seen.add(symbol.toLowerCase(Locale.ROOT))) throw invalid("simbolo de jogador duplicado: " + symbol);
            }
        }
    }

    public static class PieceConfig {
        public String name;
        public String symbol;
        public String movementRule;
        /** Regra de geometria usada apenas para capturar; quando ausente, usa movementRule. */
        public String captureMovementRule;
        /** Regras de captura desta peca; quando ausente, usa rules.captureRule. */
        public List<String> captureRule;
        /** Configuracao opcional para promover ao chegar a linha inicial do adversario. */
        public PromotionConfig promotion;
        public int quantity;
        public boolean perPlayer;

        public void validar(int i) {
            required(name, "pieces[" + i + "].name");
            if (symbol != null && symbol.trim().isEmpty())
                throw invalid("pieces[" + i + "].symbol nao pode ser vazio");
            if (movementRule != null && movementRule.trim().isEmpty())
                throw invalid("pieces[" + i + "].movementRule nao pode ser vazio");
            if (captureMovementRule != null && captureMovementRule.trim().isEmpty())
                throw invalid("pieces[" + i + "].captureMovementRule nao pode ser vazio");
            if (quantity < 1) throw invalid("pieces[" + i + "].quantity deve ser positivo");
        }
    }

    public static class PromotionConfig {
        public String symbol;
        public String movementRule;
        public String captureMovementRule;
        public List<String> captureRule;
    }

    public static class TurnConfig {
        public String firstPlayer;
        public String order;
        public int timeLimitSeconds;

        public void validar(PlayersConfig players) {
            required(firstPlayer, "turn.firstPlayer");
            required(order, "turn.order");
            if (!players.symbols.contains(firstPlayer)) throw invalid("turn.firstPlayer deve existir em players.symbols");
            if (!"ALTERNATING".equals(order)) throw invalid("turn.order nao suportado: " + order);
            if (timeLimitSeconds < 0) throw invalid("turn.timeLimitSeconds nao pode ser negativo");
        }
    }

    public static class RulesConfig {
        public String placement;
        public List<String> movementRule;
        public List<String> captureRule;
        public WinConditionConfig winCondition, additionalWinCondition;
        public DrawConditionConfig drawCondition;

        public void validar() {
            required(placement, "rules.placement");
            if (movementRule == null || movementRule.isEmpty()) throw invalid("rules.movementRule deve conter regras");
            if (captureRule == null || captureRule.isEmpty()) throw invalid("rules.captureRule deve conter regras");
            if (winCondition == null) throw invalid("rules.winCondition e obrigatorio");
            winCondition.validar("rules.winCondition");
            if (drawCondition == null) throw invalid("rules.drawCondition e obrigatorio");
            drawCondition.validar();
        }

        public void validarXiangqi() {
            if (!"FIXED".equals(placement)) throw invalid("Xiangqi exige rules.placement=FIXED");
            validateList(movementRule, Set.of("PATH_MUST_BE_CLEAR", "GENERAL_MUST_STAY_SAFE"), "rules.movementRule");
            validateList(captureRule, Set.of("OPPONENT_ONLY", "CANNON_REQUIRES_ONE_SCREEN"), "rules.captureRule");
            if (!captureRule.contains("OPPONENT_ONLY")) throw invalid("Xiangqi exige rules.captureRule OPPONENT_ONLY");
            if (!"CHECKMATE_OR_NO_LEGAL_MOVE".equals(winCondition.type))
                throw invalid("rules.winCondition.type Xiangqi nao suportado: " + winCondition.type);
            if (!"ONLY_DEFENSIVE_PIECES_REMAIN".equals(drawCondition.type))
                throw invalid("rules.drawCondition.type Xiangqi nao suportado: " + drawCondition.type);
        }

        public void validarTrilha() {
            if (!"EMPTY_POSITION".equals(placement)) throw invalid("Trilha exige rules.placement=EMPTY_POSITION");
            validateList(movementRule, Set.of("ADJACENT", "FLY_WITH_3_PIECES"), "rules.movementRule");
            validateList(captureRule, Set.of("AFTER_MILL", "PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS"), "rules.captureRule");
            if (!movementRule.contains("ADJACENT")) throw invalid("Trilha exige rules.movementRule ADJACENT");
            if (!captureRule.contains("AFTER_MILL")) throw invalid("Trilha exige rules.captureRule AFTER_MILL");
            if (!"OPPONENT_HAS_LESS_THAN".equals(winCondition.type) || winCondition.quantity < 1)
                throw invalid("Trilha exige OPPONENT_HAS_LESS_THAN com quantity positivo");
            if (additionalWinCondition == null) throw invalid("Trilha exige additionalWinCondition");
            additionalWinCondition.validar("rules.additionalWinCondition");
            if (!"OPPONENT_HAS_NO_LEGAL_MOVE".equals(additionalWinCondition.type))
                throw invalid("Trilha exige additionalWinCondition OPPONENT_HAS_NO_LEGAL_MOVE");
            if (!("NO_CAPTURE_FOR_TURNS_WITH_3_PIECES".equals(drawCondition.type)
                    || "NO_CAPTURE_FOR_TURNS_AT_THRESHOLD".equals(drawCondition.type)) || drawCondition.turns < 1)
                throw invalid("Trilha exige condicao de empate por turnos sem captura com turns positivo");
        }

        private static void validateList(List<String> values, Set<String> supported, String field) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < values.size(); i++) {
                required(values.get(i), field + "[" + i + "]");
                if (!supported.contains(values.get(i))) throw invalid(field + " nao suportada: " + values.get(i));
                if (!seen.add(values.get(i))) throw invalid(field + " contem regra duplicada: " + values.get(i));
            }
        }

    }

    public static class WinConditionConfig {
        public String type;
        public int quantity;

        public void validar(String field) {
            required(type, field + ".type");
            if (quantity < 0) throw invalid(field + ".quantity nao pode ser negativo");
        }
    }

    public static class DrawConditionConfig {
        public String type;
        public int turns;

        public void validar() {
            required(type, "rules.drawCondition.type");
            if (turns < 0) throw invalid("rules.drawCondition.turns nao pode ser negativo");
            if ("NO_CAPTURE_FOR_TURNS_AT_THRESHOLD".equalsIgnoreCase(type) && turns == 0)
                throw invalid("rules.drawCondition.turns deve ser positivo para NO_CAPTURE_FOR_TURNS_AT_THRESHOLD");
        }
    }

    public static class PlacementConfig {
        public String player;
        public String piece;
        public int row;
        public int column;

        public void validar(int i, GameConfig c) {
            required(player, "initialPosition[" + i + "].player");
            required(piece, "initialPosition[" + i + "].piece");
            if (!c.players.symbols.contains(player)) throw invalid("initialPosition[" + i + "].player nao existe: " + player);
            if (c.pieces != null && c.pieces.stream().noneMatch(p -> p.name.equalsIgnoreCase(piece)))
                throw invalid("initialPosition[" + i + "].piece nao existe: " + piece);
            if (row < 0 || row >= c.board.rows || column < 0 || column >= c.board.columns)
                throw invalid("initialPosition[" + i + "] fora do tabuleiro");
        }
    }
}
