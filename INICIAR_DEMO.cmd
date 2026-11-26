@echo off
title OftaApp - Demo local
cd /d "%~dp0"
set "PATH=%LOCALAPPDATA%\Programs\DockerDesktop\resources\bin;%PATH%"

echo Iniciando Docker Desktop...
if exist "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe" (
    start "" "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe"
) else (
    docker desktop start >nul 2>&1
)

echo Esperando el motor de Docker...
for /l %%i in (1,1,40) do (
    docker info >nul 2>&1 && goto docker_listo
    timeout /t 3 /nobreak >nul
)

:docker_listo
echo Levantando el backend HAPI FHIR...
docker compose up -d
echo.
echo Backend iniciado. Instala Ofta_App_Final.apk en el celular.
echo Recuerda aceptar el permiso de red local en Android 17 o superior.
echo.
pause
