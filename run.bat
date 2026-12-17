@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\maze\*.java
if errorlevel 1 exit /b 1
java -Dmaze.ansi=true -cp out maze.Main
