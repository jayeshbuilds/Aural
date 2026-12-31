#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="${TOOLS:-../android-15}:$PATH"
sdk=${ANDROID_JAR:-../android-35/android.jar}
mkdir -p build/classes
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$sdk" --manifest AndroidManifest.xml --java build -A assets -o build/base.apk build/res.zip
javac --release 11 -classpath "$sdk" -d build/classes src/*.java build/app/aural/buds/R.java
d8 --lib "$sdk" --min-api 31 --output build build/classes/app/aural/buds/*.class
(cd build && zip -q base.apk classes.dex)
zipalign -f 4 build/base.apk build/aligned.apk
if [ ! -f build/test.jks ]; then keytool -genkeypair -alias aural -keyalg RSA -validity 10000 -keystore build/test.jks -storepass android -keypass android -dname CN=Aural; fi
apksigner sign --ks build/test.jks --ks-pass pass:android --out Aural.apk build/aligned.apk
apksigner verify --verbose Aural.apk
