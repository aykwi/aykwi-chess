package dev.chess.stockfish;

/** Colour roles shared by both original Chess.com palettes. Board roles never enter here. */
final class AppearancePalette {
    static long map(long original, int role, boolean black, boolean dynamic, int accent) {
        if (role == 1 && black) return ((long)0xff000000) << 32;
        if (role == 2 && dynamic) return ((long)accent) << 32;
        // Existing action buttons use a white foreground. Use a darker shade of
        // the wallpaper hue so those labels retain contrast.
        if (role == 6 && dynamic) {
            int r = ((accent >>> 16) & 255) * 42 / 100;
            int g = ((accent >>> 8) & 255) * 42 / 100;
            int b = (accent & 255) * 42 / 100;
            return ((long)(0xff000000 | r << 16 | g << 8 | b)) << 32;
        }
        if (role == 4 && black) return ((long)0xfff4f4f4) << 32;
        if (role == 5 && black) return ((long)0xffbdbdbd) << 32;
        return original;
    }
}
