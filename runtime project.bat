@echo off
title JARVIS AI

echo =========================
echo Starting Ollama Server...
echo =========================

start cmd /k "ollama serve"

timeout /t 5 >nul

echo =========================
echo Compiling Jarvis.java...
echo =========================

javac -cp ".;out;vosk-model-small-hi-0.22/*" Jarvis.java

if %errorlevel% neq 0 (
    echo Compilation Failed!
    pause
    exit
)

echo =========================
echo Running Jarvis...
echo =========================

java -cp ".;out;vosk-model-small-hi-0.22/*" Jarvis

pause