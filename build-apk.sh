#!/usr/bin/env bash
# Compila SongRoute in un APK installabile, senza Gradle.
# Richiede in ~/workspace/tools/android-build: jdk.tar.gz e cmdtools.zip
# (scaricati una volta da Adoptium e Google). Lo script prepara tutto il resto.
set -euo pipefail
APP_DIR="$(cd "$(dirname "$0")" && pwd)"
TOOLS="$HOME/workspace/tools/android-build"
JDK="$TOOLS/jdk"
SDK="$TOOLS/sdk"
BUILD="$APP_DIR/build"
VERSION="0.31.12"
mkdir -p "$BUILD" "$APP_DIR/dist"

if [ ! -x "$JDK/bin/java" ]; then
  echo "Estraggo il JDK…"
  mkdir -p "$TOOLS/jdk-extract"
  tar xzf "$TOOLS/jdk.tar.gz" -C "$TOOLS/jdk-extract"
  mv "$TOOLS"/jdk-extract/jdk-* "$JDK"
  rmdir "$TOOLS/jdk-extract"
fi
export JAVA_HOME="$JDK"
export PATH="$JDK/bin:$PATH"

if [ ! -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "Estraggo gli Android command-line tools…"
  mkdir -p "$SDK/cmdline-tools"
  python3 -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" \
    "$TOOLS/cmdtools.zip" "$SDK/cmdline-tools/tmp"
  mv "$SDK/cmdline-tools/tmp/cmdline-tools" "$SDK/cmdline-tools/latest"
  rmdir "$SDK/cmdline-tools/tmp"
fi
chmod +x "$SDK/cmdline-tools/latest/bin/"* 2>/dev/null || true
SDKMANAGER="$SDK/cmdline-tools/latest/bin/sdkmanager"
if [ ! -f "$SDK/platforms/android-34/android.jar" ]; then
  # download diretto dei pacchetti ufficiali Google (sdkmanager non passa
  # dai proxy con autenticazione)
  echo "Scarico piattaforma Android 34 e build-tools (una volta sola)…"
  cd "$TOOLS"
  [ -f platform-34.zip ] || curl -sL -o platform-34.zip \
    https://dl.google.com/android/repository/platform-34-ext7_r03.zip
  [ -f build-tools-34.zip ] || curl -sL -o build-tools-34.zip \
    https://dl.google.com/android/repository/build-tools_r34-linux.zip
  mkdir -p "$SDK/platforms" "$SDK/build-tools"
  python3 -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" \
    "$TOOLS/platform-34.zip" "$SDK/platforms"
  python3 -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" \
    "$TOOLS/build-tools-34.zip" "$SDK/build-tools/tmp"
  mv "$SDK/build-tools/tmp"/android-* "$SDK/build-tools/34.0.0"
  rmdir "$SDK/build-tools/tmp"
  chmod +x "$SDK/build-tools/34.0.0/"* 2>/dev/null || true
  cd "$APP_DIR"
fi
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"

# Client ID da .env.local (mai su GitHub): genera config.js locale
SPOTIFY_CLIENT_ID=""
if [ -f "$APP_DIR/.env.local" ]; then
  SPOTIFY_CLIENT_ID="$(grep -E '^SPOTIFY_CLIENT_ID=' "$APP_DIR/.env.local" | cut -d= -f2- | tr -d ' \r')"
fi
printf 'window.SONGROUTE_CONFIG={spotifyClientId:"%s"};\n' "$SPOTIFY_CLIENT_ID" > "$APP_DIR/android/assets/config.js"
echo "Compilo risorse e manifesto…"
rm -rf "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/classes" "$BUILD/dex"
"$BT/aapt2" compile --dir "$APP_DIR/android/res" -o "$BUILD/res.zip"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP_DIR/android/AndroidManifest.xml" \
  -A "$APP_DIR/android/assets" \
  "$BUILD/res.zip"

echo "Compilo il codice Java…"
mkdir -p "$APP_DIR/android/libs"
[ -f "$APP_DIR/android/libs/spotify-app-remote.aar" ] || curl -sL -o "$APP_DIR/android/libs/spotify-app-remote.aar" \
  "https://github.com/spotify/android-sdk/releases/download/v0.8.0-appremote_v2.1.0-auth/spotify-app-remote-release-0.8.0.aar"
[ -f "$APP_DIR/android/libs/gson.jar" ] || curl -sL -o "$APP_DIR/android/libs/gson.jar" \
  "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar"
mkdir -p "$BUILD/libs"
cd "$BUILD/libs"
unzip -oq "$APP_DIR/android/libs/spotify-app-remote.aar" classes.jar
mv classes.jar spotify-app-remote.jar
cd "$APP_DIR"
"$JDK/bin/javac" -source 8 -target 8 -encoding UTF-8 \
  -cp "$ANDROID_JAR:$BUILD/libs/spotify-app-remote.jar:$APP_DIR/android/libs/gson.jar" \
  -d "$BUILD/classes" \
  "$APP_DIR"/android/src/it/gabriele/aquattrocanzoni/*.java 2>&1 | grep -v "bootstrap class path" || true

echo "Creo il dex…"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD/dex" \
  "$BUILD"/classes/it/gabriele/aquattrocanzoni/*.class \
  "$BUILD/libs/spotify-app-remote.jar" "$APP_DIR/android/libs/gson.jar"
python3 - "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex" <<'PY'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, "a", zipfile.ZIP_DEFLATED) as z:
    z.write(dex, "classes.dex")
print("classes.dex aggiunto")
PY

if [ ! -f "$TOOLS/debug.keystore" ]; then
  "$JDK/bin/keytool" -genkeypair -keystore "$TOOLS/debug.keystore" \
    -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=A Quattro Canzoni,O=Gabriele,C=IT" >/dev/null 2>&1
fi

echo "Allineo e firmo l'APK…"
"$BT/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
OUT="$APP_DIR/dist/SongRoute-$VERSION.apk"
"$BT/apksigner" sign --ks "$TOOLS/debug.keystore" \
  --ks-pass pass:android --key-pass pass:android \
  --out "$OUT" "$BUILD/aligned.apk"
"$BT/apksigner" verify "$OUT"
"$BT/aapt2" dump badging "$OUT" | head -5
ls -lh "$OUT"
echo "APK pronto: $OUT"
