package ui.swing;

import config.GameCatalog;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;

/** Menu inicial que lista os JSON de jogos encontrados no catalogo. */
final class GameMenuPanel extends JPanel {
    private static final Color BACKGROUND = new Color(17, 24, 39);
    private static final Color INK = new Color(243, 244, 246);
    private static final Color MUTED = new Color(156, 163, 175);
    private final GameCatalog catalog = new GameCatalog(GameCatalog.findDefaultDirectory());
    private final JPanel choices = new JPanel(new GridLayout(0, 1, 0, 10));
    private final Consumer<Path> onSelect;

    GameMenuPanel(Consumer<Path> onSelect, Runnable onBrowse) {
        super(new BorderLayout(0, 18));
        this.onSelect = onSelect;
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(42, 64, 42, 64));

        JLabel brand = new JLabel("BOARD GAME ENGINE", SwingConstants.CENTER);
        brand.setForeground(new Color(147, 197, 253));
        brand.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        JLabel heading = new JLabel("Escolha um jogo", SwingConstants.CENTER);
        heading.setForeground(INK);
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        JLabel explanation = new JLabel("As configuracoes sao carregadas e validadas antes de iniciar.", SwingConstants.CENTER);
        explanation.setForeground(MUTED);
        explanation.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        JPanel intro = new JPanel(new GridLayout(3, 1, 0, 8));
        intro.setOpaque(false);
        intro.add(brand);
        intro.add(heading);
        intro.add(explanation);
        add(intro, BorderLayout.NORTH);

        choices.setBackground(BACKGROUND);
        JScrollPane scroll = new JScrollPane(choices);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BACKGROUND);
        add(scroll, BorderLayout.CENTER);

        JButton browse = SwingButtonStyles.button("Abrir outro arquivo JSON...");
        browse.addActionListener(event -> onBrowse.run());
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.add(browse);
        add(bottom, BorderLayout.SOUTH);
        refresh();
    }

    void refresh() {
        choices.removeAll();
        try {
            var files = catalog.listJsonFiles();
            if (files.isEmpty()) {
                addMessage("Nenhum arquivo .json foi encontrado em " + catalog.directory());
            }
            for (Path path : files) {
                JButton choice = SwingButtonStyles.button(path.getFileName().toString());
                choice.setHorizontalAlignment(SwingConstants.CENTER);
                choice.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
                choice.addActionListener(event -> onSelect.accept(path));
                choice.setPreferredSize(new Dimension(200, 48));
                choices.add(choice);
            }
        } catch (IOException error) {
            addMessage("Nao foi possivel ler a pasta de jogos: " + error.getMessage());
        }
        choices.revalidate();
        choices.repaint();
    }

    private void addMessage(String text) {
        JLabel message = new JLabel(text, SwingConstants.CENTER);
        message.setForeground(MUTED);
        choices.add(message);
    }
}
