#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
ANDROID_JAR=${ANDROID_JAR:-/home/aykwi/Projects/glyph-companion/.tools/android-sdk/platforms/android-36/android.jar}
mkdir -p build/arrow-tests
javac --release 8 -Xlint:-options -cp "$ANDROID_JAR:build/apk-api.jar" -d build/arrow-tests \
  tests/android-model/android/graphics/Paint.java tests/android-model/android/graphics/Canvas.java \
  src/dev/chess/stockfish/EngineOptions.java src/dev/chess/stockfish/UciEngine.java src/dev/chess/stockfish/NativeArrows.java tests/NativeArrowsTest.java
java -cp "build/arrow-tests:build/apk-api.jar:$ANDROID_JAR" dev.chess.stockfish.NativeArrowsTest "$PWD/vendor/linux/stockfish/stockfish-linux-x86-64-universal"
