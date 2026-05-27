@echo off
setlocal
cd /d "%~dp0.."
if not exist build\classes call "scripts\compile.bat"
start "SyncEditor Client" cmd /k "scripts\run-client.bat %*"
