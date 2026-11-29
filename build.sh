#!/bin/sh
# Сборка LongWrite без Gradle.
# Нужны: openjdk-21-jdk, aapt, apksigner, zipalign, dalvik-exchange и android.jar (API 34) в этой папке.
# Ключ подписи берётся из переменных окружения:
#   KEYSTORE=путь/к/файлу.keystore   KS_PASS=пароль
set -e
: "${KEYSTORE:?Укажите KEYSTORE}"; : "${KS_PASS:?Укажите KS_PASS}"
rm -rf out classes.dex app-unsigned.apk app-aligned.apk && mkdir out
javac -encoding UTF-8 --release 8 -Xlint:-options -cp android.jar -d out src/app/splitkb/MainActivity.java
/usr/lib/android-sdk/build-tools/debian/dx --dex --min-sdk-version=29 --output=classes.dex out
aapt package -f -M AndroidManifest.xml -S res -I android.jar -F app-unsigned.apk
aapt add app-unsigned.apk classes.dex
zipalign -f -p 4 app-unsigned.apk app-aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --out LongWrite.apk app-aligned.apk
echo "Готово: LongWrite.apk"
