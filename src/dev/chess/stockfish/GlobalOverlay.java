package dev.chess.stockfish;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.View;
import com.chess.chessboard.variants.e;
import com.chess.chessboard.vm.movesinput.z;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.*;

/** UI-thread board observer with one serialized, debounced background UCI session. */
public final class GlobalOverlay {
    private static final String TAG = "ChessStockfish";
    private static final Map<View, BoardState> BOARDS = new WeakHashMap<>();
    private static final ScheduledExecutorService WORKER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "stockfish-board-worker"); thread.setDaemon(true); return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static String executable;
    private static UciEngine engine;
    private static final Map<String,List<String>> EXTERNAL = new LinkedHashMap<String,List<String>>(96,.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,List<String>> entry) { return size()>96; }
    };
    static void acceptExternal(String fen,List<String> roots) {
        MAIN.post(() -> {
            EXTERNAL.put(fen,roots);
            for(View board:BOARDS.keySet()) board.invalidate();
        });
    }
    private static final Map<String, List<String>> CACHE = new LinkedHashMap<String, List<String>>(96, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, List<String>> entry) { return size() > 96; }
    };

    private static final class BoardState {
        final LatestPosition gate = new LatestPosition();
        String key = "";
        List<String> roots = Collections.emptyList();
        List<z> arrows = Collections.emptyList();
        ScheduledFuture<?> pending;
        long retryAfter;
    }

    public static void initialize(Context context, String path) {
        executable = path;
        SettingsPanel.initialize(context);
        PAINT.setStyle(Paint.Style.FILL);
        EngineOptions.overlayActive = true;
        Log.i(TAG, "Global board overlay ready; scope=" + (EngineOptions.current.allBoards ? "all boards" : "analysis"));
    }

    public static void refresh() {
        for (Map.Entry<View, BoardState> entry : BOARDS.entrySet()) {
            BoardState state = entry.getValue(); state.gate.invalidate(); state.key = "";
            state.roots = Collections.emptyList(); state.arrows = Collections.emptyList();
            if (state.pending != null) state.pending.cancel(false);
            entry.getKey().invalidate();
        }
    }

    public static void drawLegacy(View view, Canvas canvas) {
        try {
            com.chess.chessboard.view.ChessBoardView board = (com.chess.chessboard.view.ChessBoardView) view;
            com.chess.chessboard.vm.movesinput.y display = board.getPosition();
            if (display == null) return;
            // Match the position actually painted by the legacy board, including premove previews.
            draw(view, canvas, display.d, board.getFlipBoard(), 0, 0, board.getDrawDelegate().getSquareSize());
        } catch (RuntimeException failure) { Log.w(TAG, "Legacy board overlay: " + failure); }
    }

    public static void drawModern(View view, Canvas canvas) {
        try {
            com.chess.chessboard.v2.ChessBoardView board = (com.chess.chessboard.v2.ChessBoardView) view;
            draw(view, canvas, board.getPosition(), board.b(), board.f.left, board.f.top, board.getSquareSize());
        } catch (RuntimeException failure) { Log.w(TAG, "Modern board overlay: " + failure); }
    }

    private static boolean analysisScreen(Context context) {
        while (context instanceof ContextWrapper) {
            if (context.getClass().getName().toLowerCase(Locale.ROOT).contains("analysis")) return true;
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == context) break;
            context = base;
        }
        return context.getClass().getName().toLowerCase(Locale.ROOT).contains("analysis");
    }

    private static void draw(View view, Canvas canvas, e position, boolean flipped, float left, float top, float square) {
        EngineOptions options = EngineOptions.current;
        if (!EngineOptions.overlayActive || !options.enabled || position == null || square <= 0 || !view.isShown()) return;
        // Ignore miniature preview boards: they can appear by the dozen in scrolling lists.
        if (square * 8 < view.getResources().getDisplayMetrics().density * 160) return;
        if (!options.allBoards && !analysisScreen(view.getContext())) return;
        String fen = position.o();
        if (!standardFen(fen)) return;
        String key = fen + "|" + options.key();
        BoardState state = BOARDS.get(view);
        if (state == null) { state = new BoardState(); BOARDS.put(view, state); }
        List<String> external=EXTERNAL.get(fen);
        if(external!=null && FeatureIntegration.cloudApplies(view.getContext())) {
            if(!(key+"|cloud").equals(state.key) || state.roots!=external) {
                if(state.pending!=null) state.pending.cancel(false);
                state.gate.invalidate(); state.key=key+"|cloud"; state.roots=external;
                state.arrows=NativeArrows.fromRoots(external,position,options.arrows);
                Log.i(TAG,"Cloud hints applied: "+state.arrows.size()+" candidates");
            }
            paint(canvas,state.arrows,flipped,left,top,square); return;
        }
        boolean changed = !key.equals(state.key);
        if (changed || (state.retryAfter != 0 && System.nanoTime() >= state.retryAfter)) {
            state.key = key; state.roots = Collections.emptyList(); state.arrows = Collections.emptyList(); state.retryAfter = 0;
            if (state.pending != null) state.pending.cancel(false);
            state.gate.invalidate();
            long token = state.gate.select(key);
            BoardState selected = state;
            WeakReference<View> weakView = new WeakReference<>(view);
            state.pending = WORKER.schedule(() -> calculate(selected, token, weakView, fen, key, options), 120, TimeUnit.MILLISECONDS);
        }
        if (state.arrows.isEmpty() && !state.roots.isEmpty()) state.arrows = NativeArrows.fromRoots(state.roots, position, options.arrows);
        paint(canvas,state.arrows,flipped,left,top,square);
    }
    private static void paint(Canvas canvas,List<z> arrows,boolean flipped,float left,float top,float square) {
        int save = canvas.save();
        try {
            canvas.translate(left, top);
            for (z arrow : arrows) NativeArrows.draw(arrow, canvas, flipped, square, PAINT);
        } finally { canvas.restoreToCount(save); }
    }

    static boolean standardFen(String fen) {
        if (fen == null || fen.indexOf('\n') >= 0 || fen.indexOf('\r') >= 0) return false;
        String[] parts = fen.split("\\s+");
        return parts.length == 6 && parts[0].matches("[prnbqkPRNBQK1-8/]+")
            && (parts[1].equals("w") || parts[1].equals("b")) && parts[2].matches("[-KQkq]+");
    }

    private static void calculate(BoardState state, long token, WeakReference<View> weakView, String fen, String key, EngineOptions options) {
        if (!state.gate.accepts(token) || weakView.get() == null) return;
        long started = System.nanoTime();
        try {
            List<String> roots = CACHE.get(key);
            if (roots == null) {
                if (engine == null) engine = new UciEngine(executable);
                roots = new ArrayList<>();
                for (UciEngine.Line line : engine.analyze(fen, options.depth, options.arrows, options.milliseconds))
                    if (!line.pv.isEmpty()) roots.add(line.pv.get(0));
                CACHE.put(key, roots);
            }
            List<String> result = Collections.unmodifiableList(new ArrayList<>(roots));
            MAIN.post(() -> {
                View view = weakView.get();
                if (view == null || !state.gate.accepts(token)) return;
                if (!view.isAttachedToWindow()) { state.retryAfter = 1; return; }
                state.roots = result; state.arrows = Collections.emptyList(); view.invalidate();
                Log.i(TAG, "Board hints applied: " + result.size() + " candidates, " + (System.nanoTime() - started) / 1000000 + "ms");
            });
        } catch (Exception failure) {
            if (engine != null) engine.close(); engine = null;
            Log.w(TAG, "Board engine unavailable: " + failure);
            MAIN.post(() -> {
                View view = weakView.get();
                if (view == null || !state.gate.accepts(token)) return;
                state.retryAfter = System.nanoTime() + 5000000000L;
                view.postInvalidateDelayed(5000);
            });
        }
    }
}
