#!/usr/bin/env bash
# 開真的遊戲跑驗收。用法：tools/run_test.sh ride,climb,park
# 前面加 HIDE=1 會把視窗縮到最小跑（會截圖的 ride、nitro、look 不要用）
# 測 Create：把它的 jar 放進「測試資料夾/情境名/mods」，再加 GRADLE_ARGS=-Ploader_version=0.16.9（Create 0.5.1-j 要 0.16.3 以上）
# 逗號隔開的情境在同一個遊戲裡依序跑。用空格隔開會同時開好幾個遊戲，很吃資源，平常不要用
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA17:-C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot}"
ROOT="$PWD"; RUN="${MOTO_RUN:-$TEMP/yoyo-moto-test}"
attrib -R "build/*" //S //D 2>/dev/null
./gradlew -q $GRADLE_ARGS testmodClasses printTestArgs || exit 1
for s in "$@"; do
  d="$RUN/$s"; mkdir -p "$d"; [ -n "$KEEP" ] || rm -rf "$d/saves" "$d/screenshots" "$d"/result-*.txt
  printf 'pauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\nrenderDistance:%s\nsimulationDistance:8\nmaxFps:120\nlang:zh_tw\nsoundCategory_master:0.0\nguiScale:2\nenableVsync:false\nskipMultiplayerWarning:true\nfov:0.0\n' "${RD:-8}" > "$d/options.txt"
  ( cd "$d" && timeout "${LIMIT:-900}" "$JAVA_HOME/bin/java" "-Dmoto.scenario=$s" "-Dmoto.hide=$HIDE" "@$(cygpath -m "$ROOT")/build/test-args.txt" > out.log 2>&1 ) &
done
wait
for s in "$@"; do echo "== $s"; cat "$RUN/$s/result-$s.txt" 2>/dev/null || tail -8 "$RUN/$s/out.log"
  grep -E "ERROR|Exception|moved wrongly|moved too quickly" "$RUN/$s/out.log" | grep -vE "realms|Realms|yggdrasil|Yggdrasil|authlib|profile|telemetry|401" | sort | uniq -c | head -${ERR:-12}; done
