package ui.swing;

import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Insets;

/**
 * Centraliza estilos reutilizaveis dos botoes da interface Swing.
 */
public final class SwingButtonStyles {
    private static final Color ACTION = new Color(0, 70, 140);
    private static final Color HOVER = new Color(0, 93, 180);
    private static final Color BORDER = new Color(0, 42, 84);
    private static final Color DISABLED = new Color(70, 78, 88);

    private SwingButtonStyles() { }

    /** Cria um botao com cores de alto contraste. */
    public static JButton button(String text) {
        JButton button = new JButton(text);
        style(button);
        return button;
    }

    /** Aplica cores de alto contraste e estados visuais a um botao. */
    public static void style(JButton button) {
        button.setUI(new BasicButtonUI());
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        button.setRolloverEnabled(true);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        button.addChangeListener(event -> updateColors(button));
        updateColors(button);
    }

    /** Estilo compacto para casas circulares do tabuleiro, sem o padding nativo do Look & Feel. */
    public static void styleBoardNode(JButton button, int diameter) {
        button.setUI(new BasicButtonUI());
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setHorizontalAlignment(JButton.CENTER);
        button.setVerticalAlignment(JButton.CENTER);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD,
                Math.max(11, Math.min(30, (int) (diameter * 0.46)))));
    }

    /** Aplica o mesmo contraste aos botoes internos do seletor de arquivos. */
    public static void styleChooserButtons(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button) {
                button.setUI(new BasicButtonUI());
                button.setOpaque(true);
                button.setContentAreaFilled(true);
                button.setBorderPainted(true);
                button.setRolloverEnabled(true);
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER),
                        BorderFactory.createEmptyBorder(5, 10, 5, 10)));
                button.addChangeListener(event -> updateColors(button));
                updateColors(button);
            } else if (component instanceof Container child) {
                styleChooserButtons(child);
            }
        }
    }

    private static void updateColors(JButton button) {
        ButtonModel model = button.getModel();
        button.setBackground(!button.isEnabled() ? DISABLED
                : model.isRollover() || model.isPressed() ? HOVER : ACTION);
        button.setForeground(Color.WHITE);
    }
}
