package ui.swing;

import config.GameConfig;
import config.GameCatalog;
import config.GameLoader;
import controller.SwingGameSessionAdapter;

import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.nio.file.Path;

/** Janela principal: conecta o carregamento dos jogos aos componentes visuais. */
public final class SwingBoardApp {
    private final JFrame frame = new JFrame("Board Game Engine");
    private final java.awt.CardLayout screenLayout = new java.awt.CardLayout();
    private final java.awt.Container screens = new javax.swing.JPanel(screenLayout);
    private final javax.swing.JPanel gameView = new javax.swing.JPanel(new BorderLayout());
    private final javax.swing.Timer clockTimer = new javax.swing.Timer(250, event -> updateClock());
    private final GameCatalog catalog = new GameCatalog(GameCatalog.findDefaultDirectory());
    private GameHeaderPanel header;
    private GameFooterPanel footer;
    private GameMenuPanel menu;
    private BoardView board;
    private SwingGameSessionAdapter session;
    private Path loadedPath;

    private SwingBoardApp(Path initialConfig) {
        setSystemLookAndFeel();
        configureWindow();
        header = new GameHeaderPanel(this::showGameMenu, this::chooseConfig, this::restartGame);
        footer = new GameFooterPanel();
        board = new BoardView();
        menu = new GameMenuPanel(this::loadConfig, this::chooseConfig);

        gameView.add(header, BorderLayout.NORTH);
        gameView.add(board, BorderLayout.CENTER);
        gameView.add(footer, BorderLayout.SOUTH);
        screens.add(menu, "menu");
        screens.add(gameView, "game");
        frame.add(screens, BorderLayout.CENTER);
        screenLayout.show(screens, "menu");
        frame.setVisible(true);

        if (initialConfig != null) SwingUtilities.invokeLater(() -> loadConfig(initialConfig));
    }

    private void configureWindow() {
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1280, Math.max(320, usable.width - 40));
        int height = Math.min(820, Math.max(300, usable.height - 48));
        frame.setMinimumSize(new Dimension(Math.min(900, width), Math.min(600, height)));
        frame.setSize(width, height);
        frame.setLocation(usable.x + (usable.width - width) / 2,
                usable.y + (usable.height - height) / 2);
        frame.getContentPane().setBackground(new Color(17, 24, 39));
    }

    private void showGameMenu() {
        clockTimer.stop();
        menu.refresh();
        header.showMenu();
        screenLayout.show(screens, "menu");
        frame.setTitle("Board Game Engine — Menu");
    }

    private void chooseConfig() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Escolha um jogo");
        chooser.setFileFilter(new FileNameExtensionFilter("Configuracao de jogo (*.json)", "json"));
        chooser.setBackground(new Color(245, 247, 250));
        chooser.setForeground(new Color(17, 24, 39));
        SwingButtonStyles.styleChooserButtons(chooser);
        Path startDirectory = loadedPath == null
                ? catalog.directory() : loadedPath.toAbsolutePath().getParent();
        if (startDirectory != null) chooser.setCurrentDirectory(startDirectory.toFile());
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION)
            loadConfig(chooser.getSelectedFile().toPath());
    }

    private void restartGame() {
        if (loadedPath != null) loadConfig(loadedPath);
    }

    private void loadConfig(Path path) {
        try {
            GameConfig config = new GameLoader().load(path.toString());
            SwingGameSessionAdapter nextSession = new SwingGameSessionAdapter(config);
            clockTimer.stop();
            session = nextSession;
            loadedPath = path.toAbsolutePath().normalize();
            header.showGame(config.game, path.getFileName().toString());
            footer.setCoordinates(session.isDropGame()
                    ? "Connect Four: escolha uma coluna (A, B, C...). Clique em qualquer casa dessa coluna."
                    : "Coordenadas no formato A1: letras nas colunas, numeros nas linhas.");
            screenLayout.show(screens, "game");
            frame.setTitle("Board Game Engine — " + path.getFileName());
            frame.validate();
            board.showGame(session, this::play);
            header.setStatus(session.getStatus());
            footer.showMessage("Jogo carregado.", false);
            if (session.getTimeRemainingSeconds() >= 0 && !session.isOver()) {
                updateClock();
                clockTimer.start();
            } else {
                header.setClock(null, false);
            }
        } catch (Exception error) {
            String errorText = "Erro ao carregar o jogo: " + error.getMessage();
            footer.showMessage(errorText, true);
            JOptionPane.showMessageDialog(frame, errorText,
                    "Nao foi possivel abrir o JSON", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void play(int row, int column) {
        String result = session.click(row, column);
        footer.showMessage(result, isError(result));
        board.refresh();
        String status = session.getStatus();
        header.setStatus(status);
        if (session.isOver()) footer.showMessage(status, false);
        if (session.getTimeRemainingSeconds() >= 0) updateClock();
    }

    private void updateClock() {
        if (session == null) return;
        if (session.isOver()) {
            clockTimer.stop();
            String status = session.getStatus();
            header.setStatus(status);
            header.setClock(null, false);
            footer.showMessage(status, false);
            board.refresh();
            return;
        }

        int remaining = session.getTimeRemainingSeconds();
        if (remaining < 0) {
            header.setClock(null, false);
            return;
        }
        header.setClock("Tempo de " + session.getCurrentPlayer() + ": " + formatTime(remaining), remaining <= 10);
    }

    private static String formatTime(int seconds) {
        int hours = seconds / 3600;
        int minutes = seconds / 60 % 60;
        int remainingSeconds = seconds % 60;
        if (hours > 0)
            return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainingSeconds);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, remainingSeconds);
    }

    private static boolean isError(String message) {
        return message.startsWith("Selecione") || message.startsWith("Essa ")
                || message.startsWith("Nao ") || message.startsWith("Movimento invalido")
                || message.startsWith("A partida") || message.startsWith("Coluna cheia")
                || message.startsWith("A casa ") || message.startsWith("Coluna fora")
                || message.startsWith("Linha fora") || message.startsWith("Informe ")
                || message.startsWith("Jogada nao realizada");
    }

    private static void setSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // A interface usa o tema padrao do Swing se o tema do sistema falhar.
        }
    }

    public static void main(String[] args) {
        Path initialConfig = args.length > 0 ? Path.of(args[0]) : null;
        SwingUtilities.invokeLater(() -> new SwingBoardApp(initialConfig));
    }
}
