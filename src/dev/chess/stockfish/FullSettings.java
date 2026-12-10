package dev.chess.stockfish;

import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;

/** One canonical route per screen, entirely native aykwi UI. */
public final class FullSettings {
    private static final String ACTIVITY=FeatureIntegration.BASE+"settings.ChessX0RSettingsActivity";
    public static void open(Context context){open(context,"root");}
    public static void open(Context context,String route){
        Intent intent=new Intent().setClassName(context,ACTIVITY).putExtra("morphe_page",route);
        if(!(context instanceof Activity))intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);context.startActivity(intent);
    }
    public static void mount(Activity a){
        if(a.isFinishing()||a.isDestroyed()||(Boolean)FeatureIntegration.call("x0r.BiometricAppLock","isLocked"))return;
        if((Boolean)FeatureIntegration.field(a,"mounted"))return;
        SettingsPanel.initialize(a);
        FeatureIntegration.field(a,"mounted",true);FeatureIntegration.field(a,"skipNextResumeRender",true);render(a);
    }
    public static void render(Activity a){
        if(a.isFinishing()||a.isDestroyed()||(Boolean)FeatureIntegration.call("x0r.BiometricAppLock","isLocked"))return;
        try{
            FeatureIntegration.pullAppearance();
            String route=SettingsCatalog.resolve((String)FeatureIntegration.field(a,"page"));
            if(route==null)throw new IllegalArgumentException("Неизвестный раздел настроек");
            SettingsCatalog.Page page=SettingsCatalog.page(route);SettingsStyle s=new SettingsStyle(a);
            ScrollView previous=(ScrollView)FeatureIntegration.field(a,"scroll");int oldY=previous==null?0:previous.getScrollY();
            LinearLayout root=s.column();root.setBackgroundColor(s.background);root.setFitsSystemWindows(false);
            LinearLayout header=s.row();header.setPadding(s.dp(8),s.dp(8),s.dp(20),s.dp(8));
            Button back=s.button("Назад",false);back.setOnClickListener(v->a.finish());header.addView(back);
            header.addView(s.label(page.title,21,true,s.text),new LinearLayout.LayoutParams(0,-2,1));root.addView(header);s.divider(root);
            ScrollView scroll=new ScrollView(a);LinearLayout body=s.column();body.setPadding(s.dp(20),0,s.dp(20),s.dp(24));scroll.addView(body);
            root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
            FeatureIntegration.field(a,"root",root);FeatureIntegration.field(a,"list",body);FeatureIntegration.field(a,"scroll",scroll);
            SettingsControls ui=new SettingsControls(a,body,()->render(a));
            if(route.equals("root")&&(Boolean)FeatureIntegration.call("Features","isMasterPaused"))
                ui.action("Возобновить дополнения",()->{FeatureIntegration.call("Features","setMasterPaused",false);render(a);});
            SettingsPages.render(route,ui);
            for(SettingsCatalog.Page child:SettingsCatalog.children(route))ui.row(child.title,null,()->open(a,child.id));
            s.divider(root);Button restart=s.button("Перезапустить",false);restart.setOnClickListener(v->ui.show(ui.builder("Перезапустить приложение?").setNegativeButton("Отмена",null).setPositiveButton("Перезапустить",(d,w)->FeatureIntegration.invoke(a,ACTIVITY,"restartApp")).create()));
            if(!route.equals("root")&&!route.equals("about"))root.addView(restart,new LinearLayout.LayoutParams(-1,-2));
            root.setOnApplyWindowInsetsListener((v,insets)->{
                int left,top,right,bottom;
                if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets edge=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());left=edge.left;top=edge.top;right=edge.right;bottom=edge.bottom;}
                else{left=insets.getSystemWindowInsetLeft();top=insets.getSystemWindowInsetTop();right=insets.getSystemWindowInsetRight();bottom=insets.getSystemWindowInsetBottom();}
                header.setPadding(s.dp(8)+left,s.dp(8)+top,s.dp(20)+right,s.dp(8));scroll.setPadding(left,0,right,0);root.setPadding(0,0,0,bottom);return insets;
            });
            a.setContentView(root);root.requestApplyInsets();if(oldY>0)scroll.post(()->scroll.scrollTo(0,oldY));
            a.getWindow().setStatusBarColor(s.background);a.getWindow().setNavigationBarColor(s.background);
        }catch(RuntimeException error){
            android.util.Log.e("ChessFeatures","Settings render",error);SettingsStyle s=new SettingsStyle(a);LinearLayout root=s.column();root.setPadding(24,48,24,24);
            root.addView(s.label("Не удалось открыть раздел",18,true,s.text));Button back=s.button("Назад",false);back.setOnClickListener(v->a.finish());root.addView(back);a.setContentView(root);
        }
    }
    private static java.lang.ref.WeakReference<android.app.Dialog> quick=new java.lang.ref.WeakReference<>(null);
    public static void dismissQuickMenu(){android.app.Dialog dialog=quick.get();if(dialog!=null)dialog.dismiss();quick.clear();}
    public static void quickMenu(Activity a){
        if(a==null||a.isFinishing()||a.isDestroyed()||(Boolean)FeatureIntegration.call("x0r.BiometricAppLock","isLocked"))return;
        dismissQuickMenu();SettingsStyle s=new SettingsStyle(a);LinearLayout body=s.column();body.setPadding(s.dp(20),0,s.dp(20),s.dp(12));
        SettingsControls ui=new SettingsControls(a,body,()->{});
        for(String id:new String[]{"zen_mode","blindfold","coordinates","night_dimmer"})SettingsPages.feature(ui,id);
        SettingsPages.slider(ui,"Громкость ходов","x0r.AudioHapticsControl","soundVolumePercent","setSoundVolumePercent",0,100,1," %");
        ui.action("Все настройки",()->{dismissQuickMenu();open(a);});
        ScrollView scroll=new ScrollView(a);scroll.addView(body);android.app.AlertDialog dialog=ui.builder("Быстрое меню").setView(scroll).setNegativeButton("Закрыть",null).create();
        quick=new java.lang.ref.WeakReference<>(dialog);ui.show(dialog);
    }

}
