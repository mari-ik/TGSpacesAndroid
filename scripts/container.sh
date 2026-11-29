#!/usr/bin/env bash
set -euo pipefail
project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cache_name=${SPACES_GRADLE_CACHE:-gradle-cache}
case "$cache_name" in *[!a-zA-Z0-9_-]*|'') echo 'Недопустимое имя кэша сборки' >&2; exit 2 ;; esac
mkdir -p "$project_dir/.tools/android-sdk" "$project_dir/.work/$cache_name" "$project_dir/.work/android-user"
toolchain_cpus=$(docker info --format '{{.NCPU}}')
if (( toolchain_cpus > 3 )); then toolchain_cpus=3; fi
exec docker run --rm --init --cpus="$toolchain_cpus" --memory=3g --memory-swap=3g \
  --label dev.enodia.spaces.role=toolchain \
  -v "$project_dir:/workspace" \
  -v "$project_dir/.tools/android-sdk:/sdk" \
  -v "$project_dir/.work/$cache_name:/gradle-cache" \
  -v "$project_dir/.work/android-user:/android-user" \
  -e ANDROID_USER_HOME=/android-user \
  -w /workspace \
  telegram-spaces-android-toolchain "$@"
