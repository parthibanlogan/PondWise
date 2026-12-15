#!/usr/bin/env bash
# Checks the project with the JDK alone (no Maven, no internet): what the team can run on any laptop.
#   1. compiles the core for Java 11 with all warnings
#   2. runs the 51 JUnit 5 tests (needs junit-platform-console-standalone.jar, see below)
#   3. coverage report if the JaCoCo jars are present (optional)
#   4. compiles the core and the Android app against android.jar if an Android SDK is present
# JUnit: download junit-platform-console-standalone-1.11.4.jar from Maven Central into tools/lib/
# or set JUNIT_JAR. The GitHub workflow runs the same tests through Maven.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
B=build/verify
rm -rf "$B" && mkdir -p "$B/main" "$B/test"
echo "== 1. compile (Java 11, -Xlint:all)"
javac --release 11 -Xlint:all -Werror -d "$B/main" -sourcepath src/main/java:tools/teavm-stub \
  $(find src/main/java -name "*.java")
JUNIT="${JUNIT_JAR:-}"
for c in "$JUNIT" tools/lib/junit-platform-console-standalone*.jar /usr/share/java/junit-platform-console-standalone.jar; do
  if [ -n "$c" ] && [ -f "$c" ]; then JUNIT="$c"; break; fi
done
if [ -z "$JUNIT" ] || [ ! -f "$JUNIT" ]; then
  echo "JUnit console jar not found: skipping tests (see the comment at the top of this script)"; exit 1
fi
echo "== 2. tests ($JUNIT)"
javac -d "$B/test" -cp "$B/main:$JUNIT" $(find src/test/java -name "*.java")
AGENT=""
if [ -n "${JACOCO_AGENT:-}" ] && [ -f "$JACOCO_AGENT" ]; then
  AGENT="-javaagent:$JACOCO_AGENT=destfile=$B/jacoco.exec,includes=app.*"
fi
java $AGENT -jar "$JUNIT" execute -cp "$B/main:$B/test" --scan-classpath --disable-banner --details=summary
if [ -n "$AGENT" ] && [ -n "${JACOCO_CP:-}" ]; then
  echo "== 3. coverage"
  javac -d "$B/cov" -cp "$JACOCO_CP" tools/coverage/CoverageReport.java
  java -cp "$B/cov:$JACOCO_CP" CoverageReport "$B/jacoco.exec" "$B/main" src/main/java "$B/coverage"
fi
AJ="${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}"
if [ -f "$AJ" ]; then
  echo "== 4. Android sources against $AJ"
  mkdir -p "$B/android"
  javac -source 8 -target 8 -bootclasspath "$AJ" -Xlint:-options -d "$B/android" \
    $(find src/main/java tools/teavm-stub android/app/src/main/java -name "*.java")
  echo "Android sources compile."
fi
echo "All local checks passed."
