@echo off
rem Uso:  testes.bat   (roda todos os testes automáticos)
chcp 65001 > nul
cd /d "%~dp0"

call "%~dp0compilar.bat" || exit /b 1
java -cp "out;lib\java-cup-runtime-11b.jar" Testes
