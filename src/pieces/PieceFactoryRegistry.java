package pieces;

import java.util.*;
import table.Player;
import table.RuleSet;
import exception.InvalidConfigurationException;

/**
 * Registro que associa tipos de peca a fabricas Java.
 */
public final class PieceFactoryRegistry {
    /** Fabrica capaz de construir um tipo de peca declarado na configuracao. */
    @FunctionalInterface
    public interface Factory {
        /**
         * Instancia uma peca com os dados declarados no JSON e associados ao tabuleiro.
         *
         * @param symbol simbolo apresentado no tabuleiro
         * @param rules regras aplicaveis a partida
         * @param owner participante dono da peca
         * @param row linha inicial
         * @param column coluna inicial
         * @param movementRule identificador da estrategia de movimento
         * @return peca criada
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
     * Impede instanciacao direta do registro de fabricas.
     */
    private PieceFactoryRegistry() { }
    /**
     * Registra uma fabrica ou estrategia pelo identificador usado na configuracao.
     */
    public static void register(String type, Factory factory) {
        FACTORIES.put(normalize(type), Objects.requireNonNull(factory));
    }
    /**
     * Normaliza identificadores para comparacao sem diferenca entre maiusculas e minusculas.
     */
    public static boolean supports(String type) { return type != null && FACTORIES.containsKey(normalize(type)); }
    /**
     * Cria uma peca ou jogo usando a fabrica registrada.
     */
    public static Piece create(String type, String symbol, RuleSet rules, Player owner,
                               int row, int column, String movementRule) {
        Factory factory=FACTORIES.get(normalize(type));
        if (factory==null) throw new InvalidConfigurationException("Tipo de peca nao registrado: " + type);
        return factory.create(symbol,rules,owner,row,column,movementRule);
    }
    /**
     * Normaliza o tipo de peca para comparacao sem diferenca entre maiusculas e minusculas.
     */
    private static String normalize(String type) { return type.toLowerCase(Locale.ROOT); }
}
