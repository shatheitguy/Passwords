#!/bin/bash
: "${ANDROID_HOME:?set it to the Android SDK}"; set -e; cd "$(dirname "$0")"; B=$(ls -d $ANDROID_HOME/build-tools/* | tail -1); P=$ANDROID_HOME/platforms/$(ls $ANDROID_HOME/platforms | tail -1)/android.jar
rm -rf out; mkdir -p out/c; javac --release 11 -cp $P -d out/c src/test/form/*.java 2>&1 | grep -v warning || true
$B/d8 --min-api 26 --lib $P --output out $(find out/c -name '*.class')
$B/aapt2 link -o out/a.apk -I $P --manifest AndroidManifest.xml; (cd out && zip -qj a.apk classes.dex); $B/zipalign -f 4 out/a.apk out/form.apk
[ -f k.jks ] || keytool -genkeypair -keystore k.jks -storepass testing -alias t -keyalg RSA -dname CN=Test -validity 30 2>/dev/null
$B/apksigner sign --ks k.jks --ks-pass pass:testing out/form.apk; ls -la out/form.apk
