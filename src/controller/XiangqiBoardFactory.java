package controller;

import config.GameConfig;
import pieces.Piece;
import pieces.PieceFactoryRegistry;
import table.Board;
import table.Player;

/**
 * Cria e popula o tabuleiro inicial do Xiangqi a partir da configuracao.
 */
public final class XiangqiBoardFactory {
    private XiangqiBoardFactory() { }

    public static Board create(GameConfig config, Player[] players) {
        Board board = new Board(players[0], players[1], config.board.rows, config.board.columns);
        if (config.initialPosition == null) return board;

        for (GameConfig.PlacementConfig placement : config.initialPosition) {
            Player owner = playerForColor(players, placement.player);
            GameConfig.PieceConfig definition = config.pieces.stream()
                    .filter(piece -> piece.name.equalsIgnoreCase(placement.piece))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Peca inicial nao configurada: " + placement.piece));
            Piece piece;
            if (PieceFactoryRegistry.supports(definition.name)) {
                piece = PieceFactoryRegistry.create(definition.name, definition.symbol, owner,
                        placement.row, placement.column, definition.movementRule);
            } else {
                String symbol = definition.symbol == null || definition.symbol.isBlank()
                        ? owner.getColor() : definition.symbol;
                piece = new Piece(symbol, owner, placement.row, placement.column, definition.movementRule);
            }
            if (!board.placePiece(placement.row, placement.column, piece))
                throw new IllegalArgumentException("Posicao inicial fora do tabuleiro: "
                        + placement.row + "," + placement.column);
        }
        return board;
    }

    private static Player playerForColor(Player[] players, String color) {
        for (Player player : players)
            if (player.getColor().equalsIgnoreCase(color)) return player;
        throw new IllegalArgumentException("Nenhum participante corresponde a cor: " + color);
    }
}
