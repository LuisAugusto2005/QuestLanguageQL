@echo off
rem Gera o léxico (JFlex) e o sintático (CUP) e compila tudo para a pasta out.
rem Chamado pelo run.bat e pelo testes.bat.
cd /d "%~dp0"

rem 1. CUP: Parser.cup -> src\Parser.java e src\sym.java
rem    (o resumo do CUP vai para um log em %TEMP% e só é mostrado se der erro)
java -cp lib\java-cup-11b.jar java_cup.Main -destdir src -parser Parser -symbols sym -expect 0 src\Parser.cup > "%TEMP%\quest_cup.log" 2>&1
if errorlevel 1 ( type "%TEMP%\quest_cup.log" & exit /b 1 )

rem 2. JFlex: Lexer.flex -> src\Lexer.java
java -cp "lib\jflex-1.9.1.jar;lib\java-cup-runtime-11b.jar" jflex.Main -q --nobak -d src src\Lexer.flex
if errorlevel 1 exit /b 1

rem 3. Compila
if not exist out mkdir out
javac -encoding UTF-8 -nowarn -cp lib\java-cup-runtime-11b.jar -d out src\*.java
if errorlevel 1 exit /b 1
exit /b 0
