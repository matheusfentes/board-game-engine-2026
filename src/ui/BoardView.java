package ui;

import controller.SwingGameSessionAdapter;
import table.Coordinates;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.util.function.BiConsumer;

/** Constroi e desenha a grade do jogo sem conter regras de partida. */
final class BoardView extends JPanel {
    private static final Color BACKGROUND = new Color(17, 24, 39);
    private static final Color LIGHT_SQUARE = new Color(245, 222, 179);
    private static final Color DARK_SQUARE = new Color(196, 137, 75);
    private static final Color SELECTED = new Color(250, 204, 21);
    private static final Color LEGAL = new Color(134, 239, 172);
    private static final Color[] PLAYER_BORDERS = {new Color(127, 29, 29), new Color(30, 58, 138)};
    private static final Color[] PLAYER_GLYPHS = {new Color(153, 27, 27), new Color(30, 58, 138)};
    private static final int CELL_GAP = 3;

    private final JPanel grid = new JPanel(new GridBagLayout());
    private final JPanel centeredGrid = new JPanel(new GridBagLayout());
    private final JScrollPane scrollPane = new JScrollPane(centeredGrid);
    private SwingGameSessionAdapter session;
    private BiConsumer<Integer, Integer> onCellClick;
    private JButton[][] cells;
    private int cellSize;

    BoardView() {
        super(new BorderLayout());
        setBackground(BACKGROUND);
        centeredGrid.setBackground(BACKGROUND);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BACKGROUND);
        scrollPane.getVerticalScrollBar().setUnitIncrement(24);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(24);
        add(scrollPane, BorderLayout.CENTER);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                resizeCellsIfNeeded();
            }
        });
    }

    void showGame(SwingGameSessionAdapter session, BiConsumer<Integer, Integer> onCellClick) {
        this.session = session;
        this.onCellClick = onCellClick;
        buildGrid();
        refresh();
    }

    void refresh() {
        if (session == null || cells == null) return;
        boolean gameOver = session.isOver();
        for (int row = 0; row < session.getRows(); row++) {
            for (int column = 0; column < session.getColumns(); column++) {
                JButton cell = cells[row][column];
                if (cell == null) continue;
                String piece = session.getCellText(row, column);
                String coordinate = Coordinates.format(row, column);
                boolean selected = session.isSelected(row, column);
                boolean legalDestination = session.isLegalDestination(row, column);
                cell.setToolTipText(legalDestination
                        ? coordinate + " - destino legal; clique para realizar a jogada"
                        : coordinate + (piece == null ? "" : " · " + piece));
                cell.setEnabled(!gameOver);
                cell.setText(piece == null
                        ? "<html><span style='font-size:11pt;color:#1F2937'>" + coordinate + "</span></html>"
                        : piece);
                int owner = session.getOwnerIndex(session.getCellOwner(row, column));
                cell.setForeground(piece == null ? new Color(31, 41, 55)
                        : PLAYER_GLYPHS[Math.max(0, owner) % PLAYER_GLYPHS.length]);
                Color border = legalDestination ? new Color(21, 128, 61)
                        : selected ? new Color(180, 83, 9)
                        : piece == null ? new Color(120, 78, 42)
                        : PLAYER_BORDERS[Math.max(0, owner) % PLAYER_BORDERS.length];
                int borderWidth = legalDestination || selected ? 4 : piece == null ? 1 : 3;
                cell.setBorder(BorderFactory.createLineBorder(border, borderWidth));
                Color square = (row + column) % 2 == 0 ? LIGHT_SQUARE : DARK_SQUARE;
                if (selected) square = SELECTED;
                else if (legalDestination) square = LEGAL;
                cell.setBackground(square);
            }
        }
        grid.revalidate();
        repaint();
    }

    private void buildGrid() {
        grid.removeAll();
        centeredGrid.removeAll();
        int rows = session.getRows();
        int columns = session.getColumns();
        cellSize = calculateCellSize(rows, columns);
        cells = new JButton[rows][columns];

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(CELL_GAP, CELL_GAP, CELL_GAP, CELL_GAP);
        constraints.fill = GridBagConstraints.NONE;
        constraints.weightx = 0;
        constraints.weighty = 0;

        addAxis("", 0, 0, constraints);
        for (int column = 0; column < columns; column++)
            addAxis(Coordinates.columnName(column), 0, column + 1, constraints);

        for (int row = 0; row < rows; row++) {
            addAxis(Integer.toString(row + 1), row + 1, 0, constraints);
            for (int column = 0; column < columns; column++) {
                constraints.gridx = column + 1;
                constraints.gridy = row + 1;
                if (!session.isPlayable(row, column)) {
                    JPanel blank = new JPanel();
                    blank.setOpaque(false);
                    blank.setPreferredSize(new Dimension(cellSize, cellSize));
                    grid.add(blank, constraints);
                    continue;
                }
                final int targetRow = row;
                final int targetColumn = column;
                JButton cell = new JButton();
                cell.setUI(new BasicButtonUI());
                cell.setFocusPainted(false);
                cell.setOpaque(true);
                cell.setContentAreaFilled(true);
                cell.setPreferredSize(new Dimension(cellSize, cellSize));
                cell.setFont(new Font(Font.SANS_SERIF, Font.BOLD, pieceFontSize()));
                cell.setToolTipText(Coordinates.format(row, column));
                cell.addActionListener(event -> onCellClick.accept(targetRow, targetColumn));
                cells[row][column] = cell;
                grid.add(cell, constraints);
            }
        }
        grid.setBackground(BACKGROUND);
        grid.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        centeredGrid.setBackground(BACKGROUND);
        centeredGrid.add(grid);
        centeredGrid.revalidate();
        centeredGrid.repaint();
    }

    private void addAxis(String text, int row, int column, GridBagConstraints constraints) {
        JLabel axis = new JLabel(text, SwingConstants.CENTER);
        axis.setForeground(new Color(156, 163, 175));
        axis.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        axis.setPreferredSize(new Dimension(column == 0 ? 32 : cellSize, row == 0 ? 24 : cellSize));
        constraints.gridx = column;
        constraints.gridy = row;
        grid.add(axis, constraints);
    }

    private void resizeCellsIfNeeded() {
        if (session == null || cells == null) return;
        int resized = calculateCellSize(session.getRows(), session.getColumns());
        if (resized == cellSize) return;
        buildGrid();
        refresh();
    }

    private int calculateCellSize(int rows, int columns) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            width = screen.width - 100;
            height = screen.height - 220;
        }
        int byWidth = (width - 6 * columns - 62) / Math.max(1, columns);
        int byHeight = (height - 6 * rows - 54) / Math.max(1, rows);
        return Math.max(18, Math.min(74, Math.min(byWidth, byHeight)));
    }

    private int pieceFontSize() {
        return Math.max(11, Math.min(30, (int) (cellSize * 0.46)));
    }
}
