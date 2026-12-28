#!/bin/bash
# Builds and signs kahraba-widget.apk without Gradle.
# Needs (Ubuntu/Debian): apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java default-jdk-headless
#
# Signing: put your keystore and its password in signing.properties (never commit it):
#   KEYSTORE=key.jks
#   KEY_PASSWORD=...
# Without that file a throwaway key is made. An APK signed with another key does not install over an existing one.
set -e
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf build; mkdir -p build/gen build/classes
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -A assets -I "$JAR" -0 arsc -F build/raw.apk
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$JAR" -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
(cd build && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 build/raw.apk build/aligned.apk
if [ ! -f signing.properties ]; then
  P=$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9')
  keytool -genkeypair -keystore key.jks -storepass "$P" -keypass "$P" -alias app -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Kahraba Widget"
  printf 'KEYSTORE=key.jks\nKEY_PASSWORD=%s\n' "$P" > signing.properties; chmod 600 signing.properties
fi
. ./signing.properties; export KEY_PASSWORD
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEY_PASSWORD --min-sdk-version 26 --out kahraba-widget.apk build/aligned.apk
apksigner verify --min-sdk-version 26 kahraba-widget.apk && echo "Built kahraba-widget.apk"
