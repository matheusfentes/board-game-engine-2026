package config;

import java.util.*;

import pieces.PieceFactoryRegistry;
import rules.capture.CaptureRuleRegistry;
import rules.draw.DrawConditionRegistry;
import rules.movement.MovementRuleRegistry;
import rules.win.WinConditionRegistry;
import exception.InvalidConfigurationException;

/**
 * Modelo dos campos JSON e validador das configuracoes aceitas.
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
        required(game, "game");
        if (board == null) throw invalid("board e obrigatorio");
        board.validar();
        if (position == null) throw invalid("position e obrigatorio");
        position.validar();
        if (players == null) throw invalid("players e obrigatorio");
        players.validar();

        boolean isFixedLegacy = "Xiangqi".equalsIgnoreCase(game) || "Trilha".equalsIgnoreCase(game);
        if (isFixedLegacy && (pieces == null || pieces.isEmpty()))
            throw invalid("pieces deve conter ao menos uma peca para este jogo");

        if (pieces != null) {
            for (int i = 0; i < pieces.size(); i++) {
                if (pieces.get(i) == null) throw invalid("pieces[" + i + "] nao pode ser nulo");
                pieces.get(i).validar(i);
            }
        }

        if (turn == null) throw invalid("turn e obrigatorio");
        turn.validar(players);
        if (rules == null) throw invalid("rules e obrigatorio");
        rules.validar();

        if ("Xiangqi".equalsIgnoreCase(game)) {
            validarXiangqi();
        } else if ("Trilha".equalsIgnoreCase(game)) {
            validarTrilha();
        } else {
            validarGenericGridGame();
        }
    }

    /**
     * Valida dimensoes, participantes, pecas, posicoes e regras do Xiangqi.
     */
    private void validarXiangqi() {
        if (board.rows != 10 || board.columns != 9) throw invalid("Xiangqi exige board.rows=10 e board.columns=9");
        if (!"ROW_COLUMN".equals(position.type) || !Integer.valueOf(0).equals(position.indexBase))
            throw invalid("Xiangqi exige position.type=ROW_COLUMN e position.indexBase=0");
        if (players.count != 2 || !players.symbols.contains("Red") || !players.symbols.contains("Black"))
            throw invalid("Xiangqi exige exatamente os jogadores Red e Black");

        Set<String> pieceNames = new HashSet<>();
        for (int i = 0; i < pieces.size(); i++) {
            PieceConfig piece = pieces.get(i);
            String key = piece.name.toLowerCase(Locale.ROOT);
            if (!PieceFactoryRegistry.supports(key))
                throw invalid("pieces[" + i + "].name nao e uma peca Xiangqi suportada: " + piece.name);
            required(piece.symbol, "pieces[" + i + "].symbol");
            required(piece.movementRule, "pieces[" + i + "].movementRule");
            if (!MovementRuleRegistry.supports(piece.movementRule))
                throw invalid("Regra de movimento '" + piece.movementRule + "' nao reconhecida para " + piece.name);
            if (!pieceNames.add(key)) throw invalid("peca duplicada: " + piece.name);
        }
        if (initialPosition == null || initialPosition.isEmpty()) throw invalid("Xiangqi exige initialPosition");
        validarInitialPosition();
        rules.validarXiangqi();
    }

    /**
     * Valida dimensoes, participantes, fases e regras da Trilha.
     */
    private void validarTrilha() {
        if (board.rows != 7 || board.columns != 7) throw invalid("Trilha exige board.rows=7 e board.columns=7");
        if (!"BOARD_NODE".equals(position.type)) throw invalid("Trilha exige position.type=BOARD_NODE");
        if (players.count != 2 || !players.symbols.equals(List.of("X", "O")))
            throw invalid("Trilha exige dois jogadores, com symbols [\"X\", \"O\"]");
        if (pieces.size() != 1) throw invalid("Trilha exige uma definicao de peca por jogador");
        PieceConfig piece = pieces.get(0);
        if (!"Piece".equalsIgnoreCase(piece.name) || !piece.perPlayer)
            throw invalid("Trilha exige Piece com perPlayer=true");
        if (piece.quantity * players.count > 24)
            throw invalid("pieces[0].quantity excede os 24 pontos disponiveis da Trilha");
        if (rules.winCondition.quantity > piece.quantity)
            throw invalid("rules.winCondition.quantity nao pode exceder pieces[0].quantity");
        if (turn.timeLimitSeconds != 0) throw invalid("Trilha nao usa turn.timeLimitSeconds; omita ou use 0");
        if (initialPosition != null && !initialPosition.isEmpty())
            throw invalid("Trilha inicia sem pecas; remova initialPosition");
        rules.validarTrilha();
    }

    /**
     * Valida qualquer jogo em grade usando os registros polimorficos de regras.
     */
    private void validarGenericGridGame() {
        if (players.count != 2) throw invalid("O jogo exige exatamente dois jogadores");
        if (!"ROW_COLUMN".equals(position.type)) throw invalid("O jogo em grade exige position.type=ROW_COLUMN");
        if (!Set.of("EMPTY_POSITION", "DROP", "FIXED").contains(rules.placement))
            throw invalid("rules.placement nao suportado: " + rules.placement);

        if ("FIXED".equals(rules.placement)) {
            if (pieces == null || pieces.isEmpty())
                throw invalid("placement FIXED exige definicao de pieces");
            if (initialPosition == null || initialPosition.isEmpty())
                throw invalid("placement FIXED exige initialPosition");
            validarInitialPosition();
        } else if (initialPosition != null && !initialPosition.isEmpty()) {
            validarInitialPosition();
        }

        if ("CHECKMATE_OR_NO_LEGAL_MOVE".equalsIgnoreCase(rules.winCondition.type)
                && (!"FIXED".equals(rules.placement) || initialPosition == null || initialPosition.isEmpty())) {
            throw invalid("CHECKMATE_OR_NO_LEGAL_MOVE exige placement FIXED e initialPosition");
        }

        if (pieces != null) {
            for (int i = 0; i < pieces.size(); i++) {
                PieceConfig piece = pieces.get(i);
                if (piece.movementRule != null && !MovementRuleRegistry.supports(piece.movementRule)) {
                    throw invalid("Regra de movimento '" + piece.movementRule + "' nao suportada em pieces[" + i + "]");
                }
                if (piece.captureMovementRule != null && !MovementRuleRegistry.supports(piece.captureMovementRule)) {
                    throw invalid("Regra de movimento de captura '" + piece.captureMovementRule + "' nao suportada em pieces[" + i + "]");
                }
                if (piece.captureRule != null) {
                    RulesConfig.validateRuleList(piece.captureRule, "pieces[" + i + "].captureRule");
                }
                if (piece.promotion != null) {
                    required(piece.promotion.symbol, "pieces[" + i + "].promotion.symbol");
                    required(piece.promotion.movementRule, "pieces[" + i + "].promotion.movementRule");
                    if (!MovementRuleRegistry.supports(piece.promotion.movementRule))
                        throw invalid("Regra de movimento de promocao nao suportada: " + piece.promotion.movementRule);
                    if (piece.promotion.captureMovementRule != null
                            && !MovementRuleRegistry.supports(piece.promotion.captureMovementRule))
                        throw invalid("Regra de captura da promocao nao suportada: " + piece.promotion.captureMovementRule);
                    if (piece.promotion.captureRule != null)
                        RulesConfig.validateRuleList(piece.promotion.captureRule, "pieces[" + i + "].promotion.captureRule");
                }
            }
        }

        for (String moveRule : rules.movementRule) {
            boolean isPlacementMove = Set.of("DROP", "PLACE_ANY_EMPTY").contains(moveRule.toUpperCase(Locale.ROOT));
            if (!isPlacementMove && !MovementRuleRegistry.supports(moveRule)) {
                throw invalid("Regra de movimento nao suportada: " + moveRule);
            }
        }

        for (String capRule : rules.captureRule) {
            if (!CaptureRuleRegistry.supports(capRule)) {
                throw invalid("Regra de captura nao suportada: " + capRule);
            }
        }

        if (!WinConditionRegistry.supports(rules.winCondition.type)) {
            throw invalid("Condicao de vitoria nao suportada: " + rules.winCondition.type);
        }
        if (Set.of("CONNECT_N", "ALIGNMENT").contains(rules.winCondition.type.toUpperCase(Locale.ROOT))) {
            if (rules.winCondition.quantity < 2 || rules.winCondition.quantity > Math.max(board.rows, board.columns)) {
                throw invalid("winCondition quantity invalido para o tamanho do tabuleiro");
            }
        }

        if (rules.additionalWinCondition != null) {
            rules.additionalWinCondition.validar("rules.additionalWinCondition");
            if (!WinConditionRegistry.supports(rules.additionalWinCondition.type)) {
                throw invalid("Condicao adicional de vitoria nao suportada: " + rules.additionalWinCondition.type);
            }
        }

        if (!DrawConditionRegistry.supports(rules.drawCondition.type)) {
            throw invalid("Condicao de empate nao suportada: " + rules.drawCondition.type);
        }
        if (turn.timeLimitSeconds < 0) throw invalid("turn.timeLimitSeconds nao pode ser negativo");
    }

    /**
     * Confere posicoes iniciais unicas e quantidades de pecas esperadas.
     */
    private void validarInitialPosition() {
        Set<String> squares = new HashSet<>();
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < initialPosition.size(); i++) {
            PlacementConfig p = initialPosition.get(i);
            if (p == null) throw invalid("initialPosition[" + i + "] nao pode ser nulo");
            p.validar(i, this);
            String square = p.row + ":" + p.column;
            if (!squares.add(square)) throw invalid("posicao inicial duplicada: " + square);
            String key = p.player.toLowerCase(Locale.ROOT) + ":" + p.piece.toLowerCase(Locale.ROOT);
            counts.merge(key, 1, Integer::sum);
        }
        if (pieces != null) {
            for (PieceConfig p : pieces) {
                int expected = p.quantity;
                if (!p.perPlayer) {
                    int total = 0;
                    for (String player : players.symbols)
                        total += counts.getOrDefault(player.toLowerCase(Locale.ROOT) + ":" + p.name.toLowerCase(Locale.ROOT), 0);
                    if (total != expected)
                        throw invalid("quantidade total de posicoes iniciais de " + p.name + " deve ser " + expected);
                } else {
                    for (String player : players.symbols) {
                        int actual = counts.getOrDefault(player.toLowerCase(Locale.ROOT) + ":" + p.name.toLowerCase(Locale.ROOT), 0);
                        if (actual != expected)
                            throw invalid("quantidade de posicoes iniciais de " + p.name + " para " + player + " deve ser " + expected);
                    }
                }
            }
        }
    }

    public static void required(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw invalid(field + " e obrigatorio e nao pode ser vazio");
    }

    public static InvalidConfigurationException invalid(String message) {
        return new InvalidConfigurationException("Configuracao invalida: " + message);
    }

    public static class BoardConfig {
        public int rows;
        public int columns;

        public void validar() {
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

        private static void validateRuleList(List<String> values, String field) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < values.size(); i++) {
                String rule = values.get(i);
                required(rule, field + "[" + i + "]");
                if (!CaptureRuleRegistry.supports(rule)) throw invalid(field + " nao suportada: " + rule);
                if (!seen.add(rule.toUpperCase(Locale.ROOT))) throw invalid(field + " contem regra duplicada: " + rule);
            }
        }
    }

    public static class WinConditionConfig {
        public String type;
        public int quantity;

        public void validar(String field) {
            required(type, field + ".type");
        }
    }

    public static class DrawConditionConfig {
        public String type;
        public int turns;

        public void validar() {
            required(type, "rules.drawCondition.type");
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
