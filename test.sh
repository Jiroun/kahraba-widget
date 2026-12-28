#!/bin/bash
# Tests the forecast and paints the pictures in docs/. Needs only a JDK: test/shim stands in for android.graphics.
set -e
cd "$(dirname "$0")"
rm -rf test/out; mkdir -p test/out
javac -encoding UTF-8 -d test/out test/shim/android/graphics/*.java src/dev/aladdin/kahraba/{Predictor,Words,Painter,Share,Night}.java test/dev/aladdin/kahraba/*.java
java -Djava.awt.headless=true -Dstdout.encoding=UTF-8 -cp test/out dev.aladdin.kahraba.Try
java -Djava.awt.headless=true -cp test/out dev.aladdin.kahraba.Shots
