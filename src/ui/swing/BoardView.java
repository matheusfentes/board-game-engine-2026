package ui.swing;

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
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.util.function.BiConsumer;
import rules.trilha.TrilhaRules;

/** Constroi e desenha o tabuleiro sem conter regras de partida. */
@SuppressWarnings("serial")
final class BoardView extends JPanel {
    private static final Color BACKGROUND = new Color(17, 24, 39);
    private static final Color LIGHT_SQUARE = new Color(245, 222, 179);
    private static final Color DARK_SQUARE = new Color(196, 137, 75);
    private static final Color SELECTED = new Color(250, 204, 21);
    private static final Color LEGAL = new Color(134, 239, 172);
    private static final Color[] PLAYER_BORDERS = {new Color(127, 29, 29), new Color(30, 58, 138)};
    private static final Color[] PLAYER_GLYPHS = {new Color(153, 27, 27), new Color(30, 58, 138)};
    private static final int CELL_GAP = 3;

    private JPanel grid;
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
                String coordinate = getCoordinate(row, column);
                boolean selected = session.isSelected(row, column);
                boolean legalDestination = session.isLegalDestination(row, column);
                cell.setToolTipText(legalDestination
                        ? coordinate + " - destino legal; clique para realizar a jogada"
                        : coordinate + (piece == null ? "" : " · " + piece));
                cell.setEnabled(!gameOver);
                cell.setText(piece != null ? piece : session.isMillBoard()
                        ? "" : "<html><span style='font-size:11pt;color:#1F2937'>" + coordinate + "</span></html>");
                int owner = session.getOwnerIndex(session.getCellOwner(row, column));
                cell.setForeground(piece == null ? new Color(31, 41, 55)
                        : PLAYER_GLYPHS[Math.max(0, owner) % PLAYER_GLYPHS.length]);
                Color border = legalDestination ? new Color(21, 128, 61)
                        : selected ? new Color(180, 83, 9)
                        : piece == null ? new Color(120, 78, 42)
                        : PLAYER_BORDERS[Math.max(0, owner) % PLAYER_BORDERS.length];
                int borderWidth = legalDestination || selected ? 4 : piece == null ? 1 : 3;
                if (cell instanceof MillNodeButton nodeButton) nodeButton.setOutline(border, borderWidth);
                else cell.setBorder(BorderFactory.createLineBorder(border, borderWidth));
                Color square = session.isMillBoard() ? LIGHT_SQUARE
                        : (row + column) % 2 == 0 ? LIGHT_SQUARE : DARK_SQUARE;
                if (selected) square = SELECTED;
                else if (legalDestination) square = LEGAL;
                cell.setBackground(square);
            }
        }
        grid.revalidate();
        repaint();
    }

    private void buildGrid() {
        if (session.isMillBoard()) {
            buildMillGrid();
            return;
        }

        buildSquareGrid();
    }

    private void buildSquareGrid() {
        grid = new JPanel(new GridBagLayout());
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

    private void buildMillGrid() {
        centeredGrid.removeAll();
        int rows = session.getRows();
        int columns = session.getColumns();
        cellSize = calculateCellSize(rows, columns);
        int nodeSize = Math.max(28, (int) (cellSize * 0.58));
        int labelSpace = Math.max(28, cellSize / 2);
        int firstCenterX = labelSpace + nodeSize / 2;
        int firstCenterY = labelSpace + nodeSize / 2;
        int width = firstCenterX + (columns - 1) * cellSize + nodeSize / 2 + 8;
        int height = firstCenterY + (rows - 1) * cellSize + nodeSize / 2 + 8;
        grid = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D drawing = (Graphics2D) graphics.create();
                drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                drawing.setColor(new Color(180, 133, 87));
                drawing.setStroke(new BasicStroke(Math.max(2f, cellSize / 24f),
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (TrilhaRules.BoardSegment segment : session.getMillSegments()) {
                    int startX = firstCenterX + segment.start().column() * cellSize;
                    int startY = firstCenterY + segment.start().row() * cellSize;
                    int endX = firstCenterX + segment.end().column() * cellSize;
                    int endY = firstCenterY + segment.end().row() * cellSize;
                    drawing.drawLine(startX, startY, endX, endY);
                }
                drawing.dispose();
            }
        };
        grid.setOpaque(true);
        grid.setBackground(BACKGROUND);
        grid.setPreferredSize(new Dimension(width, height));
        cells = new JButton[rows][columns];

        for (int column = 0; column < columns; column++) {
            JLabel label = createMillAxisLabel(Integer.toString(column + 1));
            label.setBounds(firstCenterX + column * cellSize - nodeSize / 2, 0, nodeSize, labelSpace);
            grid.add(label);
        }
        for (int row = 0; row < rows; row++) {
            JLabel label = createMillAxisLabel(Coordinates.columnName(row).toLowerCase(java.util.Locale.ROOT));
            label.setBounds(0, firstCenterY + row * cellSize - nodeSize / 2, labelSpace, nodeSize);
            grid.add(label);
        }
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (!session.isPlayable(row, column)) continue;
                MillNodeButton cell = new MillNodeButton(nodeSize);
                cell.setPreferredSize(new Dimension(nodeSize, nodeSize));
                cell.setToolTipText(getCoordinate(row, column));
                final int targetRow = row;
                final int targetColumn = column;
                cell.addActionListener(event -> onCellClick.accept(targetRow, targetColumn));
                int centerX = firstCenterX + column * cellSize;
                int centerY = firstCenterY + row * cellSize;
                cell.setBounds(centerX - nodeSize / 2, centerY - nodeSize / 2, nodeSize, nodeSize);
                cells[row][column] = cell;
                grid.add(cell);
            }
        }
        centeredGrid.add(grid);
        centeredGrid.revalidate();
        centeredGrid.repaint();
    }

    private JLabel createMillAxisLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(new Color(156, 163, 175));
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        return label;
    }

    private String getCoordinate(int row, int column) {
        return session.isMillBoard()
                ? Coordinates.columnName(row).toLowerCase(java.util.Locale.ROOT) + (column + 1)
                : Coordinates.format(row, column);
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

    private static final class MillNodeButton extends JButton {
        private Color outline = new Color(120, 78, 42);
        private int outlineWidth = 2;

        private MillNodeButton(int diameter) {
            SwingButtonStyles.styleBoardNode(this, diameter);
        }

        private void setOutline(Color color, int width) {
            outline = color;
            outlineWidth = width;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawing.setColor(getBackground());
            drawing.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
            String symbol = getText();
            if (symbol != null && !symbol.isEmpty()) {
                drawing.setFont(getFont());
                drawing.setColor(isEnabled() ? getForeground() : getForeground().darker());
                java.awt.FontMetrics metrics = drawing.getFontMetrics();
                int x = (getWidth() - metrics.stringWidth(symbol)) / 2;
                int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                drawing.drawString(symbol, x, y);
            }
            drawing.setColor(outline);
            drawing.setStroke(new BasicStroke(outlineWidth));
            drawing.drawOval(outlineWidth / 2, outlineWidth / 2,
                    getWidth() - outlineWidth, getHeight() - outlineWidth);
            drawing.dispose();
        }
    }
}
