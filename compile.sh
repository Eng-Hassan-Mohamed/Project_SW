#!/bin/sh
# Compiles all Java files into the "out" folder and copies resources.
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java") || exit 1
if [ -d "src/resources" ]; then
    mkdir -p out/resources
    cp -r src/resources/* out/resources/
fi
echo "Compile OK."
