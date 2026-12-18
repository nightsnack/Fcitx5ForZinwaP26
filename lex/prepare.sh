set -eu
. ./env.sh
javac --release 11 -d lex lex/PinyinDictManager.java
java -cp "$d8jar" com.android.tools.r8.D8 --min-api 30 --lib "$sdk" --output lex lex/org/fcitx/fcitx5/android/data/pinyin/PinyinDictManager.class
d=$(adb shell mktemp -d /data/local/tmp/fclex.XXXXXX)
echo "$d">lex/workdir
apk=$(adb shell pm path --user 0 org.fcitx.fcitx5.android.p26 |sed 's/package://')
adb push lex/classes.dex "$d/convert.dex"
adb shell "cd $d && chmod 444 convert.dex && unzip -q $apk 'lib/*' 'assets/usr/share/libime/sc.dict'"
bash lex/convert.sh assets/usr/share/libime/sc.dict sc.txt decode
adb pull "$d/sc.txt" lex/sc.txt
