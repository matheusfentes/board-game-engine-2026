package ui.terminal;

import config.GameCatalog;
import config.GameConfig;
import config.GameLoader;
import engine.Engine;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/** Menu de terminal que lista, carrega e executa configuracoes JSON. */
public final class TerminalGameMenu {
    private final GameCatalog catalog;
    private final GameLoader loader;

    /** Cria o menu com o catalogo e o carregador compartilhados pela aplicacao. */
    public TerminalGameMenu(GameCatalog catalog, GameLoader loader) {
        this.catalog = catalog;
        this.loader = loader;
    }

    /** Apresenta a lista de jogos e retorna ao menu depois do fim de cada partida. */
    public void run(Scanner scanner) {
        while (true) {
            List<Path> games;
            try {
                games = catalog.listJsonFiles();
            } catch (IOException error) {
                System.out.println("Nao foi possivel ler a pasta de jogos: " + error.getMessage());
                return;
            }

            if (games.isEmpty()) {
                System.out.println("Nenhum arquivo .json foi encontrado em " + catalog.directory());
                return;
            }

            System.out.println("\n=== Jogos disponiveis ===");
            for (int index = 0; index < games.size(); index++) {
                System.out.printf("%d) %s%n", index + 1, games.get(index).getFileName());
            }
            System.out.println("0) Sair");
            System.out.print("Escolha um jogo: ");

            if (!scanner.hasNextLine()) return;
            String input = scanner.nextLine().trim();
            if ("0".equals(input)) return;

            int selected;
            try {
                selected = Integer.parseInt(input) - 1;
            } catch (NumberFormatException error) {
                System.out.println("Escolha invalida. Digite o numero de um jogo da lista.");
                continue;
            }
            if (selected < 0 || selected >= games.size()) {
                System.out.println("Escolha invalida. Digite o numero de um jogo da lista.");
                continue;
            }

            try {
                GameConfig config = loader.load(games.get(selected).toString());
                new Engine(config).run(scanner);
            } catch (java.util.NoSuchElementException endOfInput) {
                return;
            } catch (Exception error) {
                System.out.println("Erro ao carregar/iniciar o jogo: " + error.getMessage());
            }
        }
    }
}
