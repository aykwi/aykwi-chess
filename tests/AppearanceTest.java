package dev.chess.stockfish;

public final class AppearanceTest {
    public static void main(String[] args) {
        long original = ((long)0xff302e2b) << 32;
        int accent = 0xffdbc1ff;
        for (int role = 0; role <= 6; role++)
            check(AppearancePalette.map(original, role, false, false, accent) == original, "disabled theme preserves original role " + role);
        check(AppearancePalette.map(original, 1, true, false, accent) == ((long)0xff000000 << 32), "opaque sRGB black background");
        check(AppearancePalette.map(original, 4, true, false, accent) == ((long)0xfff4f4f4 << 32), "readable text for light and dark palettes");
        check(AppearancePalette.map(original, 5, true, false, accent) == ((long)0xffbdbdbd << 32), "secondary text");
        check(AppearancePalette.map(original, 2, false, true, accent) == ((long)accent << 32), "wallpaper accent");
        check(AppearancePalette.map(original, 2, true, false, accent) == original, "AMOLED preserves accent when dynamic off");
        check(AppearancePalette.map(original, 1, false, true, accent) == original, "dynamic accent preserves background when AMOLED off");
        check(AppearancePalette.map(original, 8, true, true, accent) == original, "unselected roles are unchanged");
        long action = AppearancePalette.map(original, 6, false, true, accent);
        int rgb = (int)(action >>> 32);
        check(((rgb >>> 16) & 255) <= 107 && ((rgb >>> 8) & 255) <= 107 && (rgb & 255) <= 107, "wallpaper action colour keeps white labels readable");
        System.out.println("PASS: optional AMOLED, readable text, independent dynamic accent, untouched other roles");
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
