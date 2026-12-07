package base;

import config.GameConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import pieces.Piece;
import rules.capture.CaptureRuleRegistry;
import rules.draw.DrawConditionRegistry;
import rules.movement.MovementRuleRegistry;
import rules.win.WinConditionRegistry;
import table.Board;
import table.Coordinates;
import table.Player;
import table.RuleSet;

/**
 * Motor generico de jogos em grade configuravel via JSON (alinhamento, movimento e captura).
 */
public final class LineGame implements Game {
    private final GameConfig config;

    public LineGame(GameConfig config) {
        this.config = config;
    }

    public Session newSession() {
        return new Session(config);
    }

    @Override
    public void start(Scanner scanner) {
        Session session = newSession();
        while (!session.isOver()) {
            session.printBoard();
            System.out.println("Turno: " + session.currentPlayer());
            if (session.requiresOriginSelection()) {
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
                String msg = session.move(from[0], from[1], to[0], to[1]);
                if (!msg.isEmpty()) System.out.println(msg);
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
        session.printBoard();
        System.out.println(session.status());
    }

    /**
     * Estado isolado de uma partida generica em grade, apoiado nos registros polimorficos de regras.
     */
    public static final class Session {
        private final GameConfig config;
        private final Board board;
        private final Map<String, Player> playersBySymbol = new HashMap<>();
        private final Map<Piece, String> pieceRuleByInstance = new HashMap<>();
        private int turn;
        private int turnsWithoutCapture;
        private String winner;
        private boolean draw;
        private Piece chainPiece;

        Session(GameConfig config) {
            this.config = config;
            String s1 = config.players.symbols.get(0);
            String s2 = config.players.symbols.get(1);
            Player p1 = new Player(s1, 1, s1);
            Player p2 = new Player(s2, 2, s2);
            playersBySymbol.put(p1.getColor(), p1);
            playersBySymbol.put(p2.getColor(), p2);

            RuleSet ruleSet = new RuleSet(config);
            this.board = new Board(p1, p2, ruleSet, config);
            this.turn = config.players.symbols.indexOf(config.turn.firstPlayer);
            populateInitialPieces(ruleSet);
        }

        private void populateInitialPieces(RuleSet ruleSet) {
            if (config.initialPosition == null) return;
            for (GameConfig.PlacementConfig placement : config.initialPosition) {
                Player owner = playersBySymbol.get(placement.player);
                String symbol = resolvePieceSymbol(placement.piece, owner.getColor());
                String moveRule = resolvePieceMovementRule(placement.piece);
                Piece piece = new Piece(symbol, ruleSet, owner, placement.row, placement.column, moveRule);
                pieceRuleByInstance.put(piece, moveRule);
                board.placePiece(placement.row, placement.column, piece);
            }
        }

        private String resolvePieceSymbol(String pieceName, String playerSymbol) {
            if (config.pieces != null) {
                for (GameConfig.PieceConfig pc : config.pieces) {
                    if (pc.name.equalsIgnoreCase(pieceName) && pc.symbol != null && !pc.symbol.isBlank()) {
                        return pc.symbol;
                    }
                }
            }
            return playerSymbol;
        }

        private String resolvePieceMovementRule(String pieceName) {
            if (config.pieces != null) {
                for (GameConfig.PieceConfig pc : config.pieces) {
                    if (pc.name.equalsIgnoreCase(pieceName) && pc.movementRule != null) {
                        return pc.movementRule;
                    }
                }
            }
            return config.rules.movementRule.get(0);
        }

        public int rows() { return board.getBoardSizeLine(); }
        public int columns() { return board.getBoardSizeCol(); }
        public boolean isDropGame() { return "DROP".equalsIgnoreCase(config.rules.placement); }
        public boolean requiresOriginSelection() { return "FIXED".equalsIgnoreCase(config.rules.placement); }

        public String cell(int row, int col) {
            Piece p = board.getPiece(row, col);
            return p == null ? null : p.getPlainSymbol();
        }

        public String cellOwner(int row, int col) {
            Piece p = board.getPiece(row, col);
            return p == null ? null : p.getPlayer().getColor();
        }

       public boolean isLegalDestination(int fromRow, int fromCol, int toRow, int toCol) {
            if (!requiresOriginSelection() || !isInside(fromRow, fromCol) || !isInside(toRow, toCol)) return false;
            if (fromRow == toRow && fromCol == toCol) return false;
            Piece piece = board.getPiece(fromRow, fromCol);
            if (piece == null || !piece.getPlayer().getColor().equals(currentPlayer())) return false;
            if (chainPiece != null && piece != chainPiece) return false;
            if (chainPiece != null) return canJumpCapture(piece, toRow, toCol);
            Piece target = board.getPiece(toRow, toCol);
            if (target != null) return canMoveTo(piece, toRow, toCol) && canCaptureAt(piece, toRow, toCol);
            return canJumpCapture(piece, toRow, toCol) || canMoveTo(piece, toRow, toCol);
        }

        public String currentPlayer() { return config.players.symbols.get(turn); }
        public boolean isOver() { return winner != null || draw; }

        public String status() {
            if (winner != null) return winner + " venceu!";
            if (draw) return "Empate atingido pela regra configurada.";
            if (chainPiece != null) return "Turno de " + currentPlayer() + " (continue a captura em cadeia)";
            return "Turno de " + currentPlayer();
        }

        /**
         * Jogada de colocacao de peca (DROP ou EMPTY_POSITION).
         */
        public String play(int row, int column) {
            if (isOver()) return "A partida ja terminou.";
            if (requiresOriginSelection()) return "Este jogo exige mover uma peca existente.";
            if (column < 0 || column >= columns()) return "Coluna fora do tabuleiro.";

            if (isDropGame()) {
                if (row != -1) return "Informe apenas a coluna.";
                row = rows() - 1;
                while (row >= 0 && board.getPiece(row, column) != null) row--;
                if (row < 0) return "Coluna cheia.";
            }

            if (row < 0 || row >= rows()) return "Linha fora do tabuleiro.";
            if (board.getPiece(row, column) != null) return "A casa ja esta ocupada.";

            Player active = playersBySymbol.get(currentPlayer());
            Piece placed = new Piece(active.getColor(), board.getRuleSet(), active, row, column);
            board.placePiece(row, column, placed);
            turnsWithoutCapture++;

            evaluateEndOfTurn(active);
            return "";
        }

public String move(int fromRow, int fromCol, int toRow, int toCol) {
            if (isOver()) return "A partida ja terminou.";
            if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) return "Posicao fora do tabuleiro.";
            if (fromRow == toRow && fromCol == toCol) return "Origem e destino sao iguais.";

            Piece piece = board.getPiece(fromRow, fromCol);
            if (piece == null) return "Nao ha peca na casa de origem.";
            if (!piece.getPlayer().getColor().equals(currentPlayer())) return "Essa peca pertence ao adversario.";
            if (chainPiece != null && piece != chainPiece) return "Continue capturando com a mesma peca.";

            Piece target = board.getPiece(toRow, toCol);
            boolean captured = false;
            boolean usedJump = false;

            if (chainPiece != null) {
                if (!canJumpCapture(piece, toRow, toCol)) return "Voce deve realizar outro salto de captura.";
                int midR = fromRow + Integer.compare(toRow - fromRow, 0);
                int midC = fromCol + Integer.compare(toCol - fromCol, 0);
                board.removePiece(midR, midC);
                captured = true;
                usedJump = true;
            } else if (target != null) {
                if (!canMoveTo(piece, toRow, toCol) || !canCaptureAt(piece, toRow, toCol)) {
                    return "Captura invalida nessa posicao.";
                }
                target.capturedPiece();
                captured = true;
            } else if (canJumpCapture(piece, toRow, toCol)) {
                int midR = fromRow + Integer.compare(toRow - fromRow, 0);
                int midC = fromCol + Integer.compare(toCol - fromCol, 0);
                board.removePiece(midR, midC);
                captured = true;
                usedJump = true;
            } else if (!canMoveTo(piece, toRow, toCol)) {
                return "Movimento invalido para essa peca.";
            }

            board.removePiece(fromRow, fromCol);
            board.placePiece(toRow, toCol, piece);

            if (captured) turnsWithoutCapture = 0;
            else turnsWithoutCapture++;

            boolean hasChainRule = config.rules.captureRule.stream()
                    .anyMatch(r -> "JUMP_OVER_CHAIN".equalsIgnoreCase(r));
            if (usedJump && hasChainRule && hasAnyJump(piece)) {
                chainPiece = piece;
                return "";
            }

            chainPiece = null;
            evaluateEndOfTurn(piece.getPlayer());
            return "";
        }

        private boolean canJumpCapture(Piece attacker, int toRow, int toCol) {
            for (String capId : config.rules.captureRule) {
                if (("JUMP_OVER".equalsIgnoreCase(capId) || "JUMP_OVER_CHAIN".equalsIgnoreCase(capId))
                        && CaptureRuleRegistry.allows(capId, attacker, toRow, toCol, board)) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasAnyJump(Piece piece) {
            for (int r = 0; r < rows(); r++) {
                for (int c = 0; c < columns(); c++) {
                    if (canJumpCapture(piece, r, c)) return true;
                }
            }
            return false;
        }

        private boolean hasAnyLegalAction(String playerSymbol) {
            for (int r = 0; r < rows(); r++) {
                for (int c = 0; c < columns(); c++) {
                    Piece p = board.getPiece(r, c);
                    if (p == null || !p.getPlayer().getColor().equals(playerSymbol)) continue;
                    for (int tr = 0; tr < rows(); tr++) {
                        for (int tc = 0; tc < columns(); tc++) {
                            if (isLegalDestination(r, c, tr, tc)) return true;
                        }
                    }
                }
            }
            return false;
        }

        private boolean canMoveTo(Piece piece, int toRow, int toCol) {
            String customRule = pieceRuleByInstance.get(piece);
            List<String> rules = customRule != null ? List.of(customRule) : config.rules.movementRule;
            for (String ruleId : rules) {
                if (MovementRuleRegistry.allows(ruleId, piece, toRow, toCol, board)) return true;
            }
            return false;
        }

        private boolean canCaptureAt(Piece attacker, int toRow, int toCol) {
            for (String capId : config.rules.captureRule) {
                if ("JUMP_OVER".equalsIgnoreCase(capId) || "JUMP_OVER_CHAIN".equalsIgnoreCase(capId)) continue;
                if (CaptureRuleRegistry.allows(capId, attacker, toRow, toCol, board)) return true;
            }
            return false;
        }

        private void evaluateEndOfTurn(Player active) {
            String winType = config.rules.winCondition.type;
            int winParam = config.rules.winCondition.quantity;
            if (WinConditionRegistry.isSatisfied(winType, board, active, winParam)) {
                winner = active.getColor();
                return;
            }
            if (config.rules.additionalWinCondition != null) {
                String addType = config.rules.additionalWinCondition.type;
                int addParam = config.rules.additionalWinCondition.quantity;
                if (WinConditionRegistry.isSatisfied(addType, board, active, addParam)) {
                    winner = active.getColor();
                    return;
                }
            }
            String drawType = config.rules.drawCondition.type;
            int drawTurns = config.rules.drawCondition.turns;
            if (DrawConditionRegistry.isSatisfied(drawType, board, turnsWithoutCapture, drawTurns)) {
                draw = true;
                return;
            }
            turn = (turn + 1) % config.players.count;
            if (requiresOriginSelection() && !hasAnyLegalAction(currentPlayer())) {
                winner = active.getColor();
            }
        }

        private boolean isInside(int r, int c) {
            return r >= 0 && r < rows() && c >= 0 && c < columns();
        }

        public void printBoard() {
            int cellWidth = 2;
            for (int row = 0; row < rows(); row++) {
                for (int col = 0; col < columns(); col++) {
                    String val = cell(row, col);
                    cellWidth = Math.max(cellWidth, val == null ? 1 : val.length());
                }
            }
            int rowWidth = Integer.toString(rows()).length();
            System.out.print(" ".repeat(rowWidth + 2));
            for (int col = 0; col < columns(); col++) {
                System.out.printf("%-" + cellWidth + "s ", Coordinates.columnName(col));
            }
            System.out.println();
            for (int row = 0; row < rows(); row++) {
                System.out.printf("%" + rowWidth + "d  ", row + 1);
                for (int col = 0; col < columns(); col++) {
                    String value = cell(row, col) == null ? "." : cell(row, col);
                    System.out.printf("%-" + cellWidth + "s ", value);
                }
                System.out.println();
            }
        }
    }
}