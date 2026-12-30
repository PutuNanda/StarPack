#!/bin/sh
# Ubuntu 24.04: sudo apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 default-jdk-headless
# Pakai: KEYSTORE=kunci.jks KS_PASS=passwordmu ./build.sh
set -e
: "${KS_PASS:?isi KS_PASS}"; KEYSTORE=${KEYSTORE:-kunci.jks}
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build; mkdir -p build/obj
[ -f "$KEYSTORE" ] || keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -keypass "$KS_PASS" -alias k -keyalg RSA -validity 10000 -dname CN=StarPack
javac --release 8 -nowarn -Xlint:-options -cp $J -d build/obj src/s/Main.java
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/obj
aapt package -f -0 arsc -M AndroidManifest.xml -S res -I $J -F build/u.apk
(cd build && aapt add u.apk classes.dex)
zipalign -f 4 build/u.apk build/al.apk
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --out build/StarPack.apk build/al.apk
echo "Jadi: build/StarPack.apk"
