@echo off
REM ================================================================
REM  STEP 1 — BUILD (run this ONCE before running server/client)
REM  Requirements: JDK 11+, Maven installed
REM
REM  Install Maven if you don't have it:
REM  https://maven.apache.org/download.cgi
REM  OR use: winget install Apache.Maven
REM ================================================================

echo === Building Auction System ===
mvn clean package -q

IF %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Build failed. Make sure Maven is installed.
    echo Download Maven: https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

echo.
echo === Build Successful! ===
echo.
echo Now run:
echo   run_server.bat   ^<-- Start the server
echo   run_client.bat   ^<-- Start a client (open multiple times for multiple bidders^)
echo.
pause
