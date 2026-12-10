package dev.chess.stockfish;

import java.util.*;

/** One owner for every setting. Legacy aliases are inbound links, never menu items. */
public final class SettingsCatalog {
    public static final class Page {
        public final String id,title,parent;
        public final List<String> features;
        Page(String id,String title,String parent,String features) {
            this.id=id;this.title=title;this.parent=parent;
            this.features=features.isEmpty()?Collections.emptyList():Collections.unmodifiableList(Arrays.asList(features.split(" ")));
        }
    }
    public static final List<Page> PAGES=Collections.unmodifiableList(Arrays.asList(
        new Page("root","aykwi Chess","",""),
        new Page("engine","Stockfish","root","stockfish"),
        new Page("review","Разбор партий","root","game_review great_moves cloud_eval"),
        new Page("board","Доска","root","arrows arrows_reviews coordinates blindfold arcade short_time_controls chess_colorblind_highlight_palette chess_high_contrast_clock_a11y"),
        new Page("appearance","Оформление","root","amoled accent local_custom_title"),
        new Page("display","Экран","root","high_refresh_rate display_controls typography keep_screen_on grayscale_study_mode outdoor_board_brightness chess_thermal_board_governor"),
        new Page("audio","Звук и вибрация","root","audio_control sound_packs haptic_control speak_moves"),
        new Page("study","Обучение","root","opening_explorer pgn_export"),
        new Page("privacy","Приватность","root","block_telemetry sanitize_links"),
        new Page("system","Система","root","no_ads hide_premium limit_toasts no_rating_prompts double_back_exit quick_menu"),
        new Page("about","О моде","root",""),
        new Page("pc","Разбор на компьютере","review","computer_review network_scan"),
        new Page("lichess","Разбор Lichess","review",""),
        new Page("board_colors","Цвета доски","board","board_colors"),
        new Page("focus","Режим концентрации","board","zen_mode"),
        new Page("home","Главный экран","appearance","custom_home"),
        new Page("tabs","Нижнее меню","appearance","custom_tabs"),
        new Page("night","Ночной режим","display","night_dimmer"),
        new Page("puzzles","Задачи Lichess","study","lichess_puzzles"),
        new Page("bookmarks","Закладки позиций","study","fen_study_vault"),
        new Page("pgn","Архив партий и заметок","study","chess_local_pgn_notes_vault"),
        new Page("repertoire","Дебютный репертуар","study","opening_study_flashcards"),
        new Page("lock","Блокировка приложения","privacy","biometric_lock"),
        new Page("discord","Discord","privacy","discord"),
        new Page("proxy","Прокси","privacy","per_app_proxy_router"),
        new Page("sessions","Статистика и перерывы","system","session_stats chess_session_tilt_break_guard"),
        new Page("storage","Хранилище","system","cache_manager"),
        new Page("diagnostics","Диагностика","system","logs crash_handler"),
        new Page("backup","Резервная копия","system","")
    ));
    private static final Map<String,String> ALIASES=new HashMap<>(), LABELS=new HashMap<>();
    static {
        ALIASES.put("stockfish","engine");
        ALIASES.put("analysis","review");
        ALIASES.put("look","appearance");
        ALIASES.put("clutter","system");
        ALIASES.put("game_review","review");
        ALIASES.put("computer_review","pc");
        ALIASES.put("network_scan","pc");
        ALIASES.put("lichess_puzzles","puzzles");
        ALIASES.put("palette","appearance");
        ALIASES.put("accent","appearance");
        ALIASES.put("audio_control","audio");
        ALIASES.put("speak_moves","audio");
        ALIASES.put("sound_packs","audio");
        ALIASES.put("zen","focus");
        ALIASES.put("dimmer","night");
        ALIASES.put("security","lock");
        ALIASES.put("stats","sessions");
        ALIASES.put("study_vault","bookmarks");
        ALIASES.put("local_title","appearance");
        ALIASES.put("cache","storage");
        ALIASES.put("welcome","root");
        ALIASES.put("studio_theme","appearance");
        LABELS.put("game_review","Разбор партий");
        LABELS.put("great_moves","Отличные и блестящие ходы");
        LABELS.put("computer_review","Разбор на компьютере");
        LABELS.put("network_scan","Поиск компьютера в сети");
        LABELS.put("cloud_eval","Облачный анализ и Syzygy");
        LABELS.put("opening_explorer","Дебюты и база мастерских партий");
        LABELS.put("lichess_puzzles","Задачи Lichess");
        LABELS.put("pgn_export","Экспорт FEN и PGN");
        LABELS.put("fen_study_vault","Закладки позиций");
        LABELS.put("opening_study_flashcards","Дебютный репертуар");
        LABELS.put("arrows","Ручные стрелки в партии");
        LABELS.put("arrows_reviews","Ручные стрелки в разборе");
        LABELS.put("coordinates","Координаты на всех клетках");
        LABELS.put("blindfold","Игра вслепую");
        LABELS.put("speak_moves","Озвучивание ходов");
        LABELS.put("arcade","Анимации Arcade");
        LABELS.put("short_time_controls","Контроль короче минуты");
        LABELS.put("zen_mode","Режим концентрации");
        LABELS.put("keep_screen_on","Не выключать экран");
        LABELS.put("double_back_exit","Защита от случайного выхода");
        LABELS.put("audio_control","Громкость звуков");
        LABELS.put("sound_packs","Наборы звуков");
        LABELS.put("haptic_control","Отключение вибрации");
        LABELS.put("session_stats","Статистика и перерывы");
        LABELS.put("curated_palettes","Тёмные палитры");
        LABELS.put("accent","Свой цвет интерфейса");
        LABELS.put("board_colors","Цвета доски");
        LABELS.put("custom_home","Главный экран");
        LABELS.put("custom_tabs","Нижнее меню");
        LABELS.put("hide_premium","Скрыть предложения Premium");
        LABELS.put("limit_toasts","Лимиты коротким уведомлением");
        LABELS.put("no_ads","Убрать рекламу");
        LABELS.put("no_rating_prompts","Убрать просьбы оценить приложение");
        LABELS.put("night_dimmer","Ночной фильтр");
        LABELS.put("display_controls","Ориентация и полный экран");
        LABELS.put("typography","Размер текста");
        LABELS.put("local_custom_title","Локальный значок звания");
        LABELS.put("grayscale_study_mode","Чёрно-белый режим");
        LABELS.put("outdoor_board_brightness","Яркость на улице");
        LABELS.put("block_telemetry","Блокировать телеметрию");
        LABELS.put("sanitize_links","Очищать ссылки от меток");
        LABELS.put("biometric_lock","PIN и биометрия");
        LABELS.put("discord","Статус Discord");
        LABELS.put("quick_menu","Быстрое меню по удержанию");
        LABELS.put("crash_handler","Отчёты об ошибках");
        LABELS.put("logs","Журнал приложения");
        LABELS.put("cache_manager","Хранилище и кэш");
        LABELS.put("per_app_proxy_router","Прокси HTTP / SOCKS5");
        LABELS.put("chess_colorblind_highlight_palette","Палитра для дальтонизма");
        LABELS.put("chess_session_tilt_break_guard","Напоминания об отдыхе");
        LABELS.put("chess_high_contrast_clock_a11y","Контрастные часы");
        LABELS.put("chess_local_pgn_notes_vault","Архив партий и заметок");
        LABELS.put("chess_thermal_board_governor","Снижать нагрузку при нагреве");
        LABELS.put("stockfish","Подсказки Stockfish");
        LABELS.put("amoled","AMOLED");
        LABELS.put("high_refresh_rate","Высокая частота экрана");
    }
    public static String resolve(String route) {
        if(route==null || route.isEmpty()) return "root";
        if(route.startsWith("aykwi:")) route=route.substring(6);
        if(ALIASES.containsKey(route)) route=ALIASES.get(route);
        for(Page page:PAGES) if(page.id.equals(route)) return route;
        return null;
    }
    public static Page page(String id) {
        for(Page page:PAGES) if(page.id.equals(id)) return page;
        throw new IllegalArgumentException("Unknown settings page: "+id);
    }
    public static List<Page> children(String parent) {
        List<Page> out=new ArrayList<>();for(Page page:PAGES) if(page.parent.equals(parent)) out.add(page);return out;
    }
    public static List<String> orderedSelection(List<String> order,Set<String> selected){
        List<String> result=new ArrayList<>();for(String item:order)if(selected.contains(item))result.add(item);return result;
    }
    public static String label(String id) { return LABELS.containsKey(id)?LABELS.get(id):id; }
}
