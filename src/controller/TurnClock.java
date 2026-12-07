package controller;

import java.util.Arrays;

/**
 * Mantem um relogio acumulado por participante e mede o tempo do turno ativo.
 */
final class TurnClock {
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private final long[] remainingNanos;
    private final boolean enabled;
    private long turnStartedAt;

    TurnClock(int secondsPerPlayer, int playerCount) {
        if (secondsPerPlayer < 0) throw new IllegalArgumentException("O tempo por jogador nao pode ser negativo.");
        if (playerCount < 1) throw new IllegalArgumentException("O relogio exige ao menos um jogador.");
        enabled = secondsPerPlayer > 0;
        remainingNanos = new long[playerCount];
        Arrays.fill(remainingNanos, secondsPerPlayer * NANOS_PER_SECOND);
        turnStartedAt = System.nanoTime();
    }

    int remainingSeconds(int playerIndex) {
        if (!enabled) return -1;
        long remaining = remainingNanos(playerIndex);
        if (remaining <= 0) return 0;
        return (int) ((remaining + NANOS_PER_SECOND - 1) / NANOS_PER_SECOND);
    }

    boolean isExpired(int playerIndex) {
        return enabled && remainingNanos(playerIndex) <= 0;
    }

    void finishTurn(int playerIndex) {
        if (!enabled) return;
        remainingNanos[playerIndex] = Math.max(0, remainingNanos(playerIndex));
        turnStartedAt = System.nanoTime();
    }

    private long remainingNanos(int playerIndex) {
        if (playerIndex < 0 || playerIndex >= remainingNanos.length)
            throw new IndexOutOfBoundsException("Indice de jogador fora do relogio: " + playerIndex);
        return remainingNanos[playerIndex] - (System.nanoTime() - turnStartedAt);
    }
}
