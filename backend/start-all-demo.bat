@echo off
REM RecurringFlex - MySQL only (H2 demo profile removed)
REM This script is kept for compatibility; it launches the same services as start-all.bat
REM Start: Eureka -> Gateway -> User -> Subscription -> Payment
call "%~dp0start-all.bat"