# No SDK or running emulator required. Exercise the configuration-only path.
$ErrorActionPreference='Stop'
$setup=Join-Path $PSScriptRoot '../scripts/New-SummitTV4K.ps1'
$temp=Join-Path ([IO.Path]::GetTempPath()) ("Summit TV "+[guid]::NewGuid().ToString())
$avds=Join-Path $temp 'Test AVDs'
try {
    foreach($file in @('platform-tools/adb.exe','emulator/emulator.exe','system-images/android-30/android-tv/x86/system.img','Test AVDs/SummitTV_1080p.avd/config.ini')){
        $path=Join-Path $temp $file
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($path))
        [IO.File]::WriteAllText($path,'preserved')
    }
    & $setup -Sdk $temp -AvdHome $avds -ConfigureOnly
    $config=Join-Path $avds 'SummitTV_4K.avd/config.ini'
    $lines=Get-Content -LiteralPath $config
    foreach($expected in @('hw.lcd.width=3840','hw.lcd.height=2160','hw.lcd.density=640','tag.id=android-tv','abi.type=x86')) {
        if ($lines -notcontains $expected) { throw "Missing $expected" }
    }
    Add-Content -LiteralPath $config -Value 'untouched=yes'
    & $setup -Sdk $temp -AvdHome $avds -ConfigureOnly
    if ((Get-Content -LiteralPath $config) -notcontains 'untouched=yes') { throw 'Changed existing 4K AVD' }
    Remove-Item -LiteralPath (Join-Path $avds 'SummitTV_4K.avd/summittv-created-v1.txt')
    $rejected=$false
    try { & $setup -Sdk $temp -AvdHome $avds -ConfigureOnly } catch { $rejected=$true }
    if (!$rejected) { throw 'Accepted a conflicting AVD' }
    if ((Get-Content -LiteralPath (Join-Path $avds 'SummitTV_1080p.avd/config.ini')) -ne 'preserved') { throw 'Changed baseline AVD' }
    Write-Host 'AVD creation, reuse, collision and isolation tests passed.'
} finally {
    if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp -Recurse -Force }
}
