package pieces;

import java.util.*;
import table.Player;
import table.RuleSet;

/**
 * Registro que associa tipos de peça a fábricas Java.
 */
public final class PieceFactoryRegistry {
    /** Fabrica capaz de construir um tipo de peça declarado na configuração. */
    @FunctionalInterface
    public interface Factory {
        /**
         * Instancia uma peça com os dados declarados no JSON e associados ao tabuleiro.
         *
         * @param symbol símbolo apresentado no tabuleiro
         * @param rules regras aplicaveis a partida
         * @param owner participante dono da peça
         * @param row linha inicial
         * @param column coluna inicial
         * @param movementRule identificador da estratégia de movimento
         * @return peça criada
         */
        Piece create(String symbol, RuleSet rules, Player owner, int row, int column, String movementRule);
    }

    private static final Map<String, Factory> FACTORIES = new LinkedHashMap<>();
    static {
        register("general", General::new);
        register("guard", Guard::new);
        register("elephant", Elephant::new);
        register("horse", Horse::new);
        register("tower", Tower::new);
        register("cannon", Cannon::new);
        register("pawn", Pawn::new);
    }

    /**
     * Impede instanciacao direta do registro de fábricas.
     */
    private PieceFactoryRegistry() { }
    /**
     * Registra uma fábrica ou estratégia pelo identificador usado na configuração.
     */
    public static void register(String type, Factory factory) {
        FACTORIES.put(normalize(type), Objects.requireNonNull(factory));
    }
    /**
     * Normaliza identificadores para comparacao sem diferenca entre maiusculas e minusculas.
     */
    public static boolean supports(String type) { return type != null && FACTORIES.containsKey(normalize(type)); }
    /**
     * Cria uma peça ou jogo usando a fábrica registrada.
     */
    public static Piece create(String type, String symbol, RuleSet rules, Player owner,
                               int row, int column, String movementRule) {
        Factory factory=FACTORIES.get(normalize(type));
        if (factory==null) throw new IllegalArgumentException("Tipo de peça não registrado: " + type);
        return factory.create(symbol,rules,owner,row,column,movementRule);
    }
    /**
     * Normaliza o tipo de peça para comparacao sem diferenca entre maiusculas e minusculas.
     */
    private static String normalize(String type) { return type.toLowerCase(Locale.ROOT); }
}
