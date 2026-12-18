set -eu
. ./env.sh
export P26PASS=$(cat .pass)
mkdir -p test/classes
javac --release 11 -cp "$sdk:classes" -d test/classes test/*.java
jar cf test/test.jar -C test/classes .
java -cp "$d8jar" com.android.tools.r8.D8 --min-api 30 --lib "$sdk" --classpath app.jar --output test test/test.jar
aapt2 link -I "$sdk" --manifest test/AndroidManifest.xml -o test/raw.apk
(cd test;zip -q raw.apk classes.dex;zipalign -f 4 raw.apk aligned.apk;ln -sf ../private.p12 private.p12;java -cp "..:$sig" Sign)
adb install -r -t test/P26-Flying.apk
sleep 1
adb shell 'timeout 10 am instrument --user 0 -w org.fcitx.fcitx5.android.p26.check/org.fcitx.fcitx5.android.core.Runner'
adb shell 'logcat -d -s P26Check:I|tail -10'
