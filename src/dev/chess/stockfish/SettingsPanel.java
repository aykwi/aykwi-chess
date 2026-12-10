package dev.chess.stockfish;

import android.content.*;
import android.view.*;
import android.widget.*;

/** Ordinary Chess.com settings entry and persistence for our original engine options. */
public final class SettingsPanel {
    private static SharedPreferences preferences;
    public static void initialize(Context context){
        preferences=context.getApplicationContext().getSharedPreferences("stockfish_settings",Context.MODE_PRIVATE);
        EngineOptions.current=new EngineOptions(preferences.getBoolean("enabled",true),preferences.getBoolean("all_boards",true),preferences.getInt("arrows",3),preferences.getInt("depth",18),preferences.getInt("milliseconds",650));
    }
    public static View wrap(View original){
        Context context=original.getContext();if(preferences==null)initialize(context);SettingsStyle s=new SettingsStyle(context);
        LinearLayout container=s.column();container.setLayoutParams(new ViewGroup.LayoutParams(-1,-1));
        Button entry=s.button("aykwi · Настройки",false);entry.setOnClickListener(v->FullSettings.open(context));container.addView(entry,new LinearLayout.LayoutParams(-1,-2));
        container.addView(original,new LinearLayout.LayoutParams(-1,0,1));return container;
    }
    public static void show(Context context){FullSettings.open(context,"engine");}
    static void save(EngineOptions options){
        preferences.edit().putBoolean("enabled",options.enabled).putBoolean("all_boards",options.allBoards).putInt("arrows",options.arrows).putInt("depth",options.depth).putInt("milliseconds",options.milliseconds).apply();
        EngineOptions.current=options;GlobalOverlay.refresh();
    }
}
