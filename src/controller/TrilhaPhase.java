package controller;

/**
 * Mantem a fase de colocacao e o estado de captura pendente da Trilha.
 */
final class TrilhaPhase {
    private final int[] placedPerPlayer;
    private final int piecesPerPlayer;
    private boolean capturePending;

    TrilhaPhase(int participantCount, int piecesPerPlayer) {
        this.placedPerPlayer = new int[participantCount];
        this.piecesPerPlayer = piecesPerPlayer;
    }

    boolean isPlacing(int participantIndex) {
        return placedPerPlayer[participantIndex] < piecesPerPlayer;
    }

    int piecesRemaining(int participantIndex) {
        return piecesPerPlayer - placedPerPlayer[participantIndex];
    }

    void recordPlacement(int participantIndex) {
        placedPerPlayer[participantIndex]++;
    }

    boolean isCapturePending() { return capturePending; }
    void beginCapture() { capturePending = true; }
    void completeCapture() { capturePending = false; }
}
