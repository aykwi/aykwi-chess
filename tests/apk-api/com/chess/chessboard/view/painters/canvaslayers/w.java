package com.chess.chessboard.view.painters.canvaslayers;
import android.graphics.Canvas;
import android.graphics.Paint;
import com.chess.chessboard.vm.movesinput.z;
/** Records the call across the native renderer boundary in JVM tests. */
public final class w {
    public static int color, alpha;
    public static boolean flipped, fail;
    public static float square;
    public static void a(z arrow, Canvas canvas, boolean flip, float size, Paint paint) {
        color = paint.getColor(); alpha = paint.getAlpha(); flipped = flip; square = size;
        if (fail) throw new IllegalStateException("Test renderer failure");
    }
}
