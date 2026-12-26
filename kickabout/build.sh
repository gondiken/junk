#!/bin/sh
# Builds kickabout.apk without Gradle or the full Android SDK.
# Needs (Ubuntu/Debian): default-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
# KEYSTORE may point at the signing key; one is created on first use. Keep it: Android only installs
# an update over the old version when both are signed with the same key.
set -e
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KEYSTORE=${KEYSTORE:-$HOME/.kickabout.keystore}
OUT=build
rm -rf $OUT; mkdir -p $OUT/classes $OUT/dex
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d $OUT/classes $(find core/src android/src -name '*.java') 2>&1 | grep -v -e warning -e Picked -e '^Note' || true
test -f $OUT/classes/kickabout/android/MainActivity.class
dalvik-exchange --dex --min-sdk-version=26 --output=$OUT/dex/classes.dex $OUT/classes
aapt package -f -M android/AndroidManifest.xml -S android/res -A assets -I "$JAR" -0 wav -0 arsc -F $OUT/raw.apk
(cd $OUT/dex && aapt add ../raw.apk classes.dex >/dev/null)
zipalign -f -p 4 $OUT/raw.apk $OUT/aligned.apk
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -storepass kickabout -keypass kickabout -alias game -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Kickabout"
fi
apksigner sign --ks "$KEYSTORE" --ks-pass pass:kickabout --key-pass pass:kickabout --out $OUT/kickabout.apk $OUT/aligned.apk
apksigner verify $OUT/kickabout.apk
ls -l $OUT/kickabout.apk
