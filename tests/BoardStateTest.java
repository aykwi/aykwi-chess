package dev.chess.stockfish;

import java.util.concurrent.*;

public final class BoardStateTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        LatestPosition gate = new LatestPosition();
        long first = gate.select("position-A|settings-1");
        check(gate.select("position-A|settings-1") == first, "Redraw must not restart engine");
        CountDownLatch searching = new CountDownLatch(1), release = new CountDownLatch(1);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<Boolean> delayedResult = executor.submit(() -> { searching.countDown(); release.await(); return gate.accepts(first); });
            check(searching.await(1, TimeUnit.SECONDS), "Worker started");
            long moved = gate.select("position-B|settings-1");
            release.countDown();
            check(!delayedResult.get(1, TimeUnit.SECONDS), "Old result rejected after a real concurrent position change");
            check(gate.accepts(moved), "Current result accepted");
            long adjusted = gate.select("position-B|settings-2");
            check(!gate.accepts(moved) && gate.accepts(adjusted), "Settings changes invalidate previous calculation");
            gate.invalidate();
            check(!gate.accepts(adjusted), "Disable clears pending calculation");
            long enabled = gate.select("position-B|settings-2");
            check(gate.accepts(enabled) && enabled != adjusted, "Re-enable starts a fresh request");
        } finally { release.countDown(); executor.shutdownNow(); }
        EngineOptions bounded = new EngineOptions(false, false, 99, 99, 99999);
        check(bounded.arrows == 3 && bounded.depth == 24 && bounded.milliseconds == 2000 && !bounded.enabled && !bounded.allBoards, "Invalid persisted settings constrained");
        try (UciEngine engine = new UciEngine(args[0])) {
            check(engine.analyze("7k/6Q1/5K2/8/8/8/8/8 b - - 0 1", 12, 3, 200).isEmpty(), "Checkmate produces no arrow and no engine failure");
            check(!engine.analyze("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", 8, 2, 200).isEmpty(), "Engine remains usable after terminal position");
        }
        System.out.println("PASS: redraw stability, concurrent stale-result rejection, settings invalidation, disable/re-enable, bounded settings, terminal positions and UCI reuse");
    }
}
