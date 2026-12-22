#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-arm64}"
GRADLE_BIN="${GRADLE_BIN:-/opt/gradle/gradle-8.7/bin/gradle}"
"$GRADLE_BIN" :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
echo
echo "自动化预检通过。打包前请继续核对："
echo "  - docs/缺陷归档.md（本轮缺陷是否归档）"
echo "  - docs/发版前检查清单.md（功能回归、影响审计、真机验证）"
