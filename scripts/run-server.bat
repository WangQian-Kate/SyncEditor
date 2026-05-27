@echo off
setlocal
if not exist build\classes call "%~dp0compile.bat"
echo SyncEditor server will keep this window busy.
echo Open another terminal for scripts\run-client.bat, or use scripts\start-local.bat.
java -cp build\classes com.synceditor.server.ServerMain %*
