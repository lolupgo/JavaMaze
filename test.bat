@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist out mkdir out
javac -Xlint:all -d out src\maze\*.java test\maze\*.java
if errorlevel 1 exit /b 1
java -cp out maze.MazeProjectTests
