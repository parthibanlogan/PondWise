#!/usr/bin/env bash
# Compiles the Java core with the JDK only and starts the development server on http://localhost:8080.
# Use it to try the web page before the TeaVM build (no Maven or internet needed).
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$ROOT/build/dev"
rm -rf "$OUT" && mkdir -p "$OUT"
javac --release 17 -d "$OUT" -sourcepath "$ROOT/src/main/java:$ROOT/tools/teavm-stub" \
  $(find "$ROOT/src/main/java" -name "*.java") "$ROOT/tools/devserver/DevServer.java"
cd "$ROOT"
exec java -cp "$OUT" DevServer "${1:-8080}" web
