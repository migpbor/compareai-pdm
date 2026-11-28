#!/usr/bin/env bash
# Instala JDK 21 e Android SDK no diretório do usuário, sem sudo.
# Idempotente: o que já existe não é baixado de novo.
set -euo pipefail

JDK_DIR="${JDK_DIR:-$HOME/.local/jdk-21}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
CMDLINE_ZIP="commandlinetools-linux-16111833_latest.zip"
JDK_URL="https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

if [ ! -x "$JDK_DIR/bin/java" ]; then
  echo ">> baixando JDK 21"
  curl -fL "$JDK_URL" -o "$TMP/jdk.tar.gz"
  mkdir -p "$JDK_DIR"
  tar -xzf "$TMP/jdk.tar.gz" -C "$JDK_DIR" --strip-components=1
fi
export JAVA_HOME="$JDK_DIR"
export PATH="$JAVA_HOME/bin:$PATH"

if [ ! -x "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo ">> baixando Android cmdline-tools"
  curl -fL "https://dl.google.com/android/repository/$CMDLINE_ZIP" -o "$TMP/cmd.zip"
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  python3 -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" "$TMP/cmd.zip" "$TMP/cmd"
  rm -rf "$ANDROID_HOME/cmdline-tools/latest"
  mv "$TMP/cmd/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  chmod +x "$ANDROID_HOME/cmdline-tools/latest/bin/"*
fi
SDKM="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"

echo ">> aceitando licenças e instalando pacotes"
yes | "$SDKM" --sdk_root="$ANDROID_HOME" --licenses >/dev/null || true
"$SDKM" --sdk_root="$ANDROID_HOME" --install \
  "platform-tools" \
  "platforms;android-37.1" \
  "build-tools;36.0.0" \
  "emulator" \
  "system-images;android-36;google_apis;x86_64"

if [ "${SKIP_AVD:-0}" != "1" ] && ! "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" list avd 2>/dev/null | grep -q "Name: pdm"; then
  echo ">> criando AVD pdm"
  echo "no" | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd \
    -n pdm -k "system-images;android-36;google_apis;x86_64" -d pixel_7
fi

cat <<EOF

Pronto. Adicione ao seu shell (ou use scripts/env.sh):
  export JAVA_HOME=$JDK_DIR
  export ANDROID_HOME=$ANDROID_HOME
  export PATH=\$JAVA_HOME/bin:\$ANDROID_HOME/platform-tools:\$ANDROID_HOME/emulator:\$PATH
EOF
