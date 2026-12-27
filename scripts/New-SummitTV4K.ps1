# Windows PowerShell 5.1 or PowerShell 7. No admin privileges or downloads.
[CmdletBinding()]
param(
    [string]$Sdk,
    [string]$AvdHome,
    [string]$Apk = (Join-Path $PSScriptRoot 'SummitTV-0.3.1-preview.apk'),
    [switch]$ConfigureOnly
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$name = 'SummitTV_4K'
if (-not $Sdk) { $Sdk = $env:ANDROID_HOME }
if (-not $Sdk) { $Sdk = $env:ANDROID_SDK_ROOT }
if (-not $Sdk) { $Sdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
if (-not $AvdHome) { $AvdHome = $env:ANDROID_AVD_HOME }
if (-not $AvdHome) {
    $base = $env:ANDROID_EMULATOR_HOME
    if (-not $base) { $base = $env:ANDROID_USER_HOME }
    if (-not $base) { $base = Join-Path $HOME '.android' }
    $AvdHome = Join-Path $base 'avd'
}
$Sdk = [IO.Path]::GetFullPath($Sdk)
$AvdHome = [IO.Path]::GetFullPath($AvdHome)
$dir = Join-Path $AvdHome "$name.avd"
$index = Join-Path $AvdHome "$name.ini"
$config = Join-Path $dir 'config.ini'
$stamp = Join-Path $dir 'summittv-created-v1.txt'
$emulator = Join-Path $Sdk 'emulator/emulator.exe'
$adb = Join-Path $Sdk 'platform-tools/adb.exe'
$image = 'system-images/android-30/android-tv/x86/'
foreach ($item in @($emulator, $adb, (Join-Path $Sdk ($image+'system.img')))) {
    if (-not (Test-Path -LiteralPath $item -PathType Leaf)) {
        throw "Missing $item. Install Android TV API 30 x86, Emulator and Platform-Tools in SDK Manager, or provide -Sdk."
    }
}
if (!$ConfigureOnly -and !(Test-Path -LiteralPath $Apk -PathType Leaf)) {
    throw 'Extract the entire kit into one folder or provide -Apk with the path to the preview APK.'
}
function Write-NewText([string]$Path, [string]$Text) {
    $bytes = [Text.UTF8Encoding]::new($false).GetBytes($Text)
    $file = [IO.File]::Open($Path,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write)
    try { $file.Write($bytes,0,$bytes.Length) } finally { $file.Dispose() }
}
if ((Test-Path -LiteralPath $index) -or (Test-Path -LiteralPath $dir)) {
    foreach ($item in @($stamp,$config,$index)) {
        if (!(Test-Path -LiteralPath $item -PathType Leaf)) {
            throw "A different or incomplete $name already exists. Nothing was overwritten."
        }
    }
    if (((Get-Content -LiteralPath $index) -notcontains "path=$dir") -or
        ((Get-Content -LiteralPath $stamp -Raw).Trim() -ne $name)) {
        throw 'Unexpected AVD registration. Nothing was overwritten.'
    }
    Write-Host "Reusing $name. AVD configuration preserved."
} else {
    [void][IO.Directory]::CreateDirectory($AvdHome)
    [void](New-Item -ItemType Directory -Path $dir)
    $properties = @"
AvdId=$name
avd.ini.displayname=SummitTV 4K
avd.ini.encoding=UTF-8
abi.type=x86
hw.cpu.arch=x86
hw.cpu.ncore=4
hw.device.name=tv_4k
hw.device.manufacturer=Google
hw.initialOrientation=landscape
hw.lcd.width=3840
hw.lcd.height=2160
hw.lcd.density=640
hw.lcd.depth=32
hw.ramSize=2048
vm.heapSize=192
hw.gpu.enabled=yes
hw.gpu.mode=auto
hw.keyboard=yes
hw.dPad=yes
hw.mainKeys=yes
hw.screen=no-touch
hw.accelerometer=no
hw.battery=no
hw.gps=no
hw.sdCard=no
disk.dataPartition.size=8G
image.sysdir.1=$image
showDeviceFrame=no
skin.dynamic=yes
skin.name=3840x2160
skin.path=3840x2160
tag.id=android-tv
tag.display=Android TV
PlayStore.enabled=false
"@
    Write-NewText $config ($properties + [Environment]::NewLine)
    Write-NewText $index "avd.ini.encoding=UTF-8`npath=$dir`ntarget=android-30`n"
    Write-NewText $stamp $name
    Write-Host "Created $dir. Your other virtual devices are unchanged."
}
if ($ConfigureOnly) { return }
function Find-SummitEmulator {
    $lines = & $adb devices
    foreach ($line in $lines) {
        if ($line -match '^(emulator-[0-9]+)\s+device\s*$') {
            $id = $Matches[1]
            $reply = @(& $adb -s $id emu avd name)
            if ($LASTEXITCODE -eq 0 -and $reply -contains $name) { return $id }
        }
    }
}
$oldHome=$env:ANDROID_AVD_HOME
$oldSdk=$env:ANDROID_HOME
try {
    $env:ANDROID_AVD_HOME=$AvdHome
    $env:ANDROID_HOME=$Sdk
    $serial = Find-SummitEmulator
    if (-not $serial) {
        Write-Host 'Starting SummitTV_4K. The first boot can take several minutes.'
        Start-Process -FilePath $emulator -ArgumentList @('-avd',$name,'-no-snapshot-load')
    }
    $end = (Get-Date).AddMinutes(10)
    do {
        Start-Sleep -Seconds 3
        $serial = Find-SummitEmulator
        if ($serial -and ((& $adb -s $serial shell getprop sys.boot_completed) -eq '1')) { break }
        if ((Get-Date) -ge $end) { throw 'Timed out waiting for SummitTV_4K. Finish booting, then rerun this script.' }
    } while ($true)
    # Android TV images can report physical 3840x2160 while overriding the app to 1080p.
    # Only touch the AVD this kit owns and only when it advertises the intended geometry.
    function Get-SummitMetrics([string]$Kind) {
        $lines = @(& $adb -s $serial shell wm $Kind)
        if ($LASTEXITCODE -ne 0) { throw "Could not read emulator $Kind." }
        $physical = $null
        $override = $null
        foreach ($line in $lines) {
            if ($line -match "^Physical ${Kind}:\s*([0-9x]+)\s*$") { $physical = $Matches[1] }
            if ($line -match "^Override ${Kind}:\s*([0-9x]+)\s*$") { $override = $Matches[1] }
        }
        if (!$physical) { throw "Unexpected emulator $Kind output. Check Device and rendering." }
        $effective = $physical
        if ($override) { $effective = $override }
        return [pscustomobject]@{Physical=$physical; Effective=$effective}
    }
    function Assert-SummitTarget {
        if ((Find-SummitEmulator) -ne $serial) { throw 'Emulator changed. Setup cancelled.' }
    }
    Assert-SummitTarget
    $size = Get-SummitMetrics 'size'
    $density = Get-SummitMetrics 'density'
    Write-Host "$serial physical $($size.Physical), effective $($size.Effective), $($density.Effective) dpi"
    if ($size.Physical -eq '3840x2160' -and $density.Physical -eq '640') {
        if ($size.Effective -ne $size.Physical) {
            Assert-SummitTarget
            Write-Host 'Restoring the 4K profile size on SummitTV_4K.'
            & $adb -s $serial shell wm size reset
            if ($LASTEXITCODE -ne 0) { Write-Warning 'The TV system image declined the size reset.' }
            Start-Sleep -Seconds 2
            $size = Get-SummitMetrics 'size'
        }
        # The TV image may cap the UI at 1080p and halve the existing density on reset.
        $density = Get-SummitMetrics 'density'
        if ($size.Effective -eq '1920x1080' -and $density.Effective -ne '320') {
            Assert-SummitTarget
            Write-Host 'Matching the 1080p app window to the baseline TV density on SummitTV_4K.'
            & $adb -s $serial shell wm density 320
            if ($LASTEXITCODE -ne 0) { Write-Warning 'The image declined the 1080p density change.' }
            Start-Sleep -Seconds 2
        } elseif ($size.Effective -eq '3840x2160' -and $density.Effective -ne $density.Physical) {
            Assert-SummitTarget
            & $adb -s $serial shell wm density reset
            if ($LASTEXITCODE -ne 0) { Write-Warning 'The TV system image declined the density reset.' }
            Start-Sleep -Seconds 2
        }
    }
    $size = Get-SummitMetrics 'size'
    $density = Get-SummitMetrics 'density'
    Write-Host "Effective display after setup: $($size.Effective) at $($density.Effective) dpi"
    if ($size.Effective -ne '3840x2160') {
        Write-Warning 'The image still limits the window. Check the active fallback in Device and rendering.'
    }
    Assert-SummitTarget
    & $adb -s $serial install -r $Apk
    if ($LASTEXITCODE -ne 0) { throw 'Install failed. Check the emulator screen. No app was uninstalled.' }
    & $adb -s $serial shell am start -W -n 'io.github.gavin1802.summittv.lab/io.github.gavin1802.summittv.preview.Home'
    if ($LASTEXITCODE -ne 0) { throw 'Open SummitTV Lab from Apps on SummitTV_4K.' }
    Write-Host 'Open Settings > Developer Options > Rendering mode and choose Ultra. Check Device and rendering.'
} finally {
    $env:ANDROID_AVD_HOME=$oldHome
    $env:ANDROID_HOME=$oldSdk
}
