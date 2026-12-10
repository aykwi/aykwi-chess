package dev.chess.stockfish;

import java.util.*;
import org.json.*;

/** Retains CEE metadata, replaces numerical evaluation and current-position PVs. */
public final class AnalysisAdapter implements AutoCloseable {
    private UciEngine engine;
    private final String executable;
    private final Map<String, List<UciEngine.Line>> cache = new LinkedHashMap<String, List<UciEngine.Line>>(128, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, List<UciEngine.Line>> entry) { return size() > 96; }
    };

    public AnalysisAdapter(String executable) { this.executable = executable; }

    public synchronized String transform(String original) throws Exception {
        JSONObject root = new JSONObject(original);
        JSONArray positions = root.getJSONArray("positions");
        if (positions.length() == 0 || positions.length() > 8) throw new IllegalArgumentException("Unexpected analysis history size");
        EngineOptions settings = EngineOptions.current;
        int depth = settings.depth;
        JSONObject options = root.optJSONObject("tepOptions");
        if (options != null) depth = Math.min(settings.depth, Math.max(1, Math.min(24, options.optInt("HandleContinuationsDepth", settings.depth))));
        int reached = 24;
        for (int i = 0; i < positions.length(); i++) {
            JSONObject position = positions.getJSONObject(i);
            String fen = position.getString("fen");
            // Standard chess only. Preserve CEE for variants with nonstandard castling rights.
            String[] fields = fen.split("\\s+");
            if (fields.length != 6 || !fields[2].matches("[-KQkq]+")) throw new IllegalArgumentException("Unsupported variant FEN");
            String key = fen + "|" + depth + "|" + settings.arrows + "|" + settings.milliseconds;
            List<UciEngine.Line> lines = cache.get(key);
            if (lines == null) {
                if (engine == null) engine = new UciEngine(executable);
                lines = engine.analyze(fen, depth, settings.arrows, settings.milliseconds);
                cache.put(key, lines);
            }
            JSONArray evaluations = new JSONArray();
            for (UciEngine.Line line : lines) evaluations.put(evaluation(line));
            position.put("evals", evaluations);
            UciEngine.Line best = lines.get(0);
            reached = Math.min(reached, best.depth);
            position.put("bestMove", move(best));
            // playedMove refers to the move leading INTO this FEN; its score is this position's score.
            JSONObject played = position.optJSONObject("playedMove");
            if (played != null) {
                played.put("score", best.cp / 100.0);
                played.put("mateIn", best.mate == null ? JSONObject.NULL : best.mate);
                played.put("eval", evaluation(best));
                played.put("depth", best.depth);
            }
            // Suggested moves and classifications are proprietary CEE annotations. Preserve them.
        }
        if (options == null) { options = new JSONObject(); root.put("tepOptions", options); }
        options.put("HandleContinuationsDepth", reached);
        root.put("_evaluationEngine", "Stockfish 19");
        return root.toString();
    }

    private static JSONObject evaluation(UciEngine.Line line) throws JSONException {
        return new JSONObject().put("cp", line.cp).put("pv", new JSONArray(line.pv))
            .put("mateIn", line.mate == null ? JSONObject.NULL : line.mate);
    }

    private static JSONObject move(UciEngine.Line line) throws JSONException {
        return new JSONObject().put("moveLan", line.pv.get(0)).put("score", line.cp / 100.0)
            .put("mateIn", line.mate == null ? JSONObject.NULL : line.mate)
            .put("eval", evaluation(line)).put("depth", line.depth);
    }

    @Override public synchronized void close() { if (engine != null) engine.close(); engine = null; cache.clear(); }
}
