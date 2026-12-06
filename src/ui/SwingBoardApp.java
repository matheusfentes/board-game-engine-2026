package ui;

import config.GameConfig;
import config.GameLoader;
import controller.SwingGameSession;
import table.Coordinates;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.nio.file.Path;

/**
 * Apresenta e controla partidas em uma interface gráfica Swing.
 */
public final class SwingBoardApp {
    private static final Color BACKGROUND = new Color(17, 24, 39);
    private static final Color PANEL = new Color(31, 41, 55);
    private static final Color INK = new Color(243, 244, 246);
    private static final Color MUTED = new Color(156, 163, 175);
    private static final Color LIGHT_SQUARE = new Color(245, 222, 179);
    private static final Color DARK_SQUARE = new Color(196, 137, 75);
    private static final Color SELECTED = new Color(250, 204, 21);
    private static final Color LEGAL = new Color(74, 222, 128);
    private static final Color[] PLAYER_COLORS = {new Color(220, 38, 38), new Color(37, 99, 235)};

    private final JFrame frame = new JFrame("Board Game Engine");
    private final JPanel boardPanel = new JPanel(new GridBagLayout());
    private final JLabel title = new JLabel("BOARD GAME ENGINE");
    private final JLabel status = new JLabel("Carregue um jogo JSON.");
    private final JLabel message = new JLabel(" ");
    private final JLabel coordinates = new JLabel("As colunas usam letras e as linhas números; cada casa tem coordenada própria.");
    private final JButton restart = new JButton("Nova partida");
    private SwingGameSession session;
    private Path loadedPath;
    private JButton[][] cells;

    /**
     * Cria a janela e carrega a configuração inicial da partida.
     */
    private SwingBoardApp(Path initialConfig) {
        setSystemLookAndFeel();
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(620, 520));
        frame.setLayout(new BorderLayout(0, 0));
        frame.getContentPane().setBackground(BACKGROUND);

        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBackground(PANEL);
        header.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));
        title.setForeground(INK);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        status.setForeground(new Color(191, 219, 254));
        status.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 5));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(status);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton open = styledButton("Abrir JSON");
        open.addActionListener(event -> chooseConfig());
        restart.setEnabled(false);
        styleAction(restart);
        restart.addActionListener(event -> loadConfig(loadedPath));
        actions.add(open);
        actions.add(restart);
        header.add(titles, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        frame.add(header, BorderLayout.NORTH);

        boardPanel.setBackground(BACKGROUND);
        boardPanel.setBorder(BorderFactory.createEmptyBorder(22, 20, 14, 20));
        frame.add(boardPanel, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setBackground(PANEL);
        footer.setBorder(BorderFactory.createEmptyBorder(12, 22, 14, 22));
        coordinates.setForeground(MUTED);
        message.setForeground(INK);
        message.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        footer.add(coordinates, BorderLayout.NORTH);
        footer.add(message, BorderLayout.CENTER);
        frame.add(footer, BorderLayout.SOUTH);

        loadConfig(initialConfig);
        frame.setLocationByPlatform(true);
        frame.setVisible(true);
    }

    /**
     * Aplica o estilo visual padrao do sistema operacional.
     */
    private static void setSystemLookAndFeel() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
      catch (Exception ignored) { }
    }

    /**
     * Cria um botao com o padrao visual da janela.
     */
    private JButton styledButton(String text) {
        JButton button = new JButton(text);
        styleAction(button);
        return button;
    }

    /**
     * Aplica estilo visual a um botao de acao.
     */
    private void styleAction(JButton button) {
        button.setFocusPainted(false);
        button.setBackground(new Color(55, 65, 81));
        button.setForeground(INK);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(75, 85, 99)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
    }

    /**
     * Abre o seletor de arquivos JSON.
     */
    private void chooseConfig() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Escolha um jogo");
        chooser.setFileFilter(new FileNameExtensionFilter("Configuração de jogo (*.json)", "json"));
        Path startDirectory=loadedPath==null?findGamesDirectory():loadedPath.toAbsolutePath().getParent();
        if (startDirectory!=null) chooser.setCurrentDirectory(startDirectory.toFile());
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION)
            loadConfig(chooser.getSelectedFile().toPath());
    }

    /**
     * Carrega uma configuração e atualiza a janela para iniciar uma partida.
     */
    private void loadConfig(Path path) {
        try {
            GameConfig config = new GameLoader().load(path.toString());
            session = new SwingGameSession(config);
            loadedPath = path.toAbsolutePath().normalize();
            restart.setEnabled(true);
            title.setText(config.game.toUpperCase() + "  ·  " + path.getFileName());
            coordinates.setText(session.isDropGame()
                    ? "Connect Four: escolha uma coluna (A, B, C...). Clique em qualquer casa dessa coluna."
                    : "Coordenadas no formato A1: letras nas colunas, números nas linhas.");
            showMessage("Jogo carregado.", false);
            buildBoard();
            refreshBoard();
            frame.pack();
            frame.setMinimumSize(new Dimension(620, 520));
            frame.setLocationRelativeTo(null);
        } catch (Exception error) {
            String errorText="Erro ao carregar o jogo: " + error.getMessage();
            showMessage(errorText, true);
            JOptionPane.showMessageDialog(frame,errorText,"Não foi possível abrir o JSON",JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Cria os componentes visuais que representam as casas do tabuleiro.
     */
    private void buildBoard() {
        boardPanel.removeAll();
        int rows = session.rows(), columns = session.columns();
        cells = new JButton[rows][columns];
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(3, 3, 3, 3);
        constraints.fill = GridBagConstraints.BOTH;
        constraints.weightx = 1;
        constraints.weighty = 1;

        constraints.gridx = 0; constraints.gridy = 0; constraints.weightx = 0;
        boardPanel.add(axisLabel(""), constraints);
        for (int col = 0; col < columns; col++) {
            constraints.gridx = col + 1; constraints.gridy = 0;
            boardPanel.add(axisLabel(Coordinates.columnName(col)), constraints);
        }

        for (int row = 0; row < rows; row++) {
            constraints.gridx = 0; constraints.gridy = row + 1; constraints.weightx = 0;
            boardPanel.add(axisLabel(Integer.toString(row + 1)), constraints);
            for (int col = 0; col < columns; col++) {
                constraints.gridx = col + 1; constraints.gridy = row + 1; constraints.weightx = 1;
              if (!session.isPlayable(row, col)) {
                    JPanel blank = new JPanel(); blank.setOpaque(false);
                    boardPanel.add(blank, constraints);
                    continue;
                }
                final int selectedRow = row, selectedColumn = col;
                JButton cell = new JButton();
                cell.setFocusPainted(false);
                cell.setOpaque(true);
                cell.setBorder(BorderFactory.createLineBorder(new Color(120, 78, 42), 1));
                cell.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 23));
                cell.setPreferredSize(new Dimension(74, 66));
                cell.setToolTipText(Coordinates.format(row, col));
                cell.addActionListener(event -> play(selectedRow, selectedColumn));
                cells[row][col] = cell;
                boardPanel.add(cell, constraints);
            }
        }
        boardPanel.revalidate();
        boardPanel.repaint();
    }

    /**
     * Cria um rotulo de eixo para uma coordenada.
     */
    private JLabel axisLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(MUTED);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        label.setPreferredSize(new Dimension(32, 24));
        return label;
    }

    /**
     * Valida e aplica uma jogada; retorna mensagem vazia em caso de sucesso.
     */
    private void play(int row, int column) {
        String result = session.click(row, column);
        boolean error = result.startsWith("Selecione") || result.startsWith("Essa ")
                || result.startsWith("Não ") || result.startsWith("Movimento inválido")
                || result.startsWith("A partida") || result.startsWith("Coluna cheia");
        showMessage(result, error);
        refreshBoard();
    }

    /**
     * Atualiza simbolos, coordenadas, selecao e estado da partida na tela.
     */
    private void refreshBoard() {
        if (session == null || cells == null) return;
        String gameStatus=session.status();
        status.setText(gameStatus);
        boolean gameOver=isTerminalStatus(gameStatus);
        for (int row = 0; row < session.rows(); row++) {
            for (int col = 0; col < session.columns(); col++) {
                JButton cell = cells[row][col];
                if (cell == null) continue;
                String piece = session.cellText(row, col);
                String coordinate = Coordinates.format(row, col);
                cell.setToolTipText(coordinate + (piece == null ? "" : " · " + piece));
                cell.setEnabled(!gameOver);
                cell.setText(piece == null
                        ? "<html><span style='font-size:11pt;color:#6B7280'>" + coordinate + "</span></html>"
                        : piece);
                cell.setForeground(piece == null ? new Color(75, 85, 99)
                        : PLAYER_COLORS[Math.max(0, session.ownerIndex(session.cellOwner(row, col))) % PLAYER_COLORS.length]);
                Color square = (row + col) % 2 == 0 ? LIGHT_SQUARE : DARK_SQUARE;
                if (session.isSelected(row, col)) square = SELECTED;
                else if (session.isLegalDestination(row, col)) square = LEGAL;
                cell.setBackground(square);
            }
        }
    }

    /**
     * Exibe uma mensagem e diferencia visualmente erros.
     */
    private void showMessage(String text, boolean error) {
        message.setText(text == null || text.isBlank() ? " " : text);
        message.setForeground(error ? new Color(252, 165, 165) : INK);
    }

    /**
     * Reconhece mensagens de vitória ou empate.
     */
    private static boolean isTerminalStatus(String text) {
        if (text==null) return false;
        String normalized=text.toLowerCase(java.util.Locale.ROOT);
        return normalized.startsWith("vitória:")||normalized.startsWith("empate:")||normalized.contains(" venceu!");
    }

    /**
     * Procura a pasta de exemplos no diretorio atual e seus pais.
     */
    private static Path findGamesDirectory() {
        Path directory=Path.of("").toAbsolutePath().normalize();
      while (directory!=null) {
            Path candidate=directory.resolve("games");
            if (candidate.resolve("xiangqi.json").toFile().isFile()) return candidate;
            directory=directory.getParent();
        }
        return Path.of("games").toAbsolutePath().normalize();
    }

    /**
     * Retorna o caminho do JSON usado como configuração padrao.
     */
    private static Path findDefaultConfig() {
        return findGamesDirectory().resolve("xiangqi.json");
    }

    /**
     * Inicia a aplicação e encaminha os argumentos para a interface escolhida.
     */
    public static void main(String[] args) {
        Path initialConfig=args.length>0?Path.of(args[0]):findDefaultConfig();
        SwingUtilities.invokeLater(() -> new SwingBoardApp(initialConfig));
    }
}
