#!/bin/sh
# Builds build/first-post.apk. Needs only packages from Ubuntu/Debian:
#   apt-get install openjdk-21-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
# The signing key is read from $FIRSTPOST_KEYSTORE (password in $FIRSTPOST_KEYPASS). Without one, a new key is made in build/, and
# Android will not install that build over one signed with a different key.
set -eu
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/share/java/com.android.android-23.jar}
B=build/android
VERSION_CODE=${VERSION_CODE:-17}
VERSION_NAME=${VERSION_NAME:-1.16}
rm -rf $B && mkdir -p $B/classes
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp "$JAR:lib/*" -d $B/classes $(find core/src android/src -name '*.java')
# The original type files stay out of the app; the baked letters are in font.bin.
mkdir -p $B/assets/sounds
cp lib/LICENSES.txt $B/assets/physics-licenses.txt
cp assets/font.bin assets/font-license.txt assets/motion-license.txt assets/moves.txt assets/people.bin assets/clips.bin assets/stunts.bin assets/habit.bin $B/assets/
cp assets/sounds/* $B/assets/sounds/
aapt2 compile --dir android/res -o $B/res.zip
aapt2 link -o $B/base.apk -I "$JAR" --manifest android/AndroidManifest.xml -A $B/assets \
  --min-sdk-version 26 --target-sdk-version 34 --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" $B/res.zip
dalvik-exchange --dex --min-sdk-version=26 --output=$B/classes.dex $B/classes lib/*.jar
(cd $B && zip -q -j base.apk classes.dex)
mkdir -p build
zipalign -f 4 $B/base.apk $B/aligned.apk
KEY=${FIRSTPOST_KEYSTORE:-build/debug.keystore}
PASS=${FIRSTPOST_KEYPASS:-firstpost}
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass "$PASS" -keypass "$PASS" -alias key -keyalg RSA \
  -keysize 2048 -validity 20000 -dname "CN=First Post" -storetype PKCS12
apksigner sign --ks "$KEY" --ks-pass "pass:$PASS" --min-sdk-version 26 --out build/first-post.apk $B/aligned.apk
apksigner verify --min-sdk-version 26 build/first-post.apk
ls -l build/first-post.apk
