#!/bin/sh
# Gradle start up script for POSIX generated wrapper bootstrap
APP_HOME=$(cd "${0%/*}" && pwd -P)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ -f "$WRAPPER_JAR" ]; then
    exec java -jar "$WRAPPER_JAR" "$@"
elif command -v gradle >/dev/null 2>&1; then
    exec gradle "$@"
else
    echo "ERROR: Neither gradle-wrapper.jar nor system 'gradle' was found." >&2
    echo "Run 'gradle wrapper --gradle-version 8.9' or use gradle/actions/setup-gradle in CI." >&2
    exit 1
fi
