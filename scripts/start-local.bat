@echo off
setlocal
cd /d "%~dp0.."
if not exist build\classes call "scripts\compile.bat"
start "SyncEditor Server" cmd /k "scripts\run-server.bat"
timeout /t 1 /nobreak >nul
start "SyncEditor Client" cmd /k "scripts\run-client.bat 127.0.0.1 4567 Alice"
echo Started server and one client in separate windows.
echo To add another client, run: scripts\run-client.bat 127.0.0.1 4567 Bob
