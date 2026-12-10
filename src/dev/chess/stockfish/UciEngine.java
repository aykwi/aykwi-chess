package dev.chess.stockfish;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** One serialized UCI session; bounded reads and searches, no Android dependencies. */
public final class UciEngine implements Closeable {
    private final Process process;
    private final BufferedWriter input;
    private final BlockingQueue<String> output = new LinkedBlockingQueue<>(4096);
    private static final String EOF = "\u0000EOF";

    public static final class Line {
        public int cp, depth, rank = 1;
        public Integer mate;
        public List<String> pv = new ArrayList<>();
    }

    public UciEngine(String executable) throws Exception {
        process = new ProcessBuilder(executable).redirectErrorStream(true).start();
        input = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), "UTF-8"));
        Thread reader = new Thread(() -> {
            try (BufferedReader stream = new BufferedReader(new InputStreamReader(process.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = stream.readLine()) != null) output.put(line);
            } catch (Exception ignored) {
            } finally { output.offer(EOF); }
        }, "stockfish-stdout");
        reader.setDaemon(true);
        reader.start();
        try {
            send("uci");
            until("uciok", 15000);
            send("setoption name Threads value 1");
            send("setoption name Hash value 32");
            send("isready");
            until("readyok", 15000);
        } catch (Exception error) { close(); throw error; }
    }

    private void send(String command) throws IOException {
        input.write(command); input.newLine(); input.flush();
    }

    private String read(long deadline) throws Exception {
        long remaining = deadline - System.nanoTime();
        String line = remaining > 0 ? output.poll(remaining, TimeUnit.NANOSECONDS) : null;
        if (line == null) throw new IOException("Stockfish timeout");
        if (line.equals(EOF)) throw new IOException("Stockfish exited");
        if (line.contains("CRITICAL ERROR")) throw new IOException(line);
        return line;
    }

    private void until(String target, int timeoutMs) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (!read(deadline).equals(target)) { }
    }

    public synchronized List<Line> analyze(String fen, int depth, int multiPv, int milliseconds) throws Exception {
        // Reject line injection before communicating with an engine with strict FEN validation.
        if (fen.indexOf('\n') >= 0 || fen.indexOf('\r') >= 0 || fen.trim().split("\\s+").length != 6)
            throw new IllegalArgumentException("Expected a six-field FEN");
        send("setoption name MultiPV value " + Math.max(1, Math.min(3, multiPv)));
        send("setoption name UCI_Chess960 value false");
        send("isready"); until("readyok", 3000);
        send("position fen " + fen);
        send("go depth " + Math.max(1, Math.min(24, depth)) + " movetime " + milliseconds);
        SortedMap<Integer, Line> lines = new TreeMap<>();
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(milliseconds + 5000);
        boolean terminal = false;
        while (true) {
            String text = read(deadline);
            if (text.startsWith("bestmove ")) {
                terminal = text.startsWith("bestmove (none)") || text.startsWith("bestmove 0000");
                break;
            }
            Line line = parse(text);
            if (line != null) lines.put(line.rank, line);
        }
        // MultiPV scores are relative to side to move; Chess.com's JSON uses White's perspective.
        boolean black = fen.split("\\s+")[1].equals("b");
        for (Line line : lines.values()) if (black) {
            line.cp = -line.cp;
            if (line.mate != null) line.mate = -line.mate;
        }
        if (lines.isEmpty() && terminal) return Collections.emptyList();
        if (lines.isEmpty()) throw new IOException("No Stockfish principal variation");
        return new ArrayList<>(lines.values());
    }

    static Line parse(String text) {
        if (!text.startsWith("info ") || !text.contains(" score ") || !text.contains(" pv ")) return null;
        // Bound scores are not complete MultiPV results.
        if (text.contains(" lowerbound") || text.contains(" upperbound")) return null;
        try {
            String[] fields = text.split("\\s+");
            Line line = new Line();
            for (int i = 1; i < fields.length; i++) {
                switch (fields[i]) {
                    case "depth": line.depth = Integer.parseInt(fields[++i]); break;
                    case "multipv": line.rank = Integer.parseInt(fields[++i]); break;
                    case "score":
                        String type = fields[++i]; int value = Integer.parseInt(fields[++i]);
                        if (type.equals("cp")) line.cp = value;
                        else if (type.equals("mate")) { line.mate = value; line.cp = value >= 0 ? 32000 : -32000; }
                        else return null;
                        break;
                    case "pv":
                        while (++i < fields.length) {
                            if (!fields[i].matches("[a-h][1-8][a-h][1-8][qrbn]?")) return null;
                            line.pv.add(fields[i]);
                        }
                        break;
                }
            }
            return line.pv.isEmpty() ? null : line;
        } catch (RuntimeException ignored) { return null; }
    }

    @Override public void close() {
        try { send("quit"); } catch (Exception ignored) { }
        process.destroy();
        try { input.close(); } catch (IOException ignored) { }
    }
}
