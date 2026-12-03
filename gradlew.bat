@rem Gradle startup script for Windows
@if "%DEBUG%"=="" @echo off
@setlocal
set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
@rem Use system gradle if available in PATH
gradle %*
@endlocal