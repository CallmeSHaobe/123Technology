@echo off
cd /d "%~dp0"
python preview.py --live
if errorlevel 1 pause
