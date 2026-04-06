@echo off
cd /d "%~dp0"

net stop Sync-Service
Sync.exe --WinRun4J:UnregisterService
