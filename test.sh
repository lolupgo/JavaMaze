#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
javac -Xlint:all -d out src/maze/*.java test/maze/*.java
java -cp out maze.MazeProjectTests
