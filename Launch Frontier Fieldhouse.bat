@echo off
echo Launching Frontier Fieldhouse local PWA dev server on http://localhost:8080 ...
cd /d "%~dp0"
call npm install
start http://localhost:8080
call npm run dev
