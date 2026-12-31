#!/usr/bin/env bash
# Rebuilds the sandbox build toolchains under /tmp after the sandbox is recycled:
#   JDK 21 at /tmp/jdk21, the Android SDK at /tmp/android-sdk, Go at /tmp/go.
# Nothing here is part of the repository; local.properties is written for this machine only.
set -euo pipefail

mkdir -p /tmp/toolchain-downloads
cd /tmp/toolchain-downloads

if [ ! -x /tmp/jdk21/bin/java ]; then
  echo "[toolchain] JDK 21"
  curl -sSL --retry 3 -o jdk.tar.gz \
    "https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse"
  rm -rf /tmp/jdk21 /tmp/jdk-extract && mkdir -p /tmp/jdk-extract
  tar -xzf jdk.tar.gz -C /tmp/jdk-extract
  mv /tmp/jdk-extract/* /tmp/jdk21
fi

if [ ! -x /tmp/android-sdk/cmdline-tools/latest/bin/sdkmanager ]; then
  echo "[toolchain] Android command line tools"
  curl -sSL --retry 3 -o cmdline-tools.zip \
    "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
  rm -rf /tmp/android-sdk/cmdline-tools /tmp/cmdline-extract && mkdir -p /tmp/cmdline-extract
  unzip -q cmdline-tools.zip -d /tmp/cmdline-extract
  mkdir -p /tmp/android-sdk/cmdline-tools
  mv /tmp/cmdline-extract/cmdline-tools /tmp/android-sdk/cmdline-tools/latest
fi

export JAVA_HOME=/tmp/jdk21
export PATH="/tmp/jdk21/bin:$PATH"
yes | /tmp/android-sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/tmp/android-sdk --licenses >/dev/null 2>&1 || true
/tmp/android-sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/tmp/android-sdk \
  "platform-tools" "build-tools;37.0.0" "platforms;android-37.1" >/dev/null

GO_VERSION="${GO_VERSION:-1.22.12}"
if [ ! -x /tmp/go/bin/go ]; then
  echo "[toolchain] Go $GO_VERSION"
  curl -sSL --retry 3 -o go.tar.gz "https://go.dev/dl/go${GO_VERSION}.linux-amd64.tar.gz"
  rm -rf /tmp/go && tar -xzf go.tar.gz -C /tmp
fi

echo "[toolchain] ready: $(/tmp/jdk21/bin/java -version 2>&1 | head -1), $(/tmp/go/bin/go version)"
