package dev.chess.stockfish;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.text.InputType;
import android.widget.*;
import java.util.*;
import java.util.function.*;

/** All settings use this renderer; upstream classes provide data and operations only. */
final class SettingsPages {
    static Object call(String type,String method,Object...args){return FeatureIntegration.call(type,method,args);}
    static boolean bool(String type,String method){return (Boolean)call(type,method);}
    static int number(String type,String method){return ((Number)call(type,method)).intValue();}
    static String text(String type,String method){return (String)call(type,method);}
    static String[] strings(String type,String name){return (String[])FeatureIntegration.constant(type,name);}
    static int index(Object[] choices,Object current){for(int i=0;i<choices.length;i++)if(choices[i].equals(current))return i;return -1;}
    static void render(String route,SettingsControls ui){
        for(String id:SettingsCatalog.page(route).features){
            if(new HashSet<>(Arrays.asList("stockfish","amoled","accent","high_refresh_rate","audio_control","sound_packs","speak_moves","typography","display_controls","board_colors","cache_manager","network_scan","chess_session_tilt_break_guard")).contains(id))continue;
            feature(ui,id);
        }
        switch(route){
            case "engine":engine(ui);break;
            case "review":review(ui);break;
            case "board":toggle(ui,"Контрастные координаты","x0r.TypographyAccessibility","rawHighContrastCoordinates","setHighContrastCoordinates");break;
            case "appearance":appearance(ui);break;
            case "display":display(ui);break;
            case "audio":audio(ui);break;
            case "night":night(ui);break;
            case "focus":focus(ui);break;
            case "board_colors":boardColors(ui);break;
            case "home":layout(ui,false);break;
            case "tabs":layout(ui,true);break;
            case "pc":pc(ui);break;
            case "lichess":choice(ui,"Способ разбора","gamereview.GameReview","lichessMethod","setLichessMethod",new String[]{"Серверы Lichess","Доска Lichess"},new Object[]{"servers","board"});break;
            case "puzzles":puzzles(ui);break;
            case "lock":SettingsSecurity.render(ui);break;
            case "discord":discord(ui);break;
            case "proxy":proxy(ui);break;
            case "sessions":sessions(ui);break;
            case "storage":storage(ui);break;
            case "diagnostics":ui.action("Открыть журнал",()->ui.showText("Журнал",text("logs.AppLog","text")));break;
            case "backup":SettingsData.backup(ui);break;
            case "pgn":SettingsData.pgn(ui);break;
            case "bookmarks":SettingsData.bookmarks(ui);break;
            case "repertoire":SettingsData.repertoire(ui);break;
            case "about":about(ui);break;
        }
    }
    static void feature(SettingsControls ui,String id){
        boolean enabled=boolFeature(id);
        if(id.equals("great_moves"))enabled&=bool("gamereview.GameReview","rawGreatMoves");
        String label=id.equals("outdoor_board_brightness")?"Повышать яркость на доске":id.equals("session_stats")?"Собирать статистику":id.equals("logs")?"Записывать журнал":id.equals("local_custom_title")?"Показывать локальное звание":SettingsCatalog.label(id);
        ui.toggle(label,enabled,on->{
            if(id.equals("biometric_lock")){SettingsSecurity.setEnabled(ui,on);return;}
            call("Features","setEnabled",id,on);
            switch(id){
                case "great_moves":call("gamereview.GameReview","setGreatMoves",on);break;
                case "blindfold":call("board.Blindfold","setEnabled",on);break;
                case "coordinates":call("board.Coordinates","setEnabled",on);break;
                case "keep_screen_on":call("misc.KeepScreenOn","setEnabled",on);break;
                case "chess_colorblind_highlight_palette":FeatureIntegration.syncArrowPalette();break;
                case "night_dimmer":call("x0r.NightDimmer","apply",ui.activity);break;
            }
        });
    }
    static boolean boolFeature(String id){return (Boolean)call("Features","isRawEnabled",id);}
    static void toggle(SettingsControls ui,String label,String type,String get,String set){ui.toggle(label,bool(type,get),v->{if(type.equals("x0r.DisplayControls"))call("Features","setEnabled","display_controls",true);if(type.equals("x0r.TypographyAccessibility"))call("Features","setEnabled","typography",true);call(type,set,v);if(type.equals("board.Speech"))call("Features","setEnabled","speak_moves",bool(type,"rawSpeakCoordinates")||bool(type,"rawSpeakNotation"));});}
    static void slider(SettingsControls ui,String label,String type,String get,String set,int min,int max,int step,String suffix){ui.slider(label,min,max,step,number(type,get),suffix,n->{if(type.equals("x0r.TypographyAccessibility"))call("Features","setEnabled","typography",true);if(type.equals("x0r.AudioHapticsControl"))call("Features","setEnabled","audio_control",true);call(type,set,n);});}
    static void choice(SettingsControls ui,String label,String type,String get,String set,String[] labels,Object[] values){Object value=call(type,get);ui.choice(label,labels,index(values,value),i->{if(type.equals("x0r.DisplayControls"))call("Features","setEnabled","display_controls",true);if(type.equals("x0r.SoundPacks"))call("Features","setEnabled","sound_packs",true);call(type,set,values[i]);});}
    static void engine(SettingsControls ui){
        EngineOptions o=EngineOptions.current;
        ui.toggle("Подсказки на доске",o.enabled,on->saveEngine(on,null,null,null,null));
        ui.choice("Где показывать",new String[]{"На всех досках","Только в анализе"},o.allBoards?0:1,i->saveEngine(null,i==0,null,null,null));
        ui.choice("Число стрелок",new String[]{"1","2","3"},o.arrows-1,i->saveEngine(null,null,i+1,null,null));
        ui.slider("Глубина",6,24,1,o.depth,"",v->saveEngine(null,null,null,v,null));
        ui.slider("Время на позицию",200,2000,50,o.milliseconds," мс",v->saveEngine(null,null,null,null,v));
        ui.confirm("Сбросить Stockfish",()->SettingsPanel.save(EngineOptions.DEFAULT));
    }
    private static void saveEngine(Boolean enabled,Boolean boards,Integer arrows,Integer depth,Integer ms){EngineOptions o=EngineOptions.current;SettingsPanel.save(new EngineOptions(enabled==null?o.enabled:enabled,boards==null?o.allBoards:boards,arrows==null?o.arrows:arrows,depth==null?o.depth:depth,ms==null?o.milliseconds:ms));}
    static void appearance(SettingsControls ui){
        ui.toggle("AMOLED",Appearance.amoled,on->Appearance.save(on,Appearance.material,Appearance.highRefresh));
        ui.toggle("Material You",Appearance.material,on->Appearance.save(Appearance.amoled,on,Appearance.highRefresh));
        String[] ids={"amoled","catppuccin","nord","dracula","tokyo","forest"};
        ui.choice("Тёмная палитра",new String[]{"AMOLED","Catppuccin","Nord","Dracula","Tokyo Night","Forest"},index(ids,text("x0r.CuratedPalettes","selectedId")),i->{
            call("x0r.CuratedPalettes","setSelectedId",ids[i]);Appearance.save(true,Appearance.material,Appearance.highRefresh);ui.refresh.run();});
        if(!Appearance.material){
            String[][] presets=(String[][])FeatureIntegration.constant("theme.Accent","PRESETS");String[] labels=new String[presets.length+1];int selected=presets.length;
            int current=number("theme.Accent","color");
            String[] translated={"Штатный зелёный","Океан","Фиолетовый","Закат","Рубин","Розовый","Бирюза","Золото","Лёд","Серый"};
            for(int i=0;i<presets.length;i++){labels[i]=i<translated.length?translated[i]:presets[i][0];if(android.graphics.Color.parseColor(presets[i][1])==current)selected=i;}
            labels[0]="Штатный зелёный";labels[presets.length]="Свой цвет";
            ui.choice("Акцент",labels,selected,i->{if(i==presets.length)color(ui,"Акцент",current,c->setAccent(c));else setAccent(android.graphics.Color.parseColor(presets[i][1]));});
        }else if(Build.VERSION.SDK_INT<31)ui.note("Системные цвета доступны с Android 12.");
        ui.edit("Имя для локального звания",text("x0r.LocalCustomTitle","targetUsername"),InputType.TYPE_CLASS_TEXT,s->call("x0r.LocalCustomTitle","setTargetUsername",s));
        ui.edit("Локальное звание",text("x0r.LocalCustomTitle","customBadge"),InputType.TYPE_CLASS_TEXT,s->call("x0r.LocalCustomTitle","setCustomBadge",s));
    }
    private static void setAccent(int color){call("Features","setEnabled","accent",true);call("theme.Accent","setColor",color);}
    static void color(SettingsControls ui,String title,int color,IntConsumer save){ui.form(title,new String[]{"HEX"},new String[]{String.format(java.util.Locale.ROOT,"#%06X",color&0xffffff)},new int[]{InputType.TYPE_CLASS_TEXT},v->{
        String value=v[0].trim();if(!value.matches("#[0-9a-fA-F]{6}"))throw new IllegalArgumentException("Формат: #RRGGBB");save.accept(android.graphics.Color.parseColor(value));});}
    static void display(SettingsControls ui){
        ui.toggle("Высокая частота экрана",Appearance.highRefresh,v->Appearance.save(Appearance.amoled,Appearance.material,v));
        choice(ui,"Частота","x0r.HighRefreshRate","targetHz","setTargetHz",new String[]{"Максимальная","60 Гц","90 Гц","120 Гц","144 Гц"},new Object[]{0,60,90,120,144});
        choice(ui,"Ориентация","x0r.DisplayControls","orientationMode","setOrientationMode",new String[]{"Автоматически","Вертикальная","Горизонтальная","Горизонтальная с поворотом"},new Object[]{0,1,2,3});
        toggle(ui,"Полный экран","x0r.DisplayControls","immersiveEnabled","setImmersiveEnabled");
        slider(ui,"Размер текста","x0r.TypographyAccessibility","fontScalePercent","setFontScalePercent",85,135,1," %");
        ui.slider("Уровень яркости",50,100,1,FeatureIntegration.preferences().getInt("x0r_chess_outdoor_brightness_pct",85)," %",n->call("x0r.ChessWaveRStudio","setOutdoorBrightnessPct",FeatureIntegration.preferences(),n));
        ui.note("Частоту экрана может ограничить Android.");
    }
    static void audio(SettingsControls ui){
        slider(ui,"Громкость ходов","x0r.AudioHapticsControl","soundVolumePercent","setSoundVolumePercent",0,100,1," %");
        String[] ids=strings("x0r.SoundPacks","PACK_IDS");String[] labels={"Штатный","Дерево","Lichess","Мрамор","Мягкий","8-бит"};
        if(labels.length!=ids.length){labels=new String[ids.length];for(int i=0;i<ids.length;i++)labels[i]=(String)call("x0r.SoundPacks","packLabel",ids[i]);}
        choice(ui,"Набор звуков","x0r.SoundPacks","currentPackId","setPackId",labels,ids);
        ui.action("Прослушать",()->call("x0r.SoundPacks","previewCurrentPack",ui.activity));
        toggle(ui,"Читать координаты при касании","board.Speech","rawSpeakCoordinates","setSpeakCoordinates");
        toggle(ui,"Озвучивать ходы","board.Speech","rawSpeakNotation","setSpeakNotation");
    }
    static void night(SettingsControls ui){
        slider(ui,"Затемнение","x0r.NightDimmer","dimPercent","setDimPercent",10,75,1," %");
        toggle(ui,"Тёплый фильтр","x0r.NightDimmer","warmFilter","setWarmFilter");toggle(ui,"По расписанию","x0r.NightDimmer","scheduled","setScheduled");
        String[] hours=new String[24];Object[] values=new Object[24];for(int i=0;i<24;i++){hours[i]=String.format(java.util.Locale.ROOT,"%02d:00",i);values[i]=i;}
        choice(ui,"Начало","x0r.NightDimmer","startHour","setStartHour",hours,values);choice(ui,"Конец","x0r.NightDimmer","endHour","setEndHour",hours,values);
    }
    static void focus(SettingsControls ui){
        String[] titles={"Скрыть рейтинг соперника","Скрыть сообщения","Скрыть лиги и трофеи","Скрыть часы","Скрыть имя и аватар"};
        String[] suffix={"Ratings","Chat","League","Clocks","Identity"};for(int i=0;i<suffix.length;i++)toggle(ui,titles[i],"x0r.ZenMode","hide"+suffix[i],"setHide"+suffix[i]);
    }
    static void review(SettingsControls ui){
        ui.choice("Глубина разбора",new String[]{"Быстро","Обычно","Глубоко","Максимум"},number("gamereview.GameReview","reviewDepthIndex"),i->call("gamereview.GameReview","setReviewDepthIndex",i));
        choice(ui,"Параллельные движки","gamereview.GameReview","reviewEnginesSetting","setReviewEngines",new String[]{"Автоматически","1","2","3","4"},new Object[]{0,1,2,3,4});
        choice(ui,"Источник облачной оценки","stockfish.ApiEngine","getProviderIndex","setProviderIndex",strings("stockfish.ApiEngine","PROVIDER_NAMES"),new Object[]{0,1,2,3});
        ui.value("Сохранённые разборы",Integer.toString(number("gamereview.GameReview","savedReviews")));
        ui.confirm("Удалить сохранённые разборы",()->call("gamereview.GameReview","deleteSavedReviews"));
        Object brilliants=call("gamereview.GameReview","savedBrilliants");
        List<?> moves=(List<?>)FeatureIntegration.field(brilliants,"moves");
        if(!moves.isEmpty())ui.action("Сохранённые блестящие ходы",()->{StringBuilder lines=new StringBuilder();for(Object move:moves)lines.append(FeatureIntegration.field(move,"label")).append("\n");ui.showText("Блестящие ходы",lines.toString());});
    }
    static void boardColors(SettingsControls ui){
        ui.toggle("Использовать тему приложения",bool("board.BoardColors","appTheme"),v->{call("Features","setEnabled","board_colors",true);call("board.BoardColors","setAppTheme",v);});
        String[][] presets=(String[][])FeatureIntegration.constant("board.BoardColors","PRESETS");String[] labels=new String[presets.length];for(int i=0;i<labels.length;i++)labels[i]=presets[i][0];
        int chosen=-1;for(int i=0;i<presets.length;i++)if(number("board.BoardColors","rawDark")==android.graphics.Color.parseColor(presets[i][1])&&number("board.BoardColors","rawLight")==android.graphics.Color.parseColor(presets[i][2]))chosen=i;
        ui.choice("Палитра доски",labels,chosen,i->{call("Features","setEnabled","board_colors",true);call("board.BoardColors","setAppTheme",false);call("board.BoardColors","set",android.graphics.Color.parseColor(presets[i][1]),android.graphics.Color.parseColor(presets[i][2]));});
        ui.row("Светлые клетки",String.format("#%06X",number("board.BoardColors","rawLight")&0xffffff),()->color(ui,"Светлые клетки",number("board.BoardColors","rawLight"),c->{call("Features","setEnabled","board_colors",true);call("board.BoardColors","setAppTheme",false);call("board.BoardColors","set",number("board.BoardColors","rawDark"),c);}));
        ui.row("Тёмные клетки",String.format("#%06X",number("board.BoardColors","rawDark")&0xffffff),()->color(ui,"Тёмные клетки",number("board.BoardColors","rawDark"),c->{call("Features","setEnabled","board_colors",true);call("board.BoardColors","setAppTheme",false);call("board.BoardColors","set",c,number("board.BoardColors","rawLight"));}));
    }
    @SuppressWarnings("unchecked") static void layout(SettingsControls ui,boolean tabs){
        String type=tabs?"home.HomeTabs":"home.HomeLayout";
        List<String> order=new ArrayList<>((List<String>)call(type,tabs?"order":"tileOrder"));
        Set<String> selected=new HashSet<>(tabs?(List<String>)call(type,"shownTabs"):(Set<String>)call(type,"hiddenTiles"));
        for(int i=0;i<order.size();i++){
            final String id=order.get(i);final int index=i;String title=layoutTitle(id);
            ui.toggle(title,tabs?selected.contains(id):!selected.contains(id),checked->{
                if(tabs){if(checked){if(selected.size()>=4){ui.toast("Не больше четырёх вкладок");ui.refresh.run();return;}selected.add(id);}else selected.remove(id);call(type,"save",order,SettingsCatalog.orderedSelection(order,selected));}
                else call(type,"setTileHidden",id,!checked);
            });
            LinearLayout move=ui.style.row();
            for(int direction:new int[]{-1,1}){Button button=ui.style.button(direction<0?"↑":"↓",false);button.setContentDescription((direction<0?"Поднять ":"Опустить ")+title);button.setEnabled(index+direction>=0&&index+direction<order.size());
                button.setOnClickListener(v->{Collections.swap(order,index,index+direction);if(tabs)call(type,"save",order,SettingsCatalog.orderedSelection(order,selected));else call(type,"setTileOrder",order);ui.refresh.run();});move.addView(button,new LinearLayout.LayoutParams(0,-2,1));}ui.body.addView(move);
        }
        if(!tabs){ui.section("Разделы");Set<String> hidden=(Set<String>)call(type,"hiddenSections");for(String id:strings(type,"SECTIONS"))ui.toggle(layoutTitle(id),!hidden.contains(id),shown->call(type,"setSectionHidden",id,!shown));}
    }
    static String layoutTitle(String id){String[] keys={"quick_game","puzzles","daily_puzzle","bots","coach","lessons","courses","drills","game_review","play_friend","find_friend","in_person","solo_chess","vision","header","daily_games","challenges","recommendations","friends","stats","history","activity_feed","online_now","Puzzles","Learn","Watch","Bots","Train"};String[] names={"Играть онлайн","Задачи","Задача дня","Боты","Тренер","Уроки","Курсы","Тренировки","Разбор партий","Играть с другом","Найти друга","За одной доской","Соло-шахматы","Зрение","Тренер и Chess TV","Заочные партии","Вызовы","Рекомендуемые соперники","Друзья","Статистика","История","Лента","Сейчас онлайн","Задачи","Обучение","Смотреть","Боты","Тренировка"};int i=index(keys,id);return i<0?id:names[i];}
    static void pc(SettingsControls ui){
        ui.edit("Адрес компьютера",text("stockfish.BridgeSettings","host"),InputType.TYPE_CLASS_TEXT,v->call("stockfish.BridgeSettings","setHost",v.trim()));
        ui.edit("Порт",Integer.toString(number("stockfish.BridgeSettings","port")),InputType.TYPE_CLASS_NUMBER,v->{int port=Integer.parseInt(v);if(port<1||port>65535)throw new IllegalArgumentException("Порт 1–65535");call("stockfish.BridgeSettings","setPort",port);});
        ui.edit("Токен",text("stockfish.BridgeSettings","token"),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,v->call("stockfish.BridgeSettings","setToken",v.trim()));
        ui.toggle("Автопоиск компьютера",boolFeature("network_scan")&&bool("stockfish.BridgeSettings","autoScan"),v->{call("Features","setEnabled","network_scan",v);call("stockfish.BridgeSettings","setAutoScan",v);});
        ui.background("Найти компьютер",()->call("stockfish.BridgeDiscovery","find",number("stockfish.BridgeSettings","port")),result->{List<?> devices=(List<?>)FeatureIntegration.field(result,"devices");if(devices.isEmpty()){ui.toast("Компьютер не найден");return;}Object d=devices.get(0);call("stockfish.BridgeSettings","setHost",FeatureIntegration.field(d,"host"));call("stockfish.BridgeSettings","setPort",FeatureIntegration.field(d,"port"));call("stockfish.BridgeSettings","remember",FeatureIntegration.field(d,"host"),FeatureIntegration.field(d,"port"));ui.refresh.run();});
        ui.background("Проверить соединение",()->call("stockfish.BridgeBenchmark","run"),result->ui.showText("Соединение",String.valueOf(result)));
        ui.choice("Глубина разбора на ПК",new String[]{"Быстро","Обычно","Глубоко","Максимум"},number("gamereview.GameReview","computerDepthIndex"),i->call("gamereview.GameReview","setComputerDepthIndex",i));
        choice(ui,"Потоки","stockfish.BridgeSettings","threads","setThreads",new String[]{"Автоматически","2","4","8","16","32"},new Object[]{0,2,4,8,16,32});
        choice(ui,"Память Hash","stockfish.BridgeSettings","hashMb","setHashMb",new String[]{"Автоматически","64 МБ","256 МБ","512 МБ","1024 МБ","2048 МБ"},new Object[]{0,64,256,512,1024,2048});
        List<?> saved=(List<?>)call("stockfish.BridgeSettings","saved");
        if(!saved.isEmpty()){String[] hosts=new String[saved.size()];for(int i=0;i<hosts.length;i++)hosts[i]=String.valueOf(saved.get(i));ui.choice("Сохранённые компьютеры",hosts,index(hosts,text("stockfish.BridgeSettings","address")),i->call("stockfish.BridgeSettings","use",hosts[i]));ui.confirm("Забыть компьютеры",()->call("stockfish.BridgeSettings","forgetAll"));}
        ui.note("На компьютере должен быть запущен sf-bridge в той же сети.");
    }
    static void puzzles(SettingsControls ui){
        ui.value("Рейтинг",text("lichesspuzzle.LichessPuzzles","ratingText"));ui.value("Решено / ошибок",number("lichesspuzzle.LichessPuzzles","solvedCount")+" / "+number("lichesspuzzle.LichessPuzzles","failedCount"));
        int target=number("lichesspuzzle.LichessPuzzles","targetRating");
        ui.choice("Сложность",new String[]{"По моему рейтингу","Заданный рейтинг"},target>0?1:0,i->{
            if(i==0)call("lichesspuzzle.LichessPuzzles","setTargetRating",0);
            else ui.form("Рейтинг задач",new String[]{"Рейтинг"},new String[]{Integer.toString(target>0?target:number("lichesspuzzle.LichessPuzzles","rating"))},new int[]{InputType.TYPE_CLASS_NUMBER},v->{int rating=Integer.parseInt(v[0]);if(rating<100||rating>4000)throw new IllegalArgumentException("Рейтинг: 100–4000");call("lichesspuzzle.LichessPuzzles","setTargetRating",rating);});
        });
        if(target>0)ui.value("Рейтинг задач",Integer.toString(target));
        String[] packs=(String[])call("lichesspuzzle.LichessPuzzles","packNames");Object progress=call("lichesspuzzle.LichessPuzzles","downloadProgress");
        if(progress!=null){ui.value("Загрузка",progress+" %");ui.body.postDelayed(()->{if(ui.alive()&&ui.activity.hasWindowFocus())ui.refresh.run();},1000);}else for(int i=0;i<packs.length;i++){final int pack=i;ui.action("Загрузить "+packs[i],()->{call("lichesspuzzle.LichessPuzzles","download",pack);ui.refresh.run();});}
        ui.confirm("Сбросить рейтинг задач",()->call("lichesspuzzle.LichessPuzzles","resetRating"));
    }
    static void discord(SettingsControls ui){
        ui.value("Состояние",text("discord.DiscordPresence","state"));boolean linked=bool("discord.DiscordAuth","linked");
        ui.action(linked?"Отключить аккаунт":"Войти в Discord",()->{if(linked){call("discord.DiscordAuth","signOut");call("discord.DiscordPresence","refresh");ui.refresh.run();}else{if(!(Boolean)call("discord.DiscordAuth","configured",ui.activity))throw new IllegalStateException("Discord Client ID не задан при сборке");String url=(String)call("discord.DiscordAuth","begin",ui.activity);if((Boolean)call("gamereview.LichessSecurity","isSafeExternalBrowserUrl",url))ui.activity.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}});
        choice(ui,"Статус","discord.DiscordSettings","status","setStatus",new String[]{"В сети","Неактивен","Не беспокоить"},new Object[]{"online","idle","dnd"});
    }
    static void proxy(SettingsControls ui){
        SharedPreferences p=FeatureIntegration.preferences();ui.choice("Тип",new String[]{"HTTP","SOCKS5"},"socks".equals(p.getString("x0r_chess_proxy_type","http"))?1:0,i->p.edit().putString("x0r_chess_proxy_type",i==1?"socks":"http").apply());
        ui.edit("Хост",p.getString("x0r_chess_proxy_host",""),InputType.TYPE_CLASS_TEXT,v->p.edit().putString("x0r_chess_proxy_host",v.trim()).apply());
        ui.edit("Порт",Integer.toString(p.getInt("x0r_chess_proxy_port",8080)),InputType.TYPE_CLASS_NUMBER,v->{int port=Integer.parseInt(v);if(port<1||port>65535)throw new IllegalArgumentException("Порт 1–65535");p.edit().putInt("x0r_chess_proxy_port",port).apply();});
    }
    static void sessions(SettingsControls ui){
        ui.value("Сегодня",String.valueOf(call("x0r.SessionStats","formatDuration",call("x0r.SessionStats","todayMs"))));ui.value("Всего",String.valueOf(call("x0r.SessionStats","formatDuration",call("x0r.SessionStats","totalMs"))));
        ui.value("Партий",Integer.toString(number("x0r.SessionStats","gamesStarted")));ui.value("Задачи / разборы",number("x0r.SessionStats","puzzleSessions")+" / "+number("x0r.SessionStats","reviewSessions"));
        ui.slider("Напоминать о перерыве через",0,120,5,number("x0r.SessionStats","tiltGuardMinutes")," мин",v->{call("Features","setEnabled","chess_session_tilt_break_guard",false);if(v>0)call("Features","setEnabled","session_stats",true);call("x0r.SessionStats","setTiltGuardMinutes",v);});slider(ui,"Лимит партий подряд","x0r.SessionStats","maxGamesStreak","setMaxGamesStreak",0,20,1,"");
        ui.action("Перерыв на 15 минут",()->call("x0r.SessionStats","startCooldownMinutes",15));ui.action("Завершить перерыв",()->call("x0r.SessionStats","clearCooldown"));ui.confirm("Сбросить статистику",()->call("x0r.SessionStats","resetAllStats"));
    }
    static void storage(SettingsControls ui){
        Object summary=call("x0r.CacheManager","inspect",ui.activity);String[] fields={"appCacheBytes","externalCacheBytes","lichessPuzzlesBytes","savedReviewsBytes","logsBytes"};String[] labels={"Кэш приложения","Внешний кэш","Задачи Lichess","Сохранённые разборы","Журнал"};
        for(int i=0;i<fields.length;i++)ui.value(labels[i],(String)call("x0r.CacheManager","formatBytes",FeatureIntegration.field(summary,fields[i])));
        ui.confirm("Очистить кэш",()->call("x0r.CacheManager","clearAppCache",ui.activity));ui.confirm("Удалить журнал",()->call("x0r.CacheManager","clearLogs",ui.activity));
        ui.confirm("Удалить офлайн-задачи",()->{if(call("lichesspuzzle.LichessPuzzles","downloadProgress")!=null)throw new IllegalStateException("Дождись завершения загрузки");call("lichesspuzzle.LichessPuzzles","deletePuzzles",(Runnable)()->ui.activity.runOnUiThread(()->{if(ui.alive())ui.refresh.run();}));});
    }
    static void about(SettingsControls ui){
        ui.value("Версия мода","3.1");for(String address:new String[]{"github.com/aykwi","t.me/wwast3land","aykwi.com"})ui.action(address,()->ui.activity.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://"+address))));
        ui.action("Авторы и лицензии",()->ui.showText("Авторы и лицензии","Мод и интерфейс: aykwi.\nStockfish — разработчики Stockfish, GPLv3.\nДополнительные функции — GPL-код KazeXor 1.80.0 и авторов из NOTICE. Исходники и лицензии приложены к сборке."));
    }
}
