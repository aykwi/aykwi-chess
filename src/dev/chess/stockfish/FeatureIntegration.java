package dev.chess.stockfish;

import android.content.*;
import java.lang.reflect.*;

/** Adapter for the pinned GPL feature implementation. No second board engine. */
final class FeatureIntegration {
    static final String BASE = "app.zaxor.extension.chess.";
    static boolean available() { try { Class.forName(BASE + "Features"); return true; } catch (ClassNotFoundException absent) { return false; } }
    static Object call(String type, String name, Object... args) { return invoke(null, type, name, args); }
    static Object invoke(Object receiver, String type, String name, Object... args) {
        try {
            Class<?> cls = Class.forName(type.startsWith("app.") ? type : BASE + type);
            for (Method m : cls.getDeclaredMethods()) if (m.getName().equals(name) && matches(m.getParameterTypes(),args)) {
                m.setAccessible(true); return m.invoke(receiver, args);
            }
            throw new NoSuchMethodException(type + "." + name);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException(type + "." + name, error); }
    }
    private static boolean matches(Class<?>[] types,Object[] args){
        if(types.length!=args.length)return false;
        for(int i=0;i<types.length;i++){
            Class<?> t=types[i];if(t==int.class)t=Integer.class;else if(t==long.class)t=Long.class;else if(t==boolean.class)t=Boolean.class;else if(t==float.class)t=Float.class;else if(t==double.class)t=Double.class;
            if(args[i]!=null&&!t.isInstance(args[i]))return false;
        }return true;
    }
    static Object constant(String type,String name){
        try {Class<?> cls=Class.forName(BASE+type);Field field=cls.getDeclaredField(name);field.setAccessible(true);return field.get(null);}
        catch(ReflectiveOperationException error){throw new IllegalStateException(type+"."+name,error);}
    }
    static Object field(Object obj, String name) {
        try { Field f = obj.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(obj); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(name, error); }
    }
    static void field(Object obj, String name, Object value) {
        try { Field f = obj.getClass().getDeclaredField(name); f.setAccessible(true); f.set(obj, value); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(name, error); }
    }
    static SharedPreferences preferences() { return (SharedPreferences)call("Features", "preferences"); }
    static boolean cloudApplies(Context context) {
        if(!available() || !(Boolean)call("Features","isEnabled","cloud_eval")) return false;
        while(context instanceof ContextWrapper && !(context instanceof android.app.Activity)) {
            Context base=((ContextWrapper)context).getBaseContext(); if(base==context) break; context=base;
        }
        return (Boolean)call("stockfish.Analysis","isFairPlayAllowedScreen",context.getClass().getName());
    }
    static void sync(boolean resetAccent) {
        if (!available()) return;
        preferences().edit().putBoolean("welcome_shown",true).apply();
        if (!preferences().contains("x0r_target_hz")) preferences().edit().putInt("x0r_target_hz",120).apply();
        call("Features","setEnabled","chess_session_tilt_break_guard",false); // One configurable reminder engine: SessionStats.
        syncArrowPalette();
        call("Features", "setEnabled", "amoled", Appearance.amoled);
        call("Features", "setEnabled", "high_refresh_rate", Appearance.highRefresh);
        if (Appearance.material) {
            call("Features", "setEnabled", "accent", true);
            call("theme.Accent", "setColor", Appearance.accent);
        } else if (resetAccent) call("theme.Accent", "setColor", 0xff81b64c);
    }
    static void syncArrowPalette() {
        if (NativeArrows.setColorblind((Boolean)call("Features","isEnabled","chess_colorblind_highlight_palette"))) GlobalOverlay.refresh();
    }
    static void pullAppearance() {
        call("Features","setEnabled","chess_session_tilt_break_guard",false);
        syncArrowPalette();
        Appearance.adopt((Boolean)call("Features","isRawEnabled","amoled"),
            (Boolean)call("Features","isRawEnabled","high_refresh_rate"));
    }
    static int background() {
        if (available()) {
            Object palette = call("x0r.CuratedPalettes", "current");
            return (Integer)field(palette, "background");
        }
        return 0xff000000;
    }
}
