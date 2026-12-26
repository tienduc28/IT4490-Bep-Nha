# Windows PowerShell uses current-user DPAPI when no encryption key is supplied.
function Save-BepGeminiKey([string]$Path, [Security.SecureString]$Key) {
    $plain = [System.Net.NetworkCredential]::new('', $Key).Password.Trim()
    if ($plain.Length -ge 2 -and $plain[0] -in @('"', "'") -and $plain[0] -eq $plain[-1]) {
        $plain = $plain.Substring(1, $plain.Length - 2).Trim()
    }
    # Accept printable ASCII tokens, including dots in newer key formats.
    if (!$plain -or $plain -cmatch '[^!-~]' -or $plain -match '["''`]' -or
        $plain -match '^(GEMINI_API_KEY=|GOOGLE_API_KEY=|\$env:|https?://)' -or $plain.Contains('...')) {
        throw [ArgumentException]::new('Invalid API key input')
    }
    $normalized = [System.Net.NetworkCredential]::new('', $plain).SecurePassword
    try { $encrypted = ConvertFrom-SecureString -SecureString $normalized -ErrorAction Stop }
    finally { $normalized.Dispose() }
    $dir = Split-Path $Path
    [IO.Directory]::CreateDirectory($dir) | Out-Null
    $temp = Join-Path $dir ([IO.Path]::GetRandomFileName())
    try {
        [IO.File]::WriteAllText($temp, $encrypted, [Text.Encoding]::ASCII)
        if ([IO.File]::Exists($Path)) {
            [IO.File]::Replace($temp, $Path, "$temp.bak")
        } else {
            [IO.File]::Move($temp, $Path)
        }
    } finally {
        if ([IO.File]::Exists($temp)) { [IO.File]::Delete($temp) }
        if ([IO.File]::Exists("$temp.bak")) { [IO.File]::Delete("$temp.bak") }
    }
}

function Start-BepBackend([string]$KeyPath, [string]$JarPath) {
    $previous = $env:GEMINI_API_KEY
    try {
        if ([string]::IsNullOrWhiteSpace($previous) -and (Test-Path -LiteralPath $KeyPath)) {
            try {
                $key = ConvertTo-SecureString -String ([IO.File]::ReadAllText($KeyPath)) -ErrorAction Stop
                try { $env:GEMINI_API_KEY = [System.Net.NetworkCredential]::new('', $key).Password }
                finally { $key.Dispose() }
            } catch {
                Write-Warning 'Khong doc duoc khoa. Dung goi y noi bo. Hay chay Cau-Hinh-Gemini.cmd.'
            }
        }
        Start-Process -WindowStyle Hidden -FilePath "$env:JAVA_HOME/bin/java.exe" -ArgumentList '-jar',$JarPath -PassThru -RedirectStandardOutput .local/server.log -RedirectStandardError .local/server.err
    } finally {
        $env:GEMINI_API_KEY = $previous
    }
}
