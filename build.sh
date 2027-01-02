#!/usr/bin/env bash
set -euo pipefail

rm -rf out
mkdir -p out/fonts

# Collect source files (works on Linux and macOS without external libraries).
find src test -name '*.java' > out/sources.txt
javac -encoding UTF-8 -d out @out/sources.txt
rm -f out/sources.txt

cp resources/fonts/* out/fonts/

MODE="${1:-gui}"
case "$MODE" in
    --build-only)
        echo "Build complete (out/ ready with bundled fonts)."
        ;;
    --test)
        java -cp out ArenaTest
        ;;
    --console)
        java -cp out arena.game.ConsoleGame
        ;;
    gui|*)
        java -cp out arena.ui.ElementalArenaFrame
        ;;
esac
