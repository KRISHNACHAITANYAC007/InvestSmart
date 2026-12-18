@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -File "%~dp0scripts\Start-Sec03Acceptance.ps1" -Run
pause
