$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$missing = @()
function Test-BepSetupItem($label, $available) {
    if ($available) { Write-Host "[OK] $label" }
    else { Write-Host "[MISSING] $label"; $script:missing += $label }
}
foreach ($pattern in 'jdk-21*','mysql-8.4*') {
    $dir = Get-ChildItem -LiteralPath "$root/.tools" -Directory -Filter $pattern -ErrorAction SilentlyContinue | Select-Object -First 1
    $bins = if ($pattern -like 'jdk*') { 'java','javaw','javac' } else { 'mysqld','mysql','mysqladmin' }
    foreach ($bin in $bins) {
        Test-BepSetupItem "$pattern/bin/$bin.exe" ($dir -and (Test-Path -LiteralPath "$($dir.FullName)/bin/$bin.exe" -PathType Leaf))
    }
}
foreach ($cmd in 'node.exe','npm.cmd','powershell.exe') {
    Test-BepSetupItem $cmd (Get-Command $cmd -ErrorAction SilentlyContinue)
}
$maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if (!$maven) {
    $maven = Get-ChildItem "$HOME/.m2/wrapper/dists" -Recurse -Filter mvn.cmd -ErrorAction SilentlyContinue | Select-Object -First 1
}
Test-BepSetupItem 'Maven (mvn.cmd)' $maven
foreach ($file in 'frontend/package-lock.json','backend/pom.xml','desktop/pom.xml','scripts/local.ps1','scripts/start.ps1','scripts/gemini.ps1','scripts/build-desktop.ps1','Mo-Bep-Nha-Desktop.cmd','Cau-Hinh-Gemini.cmd','backend/src/main/resources/db/migration/V1__schema.sql','backend/src/main/resources/db/migration/V2__vietnamese_recipes.sql') {
    Test-BepSetupItem $file (Test-Path -LiteralPath "$root/$file" -PathType Leaf)
}
$migration = 'backend/src/main/resources/db/migration/V3__personal_recipes.sql'
Test-BepSetupItem $migration (Test-Path -LiteralPath "$root/$migration" -PathType Leaf)
$ports = [System.Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port
foreach ($port in 8080,33316) {
    if ($ports -contains $port) { Write-Warning "Port $port in use. Check the running service before starting." }
}
if ($missing.Count) { Write-Host 'See docs/D5.md'; exit 1 }
Write-Host 'Setup files found. Verify versions and build as described in docs/D5.md.'
