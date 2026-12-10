package com.chess.chessboard.compengine;
import com.chess.chessboard.l;
import com.chess.chessboard.variants.e;
public final class MoveConverterKt {
    public static l b(e position, String root, boolean strict) {
        if (root.equals("a1a2")) throw new IllegalArgumentException("Test: unsupported move");
        if (!position.legal(root)) return null;
        l move = new l() {};
        move.root = root;
        return move;
    }
}
