package ui.swing;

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
    private final JLabel brand = new JLabel("BOARD GAME ENGINE");
    private final JLabel title = new JLabel("BOARD GAME ENGINE");
    private final JLabel status = new JLabel("Carregue um jogo JSON.");
    private final JLabel clock = new JLabel(" ");
    private final JButton restart = SwingButtonStyles.button("Nova partida");

    GameHeaderPanel(Runnable showMenu, Runnable openFile, Runnable restartGame) {
        super(new BorderLayout(12, 8));
        setBackground(PANEL);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));
        brand.setForeground(new Color(147, 197, 253));
        brand.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        title.setForeground(INK);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        status.setForeground(new Color(191, 219, 254));
        status.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        clock.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        clock.setVisible(false);

        JPanel labels = new JPanel(new GridLayout(4, 1, 0, 3));
        labels.setOpaque(false);
        labels.add(brand);
        labels.add(title);
        labels.add(status);
        labels.add(clock);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton games = SwingButtonStyles.button("Menu de jogos");
        games.addActionListener(event -> showMenu.run());
        JButton open = SwingButtonStyles.button("Abrir arquivo");
        open.addActionListener(event -> openFile.run());
        restart.setEnabled(false);
        SwingButtonStyles.style(restart);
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
        setClock(null, false);
        restart.setEnabled(false);
    }

    void setStatus(String text) {
        status.setText(text);
    }

    void setClock(String text, boolean urgent) {
        boolean visible = text != null && !text.isBlank();
        clock.setText(visible ? text : " ");
        clock.setForeground(urgent ? new Color(252, 165, 165) : new Color(134, 239, 172));
        clock.setVisible(visible);
    }
}
