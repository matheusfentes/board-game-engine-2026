package base;

import config.GameConfig;
import java.util.Scanner;
import table.Coordinates;
import controller.LineGameSession;
import ui.BoardPrinter;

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
            BoardPrinter.printCoordinateGrid(session.getRows(), session.getColumns(), session::getCell);
            System.out.println("Turno: " + session.getCurrentPlayer());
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
                        : "Casa (ex.: A1): ");
                String input = scanner.nextLine().trim();
                int row, column;
                if (session.isDropGame()) {
                    row = -1;
                    column = Coordinates.parseColumn(input);
                } else {
                    int[] position = Coordinates.parse(input);
                    row = position == null ? -1 : position[0];
                    column = position == null ? -1 : position[1];
                }
                String message = session.play(row, column);
                if (!message.isEmpty()) System.out.println(message);
            }
        }
        BoardPrinter.printCoordinateGrid(session.getRows(), session.getColumns(), session::getCell);
        System.out.println(session.getStatus());
    }
}
