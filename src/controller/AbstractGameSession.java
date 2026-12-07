package controller;

import config.GameConfig;
import java.util.Objects;
import table.Board;
import table.Player;

/**
 * Compartilha o estado comum de tabuleiro, participantes e turno entre sessoes.
 */
public abstract class AbstractGameSession {
    protected final GameConfig config;
    protected final Board board;
    private final Player[] participants;
    private int activeParticipantIndex;

    protected AbstractGameSession(GameConfig config, Board board, Player[] participants) {
        this.config = Objects.requireNonNull(config, "A sessao exige uma configuracao.");
        this.board = Objects.requireNonNull(board, "A sessao exige um tabuleiro.");
        this.participants = Objects.requireNonNull(participants, "A sessao exige participantes.").clone();
        if (this.participants.length == 0) throw new IllegalArgumentException("A sessao exige ao menos um participante.");

        activeParticipantIndex = -1;
        for (int i = 0; i < this.participants.length; i++) {
            if (this.participants[i].getColor().equalsIgnoreCase(config.turn.firstPlayer)) {
                activeParticipantIndex = i;
                break;
            }
        }
        if (activeParticipantIndex < 0)
            throw new IllegalArgumentException("O primeiro jogador configurado nao pertence a sessao.");
    }

    protected static Board createEmptyBoard(GameConfig config, Player[] participants) {
        return new Board(participants[0], participants[1], config.board.rows, config.board.columns);
    }

    public final int getRows() { return board.getBoardSizeLine(); }
    public final int getColumns() { return board.getBoardSizeCol(); }

    protected final Player getActiveParticipant() {
        return participants[activeParticipantIndex];
    }

    protected final Player getOtherParticipant() {
        return participants[(activeParticipantIndex + 1) % participants.length];
    }

    protected final Player getParticipantAt(int index) {
        return participants[index];
    }

    protected final Player getParticipantForColor(String color) {
        for (Player participant : participants) {
            if (participant.getColor().equalsIgnoreCase(color)) return participant;
        }
        throw new IllegalArgumentException("Nenhum participante corresponde a cor: " + color);
    }

    protected final int getActiveParticipantIndex() {
        return activeParticipantIndex;
    }

    protected final int getParticipantCount() {
        return participants.length;
    }

    protected final void advanceParticipant() {
        activeParticipantIndex = (activeParticipantIndex + 1) % participants.length;
    }
}
