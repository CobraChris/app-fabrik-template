#!/usr/bin/env bash
# CI-only test sender, pure Java. Uses installed Android SDK tools, no Maven dependencies.
set -euo pipefail
fixture="$(cd "$(dirname "$0")" && pwd)"
out="$fixture/build/sdk-fixture"
mkdir -p "$out/classes" "$out/dex"
android="$ANDROID_HOME/platforms/android-35/android.jar"
tools="$ANDROID_HOME/build-tools/35.0.0"
test -s "$android"
test -x "$tools/aapt2"
test -x "$tools/d8"
test -x "$tools/apksigner"
mapfile -t sources < <(find "$fixture/src/main/java" -name '*.java' -type f | sort)
javac -source 8 -target 8 -bootclasspath "$android" -d "$out/classes" "${sources[@]}"
mapfile -t classes < <(find "$out/classes" -name '*.class' -type f | sort)
"$tools/d8" --min-api 30 --lib "$android" --output "$out/dex" "${classes[@]}"
"$tools/aapt2" link -I "$android" --manifest "$fixture/src/main/AndroidManifest.xml" --min-sdk-version 30 --target-sdk-version 35 --version-code 1 --version-name 1 -o "$out/unsigned.apk"
zip -j "$out/unsigned.apk" "$out/dex/classes.dex"
"$tools/zipalign" -f 4 "$out/unsigned.apk" "$out/aligned.apk"
# Ephemeral CI fixture key only; never use the production keystore.
keytool -genkeypair -keystore "$out/fixture.p12" -storetype PKCS12 -storepass android -keypass android -alias fixture -keyalg RSA -keysize 2048 -validity 30 -dname "CN=Synthetic test only" -noprompt
"$tools/apksigner" sign --ks "$out/fixture.p12" --ks-pass pass:android --key-pass pass:android --ks-key-alias fixture --out "$out/fixture.apk" "$out/aligned.apk"
"$tools/apksigner" verify "$out/fixture.apk"
