package dev.chess.stockfish;
import android.graphics.*;
import com.chess.chessboard.variants.e;
import com.chess.chessboard.vm.movesinput.z;
import com.chess.chessboard.view.painters.canvaslayers.w;
import com.chess.compengine.k1;
import java.util.*;

public final class NativeArrowsTest {
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static k1 path(String... moves) { return new k1(Arrays.asList(moves)); }
    public static void main(String[] args) throws Exception {
        e position = root -> !root.equals("a2a3");
        List<z> arrows = NativeArrows.fromPaths(Arrays.asList(null, path(), path("garbage"), path("a1a2"), path("a2a3"),
            path("e2e4", "e7e5"), path("e2e4"), path("d2d4"), path("g1f3"), path("b1c3")), position);
        check(arrows.size() == 3, "Three distinct valid root moves despite invalid, duplicate and unsupported candidates");
        check(arrows.get(2).root.equals("e2e4"), "Strongest arrow drawn last");
        check(arrows.get(2).d > arrows.get(1).d && arrows.get(1).d > arrows.get(0).d, "Strength order visible through opacity");
        check(!arrows.get(2).c.equals(arrows.get(1).c) && !arrows.get(1).c.equals(arrows.get(0).c), "Distinct rank colors");
        NativeArrows.setColorblind(true);
        List<z> accessible = NativeArrows.fromRoots(Arrays.asList("e2e4", "d2d4", "g1f3"), position, 3);
        check(accessible.get(2).c == 0xffd55e00 && accessible.get(1).c == 0xff009e73 && accessible.get(0).c == 0xff0072b2, "Accessible palette applies to all three own hints");
        NativeArrows.setColorblind(false);
        check(NativeArrows.fromRoots(Arrays.asList("e2e4", "d2d4", "g1f3"), position, 3).get(2).c.equals(arrows.get(2).c), "Turning accessible palette off restores original hint colours");
        check(NativeArrows.fromPaths(Arrays.asList(path("e7e8q"), path("e7e8n")), position).size() == 1, "Promotion arrows with identical geometry do not overlap");
        check(NativeArrows.fromPaths(Arrays.asList(path("h8g8")), position).size() == 1, "Single legal candidate");
        check(NativeArrows.fromPaths(null, position).isEmpty(), "Empty analysis");
        EngineOptions.current = new EngineOptions(true, true, 1, 18, 650);
        check(NativeArrows.fromPaths(Arrays.asList(path("e2e4"), path("d2d4")), position).size() == 1, "Settings count limits arrows");
        EngineOptions.current = new EngineOptions(false, true, 3, 18, 650);
        check(NativeArrows.fromRoots(Arrays.asList("e2e4", "d2d4"), position, 3).isEmpty(), "Master switch hides every arrow");
        EngineOptions.current = EngineOptions.DEFAULT;
        EngineOptions.overlayActive = true;
        check(NativeArrows.fromPaths(Arrays.asList(path("e2e4")), position).isEmpty(), "Native analysis arrows suppressed when global overlay owns them");
        EngineOptions.overlayActive = false;
        check(NativeArrows.preserveStyle(arrows.get(2), 0xff0000ff, null, 59) == arrows.get(2), "Legacy activity preserves rank style");
        z plain = new z("e2e4", null, null);
        check(NativeArrows.preserveStyle(plain, 0xff0000ff, null, 59).c == 0xff0000ff, "Legacy fallback retains original tint");
        Paint paint = new Paint(); paint.setColor(0x77334455);
        NativeArrows.draw(arrows.get(2), new Canvas(), true, 64f, paint);
        check(w.flipped && w.square == 64f, "Orientation and board scale forwarded unchanged");
        check(w.alpha == Math.round(arrows.get(2).d * 255) && (w.color & 0xffffff) == (arrows.get(2).c & 0xffffff), "Per-arrow style reaches renderer");
        check(paint.getColor() == 0x77334455, "Paint restored after drawing");
        w.fail = true;
        try { NativeArrows.draw(arrows.get(0), new Canvas(), false, 32f, paint); } catch (IllegalStateException expected) { }
        check(paint.getColor() == 0x77334455, "Paint restored even after renderer exception");
        w.fail = false;
        try (UciEngine engine = new UciEngine(args[0])) {
            List<k1> paths = new ArrayList<>();
            for (UciEngine.Line line : engine.analyze("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", 10, 3, 500)) paths.add(new k1(line.pv));
            List<z> actual = NativeArrows.fromPaths(paths, position);
            check(actual.size() == 3, "Real Stockfish MultiPV reaches all three arrow candidates");
        }
        System.out.println("PASS: MultiPV arrow selection, deduplication, promotion overlap, invalid/unsupported moves, fewer legal moves, rank styles, legacy tint, orientation forwarding, paint isolation, real Stockfish roots");
    }
}
