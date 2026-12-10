#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/board-tests
javac --release 8 -Xlint:-options -d build/board-tests src/dev/chess/stockfish/LatestPosition.java \
  src/dev/chess/stockfish/EngineOptions.java src/dev/chess/stockfish/UciEngine.java tests/BoardStateTest.java
java -cp build/board-tests dev.chess.stockfish.BoardStateTest "$PWD/vendor/linux/stockfish/stockfish-linux-x86-64-universal"
