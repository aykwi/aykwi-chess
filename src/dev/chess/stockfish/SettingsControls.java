package dev.chess.stockfish;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.concurrent.Callable;
import java.util.function.*;

/** Shared native settings widgets. No upstream views or theme factories. */
final class SettingsControls {
    final Activity activity; final SettingsStyle style; final LinearLayout body; final Runnable refresh;
    SettingsControls(Activity a,LinearLayout body,Runnable refresh){this.activity=a;this.body=body;this.refresh=refresh;style=new SettingsStyle(a);}
    void section(String title){style.section(body,title,null);}
    void note(String text){TextView view=style.label(text,14,false,style.secondary);view.setPadding(0,style.dp(8),0,style.dp(12));body.addView(view);}
    void value(String title,String value){row(title,value,null);}
    View row(String title,String value,Runnable action){
        LinearLayout row=style.row();row.setPadding(0,style.dp(14),0,style.dp(14));row.setMinimumHeight(style.dp(60));
        LinearLayout texts=style.column();texts.addView(style.label(title,16,false,style.text));
        if(value!=null&&!value.isEmpty()){style.gap(texts,5);texts.addView(style.label(value,14,false,style.secondary));}
        row.addView(texts,new LinearLayout.LayoutParams(0,-2,1));
        if(action!=null){TextView chevron=style.label("›",24,false,style.secondary);chevron.setPadding(style.dp(12),0,0,0);row.addView(chevron);
            row.setBackground(style.ripple(Color.TRANSPARENT,8));row.setClickable(true);row.setFocusable(true);row.setOnClickListener(v->safe(action));}
        body.addView(row);style.divider(body);return row;
    }
    Switch toggle(String title,boolean checked,Consumer<Boolean> save){
        LinearLayout row=style.row();row.setPadding(0,style.dp(10),0,style.dp(10));row.setMinimumHeight(style.dp(60));
        row.addView(style.label(title,16,false,style.text),new LinearLayout.LayoutParams(0,-2,1));
        Switch control=new Switch(activity);control.setMinWidth(style.dp(52));control.setMinHeight(style.dp(48));control.setContentDescription(title);
        control.setThumbTintList(style.checkedTint());control.setTrackTintList(style.checkedTint());control.setChecked(checked);control.setOnCheckedChangeListener((v,on)->safe(()->save.accept(on)));
        row.addView(control);row.setOnClickListener(v->control.toggle());body.addView(row);style.divider(body);return control;
    }
    void slider(String title,int minimum,int maximum,int step,int current,String suffix,IntConsumer save){
        LinearLayout labels=style.row();labels.setPadding(0,style.dp(14),0,0);
        labels.addView(style.label(title,16,false,style.text),new LinearLayout.LayoutParams(0,-2,1));
        TextView value=style.label(current+suffix,14,true,style.link);labels.addView(value);body.addView(labels);
        SeekBar slider=new SeekBar(activity);slider.setMax((maximum-minimum)/step);slider.setProgress((current-minimum)/step);
        slider.setContentDescription(title+", "+current+suffix);slider.setProgressTintList(android.content.res.ColorStateList.valueOf(style.link));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(style.link));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int n,boolean user){String text=(minimum+n*step)+suffix;value.setText(text);b.setContentDescription(title+", "+text);}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){safe(()->save.accept(minimum+b.getProgress()*step));}
        });body.addView(slider,new LinearLayout.LayoutParams(-1,style.dp(48)));style.divider(body);
    }
    void choice(String title,String[] labels,int selected,IntConsumer save){
        row(title,selected>=0&&selected<labels.length?labels[selected]:"Свой вариант",()->{
            AlertDialog dialog=builder(title).setSingleChoiceItems(labels,selected,(d,index)->{safe(()->save.accept(index));d.dismiss();refresh.run();}).setNegativeButton("Отмена",null).create();show(dialog);
        });
    }
    void edit(String title,String current,int input,Consumer<String> save){
        boolean secret=(input&InputType.TYPE_TEXT_VARIATION_PASSWORD)!=0;
        row(title,secret?(current.isEmpty()?"Не задан":"Задан"):current,()->form(title,new String[]{title},new String[]{current},new int[]{input},values->save.accept(values[0])));
    }
    void action(String title,Runnable run){row(title,null,run);}
    void confirm(String title,Runnable run){action(title,()->show(builder(title).setNegativeButton("Отмена",null).setPositiveButton("Подтвердить",(d,w)->safe(()->{run.run();refresh.run();})).create()));}
    void form(String title,String[] labels,String[] initial,int[] types,Consumer<String[]> save){
        LinearLayout fields=style.column();fields.setPadding(style.dp(20),style.dp(8),style.dp(20),style.dp(12));EditText[] inputs=new EditText[labels.length];
        for(int i=0;i<labels.length;i++){
            TextView label=style.label(labels[i],14,false,style.secondary);fields.addView(label);
            EditText text=new EditText(activity);text.setTextColor(style.text);text.setTextSize(16);text.setInputType(types[i]);text.setText(initial[i]);
            text.setMinimumHeight(style.dp(48));inputs[i]=text;fields.addView(text);style.gap(fields,12);
        }
        ScrollView scroll=new ScrollView(activity);scroll.addView(fields);
        AlertDialog dialog=builder(title).setView(scroll).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).create();
        dialog.setOnShowListener(ignored->{paintButtons(dialog);dialog.getButton(-1).setOnClickListener(v->{
            String[] values=new String[inputs.length];for(int i=0;i<inputs.length;i++)values[i]=inputs[i].getText().toString();
            try{save.accept(values);dialog.dismiss();refresh.run();}catch(RuntimeException error){inputs[0].setError(message(error));}
        });});
        boolean sensitive=false;for(int type:types)if((type&InputType.TYPE_TEXT_VARIATION_PASSWORD)!=0||((type&InputType.TYPE_MASK_CLASS)==InputType.TYPE_CLASS_NUMBER&&(type&InputType.TYPE_NUMBER_VARIATION_PASSWORD)!=0))sensitive=true;
        if(sensitive||SettingsPages.bool("x0r.BiometricAppLock","recentsShieldEnabled"))FeatureIntegration.call("x0r.BiometricAppLock","secureSensitiveDialog",dialog);dialog.show();
    }
    void background(String title,Callable<?> task,Consumer<Object> done){
        final View[] holder=new View[1];holder[0]=row(title,null,()->{
            holder[0].setEnabled(false);new Thread(()->{
                try{Object value=task.call();activity.runOnUiThread(()->{if(alive()){holder[0].setEnabled(true);safe(()->done.accept(value));}});}
                catch(Exception error){activity.runOnUiThread(()->{if(alive()){holder[0].setEnabled(true);toast(message(error));}});}
            },"aykwi-settings-task").start();
        });
    }
    void showText(String title,String text){show(builder(title).setMessage(text.isEmpty()?"Пока пусто":text).setPositiveButton("Закрыть",null).setNeutralButton("Копировать",(d,w)->copy(title,text)).create());}
    void copy(String title,String value){ClipboardManager clipboard=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);clipboard.setPrimaryClip(ClipData.newPlainText(title,value));toast("Скопировано");}
    AlertDialog.Builder builder(String title){
        Context theme=new ContextThemeWrapper(activity,Color.luminance(style.background)<.45?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
        return new AlertDialog.Builder(theme).setTitle(title);
    }
    void show(AlertDialog dialog){dialog.setOnShowListener(d->paintButtons(dialog));dialog.show();}
    private void paintButtons(AlertDialog dialog){for(int id:new int[]{-1,-2,-3}){Button button=dialog.getButton(id);if(button!=null){button.setTextColor(style.link);button.setAllCaps(false);}}}
    void safe(Runnable run){try{run.run();}catch(RuntimeException error){android.util.Log.e("ChessFeatures","Settings action",error);toast(message(error));}}
    void toast(String text){Toast.makeText(activity,text,Toast.LENGTH_SHORT).show();}
    boolean alive(){return !activity.isFinishing()&&!activity.isDestroyed();}
    private static String message(Throwable error){while(error.getCause()!=null)error=error.getCause();String message=error.getMessage();return message==null?"Не удалось выполнить действие":message;}
}
