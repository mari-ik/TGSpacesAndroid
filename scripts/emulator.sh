#!/usr/bin/env bash
set -euo pipefail
project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
container_name=telegram-spaces-concept-emulator
image=telegram-spaces-android-toolchain
emulator_api=${SPACES_EMULATOR_API:-30}
case "$emulator_api" in
  30)
    guest_ram=1024
    container_memory=2560m
    emulator_binary=/workspace/.tools/emulator-35.6.11/emulator
    emulator_host_binary="$project_dir/.tools/emulator-35.6.11/emulator"
    ;;
  36)
    guest_ram=2560
    container_memory=4g
    emulator_binary=/sdk/emulator/emulator
    emulator_host_binary="$project_dir/.tools/android-sdk/emulator/emulator"
    ;;
  *) echo 'SPACES_EMULATOR_API: 30 или 36' >&2; exit 2 ;;
esac
avd_name="spaces-api$emulator_api"
avd_dir="$project_dir/.work/emulator-api$emulator_api"
system_image="system-images;android-$emulator_api;default;x86_64"
action=${1:-status}
shift || true

normalize_config() {
  python3 - "$avd_dir/avd/$avd_name.avd/config.ini" "$guest_ram" <<'PY'
from pathlib import Path
import sys

path = Path(sys.argv[1])
values = {}
for line in path.read_text().splitlines():
    if not line.strip() or line.lstrip().startswith(('#', ';')) or '=' not in line:
        continue
    key, value = line.split('=', 1)
    values[key.strip()] = value.strip()
values.update({
    'hw.lcd.width': '720', 'hw.lcd.height': '1544', 'hw.lcd.density': '280',
    'hw.ramSize': sys.argv[2], 'hw.cpu.ncore': '2', 'disk.dataPartition.size': '2G',
    'hw.keyboard': 'yes', 'hw.gpu.enabled': 'yes', 'hw.gpu.mode': 'swiftshader_indirect',
})
path.write_text(''.join(f'{key}={value}\n' for key, value in values.items()))
PY
}

case "$action" in
  setup)
    if docker container inspect "$container_name" >/dev/null 2>&1; then
      echo 'Сначала остановите эмулятор: scripts/emulator.sh stop' >&2
      exit 1
    fi
    if test "$emulator_api" = 30; then
      python3 "$project_dir/scripts/install-emulator.py"
      "$project_dir/scripts/container.sh" sdkmanager "$system_image"
    else
      "$project_dir/scripts/container.sh" sdkmanager 'emulator' "$system_image"
    fi
    mkdir -p "$avd_dir"
    docker run --rm --init \
      -v "$project_dir/.tools/android-sdk:/sdk" \
      -v "$avd_dir:/avd" \
      -e ANDROID_USER_HOME=/avd -e ANDROID_AVD_HOME=/avd/avd \
      "$image" bash -c '
        set -euo pipefail
        printf "no\n" | avdmanager create avd --force --name "$1" \
          --package "$2" --device pixel_7
      ' bash "$avd_name" "$system_image"
    normalize_config
    ;;
  start)
    test -c /dev/kvm || { echo 'Недоступно аппаратное ускорение /dev/kvm' >&2; exit 1; }
    if docker container inspect "$container_name" >/dev/null 2>&1; then
      echo 'Эмулятор уже создан; используйте status или stop.' >&2
      exit 1
    fi
    test -f "$avd_dir/avd/$avd_name.ini" || {
      echo "Сначала выполните SPACES_EMULATOR_API=$emulator_api scripts/emulator.sh setup" >&2
      exit 1
    }
    test -x "$emulator_host_binary" || {
      echo "Не найден выбранный движок эмулятора: $emulator_host_binary" >&2
      echo "Выполните SPACES_EMULATOR_API=$emulator_api scripts/emulator.sh setup" >&2
      exit 1
    }
    normalize_config
    rm -f -- "$avd_dir/avd/$avd_name.avd/multiinstance.lock" \
      "$avd_dir/avd/$avd_name.avd/hardware-qemu.ini.lock"
    docker run -d --init --name "$container_name" --network none \
      --label dev.enodia.spaces.role=emulator \
      --device /dev/kvm --cpus=2 --memory="$container_memory" --memory-swap="$container_memory" \
      --label "dev.enodia.spaces.emulator.api=$emulator_api" \
      -v "$project_dir:/workspace" \
      -v "$project_dir/.tools/android-sdk:/sdk" \
      -v "$avd_dir:/avd" \
      -e ANDROID_USER_HOME=/avd -e ANDROID_AVD_HOME=/avd/avd \
      "$image" bash -c '
        set -euo pipefail
        adb start-server
        exec "$1" -avd "$2" -port 5554 -accel on -no-window -no-audio \
          -no-snapshot -no-boot-anim -no-metrics -gpu swiftshader_indirect -memory "$3" -cores 2 \
          -feature -Vulkan -camera-back none -camera-front none \
          >> /avd/emulator.log 2>&1
      ' bash "$emulator_binary" "$avd_name" "$guest_ram"
    echo "API $emulator_api; лог: $avd_dir/emulator.log"
    ;;
  stop)
    if docker container inspect "$container_name" >/dev/null 2>&1; then
      docker stop --timeout 20 "$container_name"
      docker rm "$container_name"
    else
      echo 'Эмулятор остановлен.'
    fi
    ;;
  status)
    if docker container inspect "$container_name" >/dev/null 2>&1; then
      container_state=$(docker inspect --format '{{.State.Status}}' "$container_name")
      echo "$container_state"
      docker inspect --format 'API={{index .Config.Labels "dev.enodia.spaces.emulator.api"}} exit={{.State.ExitCode}} oom={{.State.OOMKilled}}' "$container_name"
      if test "$container_state" = running; then
        docker exec "$container_name" adb devices
        docker exec "$container_name" adb shell getprop sys.boot_completed
      fi
    else
      echo 'Эмулятор остановлен.'
    fi
    ;;
  adb)
    exec docker exec "$container_name" adb "$@"
    ;;
  *)
    echo 'Использование: scripts/emulator.sh setup|start|stop|status|adb [аргументы]' >&2
    exit 2
    ;;
esac
