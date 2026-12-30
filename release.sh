#!/bin/bash
# Publishes the version in VERSION on GitHub, where the app finds it. Usage: ./release.sh "الجديد بالعربي" "What is new"
set -euo pipefail
cd "$(dirname "$0")"; AR="${1:?say what is new in Arabic}"; EN="${2:?say what is new in English}"; read -r CODE NAME < VERSION
[ -z "$(git status --porcelain)" ] || { echo "Commit first"; exit 1; }
./build.sh
mkdir -p dist
python3 - "$CODE" "$NAME" "$AR" "$EN" <<'PY' > dist/app.json
import json, sys
code, name, ar, en = sys.argv[1:]
print(json.dumps({"versionCode": int(code), "versionName": name, "ar": ar, "en": en}, ensure_ascii=False, indent=2))
PY
git push origin HEAD
gh release create "v$NAME" CarHome.apk dist/app.json --title "Car Home $NAME" --notes "$AR

$EN" --latest
