import java.util.Scanner;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import config.GameConfig;
import config.GameLoader;
import engine.Engine;
import ui.SwingBoardApp;

/**
 * Ponto de entrada. Escolhe a execução pelo terminal ou pela interface gráfica e apresenta erros de forma legível.
 */
public class Main {
    /**
     * Inicia a aplicação e encaminha os argumentos para a interface escolhida.
     *
     * @param args caminho do JSON; use {@code --gui} para abrir a interface gráfica
     */
    public static void main(String[] args) {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        Scanner scanner = new Scanner(System.in);
        try {
          if (args.length > 0 && "--gui".equalsIgnoreCase(args[0])) {
                SwingBoardApp.main(args.length > 1 ? new String[] { args[1] } : new String[0]);
                return;
            }
            String path = args.length > 0 ? args[0] : "games/xiangqi.json";
            GameConfig config = new GameLoader().load(path);
            new Engine(config).run(scanner);
        } catch (Exception ex) {
            System.out.println("Erro ao carregar/iniciar o jogo: " + ex.getMessage());
        }
    }
}
