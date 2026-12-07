package engine;

import java.util.Scanner;
import config.GameConfig;
import base.Game;
import base.LineGame;
import base.XiangqiGame;
import base.TrilhaGame;
import java.util.*;
import java.util.function.Function;
import exception.InvalidConfigurationException;

/**
 * Seleciona o jogo pelo registro de fabricas e inicia sua execucao.
 */
public class Engine {
    private static final Map<String, Function<GameConfig, Game>> REGISTRY = new HashMap<>();

    static {
        register("Xiangqi", XiangqiGame::new);
        register("Trilha", TrilhaGame::new);
        register("LineGame", LineGame::new);
    }

    public static void register(String key, Function<GameConfig, Game> factory) {
        REGISTRY.put(Objects.requireNonNull(key).toLowerCase(Locale.ROOT), Objects.requireNonNull(factory));
    }

    private final GameConfig config;

    public Engine(GameConfig config) {
        if (config == null) throw new InvalidConfigurationException("A Engine exige uma configuracao validada");
        config.validar();
        this.config = config;
    }

    public void run(Scanner scanner) {
        createGame().start(scanner);
    }

    /**
     * Instancia o jogo configurado; jogos em grade novos usam LineGame como motor generico.
     */
    public Game createGame() {
        return REGISTRY.getOrDefault(config.game.toLowerCase(Locale.ROOT), LineGame::new).apply(config);
    }
}