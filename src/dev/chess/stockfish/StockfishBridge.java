package dev.chess.stockfish;

import android.content.Context;
import android.os.Looper;
import android.util.Log;
import java.io.File;

/** Application initialization and the existing analysis JSON integration. */
public final class StockfishBridge {
    private static final String TAG = "ChessStockfish";
    private static AnalysisAdapter adapter;
    private static long retryAfter;

    public static synchronized void initialize(Context context) {
        Appearance.initialize(context);
        NativeArrows.configure(context);
        File executable = new File(context.getApplicationInfo().nativeLibraryDir, "libstockfish.so");
        if (executable.isFile() && executable.canExecute()) {
            GlobalOverlay.initialize(context, executable.getAbsolutePath());
            adapter = new AnalysisAdapter(executable.getAbsolutePath());
            Log.i(TAG, "Stockfish 19 ready for native board analysis: " + executable);
        } else Log.w(TAG, "Stockfish executable missing: " + executable);
    }

    public static synchronized String transform(String json) {
        // Never block UI. Preserve the original result if this call site changes in a future APK.
        if (!EngineOptions.current.enabled || adapter == null || System.nanoTime() < retryAfter || Looper.myLooper() == Looper.getMainLooper()) return json;
        long started = System.nanoTime();
        try {
            String result = adapter.transform(json);
            Log.i(TAG, "Stockfish analysis applied in " + (System.nanoTime() - started) / 1000000 + "ms");
            return result;
        } catch (Exception error) {
            adapter.close();
            retryAfter = System.nanoTime() + 3000000000L;
            Log.w(TAG, "Using original CEE result: " + error);
            return json;
        }
    }
}
