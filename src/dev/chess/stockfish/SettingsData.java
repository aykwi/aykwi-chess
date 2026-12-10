package dev.chess.stockfish;

import android.content.*;
import android.net.Uri;
import android.text.InputType;
import java.util.*;
import org.json.*;

/** Data actions, rendered with the same native controls as the rest of settings. */
final class SettingsData {
    private static final int TEXT=InputType.TYPE_CLASS_TEXT;
    private static final int MULTI=TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE;
    private static Object call(String type,String method,Object...args){return SettingsPages.call(type,method,args);}
    private static Object f(Object obj,String name){return FeatureIntegration.field(obj,name);}
    private static String s(Object obj,String name){return String.valueOf(f(obj,name));}
    @SuppressWarnings("unchecked") private static List<Object> list(Object value){return (List<Object>)value;}
    private static boolean activeGame(){return (Boolean)call("Utils","hasActiveLiveGameplayActivity");}
    static void pgn(SettingsControls ui){
        if(activeGame()){ui.note("Архив доступен после завершения партии.");return;}
        List<Object> entries=list(call("x0r.ChessWaveVStudio","listPgnStudyNotes",FeatureIntegration.preferences(),true));
        ui.action("Добавить партию",()->ui.form("Новая партия",new String[]{"Название","ECO","PGN","Заметка"},new String[]{"","","",""},new int[]{TEXT,TEXT,MULTI,MULTI},v->{
            if(v[2].trim().isEmpty())throw new IllegalArgumentException("Укажи PGN");
            if(!(Boolean)call("x0r.ChessWaveVStudio","savePgnStudyNote",FeatureIntegration.preferences(),ui.activity.getClass().getName(),v[1],v[0],v[2],v[3],true))throw new IllegalArgumentException("Не удалось сохранить партию");
        }));
        if(entries.isEmpty())ui.note("Сохранённых партий пока нет.");
        for(Object entry:entries){String title=s(entry,"title");ui.action(title,()->ui.show(ui.builder(title).setMessage(s(entry,"pgn")+"\n\n"+s(entry,"note"))
            .setPositiveButton("Копировать",(d,w)->ui.copy(title,s(entry,"pgn"))).setNeutralButton("Удалить",(d,w)->{call("x0r.ChessWaveVStudio","deletePgnStudyNote",FeatureIntegration.preferences(),f(entry,"id"),true);ui.refresh.run();}).setNegativeButton("Закрыть",null).create()));}
        if(!entries.isEmpty())ui.action("Экспортировать PGN",()->ui.copy("PGN",(String)call("x0r.ChessWaveVStudio","exportPgnStudyPack",FeatureIntegration.preferences(),true)));
    }
    static void bookmarks(SettingsControls ui){
        List<Object> entries=list(call("x0r.FenStudyVault","loadAll",ui.activity));
        if(entries.isEmpty())ui.note("Закладки добавляются с доски завершённой партии.");
        for(Object entry:entries){String title=s(entry,"openingName");if(title.isEmpty())title=s(entry,"eco");if(title.isEmpty())title="Позиция";final String heading=title;
            ui.action(title,()->ui.show(ui.builder(heading).setItems(new String[]{"Копировать FEN","Открыть в Lichess","Изменить заметку","Удалить"},(d,index)->{
                if(index==0)ui.copy("FEN",s(entry,"fen"));
                if(index==1)call("x0r.FenStudyVault","openInLichess",ui.activity,entry);
                if(index==2)ui.form("Заметка",new String[]{"Заметка"},new String[]{s(entry,"note")},new int[]{MULTI},v->call("x0r.FenStudyVault","updateNote",ui.activity,entry,v[0]));
                if(index==3){call("x0r.FenStudyVault","deletePosition",ui.activity,s(entry,"key"));ui.refresh.run();}
            }).setNegativeButton("Закрыть",null).create()));
        }
        if(!entries.isEmpty())ui.action("Экспортировать закладки",()->ui.copy("Закладки",(String)call("x0r.FenStudyVault","exportStudyPack",entries)));
    }
    static void repertoire(SettingsControls ui){
        List<Object> entries=list(call("x0r.ChessWaveRStudio","listRepertoireLines",FeatureIntegration.preferences()));
        ui.action("Добавить линию",()->ui.form("Новая линия",new String[]{"ECO","Сторона: white / black","Ходы","Заметка"},new String[]{"","white","",""},new int[]{TEXT,TEXT,MULTI,MULTI},v->{
            if(v[2].trim().isEmpty())throw new IllegalArgumentException("Укажи ходы");
            if(!v[1].equalsIgnoreCase("white")&&!v[1].equalsIgnoreCase("black"))throw new IllegalArgumentException("Сторона: white или black");
            if(!(Boolean)call("x0r.ChessWaveRStudio","addRepertoireLine",FeatureIntegration.preferences(),v[0],v[1],v[2],v[3]))throw new IllegalArgumentException("Не удалось сохранить линию");
        }));
        if(entries.isEmpty())ui.note("Сохранённых линий пока нет.");
        for(Object entry:entries)ui.action(s(entry,"eco")+" · "+s(entry,"side"),()->ui.showText("Линия",s(entry,"moves")+"\n\n"+s(entry,"note")));
        if(!entries.isEmpty())ui.action("Экспортировать репертуар",()->ui.copy("Репертуар",((String)call("x0r.ChessWaveRStudio","exportRepertoireText",FeatureIntegration.preferences())).replace("Chess X0R","aykwi Chess")));
    }
    static void backup(SettingsControls ui){
        ui.action("Экспортировать настройки",()->{
            try{EngineOptions o=EngineOptions.current;JSONObject root=new JSONObject();root.put("format","aykwi-settings-1");root.put("features",new JSONObject((String)call("x0r.BackupManager","exportJson")));
                JSONObject engine=new JSONObject();engine.put("enabled",o.enabled).put("all_boards",o.allBoards).put("arrows",o.arrows).put("depth",o.depth).put("milliseconds",o.milliseconds);root.put("engine",engine);
                root.put("appearance",new JSONObject().put("amoled",Appearance.amoled).put("material",Appearance.material).put("refresh",Appearance.highRefresh));ui.copy("aykwi settings",root.toString(2));
            }catch(JSONException e){throw new IllegalStateException(e);}
        });
        ui.action("Импортировать настройки",()->ui.form("Импорт настроек",new String[]{"JSON"},new String[]{""},new int[]{MULTI},v->{
            try{JSONObject root=new JSONObject(v[0]);if(!root.has("format")){call("x0r.BackupManager","importJson",v[0]);FeatureIntegration.pullAppearance();return;}
                if(!root.getString("format").equals("aykwi-settings-1"))throw new IllegalArgumentException("Неизвестный формат");
                JSONObject e=root.getJSONObject("engine"),a=root.getJSONObject("appearance");EngineOptions options=new EngineOptions(e.getBoolean("enabled"),e.getBoolean("all_boards"),e.getInt("arrows"),e.getInt("depth"),e.getInt("milliseconds"));
                boolean black=a.getBoolean("amoled"),material=a.getBoolean("material"),refresh=a.getBoolean("refresh");String features=root.getJSONObject("features").toString();
                call("x0r.BackupManager","importJson",features);SettingsPanel.save(options);Appearance.save(black,material,refresh);
            }catch(JSONException error){throw new IllegalArgumentException("Некорректный JSON",error);}
        }));
        ui.confirm("Сбросить настройки мода",()->{call("x0r.BackupManager","resetSafeDefaults");SettingsPanel.save(EngineOptions.DEFAULT);Appearance.save(false,false,true);});
    }
}
