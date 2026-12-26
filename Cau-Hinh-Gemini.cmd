@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\configure-gemini.ps1"
set "result=%errorlevel%"
pause
exit /b %result%
