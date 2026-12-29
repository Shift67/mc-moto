#!/usr/bin/env bash
# 同時跑幾個驗收情境，每個情境一個獨立的遊戲資料夾。用法：tools/run_test.sh ride park
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA17:-C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot}"
ROOT="$PWD"; RUN="${MOTO_RUN:-$TEMP/yoyo-moto-test}"
attrib -R "build/*" //S //D 2>/dev/null
./gradlew -q testmodClasses printTestArgs || exit 1
for s in "$@"; do
  d="$RUN/$s"; mkdir -p "$d"; [ -n "$KEEP" ] || rm -rf "$d/saves" "$d/screenshots" "$d"/result-*.txt
  printf 'pauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\nrenderDistance:%s\nsimulationDistance:8\nmaxFps:120\nlang:zh_tw\nsoundCategory_master:0.0\nguiScale:2\nenableVsync:false\nskipMultiplayerWarning:true\nfov:0.0\n' "${RD:-8}" > "$d/options.txt"
  ( cd "$d" && timeout "${LIMIT:-240}" "$JAVA_HOME/bin/java" "-Dmoto.scenario=$s" "@$(cygpath -m "$ROOT")/build/test-args.txt" > out.log 2>&1 ) &
done
wait
for s in "$@"; do echo "== $s"; cat "$RUN/$s/result-$s.txt" 2>/dev/null || tail -8 "$RUN/$s/out.log"
  grep -E "ERROR|Exception|moved wrongly|moved too quickly" "$RUN/$s/out.log" | grep -vE "realms|Realms|yggdrasil|Yggdrasil|authlib|profile|telemetry|401" | sort | uniq -c | head -${ERR:-12}; done
