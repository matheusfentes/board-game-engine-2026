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
    /**
     * Registra uma fabrica ou estrategia pelo identificador usado na configuracao.
     *
     * @param key nome do jogo reconhecido pelo campo {@code game}
     * @param factory funcao que cria a implementacao do jogo
     */
    public static void register(String key, Function<GameConfig, Game> factory) {
        REGISTRY.put(Objects.requireNonNull(key).toLowerCase(Locale.ROOT), Objects.requireNonNull(factory));
    }
    private final GameConfig config;
    /**
     * Cria a Engine e valida a configuracao antes de iniciar uma partida.
     */
    public Engine(GameConfig config) {
        if (config == null) throw new InvalidConfigurationException("A Engine exige uma configuracao validada");
        config.validar();
        this.config = config;
    }
    /**
     * Localiza a fabrica do jogo e inicia sua implementacao.
     *
     * @param scanner entrada usada pela implementacao de terminal
     * @throws InvalidConfigurationException quando nao houver fabrica para o jogo
     */
    public void run(Scanner scanner) {
        createGame().start(scanner);
    }

    /**
     * Instancia o jogo escolhido no campo {@code game} da configuracao.
     *
     * @return implementacao adequada ao tipo de jogo configurado
     * @throws InvalidConfigurationException se nao existir fabrica registrada
     */
    public Game createGame() {
        Function<GameConfig, Game> factory = REGISTRY.get(config.game.toLowerCase(Locale.ROOT));
        if (factory == null) throw new InvalidConfigurationException("Jogo nao registrado: " + config.game);
        return factory.apply(config);
    }
}
