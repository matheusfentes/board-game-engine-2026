package ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/** Cabecalho da partida com titulo, turno e acoes globais da janela. */
final class GameHeaderPanel extends JPanel {
    private static final Color PANEL = new Color(31, 41, 55);
    private static final Color INK = new Color(243, 244, 246);
    private final JLabel title = new JLabel("BOARD GAME ENGINE");
    private final JLabel status = new JLabel("Carregue um jogo JSON.");
    private final JButton restart = SwingUiStyles.button("Nova partida");

    GameHeaderPanel(Runnable showMenu, Runnable openFile, Runnable restartGame) {
        super(new BorderLayout(12, 8));
        setBackground(PANEL);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));
        title.setForeground(INK);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        status.setForeground(new Color(191, 219, 254));
        status.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));

        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 5));
        labels.setOpaque(false);
        labels.add(title);
        labels.add(status);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton games = SwingUiStyles.button("Menu de jogos");
        games.addActionListener(event -> showMenu.run());
        JButton open = SwingUiStyles.button("Abrir arquivo");
        open.addActionListener(event -> openFile.run());
        restart.setEnabled(false);
        SwingUiStyles.style(restart);
        restart.addActionListener(event -> restartGame.run());
        actions.add(games);
        actions.add(open);
        actions.add(restart);

        add(labels, BorderLayout.CENTER);
        add(actions, BorderLayout.EAST);
    }

    void showGame(String gameName, String fileName) {
        title.setText(gameName.toUpperCase() + "  ·  " + fileName);
        restart.setEnabled(true);
    }

    void showMenu() {
        title.setText("BOARD GAME ENGINE");
        status.setText("Escolha um jogo para iniciar.");
        restart.setEnabled(false);
    }

    void setStatus(String text) {
        status.setText(text);
    }
}
