@echo off
setlocal
cd /d "%~dp0"
set "MVN_HOME="
for /d %%D in (".tools\apache-maven-3.9*") do if exist "%%D\bin\mvn.cmd" set "MVN_HOME=%%~fD"
if not defined MVN_HOME (
  echo Missing .tools\apache-maven-3.9.x\bin\mvn.cmd
  goto failed
)
set "PATH=%MVN_HOME%\bin;%PATH%"
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File ".\scripts\check-setup.ps1"
if errorlevel 1 goto failed
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File ".\scripts\build-desktop.ps1"
if errorlevel 1 goto failed
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File ".\scripts\start.ps1" -Build
if errorlevel 1 goto failed
call Mo-Bep-Nha-Desktop.cmd
exit /b %errorlevel%
:failed
echo Setup failed. Check the first error and README.md.
pause
exit /b 1
