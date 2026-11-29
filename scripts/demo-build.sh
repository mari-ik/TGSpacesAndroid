#!/usr/bin/env bash
set -euo pipefail
project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
export SPACES_GRADLE_CACHE=${SPACES_GRADLE_CACHE:-gradle-demo-cache}
exec "$project_dir/scripts/container.sh" bash -c '
  set -euo pipefail
  cd /workspace
  ./gradlew :concept-demo:assembleDebug --no-daemon --no-parallel --max-workers=1 "$@"
  exec python3 scripts/verify-demo-apk.py \
    --aapt2 /sdk/build-tools/36.0.0/aapt2 \
    concept-demo/build/outputs/apk/debug/concept-demo-debug.apk
' bash "$@"
