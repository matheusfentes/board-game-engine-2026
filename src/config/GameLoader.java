package config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

/**
 * Carrega JSON em UTF-8, converte os dados e valida a configuração.
 */
public class GameLoader {
    /** Conversor JSON reutilizado pelo carregador. */
    private final Gson gson = new GsonBuilder().create();
    /**
     * Le, desserializa e valida o arquivo de configuração indicado.
     *
     * @param path caminho do arquivo JSON
     * @return configuração validada pronta para criar uma partida
     * @throws IOException quando não for possivel acessar o arquivo
     * @throws IllegalArgumentException quando o JSON ou seus dados forem invalidos
     */
    public GameConfig load(String path) throws IOException {
        if (path == null || path.trim().isEmpty()) throw new IllegalArgumentException("Caminho do JSON é obrigatório");
      try (Reader reader = Files.newBufferedReader(Paths.get(path), StandardCharsets.UTF_8)) {
            GameConfig config = gson.fromJson(reader, GameConfig.class);
            if (config == null) throw GameConfig.invalid("arquivo vazio ou sem objeto JSON");
            config.validar();
            return config;
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("JSON de configuração malformado em '" + path + "': " + e.getMessage(), e);
        }
    }
}
