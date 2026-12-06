package config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import exception.InvalidConfigurationException;

/**
 * Carrega JSON em UTF-8, converte os dados e valida a configuracao.
 */
public class GameLoader {
    /** Conversor JSON reutilizado pelo carregador. */
    private final Gson gson = new GsonBuilder().create();
    /**
     * Le, desserializa e valida o arquivo de configuracao indicado.
     *
     * @param path caminho do arquivo JSON
     * @return configuracao validada pronta para criar uma partida
     * @throws IOException quando nao for possivel acessar o arquivo
     * @throws InvalidConfigurationException quando o JSON ou seus dados forem invalidos
     */
    public GameConfig load(String path) throws IOException {
        if (path == null || path.trim().isEmpty()) throw new InvalidConfigurationException("Caminho do JSON e obrigatorio");
      try (Reader reader = Files.newBufferedReader(Paths.get(path), StandardCharsets.UTF_8)) {
            GameConfig config = gson.fromJson(reader, GameConfig.class);
            if (config == null) throw GameConfig.invalid("arquivo vazio ou sem objeto JSON");
            config.validar();
            return config;
        } catch (JsonParseException e) {
            throw new InvalidConfigurationException("JSON de configuracao malformado em '" + path + "': " + e.getMessage(), e);
        }
    }
}
