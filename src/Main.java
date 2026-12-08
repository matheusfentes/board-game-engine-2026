import java.util.Scanner;
import java.util.NoSuchElementException;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import config.GameConfig;
import config.GameLoader;
import config.GameCatalog;
import engine.Engine;
import ui.swing.SwingBoardApp;
import ui.terminal.TerminalGameMenu;

/**
 * Ponto de entrada. Escolhe a execucao pelo terminal ou pela interface grafica e apresenta erros de forma legivel.
 */
public class Main {
    /**
     * Inicia a aplicacao e encaminha os argumentos para a interface escolhida.
     *
     * @param args caminho do JSON; use {@code --gui} para abrir a interface grafica
     */
    public static void main(String[] args) {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        Scanner scanner = new Scanner(System.in);
        try {
          if (args.length > 0 && "--gui".equalsIgnoreCase(args[0])) {
                SwingBoardApp.main(args.length > 1 ? new String[] { args[1] } : new String[0]);
                return;
            }
            GameLoader loader = new GameLoader();
            if (args.length > 0) {
                GameConfig config = loader.load(args[0]);
                new Engine(config).run(scanner);
            } else {
                GameCatalog catalog = new GameCatalog(GameCatalog.findDefaultDirectory());
                new TerminalGameMenu(catalog, loader).run(scanner);
            }
        } catch (NoSuchElementException endOfInput) {
            // Ctrl+C/EOF durante a entrada encerra a partida sem erro de interface.
        } catch (Exception ex) {
            System.out.println("Erro ao carregar/iniciar o jogo: " + ex.getMessage());
        }
    }
}
