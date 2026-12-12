#!/bin/sh
# Сборка LongWrite без Gradle.
# Нужны: openjdk-21-jdk, aapt, apksigner, zipalign, dalvik-exchange и android.jar (API 34) в этой папке.
# Ключ подписи берётся из переменных окружения:
#   KEYSTORE=путь/к/файлу.keystore   KS_PASS=пароль
# TARGET_SIZE (по умолчанию 81920 байт = ровно 80 КиБ) подгоняет итоговый размер APK в байтах
# (пустым комментарием в ZIP, см. pad_apk.py). TARGET_SIZE=0 отключает подгонку.
set -e
: "${KEYSTORE:?Укажите KEYSTORE}"; : "${KS_PASS:?Укажите KS_PASS}"
TARGET_SIZE=${TARGET_SIZE:-81920}
rm -rf out classes.dex app-unsigned.apk app-aligned.apk app-padded.apk probe.apk && mkdir out
javac -encoding UTF-8 --release 8 -Xlint:-options -cp android.jar -d out src/app/splitkb/MainActivity.java
/usr/lib/android-sdk/build-tools/debian/dx --dex --min-sdk-version=29 --output=classes.dex out
aapt package -f -M AndroidManifest.xml -S res -I android.jar -F app-unsigned.apk
aapt add app-unsigned.apk classes.dex
zipalign -f -p 4 app-unsigned.apk app-aligned.apk
sign() { apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --out "$2" "$1"; }
if [ "$TARGET_SIZE" -gt 0 ]; then
  sign app-aligned.apk probe.apk
  SIZE=$(wc -c < probe.apk)
  PAD=$((TARGET_SIZE - SIZE))
  if [ "$PAD" -ge 0 ] && [ "$PAD" -lt 60000 ]; then
    python3 pad_apk.py app-aligned.apk app-padded.apk "$PAD"
    sign app-padded.apk LongWrite.apk
  else
    echo "Предупреждение: до $TARGET_SIZE байт добавить нельзя (сейчас $SIZE). Файл остаётся без подгонки."
    cp probe.apk LongWrite.apk
  fi
  rm -f probe.apk app-padded.apk
else
  sign app-aligned.apk LongWrite.apk
fi
echo "Готово: LongWrite.apk ($(wc -c < LongWrite.apk) байт)"
