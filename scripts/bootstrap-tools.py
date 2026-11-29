#!/usr/bin/env python3
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
SDK = Path('/sdk')


def main():
    parser = argparse.ArgumentParser(description='Install the locked Android SDK tools.')
    parser.add_argument('--demo-only', action='store_true', help='Skip NDK and CMake, which are used only by the client build.')
    args = parser.parse_args()
    lock = json.loads((ROOT / 'toolchain.lock.json').read_text())
    packages = [package for package in lock['packages']
                if not args.demo_only or not package.startswith(('ndk;', 'cmake;'))]
    sdkmanager = SDK / 'cmdline-tools/latest/bin/sdkmanager'
    if not sdkmanager.exists():
        info = lock['command_line_tools']
        archive = SDK / 'command-line-tools.zip'
        print('Загрузка зафиксированных инструментов Android.', flush=True)
        urllib.request.urlretrieve(info['url'], archive)
        digest = hashlib.sha256()
        with archive.open('rb') as source:
            for chunk in iter(lambda: source.read(1024 * 1024), b''):
                digest.update(chunk)
        if digest.hexdigest() != info['sha256']:
            raise RuntimeError('Контрольная сумма инструментов не совпала')
        staging = SDK / 'command-line-tools-unpack'
        with zipfile.ZipFile(archive) as contents:
            contents.extractall(staging)
        destination = sdkmanager.parents[1]
        destination.parent.mkdir(exist_ok=True)
        shutil.move(str(staging / 'cmdline-tools'), destination)
        for file in (destination / 'bin').iterdir():
            file.chmod(file.stat().st_mode | 0o111)
        shutil.rmtree(staging)
        archive.unlink()
    print('Подготовка лицензий и пакетов SDK из официального набора.', flush=True)
    subprocess.run([str(sdkmanager), '--sdk_root=' + str(SDK), '--licenses'],
                   input='y\n' * 100, text=True, check=True)
    subprocess.run([str(sdkmanager), '--sdk_root=' + str(SDK), *packages], check=True)
    print('Инструменты Android установлены.', flush=True)


if __name__ == '__main__':
    main()
