#!/bin/bash
set -eu
cd "$(dirname "$0")"
K=${KIT:-../kit}
B="$K/android-15"
J="$K/android-35/android.jar"
S=${SIGN_DIR:-../.oneweather-signing}
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir "$out/classes" "$out/dex"
java -cp "$K/sm/*" org.jf.baksmali.Main d base.apk -o "$out/base"
python3 patch.py "$out/base"
java -jar "$K/ecj.jar" -8 -proc:none -cp "$J" -d "$out/classes" java/*.java stub/*.java
"$B/d8" --min-api 33 --lib "$J" --output "$out/dex" "$out"/classes/dev/oneweather/trial/*.class
java -cp "$K/sm/*" org.jf.baksmali.Main d "$out/dex/classes.dex" -o "$out/more"
cp "$out"/more/dev/oneweather/trial/{IconFit,Atmos,CloudTiles,Logs,Motion,Preset,Wind,Dashboard,Feed,Sky,Solar,Veil,Update,Engine,Reading,Header,Snapshot,Travel,Route,Plan,Restore,HomePulse,SamsungDb,Loc}*.smali "$out"/base/dev/oneweather/trial/
java -cp "$K/sm/*" org.jf.smali.Main a -a 33 "$out/base" -o "$out/classes.dex"
"$B/dexdump" -c "$out/classes.dex"
"$B/aapt" package -f -M AndroidManifest.xml -S res -I "$J" -F "$out/test.apk"
cp -r META-INF "$out/"
(cd "$out"; zip -q test.apk classes.dex META-INF/xposed/*)
"$B/zipalign" -f 4 "$out/test.apk" "$out/align.apk"
"$B/apksigner" sign --ks "$S/OneWeather.p12" --ks-pass file:"$S/password" --v4-signing-enabled false --out "$out/signed.apk" "$out/align.apk"
"$B/apksigner" verify --verbose --print-certs "$out/signed.apk" > "$out/report"
grep -Fqx "Signer #1 certificate SHA-256 digest: $(cat signer.sha256)" "$out/report"
cp "$out/signed.apk" OneWeather-v1.1.13.apk
