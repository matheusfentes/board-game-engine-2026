package config;

import java.util.*;
import rules.MovementRuleRegistry;
import pieces.PieceFactoryRegistry;

/**
 * Modelo dos campos JSON e validador das configurações aceitas.
 */
public class GameConfig {
    /**
     * Identificador ou opção declarada no JSON.
     */
    public String game;
    /**
     * Dados correspondentes a este campo da configuração JSON.
     */
    public BoardConfig board;
    /**
     * Dados correspondentes a este campo da configuração JSON.
     */
    public PositionConfig position;
    /**
     * Dados correspondentes a este campo da configuração JSON.
     */
    public PlayersConfig players;
    /**
     * Dados correspondentes a este campo da configuração JSON.
     */
    public List<PieceConfig> pieces;
    /**
     * Participante inicial, ordem de alternancia e limite de tempo configurados.
     */
    public TurnConfig turn;
    /**
     * Dados correspondentes a este campo da configuração JSON.
     */
    public RulesConfig rules;
    /**
     * Dados correspondentes a este campo da configuração JSON.
     */
    public List<PlacementConfig> initialPosition;

    /**
     * Valida os campos comuns e as regras especificas do jogo configurado.
     */
    public void validar() {
        required(game, "game");
        if (board == null) throw invalid("board é obrigatório");
        board.validar();
        if (position == null) throw invalid("position é obrigatório");
        position.validar();
        if (players == null) throw invalid("players é obrigatório");
        players.validar();
        if (!"LineGame".equalsIgnoreCase(game) && (pieces == null || pieces.isEmpty()))
            throw invalid("pieces deve conter ao menos uma peça para este jogo");
        if (pieces != null) for (int i = 0; i < pieces.size(); i++) {
            if (pieces.get(i) == null) throw invalid("pieces[" + i + "] não pode ser nulo");
            pieces.get(i).validar(i);
        }
        if (turn == null) throw invalid("turn é obrigatório");
        turn.validar(players);
        if (rules == null) throw invalid("rules é obrigatório");
        rules.validar();

        if ("Xiangqi".equalsIgnoreCase(game)) validarXiangqi();
        else if ("Trilha".equalsIgnoreCase(game)) validarTrilha();
        else if ("LineGame".equalsIgnoreCase(game)) validarLineGame();
        else throw invalid("game não suportado: " + game);
    }

    /**
     * Valida dimensões, participantes, peças, posições e regras do Xiangqi.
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
            if (!PieceFactoryRegistry.supports(key)) throw invalid("pieces[" + i + "].name não é uma peça Xiangqi suportada: " + piece.name);
            required(piece.symbol, "pieces[" + i + "].symbol");
            required(piece.movementRule, "pieces[" + i + "].movementRule");
            if (!MovementRuleRegistry.supports(piece.movementRule))
                throw invalid("Regra de movimento '" + piece.movementRule + "' não reconhecida para " + piece.name);
            if (!pieceNames.add(key)) throw invalid("peça duplicada: " + piece.name);
        }
        if (initialPosition == null || initialPosition.isEmpty()) throw invalid("Xiangqi exige initialPosition");
        validarInitialPosition();
        rules.validarXiangqi();
    }

    /**
     * Valida dimensões, participantes, fases e regras da Trilha.
     */
    private void validarTrilha() {
        if (board.rows != 7 || board.columns != 7) throw invalid("Trilha exige board.rows=7 e board.columns=7");
        if (!"BOARD_NODE".equals(position.type)) throw invalid("Trilha exige position.type=BOARD_NODE");
        if (players.count != 2 || !players.symbols.equals(List.of("X", "O")))
            throw invalid("Trilha exige dois jogadores, com symbols [\"X\", \"O\"]");
        if (pieces.size() != 1) throw invalid("Trilha exige uma definição de peça por jogador");
        PieceConfig piece = pieces.get(0);
        if (!"Piece".equalsIgnoreCase(piece.name) || !piece.perPlayer)
            throw invalid("Trilha exige Piece com perPlayer=true");
        if (piece.quantity * players.count > 24) throw invalid("pieces[0].quantity excede os 24 pontos disponíveis da Trilha");
        if (rules.winCondition.quantity > piece.quantity)
            throw invalid("rules.winCondition.quantity não pode exceder pieces[0].quantity");
        if (turn.timeLimitSeconds != 0) throw invalid("Trilha não usa turn.timeLimitSeconds; omita ou use 0");
        if (initialPosition != null && !initialPosition.isEmpty()) throw invalid("Trilha inicia sem peças; remova initialPosition");
        rules.validarTrilha();
    }

    /**
     * Valida dimensões, colocacao e condições de fim de um jogo de alinhamento.
     */
    private void validarLineGame() {
        if (players.count != 2) throw invalid("LineGame exige exatamente dois jogadores");
        if (!"ROW_COLUMN".equals(position.type)) throw invalid("LineGame exige position.type=ROW_COLUMN");
        if (initialPosition != null && !initialPosition.isEmpty()) throw invalid("LineGame não aceita initialPosition");
        if (!Set.of("EMPTY_POSITION", "DROP").contains(rules.placement)) throw invalid("rules.placement não suportado: " + rules.placement);
        String move = rules.placement.equals("DROP") ? "DROP" : "PLACE_ANY_EMPTY";
        if (!rules.movementRule.equals(List.of(move))) throw invalid("rules.movementRule deve conter " + move);
        if (!rules.captureRule.equals(List.of("NONE"))) throw invalid("rules.captureRule deve conter NONE");
        if (!"CONNECT_N".equals(rules.winCondition.type) || rules.winCondition.quantity < 2
                || rules.winCondition.quantity > Math.max(board.rows, board.columns)) throw invalid("winCondition deve ser CONNECT_N com quantity válido");
        if (!"BOARD_FULL".equals(rules.drawCondition.type)) throw invalid("drawCondition deve ser BOARD_FULL");
        if (turn.timeLimitSeconds != 0) throw invalid("LineGame não utiliza limite de tempo");
    }

    /**
     * Confere posições iniciais unicas e quantidades de peças esperadas.
     */
    private void validarInitialPosition() {
        Set<String> squares = new HashSet<>();
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < initialPosition.size(); i++) {
            PlacementConfig p = initialPosition.get(i);
            if (p == null) throw invalid("initialPosition[" + i + "] não pode ser nulo");
            p.validar(i, this);
            String square = p.row + ":" + p.column;
            if (!squares.add(square)) throw invalid("posição inicial duplicada: " + square);
            String key = p.player.toLowerCase(Locale.ROOT) + ":" + p.piece.toLowerCase(Locale.ROOT);
            counts.merge(key, 1, Integer::sum);
        }
      for (PieceConfig p : pieces) {
            int expected = p.quantity;
          if (!p.perPlayer) {
                int total = 0;
                for (String player : players.symbols)
                    total += counts.getOrDefault(player.toLowerCase(Locale.ROOT) + ":" + p.name.toLowerCase(Locale.ROOT), 0);
                if (total != expected) throw invalid("quantidade total de posições iniciais de " + p.name + " deve ser " + expected);
            } else for (String player : players.symbols) {
                int actual = counts.getOrDefault(player.toLowerCase(Locale.ROOT) + ":" + p.name.toLowerCase(Locale.ROOT), 0);
                if (actual != expected) throw invalid("quantidade de posições iniciais de " + p.name + " para " + player + " deve ser " + expected);
            }
        }
    }

    /**
     * Rejeita um campo textual nulo ou vazio e informa seu nome.
     */
    public static void required(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw invalid(field + " é obrigatório e não pode ser vazio");
    }
    /**
     * Cria a excecao usada para comunicar uma configuração inválida.
     */
    public static IllegalArgumentException invalid(String message) { return new IllegalArgumentException("Configuração inválida: " + message); }

    /**
     * Dimensoes retangulares declaradas para o tabuleiro.
     */
    public static class BoardConfig {
        /**
         * Quantidade configurada de linhas ou colunas do tabuleiro.
         */
        public int rows;
        /**
         * Quantidade configurada de linhas ou colunas do tabuleiro.
         */
        public int columns;
        /**
         * Valida os campos comuns e as regras especificas do jogo configurado.
         */
        public void validar() {
            if (rows < 1) throw invalid("board.rows deve ser positivo");
            if (columns < 1) throw invalid("board.columns deve ser positivo");
        }
    }
    /**
     * Tipo de coordenada e base de índice adotados pelo jogo.
     */
    public static class PositionConfig {
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String type;
        /**
         * Valor numérico definido para esta opção.
         */
        public Integer indexBase;
        /**
         * Valida os campos comuns e as regras especificas do jogo configurado.
         */
        public void validar() {
            required(type, "position.type");
            if (indexBase != null && indexBase < 0) throw invalid("position.indexBase não pode ser negativo");
        }
    }
    /**
     * Quantidade e simbolos dos participantes da partida.
     */
    public static class PlayersConfig {
        /**
         * Valor numérico definido para esta opção.
         */
        public int count;
        /**
         * Simbolos dos participantes na mesma ordem declarada em {@code count}.
         */
        public List<String> symbols;
        /**
         * Valida os campos comuns e as regras especificas do jogo configurado.
         */
        public void validar() {
            if (count < 2) throw invalid("players.count deve ser no mínimo 2");
            if (symbols == null || symbols.size() != count) throw invalid("players.symbols deve ter exatamente players.count símbolos");
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < symbols.size(); i++) {
                String symbol = symbols.get(i);
                required(symbol, "players.symbols[" + i + "]");
                if (!seen.add(symbol.toLowerCase(Locale.ROOT))) throw invalid("símbolo de jogador duplicado: " + symbol);
            }
        }
    }
    /**
     * Tipo, símbolo, quantidade e movimento declarados para uma peça.
     */
    public static class PieceConfig {
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String name;
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String symbol;
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String movementRule;
        /**
         * Valor numérico definido para esta opção.
         */
        public int quantity;
        /**
         * Indica se {@code quantity} vale para cada jogador ou para a partida toda.
         */
        public boolean perPlayer;
        /**
         * Valida os campos comuns e as regras especificas do jogo configurado.
         */
        public void validar(int i) {
            required(name, "pieces[" + i + "].name");
            if (symbol != null && symbol.trim().isEmpty()) throw invalid("pieces[" + i + "].symbol não pode ser vazio");
            if (movementRule != null && movementRule.trim().isEmpty()) throw invalid("pieces[" + i + "].movementRule não pode ser vazio");
            if (quantity < 1) throw invalid("pieces[" + i + "].quantity deve ser positivo");
        }
    }
    /**
     * Participante inicial, ordem e limite de tempo dos turnos.
     */
    public static class TurnConfig {
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String firstPlayer;
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String order;
        /**
         * Valor numérico definido para esta opção.
         */
        public int timeLimitSeconds;
        /**
         * Valida os campos comuns e as regras especificas do jogo configurado.
         */
        public void validar(PlayersConfig players) {
            required(firstPlayer, "turn.firstPlayer");
            required(order, "turn.order");
            if (!players.symbols.contains(firstPlayer)) throw invalid("turn.firstPlayer deve existir em players.symbols");
            if (!"ALTERNATING".equals(order)) throw invalid("turn.order não suportado: " + order);
            if (timeLimitSeconds < 0) throw invalid("turn.timeLimitSeconds não pode ser negativo");
        }
    }
    /**
     * Regras de colocacao, movimento, captura, vitória e empate.
     */
    public static class RulesConfig {
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String placement;
        /**
         * Identificador ou opção declarada no JSON.
         */
        public List<String> movementRule;
        /**
         * Dados correspondentes a este campo da configuração JSON.
         */
        public List<String> captureRule;
        /**
         * Dados correspondentes a este campo da configuração JSON.
         */
        public WinConditionConfig winCondition, additionalWinCondition;
        /**
         * Dados correspondentes a este campo da configuração JSON.
         */
        public DrawConditionConfig drawCondition;
        /**
         * Valida os campos comuns e as regras especificas do jogo configurado.
         */
        public void validar() {
            required(placement, "rules.placement");
            if (movementRule == null || movementRule.isEmpty()) throw invalid("rules.movementRule deve conter regras");
            if (captureRule == null || captureRule.isEmpty()) throw invalid("rules.captureRule deve conter regras");
            if (winCondition == null) throw invalid("rules.winCondition é obrigatório");
            winCondition.validar("rules.winCondition");
            if (drawCondition == null) throw invalid("rules.drawCondition é obrigatório");
            drawCondition.validar();
        }
        /**
         * Valida dimensões, participantes, peças, posições e regras do Xiangqi.
         */
        public void validarXiangqi() {
            if (!"FIXED".equals(placement)) throw invalid("Xiangqi exige rules.placement=FIXED");
            validateList(movementRule, Set.of("PATH_MUST_BE_CLEAR", "GENERAL_MUST_STAY_SAFE"), "rules.movementRule");
            validateList(captureRule, Set.of("OPPONENT_ONLY", "CANNON_REQUIRES_ONE_SCREEN"), "rules.captureRule");
            if (!captureRule.contains("OPPONENT_ONLY")) throw invalid("Xiangqi exige rules.captureRule OPPONENT_ONLY");
            if (!"CHECKMATE_OR_NO_LEGAL_MOVE".equals(winCondition.type)) throw invalid("rules.winCondition.type Xiangqi não suportado: " + winCondition.type);
            if (!"ONLY_DEFENSIVE_PIECES_REMAIN".equals(drawCondition.type)) throw invalid("rules.drawCondition.type Xiangqi não suportado: " + drawCondition.type);
        }
        /**
         * Valida dimensões, participantes, fases e regras da Trilha.
         */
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
                throw invalid("Trilha exige condição de empate por turnos sem captura com turns positivo");
        }
        /**
         * Valida se os identificadores da lista sao suportados e não estao duplicados.
         */
        private static void validateList(List<String> values, Set<String> supported, String field) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < values.size(); i++) {
                required(values.get(i), field + "[" + i + "]");
                if (!supported.contains(values.get(i))) throw invalid(field + " não suportada: " + values.get(i));
                if (!seen.add(values.get(i))) throw invalid(field + " contém regra duplicada: " + values.get(i));
            }
        }
    }
    /**
     * Identificador e parametro numérico de uma condição de vitória.
     */
    public static class WinConditionConfig {
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String type;
        /**
         * Valor numérico definido para esta opção.
         */
        public int quantity;
        /**
         * Rejeita um campo textual nulo ou vazio e informa seu nome.
         */
        public void validar(String field) { required(type, field + ".type"); }
    }
    /**
     * Identificador e limite de uma condição de empate.
     */
    public static class DrawConditionConfig {
        /**
         * Identificador ou opção declarada no JSON.
         */
        public String type;
        /**
         * Valor numérico definido para esta opção.
         */
        public int turns;
        /**
         * Rejeita um campo textual nulo ou vazio e informa seu nome.
         */
        public void validar() { required(type, "rules.drawCondition.type"); }
    }
    /**
     * Peca, participante e coordenadas de uma posição inicial.
     */
    public static class PlacementConfig {
        /**
         * Identificador do participante dono da peca na posicao inicial.
         */
        public String player;
        /**
         * Nome do tipo de peca colocado na posicao inicial.
         */
        public String piece;
        /**
         * Linha da casa inicial, iniciada em zero.
         */
        public int row;
        /**
         * Coluna da casa inicial, iniciada em zero.
         */
        public int column;
        /**
         * Valida os campos comuns e as regras especificas do jogo configurado.
         */
        public void validar(int i, GameConfig c) {
            required(player, "initialPosition[" + i + "].player");
            required(piece, "initialPosition[" + i + "].piece");
            if (!c.players.symbols.contains(player)) throw invalid("initialPosition[" + i + "].player não existe: " + player);
            if (c.pieces.stream().noneMatch(p -> p.name.equalsIgnoreCase(piece))) throw invalid("initialPosition[" + i + "].piece não existe: " + piece);
            if (row < 0 || row >= c.board.rows || column < 0 || column >= c.board.columns) throw invalid("initialPosition[" + i + "] fora do tabuleiro");
        }
    }
}
