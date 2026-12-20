#!/usr/bin/env bash
# Fast local type-check against the compile classpath (same deps as Jujutsu Craft: NeoForge 21.1.268, GeckoLib 4.9.6, Epic Fight).
# Usage: bash tools/jc.sh   (no output = clean)
set -euo pipefail
cd "$(dirname "$0")/.."
CP_DIR=${SP_CP_DIR:-/tmp/jjk-classpath}
if [ ! -f "$CP_DIR/cp.txt" ]; then
  rm -rf "$CP_DIR" && git clone -q --depth 1 --branch classpath "${SP_CP_REPO:-https://github.com/TylerMessick/jjk-craft}" "$CP_DIR"
  for p in "$CP_DIR"/jars/*.part-aa; do [ -e "$p" ] || continue; b=${p%.part-aa}; cat "$b".part-* > "$b" && rm "$b".part-*; done
fi
CP=$(sed "s#^#$CP_DIR/#" "$CP_DIR/cp.txt" | paste -sd:)
OUT=${JC_OUT:-$(mktemp -d /tmp/jc.XXXXXX)}
find src/main/java -name "*.java" -not -path "*/compat/jei/*" > "$OUT/sources.txt"
javac -Xmaxerrs ${MAXERR:-300} -proc:none -nowarn -d "$OUT/classes" -cp "$CP" @"$OUT/sources.txt" 2>&1 | grep -v '^Note:' | grep -v 'JAVA_TOOL_OPTIONS' || true
[ -z "${JC_OUT:-}" ] && rm -rf "$OUT"
