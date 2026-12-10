package dev.chess.stockfish;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;

/** Native controls with a restrained Chess.com palette and shared spacing. */
final class SettingsStyle {
    final Context context;
    final int background, surface, text, secondary, line, accent, onAccent, link;
    SettingsStyle(Context context) {
        this.context = context;
        TypedValue value = new TypedValue(); int base = 0xff302e2b;
        if (context.getTheme().resolveAttribute(android.R.attr.colorBackground, value, true)) {
            try { base = value.resourceId != 0 ? context.getColor(value.resourceId) : value.data; } catch (RuntimeException ignored) { }
        }
        boolean dark = Color.luminance(base) < .45;
        dark = dark || Appearance.amoled;
        int materialSurface = dark ? 0xff191d17 : Color.WHITE;
        if (Appearance.material && android.os.Build.VERSION.SDK_INT >= 31)
            materialSurface = context.getColor(dark ? android.R.color.system_neutral1_900 : android.R.color.system_neutral1_50);
        background = Appearance.amoled ? FeatureIntegration.background() : dark ? 0xff20231e : 0xfff6f5f1; surface = materialSurface;
        text = dark ? 0xfff3f1eb : 0xff282720; secondary = dark ? 0xffb9b6ad : 0xff656259;
        line = dark ? 0xff383d33 : 0xffdedbd1; accent = Appearance.material ? Appearance.accent : FeatureIntegration.available() ? (Integer)FeatureIntegration.call("theme.Accent","current") : 0xffb8dc76; onAccent = 0xff202b10;
        link = dark ? accent : 0xff466b1c;
    }
    int dp(float value) { return Math.round(value * context.getResources().getDisplayMetrics().density); }
    LinearLayout column() { LinearLayout view = new LinearLayout(context); view.setOrientation(LinearLayout.VERTICAL); return view; }
    LinearLayout row() { LinearLayout view = new LinearLayout(context); view.setOrientation(LinearLayout.HORIZONTAL); view.setGravity(Gravity.CENTER_VERTICAL); return view; }
    TextView label(String value, int size, boolean bold, int color) {
        TextView view = new TextView(context); view.setText(value); view.setTextSize(size); view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setIncludeFontPadding(false); view.setLineSpacing(dp(3), 1f); return view;
    }
    GradientDrawable fill(int color, int radius) { GradientDrawable drawable = new GradientDrawable(); drawable.setColor(color); drawable.setCornerRadius(dp(radius)); return drawable; }
    RippleDrawable ripple(int color, int radius) { return new RippleDrawable(ColorStateList.valueOf(0x229fcf3f), fill(color, radius), fill(Color.WHITE, radius)); }
    Button button(String title, boolean primary) {
        Button button = new Button(context); button.setText(title); button.setAllCaps(false); button.setTextSize(15);
        button.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); button.setTextColor(primary ? onAccent : link);
        button.setBackground(ripple(primary ? accent : Color.TRANSPARENT, 24)); button.setMinHeight(dp(48));
        button.setMinimumWidth(0); button.setMinWidth(0); button.setPadding(dp(16), dp(8), dp(16), dp(8));
        button.setStateListAnimator(null); return button;
    }
    void gap(LinearLayout parent, int height) { parent.addView(new View(context), new LinearLayout.LayoutParams(1, dp(height))); }
    void divider(LinearLayout parent) { View divider = new View(context); divider.setBackgroundColor(line); parent.addView(divider, new LinearLayout.LayoutParams(-1, dp(1))); }
    void section(LinearLayout parent, String title, String subtitle) {
        gap(parent, 28); parent.addView(label(title, 18, true, text));
        if (subtitle != null) { gap(parent, 6); parent.addView(label(subtitle, 14, false, secondary)); }
        gap(parent, 12);
    }
    ColorStateList checkedTint() { return new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}}, new int[]{link, secondary}); }
    RadioButton radio(String title, int id) {
        RadioButton radio = new RadioButton(context); radio.setId(id); radio.setText(title); radio.setTextSize(15);
        radio.setTextColor(text); radio.setButtonTintList(checkedTint()); radio.setPadding(dp(4), dp(8), dp(8), dp(8)); radio.setMinHeight(dp(48)); return radio;
    }
    void enabled(View view, boolean enabled) {
        view.setEnabled(enabled);
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++) enabled(((ViewGroup)view).getChildAt(i), enabled);
    }
}
