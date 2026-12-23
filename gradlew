#!/bin/sh
#
# Gradle wrapper launcher for Dev Studio Store.
# The wrapper JAR is intentionally not bundled because binary retrieval was
# unavailable in the archive-editing environment. See README.md for the exact
# one-time command to generate it with Gradle 8.9.
#
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$WRAPPER_JAR" ]; then
  echo "ERROR: gradle/wrapper/gradle-wrapper.jar is missing." >&2
  echo "Run the documented Gradle 8.9 wrapper-generation command in README.md." >&2
  exit 1
fi
exec "${JAVA_HOME:+$JAVA_HOME/bin/}java" -Dorg.gradle.appname=gradlew -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
