@echo off
setlocal

if not exist out mkdir out

javac -d out src\chatapp\ChatServerCore.java src\chatapp\ChatServer.java src\chatapp\ChatClient.java

if errorlevel 1 (
    echo Compilation failed.
    exit /b 1
)

echo Compilation complete.
