package com.chess.chessboard.vm.movesinput;
public final class z {
    public final String root;
    public final Integer c;
    public final Float d;
    public z(String root, Integer color, Float opacity) { this.root = root; c = color; d = opacity; }
    public static z a(z arrow, Integer color, Float opacity, int mask) {
        return new z(arrow.root, color, (mask & 8) != 0 ? arrow.d : opacity);
    }
}
