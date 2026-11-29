#!/usr/bin/env python3
"""Install the pinned Linux emulator beside the SDK without changing its emulator."""

import fcntl
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import posixpath
import re
import shutil
import stat
import tempfile
import urllib.request
import zipfile


ROOT = Path(__file__).resolve().parents[1]


def sha256(path):
    digest = hashlib.sha256()
    with path.open('rb') as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b''):
            digest.update(chunk)
    return digest.hexdigest()


def validate_installation(directory, revision):
    binary = directory / 'emulator'
    properties = directory / 'source.properties'
    if not binary.is_file() or not os.access(binary, os.X_OK) or not properties.is_file():
        raise RuntimeError('Неполная установка эмулятора: ' + str(directory))
    match = re.search(r'^Pkg\.Revision\s*=\s*(\S+)\s*$', properties.read_text(), re.MULTILINE)
    if match is None or match.group(1) != revision:
        raise RuntimeError('Версия эмулятора отличается от зафиксированной')


def extract_archive(archive, staging):
    links = []
    with zipfile.ZipFile(archive) as contents:
        for entry in contents.infolist():
            relative = PurePosixPath(entry.filename)
            if relative.is_absolute() or '..' in relative.parts or not relative.parts or relative.parts[0] != 'emulator':
                raise RuntimeError('Недопустимый путь в архиве эмулятора')
            target = staging.joinpath(*relative.parts)
            mode = entry.external_attr >> 16
            if entry.is_dir():
                target.mkdir(parents=True, exist_ok=True)
                continue
            target.parent.mkdir(parents=True, exist_ok=True)
            if stat.S_ISLNK(mode):
                link = contents.read(entry).decode('utf-8')
                resolved = PurePosixPath(posixpath.normpath(str(relative.parent / link)))
                if PurePosixPath(link).is_absolute() or not resolved.parts or resolved.parts[0] != 'emulator' or '..' in resolved.parts:
                    raise RuntimeError('Ссылка в архиве выходит за каталог эмулятора')
                links.append((target, link))
                continue
            with contents.open(entry) as source, target.open('xb') as destination:
                shutil.copyfileobj(source, destination, length=1024 * 1024)
            target.chmod(stat.S_IMODE(mode) & 0o777 if mode else 0o644)
    for target, link in links:
        target.symlink_to(link)


def main():
    emulator = json.loads((ROOT / 'toolchain.lock.json').read_text())['emulator']
    archive_info = emulator['archive']
    revision = emulator['revision']
    destination = ROOT / archive_info['install_directory']
    if destination != ROOT / '.tools' / ('emulator-' + revision):
        raise RuntimeError('Установка разрешена только в отдельный каталог .tools/emulator-VERSION')
    destination.parent.mkdir(parents=True, exist_ok=True)
    with (destination.parent / '.emulator-install.lock').open('a') as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        if destination.exists():
            validate_installation(destination, revision)
            print('Зафиксированный эмулятор уже установлен:', destination)
            return
        downloads = destination.parent / 'downloads'
        downloads.mkdir(exist_ok=True)
        archive = downloads / archive_info['filename']
        if not archive.exists():
            partial = archive.with_suffix(archive.suffix + '.part')
            print('Загрузка Android Emulator ' + revision + ' из официального архива.', flush=True)
            try:
                with urllib.request.urlopen(archive_info['url'], timeout=60) as response, partial.open('wb') as output:
                    shutil.copyfileobj(response, output, length=1024 * 1024)
                if partial.stat().st_size != archive_info['size_bytes'] or sha256(partial) != archive_info['sha256']:
                    raise RuntimeError('Размер или SHA-256 архива эмулятора не совпадает')
                partial.replace(archive)
            finally:
                partial.unlink(missing_ok=True)
        if archive.stat().st_size != archive_info['size_bytes'] or sha256(archive) != archive_info['sha256']:
            raise RuntimeError('Контрольная сумма сохранённого архива не совпадает: ' + str(archive))
        with tempfile.TemporaryDirectory(prefix='.emulator-unpack-', dir=destination.parent) as temporary:
            staging = Path(temporary)
            extract_archive(archive, staging)
            validate_installation(staging / 'emulator', revision)
            (staging / 'emulator').rename(destination)
        print('Android Emulator ' + revision + ' установлен:', destination)
        print('SHA-256 архива:', archive_info['sha256'])


if __name__ == '__main__':
    main()
