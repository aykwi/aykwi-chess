package com.chess.chessboard.view;
import android.content.Context;
import android.view.ViewGroup;
import com.chess.chessboard.vm.movesinput.y;
/** Compile-only descriptors; the real APK implements the board. */
public class ChessBoardView extends ViewGroup {
    public ChessBoardView(Context context) { super(context); }
    public y getPosition() { throw new UnsupportedOperationException(); }
    public boolean getFlipBoard() { throw new UnsupportedOperationException(); }
    public e getDrawDelegate() { throw new UnsupportedOperationException(); }
    protected void onLayout(boolean changed, int l, int t, int r, int b) { }
}
