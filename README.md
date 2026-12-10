# aykwi Chess

Мод Chess.com 4.10.33-googleplay для Android 9+ ARM64. Stockfish 19, стрелки,
AMOLED, Material You, высокая частота экрана и дополнительные функции обучения,
доски, разбора и приватности. Единое меню настроек без оформления KazeXor.

## Скачать

**[Релиз 3.1.0](https://github.com/aykwi/aykwi-chess/releases/tag/v3.1.0)**

- [Обычный APK](https://github.com/aykwi/aykwi-chess/releases/download/v3.1.0/aykwi-chess-arm64.apk) — обновление прежнего мода.
- [Клон APK](https://github.com/aykwi/aykwi-chess/releases/download/v3.1.0/aykwi-chess-clone-arm64.apk) — `com.chess.aykwi`, рядом с оригиналом.
- [Патч Morphe](https://github.com/aykwi/aykwi-chess/releases/download/v3.1.0/aykwi-chess-3.1.mpp).
- [Исходники с GPL-компонентами](https://github.com/aykwi/aykwi-chess/releases/download/v3.1.0/aykwi-chess-sources.zip).

Обычный мод и официальный Chess.com имеют разные сертификаты. Клон имеет
отдельные данные и требует собственного входа в аккаунт.

```sh
adb install -r aykwi-chess-arm64.apk
```

Настройки: **Ещё → aykwi · Настройки** или обычные настройки приложения.
Stockfish, экран, оформление и звук — отдельные разделы; лишние описания и
повторные переходы удалены. [Дерево настроек](SETTINGS.md) · [Все функции](FEATURES.md).

## Morphe

Добавь этот репозиторий как источник либо импортируй `.mpp` из релиза.
Используй оригинальный ARM64 APK/архив **4.10.33-googleplay**, выбери патч
**aykwi Chess**. Для отдельного пакета добавь **Clone aykwi Chess**.
Имя и иконка задаются в параметрах патча перед сборкой. Stockfish встроен,
загрузка движка при применении патча не нужна.

## Исходники и сборка

```sh
git clone --recurse-submodules https://github.com/aykwi/aykwi-chess.git
cd aykwi-chess
```

Наш код находится в `src/` и `patches/`. `morphe/` — закреплённый submodule
GPL-исходников KazeXor 1.80.0. Бинарные инструменты и оригинальный APK в Git не
включены. [Инструкция сборки и ограничения](MORPHE.md).

Проверены сборка Morphe, подписи, DEX, ссылки на API и маршруты настроек.
Это не подтверждение всех режимов на физическом телефоне или внешних сервисов.

## Авторы

Мод и интерфейс — [aykwi](https://github.com/aykwi).
Дополнительные функции основаны на GPL-коде [KazeXor](https://github.com/k4z3x0r/kazexor-patches)
и авторов, перечисленных в [NOTICE](NOTICE). Stockfish — разработчики Stockfish, GPLv3.
Модификация не является официальной сборкой Chess.com или KazeXor.

[Telegram](https://t.me/wwast3land) · [Сайт](https://aykwi.com)
