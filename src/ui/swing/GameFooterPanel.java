package ui.swing;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.Locale;

/** Rodape que destaca coordenadas e mensagens da partida. */
final class GameFooterPanel extends JPanel {
    private static final Color INK = new Color(243, 244, 246);
    private final JLabel coordinates = new JLabel("As colunas usam letras e as linhas numeros.");
    private final JTextArea message = new JTextArea(2, 40);

    GameFooterPanel() {
        super(new BorderLayout(0, 6));
        setBackground(new Color(11, 23, 42));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 0, 0, 0, new Color(59, 130, 246)),
                BorderFactory.createEmptyBorder(12, 22, 14, 22)));
        coordinates.setForeground(new Color(191, 219, 254));
        coordinates.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        message.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        message.setEditable(false);
        message.setFocusable(false);
        message.setOpaque(true);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        add(coordinates, BorderLayout.NORTH);
        add(message, BorderLayout.CENTER);
        showMessage(" ", false);
    }

    void setCoordinates(String text) {
        coordinates.setText(text);
    }

    void showMessage(String text, boolean error) {
        String visibleText = text == null || text.isBlank() ? " " : text;
        boolean victory = visibleText.toLowerCase(Locale.ROOT).contains("venceu");
        message.setText(visibleText);
        message.setFont(new Font(Font.SANS_SERIF, victory ? Font.BOLD : Font.PLAIN, victory ? 22 : 13));
        message.setRows(victory ? 3 : 2);
        message.setBackground(error ? new Color(62, 25, 32) : new Color(23, 43, 69));
        message.setForeground(error ? new Color(254, 202, 202) : INK);
        Color accent = error ? new Color(248, 113, 113)
                : visibleText.toLowerCase(Locale.ROOT).contains("realizada")
                ? new Color(74, 222, 128) : new Color(96, 165, 250);
        message.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                BorderFactory.createEmptyBorder(victory ? 12 : 7, victory ? 14 : 10,
                        victory ? 12 : 7, victory ? 14 : 10)));
    }
}
