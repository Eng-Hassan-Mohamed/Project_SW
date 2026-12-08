#!/bin/sh
# Compiles all Java files into the "out" folder.
mkdir -p out
javac -d out $(find src -name "*.java") && echo "Compile OK."
