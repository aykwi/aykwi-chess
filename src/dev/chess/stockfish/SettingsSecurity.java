package dev.chess.stockfish;

import android.os.Build;
import android.text.InputType;

/** Native forms with the original authentication and PIN lockout checks retained. */
final class SettingsSecurity {
    private static final String LOCK="x0r.BiometricAppLock";
    private static boolean flag(String method){return SettingsPages.bool(LOCK,method);}
    private static void authenticated(SettingsControls ui,Runnable action){
        if(flag("enabled"))SettingsPages.call(LOCK,"confirmSensitiveChange",ui.activity,action,(Runnable)ui.refresh);
        else action.run();
    }
    static void setEnabled(SettingsControls ui,boolean enabled){
        if(enabled && (Boolean)SettingsPages.call(LOCK,"requiresBackupPinOnApi",Build.VERSION.SDK_INT) && !flag("hasPin")){
            ui.toast("Сначала задай резервный PIN");ui.refresh.run();return;
        }
        Runnable apply=()->{SettingsPages.call("Features","setEnabled","biometric_lock",enabled);SettingsPages.call(LOCK,"applyRecentsShield",ui.activity);ui.refresh.run();};
        if(!enabled)authenticated(ui,apply);else apply.run();
    }
    static void render(SettingsControls ui){
        ui.value("Резервный PIN",flag("hasPin")?"Задан":"Не задан");
        ui.action(flag("hasPin")?"Изменить PIN":"Задать PIN",()->{
            Runnable open=()->{
                boolean old=flag("hasPin");String[] labels=old?new String[]{"Текущий PIN","Новый PIN"}:new String[]{"Новый PIN"};
                int type=InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD;
                ui.form("PIN",labels,old?new String[]{"",""}:new String[]{""},old?new int[]{type,type}:new int[]{type},v->{
                    if(old&&!(Boolean)SettingsPages.call(LOCK,"verifyPin",v[0])){long seconds=((Number)SettingsPages.call(LOCK,"getPinLockoutRemainingSeconds")).longValue();throw new IllegalArgumentException(seconds>0?"Повтори через "+seconds+" с":"Неверный текущий PIN");}
                    String pin=v[v.length-1];if(!pin.matches("[0-9]{4,12}"))throw new IllegalArgumentException("PIN: 4–12 цифр");SettingsPages.call(LOCK,"setPin",pin);
                });
            };
            if(flag("enabled")&&!flag("hasPin"))authenticated(ui,open);else open.run();
        });
        if(flag("hasPin"))ui.confirm("Удалить резервный PIN",()->authenticated(ui,()->{
            if(flag("enabled")&&(Boolean)SettingsPages.call(LOCK,"requiresBackupPinOnApi",Build.VERSION.SDK_INT))throw new IllegalStateException("Сначала отключи блокировку приложения");
            int type=InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD;
            ui.form("Удалить PIN",new String[]{"Текущий PIN"},new String[]{""},new int[]{type},v->{if(!(Boolean)SettingsPages.call(LOCK,"verifyPin",v[0]))throw new IllegalArgumentException("Неверный PIN");SettingsPages.call(LOCK,"setPin","");});
        }));
        ui.slider("Блокировать через",0,300,1,SettingsPages.number(LOCK,"graceSeconds")," с",target->{
            Runnable save=()->{SettingsPages.call(LOCK,"setGraceSeconds",target);ui.refresh.run();};
            if(flag("enabled")&&target>SettingsPages.number(LOCK,"graceSeconds"))authenticated(ui,save);else save.run();
        });
        ui.toggle("Скрывать снимки экрана и недавние",flag("recentsShieldEnabled"),on->{
            Runnable save=()->{SettingsPages.call(LOCK,"setRecentsShieldEnabled",on);SettingsPages.call(LOCK,"applyRecentsShield",ui.activity);ui.refresh.run();};
            if(!on)authenticated(ui,save);else save.run();
        });
    }
}
