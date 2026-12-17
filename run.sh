#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
javac -d out src/maze/*.java
java -Dmaze.ansi=true -cp out maze.Main
