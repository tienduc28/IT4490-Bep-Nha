$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot
Set-Location $root
$java=Get-ChildItem .tools -Directory -Filter 'jdk-21*' | Select-Object -First 1
if ($java){$env:JAVA_HOME=$java.FullName}
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$my=(Get-ChildItem .tools -Directory -Filter 'mysql-8.4*'|Select-Object -First 1).FullName
if(!$my){throw 'Missing portable MySQL in .tools'}
$local=Join-Path $root '.local'
New-Item -ItemType Directory $local -Force | Out-Null
function New-BepSecret {
 $b=New-Object byte[] 32
 $rng=[Security.Cryptography.RandomNumberGenerator]::Create()
 $rng.GetBytes($b)
 $rng.Dispose()
 return [BitConverter]::ToString($b).Replace('-','')
}
$secret="$local/config.json"
if(!(Test-Path $secret)){
 @{db=New-BepSecret; root=New-BepSecret; jwt=New-BepSecret; admin=New-BepSecret} | ConvertTo-Json | Set-Content $secret -Encoding ascii
}
$cfg=Get-Content $secret -Raw|ConvertFrom-Json
$env:DB_PASSWORD=$cfg.db
$env:JWT_SECRET=$cfg.jwt
$env:ADMIN_PASSWORD=$cfg.admin
$env:ADMIN_EMAIL='admin@bepnha.local'
$env:DB_USER='bepnha'
$env:DB_URL='jdbc:mysql://127.0.0.1:33316/bepnha?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true'
$data="$local/db"
$init="$local/init.sql"
$flags=@('--no-defaults',"--basedir=$my","--datadir=$data",'--port=33316','--bind-address=127.0.0.1','--mysqlx=OFF',"--log-error=$local/mysql.log")
if(!(Test-Path "$data/mysql")){
 & "$my/bin/mysqld.exe" @flags --initialize-insecure
 if($LASTEXITCODE){throw 'MySQL init failed. See .local/mysql.log'}
 @(
 "ALTER USER 'root'@'localhost' IDENTIFIED BY '$($cfg.root)';",
 "CREATE DATABASE IF NOT EXISTS bepnha CHARACTER SET utf8mb4;",
 "CREATE USER IF NOT EXISTS 'bepnha'@'127.0.0.1' IDENTIFIED BY '$($cfg.db)';",
 "GRANT ALL ON bepnha.* TO 'bepnha'@'127.0.0.1';"
 ) | Set-Content $init -Encoding ascii
}
if(!(Get-NetTCPConnection -State Listen -LocalPort 33316 -ErrorAction SilentlyContinue)){
 if(Test-Path $init){$flags+="--init-file=$init"}
 $process=Start-Process -FilePath "$my/bin/mysqld.exe" -WindowStyle Hidden -ArgumentList $flags -PassThru
 $process.Id | Set-Content "$local/mysql.pid"
}
$env:MYSQL_PWD=$cfg.db
$ErrorActionPreference="Continue"
try{
 for($i=0;$i -lt 50;$i++){
  & "$my/bin/mysql.exe" --no-defaults --host=127.0.0.1 --port=33316 --user=bepnha --database=bepnha -e 'SELECT 1' 2>$null | Out-Null
  if(!$LASTEXITCODE){break}
  Start-Sleep -Seconds 1
 }
 if($LASTEXITCODE){throw 'Cannot connect to MySQL. See .local/mysql.log'}
 if(Test-Path $init){Remove-Item -LiteralPath $init}
}finally{$ErrorActionPreference="Stop";Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue}
