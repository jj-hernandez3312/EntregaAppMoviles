@echo off
setlocal
title VITAIROS-M - Iniciar backend
rem Ubicar este archivo en la carpeta raiz VITAIROS-M (junto a la carpeta backend)
cd /d "%~dp0backend" || (echo No se encontro la carpeta backend junto a este archivo. & pause & exit /b 1)

rem ---------- Buscar Java 17+ ----------
set "JAVA="
if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA=%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if not defined JAVA (
    where java >nul 2>&1 && set "JAVA=java"
)
if not defined JAVA (
    echo [ERROR] No se encontro Java 17 o superior. Instala un JDK 17/21 o Android Studio.
    pause & exit /b 1
)
echo Java: %JAVA%

rem ---------- Compilar los JAR si no existen ----------
if not exist "bitacora\target\bitacora-1.0.0.jar" goto compilar
if not exist "agenda\target\agenda-1.0.0.jar" goto compilar
goto levantar
:compilar
echo Compilando backend (la primera vez puede tardar)...
call mvnw.cmd -q -DskipTests package || (echo [ERROR] Fallo la compilacion. & pause & exit /b 1)

:levantar
rem ---------- Levantar microservicios (si no estan ya corriendo) ----------
netstat -ano | findstr /R /C:"127.0.0.1:8081 .*LISTENING" >nul
if errorlevel 1 (
    echo Levantando Bitacora en el puerto 8081...
    start "VITAIROS Bitacora 8081" cmd /k ""%JAVA%" -jar bitacora\target\bitacora-1.0.0.jar"
) else (
    echo Bitacora ya estaba corriendo en el puerto 8081.
)

netstat -ano | findstr /R /C:"127.0.0.1:8082 .*LISTENING" >nul
if errorlevel 1 (
    echo Levantando Agenda en el puerto 8082...
    start "VITAIROS Agenda 8082" cmd /k ""%JAVA%" -jar agenda\target\agenda-1.0.0.jar"
) else (
    echo Agenda ya estaba corriendo en el puerto 8082.
)

rem ---------- Buscar adb ----------
set "ADB="
if defined ANDROID_HOME if exist "%ANDROID_HOME%\platform-tools\adb.exe" set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
if not defined ADB if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not defined ADB (
    where adb >nul 2>&1 && set "ADB=adb"
)
if not defined ADB (
    echo.
    echo [AVISO] No se encontro adb. Los servicios quedaron levantados, pero falta el adb reverse.
    echo         Edita este archivo y escribe la ruta de tu SDK en la linea: set "ADB=..."
    pause & exit /b 0
)

rem ---------- adb reverse para cada dispositivo conectado ----------
"%ADB%" start-server >nul 2>&1
set "HAY="
for /f "skip=1 tokens=1,2" %%a in ('"%ADB%" devices') do (
    if "%%b"=="device" (
        set "HAY=1"
        echo Configurando adb reverse en %%a...
        "%ADB%" -s %%a reverse tcp:8081 tcp:8081 >nul
        "%ADB%" -s %%a reverse tcp:8082 tcp:8082 >nul
    )
)
if not defined HAY (
    echo.
    echo [AVISO] No hay emulador ni telefono conectado. Abrelo y vuelve a ejecutar este archivo.
) else (
    echo.
    echo Listo. Espera a que ambas ventanas digan "Started ..." y abre la app.
)
echo.
pause
