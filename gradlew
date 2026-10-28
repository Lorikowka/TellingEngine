#!/bin/sh

# Gradle wrapper entry point for Unix-like systems.
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd) || exit 1

if [ -n "$JAVA_HOME" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    JAVA_CMD=java
fi

if ! command -v "$JAVA_CMD" >/dev/null 2>&1; then
    echo "Java executable not found: $JAVA_CMD" >&2
    exit 1
fi

exec "$JAVA_CMD" ${JAVA_OPTS:-} ${GRADLE_OPTS:-} \
    -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" \
    org.gradle.wrapper.GradleWrapperMain "$@"
