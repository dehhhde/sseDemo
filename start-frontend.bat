@echo off
echo ========================================
echo Starting SSE Agent Frontend
echo ========================================
echo.

cd frontend

if not exist node_modules (
    echo Installing dependencies...
    call npm install
)

echo.
echo Starting development server...
call npm run dev

pause
