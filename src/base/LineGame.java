package base;

import config.GameConfig;
import java.util.Scanner;
import table.Coordinates;
import controller.LineGameSession;
import ui.terminal.BoardPrinter;

/**
 * Adaptador de terminal para jogos genericos em grade configurados por JSON.
 */
public final class LineGame implements Game {
    private final GameConfig config;

    public LineGame(GameConfig config) {
        this.config = config;
    }

    public LineGameSession newSession() {
        return new LineGameSession(config);
    }

    @Override
    public void start(Scanner scanner) {
        System.out.println("Bem-vindo ao " + config.game + "!");
        LineGameSession session = newSession();
        while (!session.isOver()) {
            BoardPrinter.printConfigured(config.board.type, session);
            System.out.println(session.getStatus());
            int timeRemaining = session.getTimeRemainingSeconds();
            if (timeRemaining >= 0)
                System.out.println("Tempo restante: " + timeRemaining + " segundos.");
            if (session.isOriginSelectionRequired()) {
                System.out.print("Origem e destino (ex.: A1 B2): ");
                String[] parts = scanner.nextLine().trim().split("\\s+");
                if (parts.length != 2) {
                    System.out.println("Informe origem e destino separados por espaco.");
                    continue;
                }
                int[] from = Coordinates.parse(parts[0]);
                int[] to = Coordinates.parse(parts[1]);
                if (from == null || to == null) {
                    System.out.println("Coordenadas invalidas.");
                    continue;
                }
                String message = session.move(from[0], from[1], to[0], to[1]);
                if (!message.isEmpty()) System.out.println(message);
            } else {
                System.out.print(session.isDropGame()
                        ? "Coluna (A-" + Coordinates.columnName(config.board.columns - 1) + "): "
                        : config.board.type.equals(GameConfig.BoardConfig.MILL_BOARD)
                                ? "Ponto (ex.: a1): "
                                : "Casa (ex.: A1): ");
                String input = scanner.nextLine().trim();
                int row, column;
                if (session.isDropGame()) {
                    row = -1;
                    column = Coordinates.parseColumn(input);
                } else {
                    int[] position = parsePosition(input);
                    row = position == null ? -1 : position[0];
                    column = position == null ? -1 : position[1];
                }
                String message = session.play(row, column);
                if (!message.isEmpty()) System.out.println(message);
            }
        }
        BoardPrinter.printConfigured(config.board.type, session);
        System.out.println(session.getStatus());
    }

    private int[] parsePosition(String input) {
        if (!GameConfig.BoardConfig.MILL_BOARD.equals(config.board.type)) return Coordinates.parse(input);
        String text = input.trim().toLowerCase(java.util.Locale.ROOT);
        int split = 0;
        while (split < text.length() && Character.isLetter(text.charAt(split))) split++;
        if (split == 0 || split == text.length()) return null;
        int row = Coordinates.parseColumn(text.substring(0, split));
        if (row < 0) return null;
        try {
            int column = Integer.parseInt(text.substring(split));
            return column < 1 ? null : new int[] { row, column - 1 };
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
