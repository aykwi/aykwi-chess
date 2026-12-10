package dev.chess.stockfish;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import com.chess.chessboard.compengine.MoveConverterKt;
import com.chess.chessboard.variants.e;
import com.chess.chessboard.vm.movesinput.a0;
import com.chess.chessboard.vm.movesinput.z;
import com.chess.chessboard.view.painters.canvaslayers.w;
import com.chess.compengine.k1;
import java.util.*;

/** Version-specific adapter to the APK's existing move conversion and arrow geometry. */
public final class NativeArrows {
    // Fallbacks match the original resources; configure resolves the current theme's resources.
    private static volatile int[] colors = {0xcc9fcf3f, 0xcc48c1f9, 0xccffaa00};
    private static volatile boolean colorblind;
    public static boolean setColorblind(boolean enabled) { boolean changed=colorblind!=enabled; colorblind=enabled; return changed; }
    public static boolean isColorblind() { return colorblind; }
    private static final float[] OPACITY = {.92f, .72f, .52f};

    public static void configure(Context context) {
        colors = new int[] {context.getColor(0x7f060048), context.getColor(0x7f060047), context.getColor(0x7f06004d)};
    }

    public static List<z> fromPaths(List<k1> paths, e position) {
        if (EngineOptions.overlayActive) return Collections.emptyList();
        List<String> roots = new ArrayList<>();
        if (paths != null) for (k1 path : paths)
            if (path != null && path.a != null && !path.a.isEmpty()) roots.add(path.a.get(0));
        return fromRoots(roots, position, EngineOptions.current.arrows);
    }

    public static List<z> fromRoots(List<String> roots, e position, int maximum) {
        List<z> arrows = new ArrayList<>();
        if (!EngineOptions.current.enabled || roots == null || position == null) return arrows;
        Set<String> squares = new HashSet<>();
        int[] palette = colorblind ? new int[]{0xffd55e00,0xff009e73,0xff0072b2} : colors;
        for (String root : roots) {
            if (arrows.size() == Math.max(1, Math.min(3, maximum))) break;
            if (root == null || !root.matches("[a-h][1-8][a-h][1-8][qrbn]?")) continue;
            String geometry = root.substring(0, 4);
            if (squares.contains(geometry)) continue;
            try {
                com.chess.chessboard.l move = MoveConverterKt.b(position, root, true);
                if (move == null) continue;
                int rank = arrows.size();
                z arrow = z.a(a0.b(move), palette[rank], OPACITY[rank], 0);
                squares.add(geometry);
                // Paint the strongest recommendation last so shared shafts remain visible.
                arrows.add(0, arrow);
            } catch (RuntimeException ignored) {
                // A stale/unsupported move must not hide the other valid recommendations.
            }
        }
        return arrows;
    }

    /** The legacy activity adds a uniform blue tint; retain per-rank colors when present. */
    public static z preserveStyle(z arrow, Integer color, Float opacity, int mask) {
        return arrow.c != null && arrow.d != null ? arrow : z.a(arrow, color, opacity, mask);
    }

    /** The new analysis painter otherwise ignores the color and opacity on individual hints. */
    public static void draw(z arrow, Canvas canvas, boolean flipped, float squareSize, Paint paint) {
        int oldColor = paint.getColor();
        int oldAlpha = paint.getAlpha();
        try {
            if (arrow.c != null) paint.setColor(arrow.c);
            if (arrow.d != null) paint.setAlpha(Math.max(0, Math.min(255, Math.round(255 * arrow.d))));
            w.a(arrow, canvas, flipped, squareSize, paint);
        } finally {
            paint.setColor(oldColor);
            paint.setAlpha(oldAlpha);
        }
    }
}
