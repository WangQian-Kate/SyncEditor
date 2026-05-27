@echo off
setlocal
if not exist build\classes call "%~dp0compile.bat"
java -cp build\classes com.synceditor.client.ClientMain %*
