#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/tests
JSON_JAR=${JSON_JAR:-tools/json.jar}
STOCKFISH_TEST_BINARY=${STOCKFISH_TEST_BINARY:-vendor/linux/stockfish/stockfish-linux-x86-64-universal}
javac --release 8 -Xlint:-options -cp "$JSON_JAR" -d build/tests src/dev/chess/stockfish/EngineOptions.java src/dev/chess/stockfish/UciEngine.java src/dev/chess/stockfish/AnalysisAdapter.java tests/AdapterTest.java
java -cp "build/tests:$JSON_JAR" dev.chess.stockfish.AdapterTest "$PWD/$STOCKFISH_TEST_BINARY"
