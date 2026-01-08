@echo off
echo Starting Vending Machine GUI...
echo.

REM Compile if needed
if not exist "target\classes" (
    echo Compiling project...
    call mvnw.cmd clean compile
)

REM Run GUI
java -cp "target\classes;%USERPROFILE%\.m2\repository\com\jcraft\jsch\0.1.55\jsch-0.1.55.jar" com.example.vendingmm.VendingmmApplication

pause
