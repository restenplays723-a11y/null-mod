#!/usr/bin/env bash
# Downloads the real gradle-wrapper.jar and validates the wrapper.
# Requires: internet access. Run: bash setup-wrapper.sh
set -euo pipefail

WRAPPER_JAR="gradle/wrapper/gradle-wrapper.jar"
URL="https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradle/wrapper/gradle-wrapper.jar"

echo "Downloading gradle-wrapper.jar..."
if [ -f "$WRAPPER_JAR" ]; then
  echo "Wrapper jar already exists, skipping."
else
  curl -fSL "$URL" -o "$WRAPPER_JAR"
  echo "Downloaded $WRAPPER_JAR"
fi

echo "Verifying jar..."
if unzip -t "$WRAPPER_JAR" >/dev/null 2>&1; then
  echo "Wrapper jar is a valid ZIP."
else
  echo "ERROR: gradle-wrapper.jar is not a valid jar/zip."
  exit 1
fi

echo ""
echo "Wrapper setup complete. You can now run:"
echo "  ./gradlew build"
