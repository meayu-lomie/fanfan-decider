@echo off
chcp 65001 >nul
rem Fanfan decider - double-click to build; arguments are forwarded to build.ps1.
setlocal
where pwsh >nul 2>nul
if not errorlevel 1 (
    pwsh -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
) else (
    powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
)
set "code=%errorlevel%"
endlocal & exit /b %code%
