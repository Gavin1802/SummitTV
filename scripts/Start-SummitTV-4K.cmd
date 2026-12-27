@echo off
setlocal
echo SummitTV Lab - Android TV 4K setup
echo This creates a separate SummitTV_4K emulator and installs the preview there.
powershell.exe -NoLogo -NoProfile -File "%~dp0New-SummitTV4K.ps1"
if errorlevel 1 (
  echo Setup did not finish. See the message above and START-HERE.txt.
  pause
  exit /b 1
)
pause
