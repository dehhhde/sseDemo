@echo off
echo ========================================
echo Starting SSE Agent Backend
echo ========================================
echo.

cd backend

echo Building project...
call mvn clean package -DskipTests

if %ERRORLEVEL% NEQ 0 (
    echo Build failed!
    pause
    exit /b 1
)

echo.
echo Starting application...
java -jar target\sse-agent-demo-1.0.0-SNAPSHOT.jar

pause
