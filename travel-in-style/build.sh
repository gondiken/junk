#!/bin/sh
# Builds build/travel-in-style.apk. Needs only packages from Ubuntu/Debian:
#   apt-get install openjdk-21-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
# The signing key is read from $TRAVEL_KEYSTORE (password in $TRAVEL_KEYPASS). Without one, a new key is made in build/, and
# Android will not install that build over one signed with a different key.
set -eu
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/share/java/com.android.android-23.jar}
B=$(mktemp -d)
trap 'rm -rf "$B"' EXIT
VERSION_CODE=${VERSION_CODE:-5}
VERSION_NAME=${VERSION_NAME:-2.3}
mkdir -p $B/classes
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp "$JAR:lib/concentus-1.0.2.jar" -d $B/classes $(find core/src android/src -name '*.java')
mkdir -p $B/assets
cp assets/* $B/assets/
aapt2 compile --dir android/res -o $B/res.zip
aapt2 link -o $B/base.apk -I "$JAR" --manifest android/AndroidManifest.xml -A $B/assets \
  --min-sdk-version 23 --target-sdk-version 34 --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" $B/res.zip
dalvik-exchange --dex --min-sdk-version=23 --output=$B/classes.dex $B/classes lib/concentus-1.0.2.jar
(cd $B && zip -q -j base.apk classes.dex)
mkdir -p build
zipalign -f 4 $B/base.apk $B/aligned.apk
KEY=${TRAVEL_KEYSTORE:-build/debug.keystore}
PASS=${TRAVEL_KEYPASS:-seat-by-the-window}
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass "$PASS" -keypass "$PASS" -alias key -keyalg RSA \
  -keysize 2048 -validity 20000 -dname "CN=Travel in Style" -storetype PKCS12
apksigner sign --ks "$KEY" --ks-pass "pass:$PASS" --min-sdk-version 23 --out build/travel-in-style.apk $B/aligned.apk
apksigner verify --min-sdk-version 23 build/travel-in-style.apk
ls -l build/travel-in-style.apk
