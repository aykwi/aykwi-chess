package dev.chess.stockfish;

/** Immutable snapshot shared by the UI, engine worker and analysis adapter. */
public final class EngineOptions {
    public static final EngineOptions DEFAULT = new EngineOptions(true, true, 3, 18, 650);
    public static volatile EngineOptions current = DEFAULT;
    public static volatile boolean overlayActive;
    public final boolean enabled, allBoards;
    public final int arrows, depth, milliseconds;

    public EngineOptions(boolean enabled, boolean allBoards, int arrows, int depth, int milliseconds) {
        this.enabled = enabled; this.allBoards = allBoards;
        this.arrows = Math.max(1, Math.min(3, arrows));
        this.depth = Math.max(6, Math.min(24, depth));
        this.milliseconds = Math.max(200, Math.min(2000, milliseconds));
    }
    public String key() { return enabled + "|" + allBoards + "|" + arrows + "|" + depth + "|" + milliseconds; }
}
