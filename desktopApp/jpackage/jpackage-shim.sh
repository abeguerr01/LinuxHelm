#!/bin/sh
# jpackage shim for Compose Multiplatform's packageRpm task.
#
# The Gradle task overrides javaHome with the directory containing this script,
# so the plugin invokes this file instead of the real JDK's jpackage binary.
# Before delegating, it copies the RPM packaging templates from the project
# into jpackage's --resource-dir, where jpackage picks them up (RPM spec file
# must be named "<package-name>.spec", desktop descriptor "<APP_NAME>.desktop").

set -eu

REAL_JPACKAGE="@REAL_JPACKAGE@"
TEMPLATES_DIR="@TEMPLATES_DIR@"

# jpackage receives the argsfile as "@<path>"; strip the "@" for the shell.
ARGSFILE=$1
ARGSFILE=${ARGSFILE#@}

# Find the last --resource-dir value in the argsfile (jpackage allows repeats).
RESOURCE_DIR=""
PREV=""
while IFS= read -r LINE || [ -n "$LINE" ]; do
    if [ "$PREV" = "--resource-dir" ]; then
        # Values are wrapped in quotes by the Gradle plugin's cliArg().
        LINE=${LINE#\"}
        LINE=${LINE%\"}
        RESOURCE_DIR=$LINE
    fi
    PREV=$LINE
done < "$ARGSFILE"

if [ -z "$RESOURCE_DIR" ]; then
    echo "jpackage-shim: no --resource-dir found in $1" >&2
    exit 1
fi

mkdir -p "$RESOURCE_DIR"
cp "$TEMPLATES_DIR/template.spec" "$RESOURCE_DIR/linux-helm.spec"
cp "$TEMPLATES_DIR/template.desktop" "$RESOURCE_DIR/Linux Helm.desktop"

exec "$REAL_JPACKAGE" "$@"
