@echo off
echo ===================================================
echo Weather Forecast App - Build and Run Script
echo ===================================================
echo.
echo Step 1: Building the application with Maven...
echo This might take a few minutes if downloading dependencies.
echo.
cd /d "c:\Users\vinee\OneDrive\Desktop\Weather_forecast(5)"
call mvn clean package -DskipTests
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo BUILD FAILED! Check the errors above.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo Step 2: Running the application...
echo The app will be available at http://localhost:8080
echo.
java -jar target\weather-forecast-0.0.1-SNAPSHOT.jar
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo RUN FAILED! Check the errors above.
    pause
    exit /b %ERRORLEVEL%
)

pause
