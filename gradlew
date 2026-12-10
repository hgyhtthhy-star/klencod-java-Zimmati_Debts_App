#!/usr/bin/env sh
# Lightweight Gradle bootstrapper for this project (Gradle 8.7).
set -eu
VERSION="8.7"
BASE_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/gradle-${VERSION}-bin/local-bootstrap"
GRADLE_HOME="$BASE_DIR/gradle-${VERSION}"
if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
  mkdir -p "$BASE_DIR"
  ZIP="$BASE_DIR/gradle-${VERSION}-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-${VERSION}-bin.zip" -o "$ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ZIP" "https://services.gradle.org/distributions/gradle-${VERSION}-bin.zip"
  else
    echo "Please install Gradle ${VERSION}, or install curl/wget to download it." >&2
    exit 1
  fi
  if command -v unzip >/dev/null 2>&1; then
    unzip -q -o "$ZIP" -d "$BASE_DIR"
  else
    echo "Please install unzip to extract Gradle." >&2
    exit 1
  fi
fi
exec "$GRADLE_HOME/bin/gradle" "$@"
