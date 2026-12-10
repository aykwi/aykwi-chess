package dev.chess.stockfish;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.*;
import android.view.*;
import java.util.*;

/** Process-wide palette roles and display preference. No board colours are remapped. */
public final class Appearance implements Application.ActivityLifecycleCallbacks {
    private static SharedPreferences prefs;
    private static Context app;
    private static final Set<Activity> activities = Collections.newSetFromMap(new WeakHashMap<Activity, Boolean>());
    public static boolean amoled, material, highRefresh;
    public static int accent = 0xffa3cc54;
    public static void initialize(Context context) {
        if (app != null) return;
        app = context.getApplicationContext(); prefs = app.getSharedPreferences("aykwi_appearance", 0);
        amoled = prefs.getBoolean("amoled", false); material = prefs.getBoolean("material", false);
        highRefresh = prefs.getBoolean("high_refresh", true);
        if (Build.VERSION.SDK_INT >= 31) accent = app.getColor(android.R.color.system_accent1_200);
        FeatureIntegration.sync(false);
        ((Application)app).registerActivityLifecycleCallbacks(new Appearance());
        android.util.Log.i("ChessAppearance", "Initialized: AMOLED=" + amoled + ", MaterialYou=" + material);
    }
    // Compose sRGB colours pack the ARGB int in the high 32 bits of a long.
    public static long color(long original, int role) {
        if (role == 1 && amoled && FeatureIntegration.available()) return ((long)FeatureIntegration.background()) << 32;
        return AppearancePalette.map(original, role, amoled, material, accent);
    }
    public static android.graphics.drawable.Drawable background(android.graphics.drawable.Drawable original) {
        return amoled ? new ColorDrawable(FeatureIntegration.background()) : original;
    }
    public static int backgroundMask(int original) { return amoled ? original & ~2 : original; }
    static void adopt(boolean black, boolean refresh) {
        amoled = black; highRefresh = refresh;
        if (prefs != null) prefs.edit().putBoolean("amoled",black).putBoolean("high_refresh",refresh).apply();
    }
    public static void save(boolean black, boolean dynamic, boolean refresh) {
        boolean changed = amoled != black || material != dynamic || highRefresh != refresh;
        boolean resetAccent = material && !dynamic;
        amoled = black; material = dynamic; highRefresh = refresh;
        FeatureIntegration.sync(resetAccent);
        prefs.edit().putBoolean("amoled", black).putBoolean("material", dynamic).putBoolean("high_refresh", refresh).apply();
        if (changed) for (Activity activity : new ArrayList<>(activities)) if (!activity.isFinishing()) activity.recreate();
    }
    private static void apply(Activity activity) {
        Window window = activity.getWindow();
        if (!FeatureIntegration.available()) {
        WindowManager.LayoutParams params = window.getAttributes();
        params.preferredDisplayModeId = 0; params.preferredRefreshRate = 0;
        Display display = window.getDecorView().getDisplay();
        if (highRefresh && display != null) {
            Display.Mode current = display.getMode(), best = current;
            float rate = 0;
            for (Display.Mode mode : display.getSupportedModes())
                if (mode.getPhysicalWidth() == current.getPhysicalWidth() && mode.getPhysicalHeight() == current.getPhysicalHeight()
                    && mode.getRefreshRate() <= 120.5f && mode.getRefreshRate() > rate) { best = mode; rate = mode.getRefreshRate(); }
            if (rate > 0) { params.preferredDisplayModeId = best.getModeId(); params.preferredRefreshRate = rate; }
        }
        window.setAttributes(params);
        }
        if (amoled) {
            window.setBackgroundDrawable(new ColorDrawable(FeatureIntegration.background()));
            window.setStatusBarColor(FeatureIntegration.background()); window.setNavigationBarColor(FeatureIntegration.background());
            window.getDecorView().setSystemUiVisibility(window.getDecorView().getSystemUiVisibility()
                & ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
            tint(window.getDecorView());
        }
    }
    private static void tint(View view) {
        // Compose handles its own tokens. Keep chessboard descendants entirely untouched.
        if (view.getClass().getName().startsWith("com.chess.chessboard")) return;
        if (view.getBackground() instanceof ColorDrawable) {
            int c = ((ColorDrawable)view.getBackground()).getColor();
            int max = Math.max(Color.red(c), Math.max(Color.green(c), Color.blue(c)));
            int min = Math.min(Color.red(c), Math.min(Color.green(c), Color.blue(c)));
            if (Color.alpha(c) == 255 && max - min < 24) view.setBackgroundColor(FeatureIntegration.background());
        }
        if (view instanceof android.widget.TextView) {
            android.widget.TextView text = (android.widget.TextView)view;
            int c = text.getCurrentTextColor();
            if (Math.max(Color.red(c), Math.max(Color.green(c), Color.blue(c))) < 100) text.setTextColor(0xffeeeeee);
        }
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++) tint(((ViewGroup)view).getChildAt(i));
    }
    public void onActivityCreated(Activity a, Bundle b) { activities.add(a); a.getWindow().getDecorView().post(() -> apply(a)); }
    public void onActivityResumed(Activity a) { apply(a); }
    public void onActivityDestroyed(Activity a) { activities.remove(a); }
    public void onActivityStarted(Activity a) { }
    public void onActivityPaused(Activity a) { }
    public void onActivityStopped(Activity a) { }
    public void onActivitySaveInstanceState(Activity a, Bundle b) { }
}
