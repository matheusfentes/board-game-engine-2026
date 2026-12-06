package engine;

import java.util.Scanner;
import config.GameConfig;
import base.Game;
import base.LineGame;
import base.XiangqiGame;
import base.TrilhaGame;
import java.util.*;
import java.util.function.Function;

/**
 * Seleciona o jogo pelo registro de fábricas e inicia sua execução.
 */
public class Engine {
    private static final Map<String, Function<GameConfig, Game>> REGISTRY = new HashMap<>();
    static {
        register("Xiangqi", XiangqiGame::new);
        register("Trilha", TrilhaGame::new);
        register("LineGame", LineGame::new);
    }
    /**
     * Registra uma fábrica ou estratégia pelo identificador usado na configuração.
     *
     * @param key nome do jogo reconhecido pelo campo {@code game}
     * @param factory funcao que cria a implementação do jogo
     */
    public static void register(String key, Function<GameConfig, Game> factory) {
        REGISTRY.put(Objects.requireNonNull(key).toLowerCase(Locale.ROOT), Objects.requireNonNull(factory));
    }
    private final GameConfig config;
    /**
     * Cria a Engine e valida a configuração antes de iniciar uma partida.
     */
    public Engine(GameConfig config) {
        if (config == null) throw new IllegalArgumentException("A Engine exige uma configuração validada");
        config.validar();
        this.config = config;
    }
    /**
     * Localiza a fábrica do jogo e inicia sua implementação.
     *
     * @param scanner entrada usada pela implementação de terminal
     * @throws IllegalArgumentException quando não houver fábrica para o jogo
     */
    public void run(Scanner scanner) {
        Function<GameConfig, Game> factory = REGISTRY.get(config.game.toLowerCase(Locale.ROOT));
        if (factory == null) throw new IllegalArgumentException("Jogo não registrado: " + config.game);
        factory.apply(config).start(scanner);
    }
}
