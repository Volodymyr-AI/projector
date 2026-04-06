@echo off
cd /d "%~dp0"

Sync.exe --WinRun4J:RegisterService
net start Sync-Service