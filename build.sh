set -eu
. ./env.sh
umask 077
for a in deps/*.aar; do unzip -p "$a" classes.jar > "${a%.aar}.jar"; done
shasum -a 256 -c release/inputs.sha256
if [ ! -e private.p12 ];then
openssl rand -hex 24 >.pass
export P26PASS=$(cat .pass)
keytool -genkeypair -alias p26 -keystore private.p12 -storetype PKCS12 -storepass:env P26PASS -keyalg RSA -keysize 3072 -validity 9000 -dname CN=P26IME
fi
export P26PASS=$(cat .pass)
mkdir -p classes dex
javac -cp "$sig" Sign.java
javac -encoding UTF-8 --release 11 -cp "$sdk:deps/*" -d classes src/*.java
jar cf app.jar -C classes .
java -cp "$d8jar" com.android.tools.r8.D8 --min-api 30 --lib "$sdk" --output dex app.jar deps/*.jar
aapt2 compile --dir res -o res.zip
aapt2 link -I "$sdk" --manifest AndroidManifest.xml -o raw.apk res.zip
python3 - <<'PY'
import zipfile
with zipfile.ZipFile('raw.apk','a',8) as z,zipfile.ZipFile('upstream.apk') as s:
 z.write('publicphrase','assets/customphrase')
 z.write('native/libp26touch.so','lib/arm64-v8a/libp26touch.so')
 z.write('fcitx5-android-0.1.3/LICENSE','assets/fcitx-LICENSE')
 z.write('deps/LICENSE','assets/Shizuku-LICENSE')
 z.write("lex/p26.dict","assets/p26.dict")
 z.write("lex/LICENSE","assets/rime-ice-LICENSE")
 z.write('dex/classes.dex','classes.dex')
 for f in s.namelist():
  if f.startswith(('lib/arm64-v8a/','assets/usr/')): z.writestr(f,s.read(f))
PY
zipalign -f -P 16 4 raw.apk aligned.apk
java -cp ".:$sig" Sign
