param([switch]$Check)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot)
$java = Get-ChildItem .tools -Directory -Filter 'jdk-21*' | Select-Object -First 1
if ($java) { $env:JAVA_HOME = $java.FullName }
$maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if ($maven) { $mvn = $maven.Source }
else { $mvn = (Get-ChildItem "$HOME/.m2/wrapper/dists" -Recurse -Filter mvn.cmd | Select-Object -First 1).FullName }
if (!$mvn) { throw 'Maven 3.9+ is required.' }
& $mvn -B -ntp -f desktop/pom.xml clean package
if ($LASTEXITCODE) { throw 'Desktop build failed' }
if ($Check) {
  & "$env:JAVA_HOME/bin/java.exe" -cp 'desktop/target/test-classes;desktop/target/BepNha.jar' vn.bepnha.desktop.FxCheck
  if ($LASTEXITCODE) { throw 'Desktop smoke test failed' }
}
