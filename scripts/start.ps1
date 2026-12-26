param([switch]$Build, [switch]$Restart)
. "$PSScriptRoot/local.ps1"
. "$PSScriptRoot/gemini.ps1"
$jar="backend/target/bep-nha-0.1.0.jar"
if(Get-NetTCPConnection -State Listen -LocalPort 8080 -ErrorAction SilentlyContinue){
 if(Test-Path .local/server.pid){
  $pid0=[int](Get-Content .local/server.pid)
  $app=Get-CimInstance Win32_Process -Filter "ProcessId=$pid0"
  if($app.CommandLine -like "*$jar*" -and $app.ExecutablePath -eq "$env:JAVA_HOME\bin\java.exe" -and (Get-NetTCPConnection -State Listen -LocalPort 8080).OwningProcess -contains $pid0){
   if(!$Build -and !$Restart){Write-Host "Bep Nha already running: http://127.0.0.1:8080";return}
   Stop-Process -Id $pid0
   Start-Sleep -Seconds 1
  }else{throw 'Port 8080 in use'}
 }else{throw 'Port 8080 in use'}
}
if($Build -or !(Test-Path $jar)){
 Push-Location frontend
 try {
  if(!(Test-Path node_modules)){npm.cmd ci --no-audit --no-fund; if($LASTEXITCODE){throw 'npm ci failed'}}
  npm.cmd run build
  if($LASTEXITCODE){throw 'Frontend build failed'}
 }finally{Pop-Location}
 $maven=Get-Command mvn.cmd -ErrorAction SilentlyContinue
 if($maven){$mvn=$maven.Source}
 else{$mvn=(Get-ChildItem "$HOME/.m2/wrapper/dists" -Recurse -Filter mvn.cmd|Select-Object -First 1).FullName}
 if(!$mvn){throw 'Maven 3.9+ is required.'}
 & $mvn -B -ntp -f backend/pom.xml package
 if($LASTEXITCODE){throw 'Maven build failed'}
}
$p=Start-BepBackend -KeyPath (Join-Path $local 'gemini.dpapi') -JarPath $jar
$p.Id | Set-Content .local/server.pid
for($i=0;$i -lt 45;$i++){
 if($p.HasExited){throw 'Check .local/server.log and .local/server.err'}
 try{
  $result=Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:8080/' -TimeoutSec 2
  if($result.StatusCode -eq 200){Write-Host 'Bep Nha: http://127.0.0.1:8080';return}
 }catch{}
 Start-Sleep -Seconds 1
}
throw 'Start timed out. Check .local/server.log'
