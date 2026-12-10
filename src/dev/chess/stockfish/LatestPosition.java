package dev.chess.stockfish;

/** Small generation gate: results of old positions/settings may never reach a board. */
public final class LatestPosition {
    private volatile String key = "";
    private volatile long generation;
    public synchronized long select(String next) {
        if (!key.equals(next)) { key = next; generation++; }
        return generation;
    }
    public boolean accepts(long token) { return token == generation; }
    public synchronized void invalidate() { key = ""; generation++; }
}
