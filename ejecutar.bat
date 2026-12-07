@echo off
chcp 65001 >nul
if not exist out mkdir out
javac -encoding UTF-8 -d out -sourcepath src\main\java src\main\java\com\comercioventas\app\Main.java src\main\java\com\comercioventas\app\ui\MenuConsola.java src\main\java\com\comercioventas\app\ui\VentanaPrincipal.java
if errorlevel 1 pause & exit /b 1
java -cp out com.comercioventas.app.Main
pause
