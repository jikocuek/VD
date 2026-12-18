#!/bin/sh
# Minimal gradle wrapper bootstrap - users should run with Android Studio or install gradle
DIR="$(cd "$(dirname "$0")" && pwd)"
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
else
  echo "Gradle not found. Please open this project in Android Studio or install Gradle 8.9+"
  exit 1
fi
