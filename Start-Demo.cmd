@echo off
setlocal
cd /d "%~dp0"
set "BANK_DB_URL="
set "BANK_PORT=8081"
call Start-Bank.cmd showcase
