@echo off
echo ========================================
echo FMS - Main Window with Supplier Menus
echo ========================================
echo.
echo Starting Financial Management System...
echo.
echo New menus available:
echo   - Transactions ^> Supplier Payment
echo   - Reports ^> Supplier Ledger
echo.
java -cp ".;ojdbc11.jar" MainWindow
pause
