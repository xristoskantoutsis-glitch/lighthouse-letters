@echo off
cd /d "%~dp0"
java -jar Lighthouse.jar
if errorlevel 1 pause
