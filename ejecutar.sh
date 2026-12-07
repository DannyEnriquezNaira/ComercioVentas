#!/bin/bash
mkdir -p out
javac -encoding UTF-8 -d out -sourcepath src/main/java src/main/java/com/comercioventas/app/Main.java src/main/java/com/comercioventas/app/ui/MenuConsola.java src/main/java/com/comercioventas/app/ui/VentanaPrincipal.java && java -cp out com.comercioventas.app.Main
