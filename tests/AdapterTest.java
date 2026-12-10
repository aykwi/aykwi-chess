package dev.chess.stockfish;

import org.json.*;
import java.util.*;

public final class AdapterTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        UciEngine.Line parsed = UciEngine.parse("info depth 12 multipv 2 score cp -42 nodes 123 pv e7e8q a8b7");
        check(parsed != null && parsed.cp == -42 && parsed.rank == 2 && parsed.pv.get(0).equals("e7e8q"), "UCI parse/promotion");
        check(UciEngine.parse("info depth 12 score cp 50 lowerbound pv e2e4") == null, "Ignore bound scores");
        check(UciEngine.parse("info string hello") == null, "Ignore diagnostics");
        try (UciEngine engine = new UciEngine(args[0])) {
            List<UciEngine.Line> white = engine.analyze("6k1/5ppp/8/8/8/8/5PPP/3Q2K1 w - - 0 1", 12, 3, 500);
            check(white.size() == 3 && white.get(0).cp > 500, "White winning evaluation / MultiPV");
            List<UciEngine.Line> black = engine.analyze("3q2k1/5ppp/8/8/8/8/5PPP/6K1 b - - 0 1", 12, 3, 500);
            check(black.get(0).cp < -500, "Black score must use White perspective");
            List<UciEngine.Line> mate = engine.analyze("7k/8/5KQ1/8/8/8/8/8 w - - 0 1", 10, 1, 300);
            check(mate.get(0).mate != null && mate.get(0).mate == 1, "Mate in one");
            List<UciEngine.Line> blackMate = engine.analyze("8/8/8/8/8/5kq1/8/7K b - - 0 1", 10, 1, 300);
            check(blackMate.get(0).mate != null && blackMate.get(0).mate == -1, "Black mate uses negative White perspective");
            boolean rejected = false;
            try { engine.analyze("startpos\nquit", 5, 1, 100); } catch (IllegalArgumentException expected) { rejected = true; }
            check(rejected, "Reject command injection");
        }
        String fen = "6k1/5ppp/8/8/8/8/5PPP/3Q2K1 w - - 0 1";
        JSONObject position = new JSONObject().put("fen", fen).put("evals", new JSONArray())
            .put("classificationName", "BestMove").put("threats", new JSONArray())
            .put("playedMove", new JSONObject().put("moveLan", "g2g3").put("score", 0))
            .put("suggestedMove", new JSONObject().put("moveLan", "g2g3").put("score", 0));
        JSONObject root = new JSONObject().put("positions", new JSONArray().put(position))
            .put("tepOptions", new JSONObject().put("HandleContinuationsDepth", 10)).put("custom", "preserved");
        try (AnalysisAdapter adapter = new AnalysisAdapter(args[0])) {
            String result = adapter.transform(root.toString());
            JSONObject actual = new JSONObject(result);
            JSONObject current = actual.getJSONArray("positions").getJSONObject(0);
            check(actual.getString("custom").equals("preserved"), "Preserve metadata");
            check(current.getString("classificationName").equals("BestMove"), "Preserve CEE classification");
            check(current.getJSONArray("evals").length() == 3, "Three native board variants");
            check(actual.getJSONObject("tepOptions").getInt("HandleContinuationsDepth") <= 10, "Actual APK depth field");
            check(current.getJSONObject("bestMove").getString("moveLan").matches("[a-h][1-8][a-h][1-8][qrbn]?"), "Best move LAN");
            check(current.getJSONObject("playedMove").getDouble("score") > 5, "Played move score in pawns");
            check(adapter.transform(root.toString()).equals(result), "Cached result stable");
            boolean rejected = false;
            try { adapter.transform("{}"); } catch (JSONException expected) { rejected = true; }
            check(rejected, "Malformed payload falls back through bridge");
            System.out.println("PASS: real Stockfish UCI handshake, MultiPV, White/Black score, mate, injection, JSON schema, metadata, cache, malformed input");
            System.out.println(actual.toString(2));
        }
    }
}
