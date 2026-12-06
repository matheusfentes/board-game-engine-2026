package config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Descobre os arquivos JSON disponiveis para os menus do terminal e da GUI. */
public final class GameCatalog {
    private final Path directory;

    /** Cria um catalogo para a pasta indicada. */
    public GameCatalog(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    /**
     * Lista os arquivos JSON da pasta em ordem alfabetica.
     *
     * @return caminhos completos dos arquivos encontrados
     * @throws IOException quando a pasta nao puder ser consultada
     */
    public List<Path> listJsonFiles() throws IOException {
        if (!Files.isDirectory(directory)) return List.of();
        try (var files = Files.list(directory)) {
            return files.filter(Files::isRegularFile)
                    .filter(GameCatalog::hasJsonExtension)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();
        }
    }

    /** Retorna a pasta associada a este catalogo. */
    public Path directory() {
        return directory;
    }

    /** Procura uma pasta {@code games} proxima ao diretorio de execucao. */
    public static Path findDefaultDirectory() {
        Path current = Path.of("").toAbsolutePath().normalize();
        while (current != null) {
            Path candidate = current.resolve("games");
            if (Files.isDirectory(candidate)) return candidate;
            current = current.getParent();
        }
        return Path.of("games").toAbsolutePath().normalize();
    }

    /** Informa se o nome do arquivo termina com a extensao JSON. */
    private static boolean hasJsonExtension(Path path) {
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json");
    }
}
