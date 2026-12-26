$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/gemini.ps1"
$path = Join-Path (Split-Path $PSScriptRoot) '.local\gemini.dpapi'
Write-Host 'BEP NHA - GEMINI'
if (Test-Path -LiteralPath $path) { Write-Host 'Da co tep khoa tren may.' }
else { Write-Host 'Chua luu khoa.' }
Write-Host 'Dong ung dung truoc khi thay doi. May chu Bep Nha se khoi dong lai.'
Write-Host '1. Luu hoac doi API key'
Write-Host '2. Xoa khoa da luu'
Write-Host '0. Thoat'
switch (Read-Host 'Chon') {
    '1' {
        do {
            $retry = $false
            $inputKey = Read-Host 'Dan Gemini API key roi nhan Enter (de trong de huy)' -AsSecureString
            try {
                if (!$inputKey.Length) { Write-Host 'Khong thay doi.'; return }
                Save-BepGeminiKey -Path $path -Key $inputKey
            } catch [ArgumentException] {
                Write-Host 'Chua luu. Hay dung nut Copy API key trong Google AI Studio. Khong dan lenh, link hoac khoa bi rut gon.'
                $retry = $true
            } finally { $inputKey.Dispose() }
        } while ($retry)
        Write-Host 'Da luu khoa ma hoa cho tai khoan Windows nay.'
    }
    '2' {
        if ((Read-Host 'Nhap XOA de xac nhan') -cne 'XOA') { return }
        if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path }
        Write-Host 'Da bo khoa luu tren may.'
    }
    default { return }
}
if ($env:GEMINI_API_KEY) {
    Write-Warning 'Bien GEMINI_API_KEY ben ngoai co the ghi de cau hinh trong lan mo sau.'
    Remove-Item Env:GEMINI_API_KEY
}
& "$PSScriptRoot/start.ps1" -Restart
Write-Host 'Mo Bep Nha > Mon an > Goi y mon an > Tim mon de kiem tra.'
