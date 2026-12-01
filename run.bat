
@echo off
echo ==========================================
echo Launching Snake Arena: Infinite Ecosystem (Java)
echo ==========================================

echo [INFO] Compiling Java source...
javac -encoding UTF-8 -d bin -sourcepath src src/com/snakearena/Main.java

if errorlevel 1 (
    echo [ERROR] Compilation failed!
    pause
    exit /b 1
)

echo [INFO] Copying audio files...
if not exist bin\audio mkdir bin\audio
xcopy /E /I /Y resources\audio bin\audio

echo [INFO] Starting game...
java -cp bin com.snakearena.Main

pause
