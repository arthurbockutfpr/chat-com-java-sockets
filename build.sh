#!/bin/bash
# Compila o projeto (compatível com Java 8 ou superior) e gera dist/Servidor.jar e dist/Cliente.jar
set -e
rm -rf out dist
mkdir -p out dist
javac --release 8 -d out src/chat/*.java 2>/dev/null || javac -source 8 -target 8 -d out src/chat/*.java
jar --create --file dist/Servidor.jar --main-class chat.Servidor -C out .
jar --create --file dist/Cliente.jar --main-class chat.Cliente -C out .
echo "Gerados: dist/Servidor.jar e dist/Cliente.jar"
