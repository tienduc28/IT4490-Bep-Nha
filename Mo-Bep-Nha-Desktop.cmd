@echo off
setlocal
cd /d "%~dp0"
if not exist "desktop\target\BepNha.jar" (
  powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\build-desktop.ps1"
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
for /d %%D in (".tools\jdk-21*") do if exist "%%D\bin\javaw.exe" (
  start "Bep Nha" "%%D\bin\javaw.exe" -jar "desktop\target\BepNha.jar"
  exit /b 0
)
echo Can JDK 21 trong thu muc .tools. Xem desktop\README.md.
pause
exit /b 1
