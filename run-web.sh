#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
mkdir -p out
echo "[1/2] Compiling Java sources..."
javac -encoding UTF-8 -d out src/chat/*.java
echo "[2/2] Starting Messenger Web Chat Server..."
java -cp out chat.ChatWebServer
