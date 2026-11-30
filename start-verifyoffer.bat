@echo off
setlocal enabledelayedexpansion
title VerifyOffer Launcher

echo ======================================================================
echo   VerifyOffer - Real-Time Job Offer ^& Scam Forensic Engine
echo ======================================================================
echo.

REM Optional MySQL credentials (override if your local MySQL root uses a password)
if "%DB_HOST%"=="" set DB_HOST=localhost
if "%DB_PORT%"=="" set DB_PORT=3306
if "%DB_NAME%"=="" set DB_NAME=verifyoffer_db
if "%DB_USER%"=="" set DB_USER=root
REM Set DB_PASSWORD below (or in your OS environment) before launching locally:
REM set DB_PASSWORD=your_mysql_password

echo [1/4] Checking MySQL Windows Service...
sc query MySQLServer | find "RUNNING" >nul 2>&1
if %errorlevel%==0 (
    echo       MySQLServer service is already running.
) else (
    sc query MySQL80 >nul 2>&1
    if %errorlevel%==0 (
        net start MySQL80 >nul 2>&1
        echo       MySQL80 service check complete.
    ) else (
        sc query MySQL >nul 2>&1
        if %errorlevel%==0 (
            net start MySQL >nul 2>&1
            echo       MySQL service check complete.
        ) else (
            echo       Note: Ensure MySQL 8.x is running on %DB_HOST%:%DB_PORT% before scanning.
        )
    )
)

echo [2/4] Checking frontend dependencies...
if not exist "%~dp0frontend\node_modules" (
    echo       Installing npm packages in frontend...
    pushd "%~dp0frontend"
    call npm install
    popd
)

echo [3/4] Starting Spring Boot Forensic Backend on http://localhost:8080 ...
start "VerifyOffer Backend (Spring Boot)" cmd /k "cd /d "%~dp0backend" && mvn spring-boot:run"

echo [4/4] Starting Vite React Frontend on http://localhost:5173 ...
start "VerifyOffer Frontend (Vite React)" cmd /k "cd /d "%~dp0frontend" && npm run dev"

echo.
echo Both servers are launching in separate terminal windows!
echo Opening http://localhost:5173 in 6 seconds...
timeout /t 6 /nobreak >nul
start "" "http://localhost:5173"
echo Done.
pause
