package android.graphics;
/** Runtime model for verifying style isolation; not packaged in production. */
public class Paint {
    private int color = 0xff000000;
    public int getColor() { return color; }
    public int getAlpha() { return color >>> 24; }
    public void setColor(int value) { color = value; }
    public void setAlpha(int value) { color = (color & 0xffffff) | (value << 24); }
}
