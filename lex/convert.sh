set -eu
d=$(cat lex/workdir)
[[ "$d" =~ ^/data/local/tmp/fclex\.[A-Za-z0-9]+$ ]]
[[ "$1" =~ ^[a-zA-Z0-9./_-]+$ && "$2" =~ ^[a-zA-Z0-9._-]+$ ]]
[[ "$3" == encode || "$3" == decode ]]
apk=$(adb shell pm path --user 0 org.fcitx.fcitx5.android.p26|sed 's/package://')
adb shell "cd $d && LD_LIBRARY_PATH=$d/lib/arm64-v8a CLASSPATH=$d/convert.dex:$apk timeout 90 app_process /system/bin org.fcitx.fcitx5.android.data.pinyin.PinyinDictManager $d $1 $2 $3"
