@echo off
setlocal

set "ROOT=%~dp0"
set "CLASSES=%ROOT%meplus-order-service\target\classes"
set "ARGFILE=%TEMP%\medihub-order-java.args"

if not exist "%CLASSES%\com\meplus\order\MePlusOrderApplication.class" (
  echo Compiled classes not found. Build meplus-order-service in IntelliJ first.
  exit /b 1
)

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%ROOT%run-order-service.ps1"
