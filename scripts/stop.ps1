Set-Location (Split-Path $PSScriptRoot)
if(Test-Path .local/server.pid){
 $pid0=[int](Get-Content .local/server.pid)
 $app=Get-CimInstance Win32_Process -Filter "ProcessId=$pid0"
 if($app.CommandLine -like '*backend/target/bep-nha-0.1.0.jar*' -and $app.ExecutablePath -like "$PWD\.tools\jdk*\bin\java.exe"){
  Stop-Process -Id $pid0;Start-Sleep -Seconds 1
 }
}
$my=(Get-ChildItem .tools -Directory -Filter 'mysql-8.4*'|Select-Object -First 1).FullName
$listener=Get-NetTCPConnection -State Listen -LocalPort 33316 -ErrorAction SilentlyContinue|Select-Object -First 1
if($listener -and (Get-Process -Id $listener.OwningProcess).Path -eq "$my\bin\mysqld.exe"){
 $env:MYSQL_PWD=(Get-Content .local/config.json -Raw |ConvertFrom-Json).root
 try{& "$my/bin/mysqladmin.exe" --no-defaults --host=127.0.0.1 --port=33316 --user=root shutdown}
 finally{Remove-Item Env:MYSQL_PWD}
}
