@echo off
setlocal
cd /d "%~dp0"
for /f "delims=" %%P in ('where.exe py.exe python3.*.exe python.exe python3.exe 2^>nul') do (
    "%%P" -c "import sys; sys.exit(sys.version_info < (3, 10))" >nul 2>&1
    if not errorlevel 1 (
        "%%P" preview.py --live %*
        if not errorlevel 1 exit /b 0
        goto failed
    )
)
echo GuideNH requires Python 3.10 or later on PATH.
:failed
pause
exit /b 1
