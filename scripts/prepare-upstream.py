#!/usr/bin/env python3
import argparse
from contextlib import contextmanager
from copy import deepcopy
from dataclasses import dataclass
import errno
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import tempfile
import time

if os.name == 'nt':
    import msvcrt
else:
    import fcntl
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[1]
CHECKOUT = ROOT / '.work/Telegram-Android'


def git(*args, capture=False, checkout=CHECKOUT):
    options = ['-c', 'core.longpaths=true', '-c', 'core.autocrlf=false'] if os.name == 'nt' else []
    return subprocess.run(['git', *options, '-C', str(checkout), *args], check=True,
                          text=True, stdout=subprocess.PIPE if capture else None)


@contextmanager
def upstream_lock(root=ROOT, checkout=None):
    directory = checkout.parent if checkout is not None else root / '.work'
    directory.mkdir(parents=True, exist_ok=True)
    with (directory / 'upstream.lock').open('a+b') as handle:
        if os.name == 'nt':
            handle.seek(0)
            announced = False
            while True:
                try:
                    msvcrt.locking(handle.fileno(), msvcrt.LK_NBLCK, 1)
                    break
                except OSError as error:
                    if error.errno not in (errno.EACCES, errno.EAGAIN):
                        raise
                    if not announced:
                        print('Ожидание другой подготовки или сборки официальной основы.', flush=True)
                        announced = True
                    time.sleep(0.25)
            try:
                yield handle
            finally:
                msvcrt.locking(handle.fileno(), msvcrt.LK_UNLCK, 1)
        else:
            try:
                fcntl.flock(handle.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
            except BlockingIOError:
                print('Ожидание другой подготовки или сборки официальной основы.', flush=True)
                fcntl.flock(handle.fileno(), fcntl.LOCK_EX)
            try:
                yield handle
            finally:
                fcntl.flock(handle.fileno(), fcntl.LOCK_UN)


def verify_pinned(checkout=CHECKOUT, root=ROOT):
    lock = json.loads((root / 'upstream.lock.json').read_text())
    if not (checkout / '.git').exists():
        raise RuntimeError('Официальная основа ещё не подготовлена. Запустите prepare-upstream.py.')
    if git('rev-parse', 'HEAD', capture=True, checkout=checkout).stdout.strip() != lock['commit']:
        raise RuntimeError('Версия рабочей основы отличается от upstream.lock.json')


def verify_baseline(checkout=CHECKOUT, root=ROOT):
    verify_pinned(checkout, root)
    status = git('status', '--porcelain=v1', '--untracked-files=all', '--ignore-submodules=none',
                 capture=True, checkout=checkout).stdout
    if status.strip():
        raise RuntimeError('Базовая сборка требует чистую официальную основу. '
                           'Изменения сохраняются; для клиентских подключений используйте integration-build.sh.')
    submodules = git('submodule', 'status', '--recursive', capture=True, checkout=checkout).stdout
    if any(line and line[0] not in (' ', '-') for line in submodules.splitlines()):
        raise RuntimeError('Подмодули не соответствуют зафиксированной основе. '
                           'Проверьте их перед базовой сборкой.')
    nested_status = git('submodule', 'foreach', '--recursive', '--quiet',
                        'git status --porcelain=v1 --untracked-files=all --ignore-submodules=none',
                        capture=True, checkout=checkout).stdout
    if nested_status.strip():
        raise RuntimeError('В подмодулях есть изменения. Базовая сборка не запущена.')


@dataclass(frozen=True)
class FileState:
    content: bytes
    mode: int


def safe_target(checkout, relative):
    relative = Path(relative)
    if relative.is_absolute() or not relative.parts or any(
            part in ('.', '..', '.git') for part in relative.parts):
        raise RuntimeError('Недопустимый путь интеграции: ' + str(relative))
    target = checkout / relative
    if any(path.is_symlink() for path in (target, *target.parents)):
        raise RuntimeError('Символические ссылки в пути интеграции запрещены: ' + str(relative))
    if not target.resolve().is_relative_to(checkout.resolve()):
        raise RuntimeError('Путь интеграции выходит за пределы рабочей основы')
    return target


def file_state(path):
    if not path.exists():
        return None
    if not path.is_file() or path.is_symlink():
        raise RuntimeError('Ожидался обычный файл: ' + str(path))
    return FileState(path.read_bytes(), stat.S_IMODE(path.stat().st_mode))


def append_once(data, marker, content):
    text = data.decode('utf-8')
    block = marker + '\n' + content.rstrip() + '\n'
    if marker in text:
        if text.count(marker) != 1 or block not in text:
            raise RuntimeError('Конфликт существующего блока: ' + marker)
        return data
    separator = '\n' if text.endswith('\n') else '\n\n'
    return (text + separator + block).encode('utf-8')


def xml_value(node):
    return (node.tag, tuple(sorted(node.attrib.items())), node.text or '',
            tuple((xml_value(child), child.tail or '') for child in node))


def merge_strings(original, incoming, label):
    existing = ElementTree.fromstring(original)
    additions = ElementTree.fromstring(incoming)
    if existing.tag != 'resources' or additions.tag != 'resources':
        raise RuntimeError('Ожидался XML resources: ' + label)
    new_entries = []
    seen = set()
    for node in additions:
        name = node.get('name')
        if node.tag != 'string' or not name or name in seen:
            raise RuntimeError('Некорректный или повторяющийся ключ строки: ' + label)
        seen.add(name)
        matches = [item for item in existing if item.tag == 'string' and item.get('name') == name]
        if len(matches) > 1 or matches and xml_value(matches[0]) != xml_value(node):
            raise RuntimeError('Конфликт значения строки ' + name + ': ' + label)
        if not matches:
            entry = deepcopy(node)
            entry.tail = None
            new_entries.append(ElementTree.tostring(entry, encoding='unicode'))
    if not new_entries:
        return original
    text = original.decode('utf-8')
    closing = re.search(r'</resources\s*>\s*\Z', text)
    if closing is None:
        raise RuntimeError('Не найден завершающий resources: ' + label)
    position = closing.start()
    line_start = text.rfind('\n', 0, position) + 1
    if not text[line_start:position].strip():
        position = line_start
    newline = '\r\n' if '\r\n' in text else '\n'
    prefix = '' if not text[:position] or text[:position].endswith('\n') else newline
    inserted = prefix + ''.join('    ' + entry.replace('\n', newline) + newline for entry in new_entries)
    merged = (text[:position] + inserted + text[position:]).encode('utf-8')
    ElementTree.fromstring(merged)
    return merged


def patch_paths(patch, checkout):
    result = subprocess.run(['git', 'apply', '--numstat', '-z', str(patch)],
                            cwd=checkout, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    paths = set()
    for record in result.stdout.split(b'\0'):
        if not record:
            continue
        columns = record.split(b'\t', 2)
        if len(columns) != 3 or not columns[2]:
            raise RuntimeError('Неподдерживаемые пути переименования в ' + patch.name)
        paths.add(Path(os.fsdecode(columns[2])))
    if not paths:
        raise RuntimeError('Патч не содержит файлов: ' + patch.name)
    return paths


def integration_plan(checkout=CHECKOUT, root=ROOT):
    if not (root / 'concept-ui/build.gradle').is_file():
        raise RuntimeError('Общий нативный модуль ещё не подготовлен')
    source = root / 'telegram-integration/src'
    if not source.is_dir() or source.is_symlink():
        raise RuntimeError('Клиентские исходники интеграции ещё не подготовлены')

    originals = {}
    planned = {}

    def capture(relative):
        relative = Path(relative)
        if relative not in originals:
            originals[relative] = file_state(safe_target(checkout, relative))
        return originals[relative]

    for relative, marker, content in (
        ('settings.gradle', '// Telegram Spaces shared UI',
         "include ':concept-ui'\nproject(':concept-ui').projectDir = file('../../concept-ui')"),
        ('TMessagesProj/build.gradle', '// Telegram Spaces shared UI',
         "dependencies { implementation project(':concept-ui') }"),
    ):
        previous = capture(relative)
        if previous is None:
            raise RuntimeError('Отсутствует исходный файл ' + relative)
        planned[Path(relative)] = FileState(append_once(previous.content, marker, content), previous.mode)

    for file in sorted(source.rglob('*')):
        if file.is_symlink():
            raise RuntimeError('Символическая ссылка в исходниках интеграции: ' + str(file))
        if file.is_dir():
            continue
        incoming = file_state(file)
        relative = Path('TMessagesProj/src') / file.relative_to(source)
        previous = capture(relative)
        if file.name == 'strings.xml' and file.parent.name.startswith('values'):
            original = previous.content if previous else b'<resources>\n</resources>\n'
            merged = merge_strings(original, incoming.content, str(relative))
            planned[relative] = FileState(merged, previous.mode if previous else incoming.mode)
        else:
            planned[relative] = incoming

    patches = sorted((root / 'patches').glob('*.patch'))
    for patch in patches:
        for relative in patch_paths(patch, checkout):
            capture(relative)

    with tempfile.TemporaryDirectory(prefix='telegram-integration-preflight-') as directory:
        staging = Path(directory)
        # Treat patch paths as relative to the staging root even if TEMP is inside a repository.
        subprocess.run(['git', 'init', '--quiet', str(staging)], check=True)
        for relative, previous in originals.items():
            desired = planned.get(relative, previous)
            if desired is not None:
                target = safe_target(staging, relative)
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(desired.content)
                target.chmod(desired.mode)
        for patch in patches:
            command = ['git', 'apply', '--check', str(patch)]
            check = subprocess.run(command, cwd=staging, capture_output=True, text=True)
            if check.returncode == 0:
                subprocess.run(['git', 'apply', str(patch)], cwd=staging, check=True,
                               capture_output=True, text=True)
                continue
            reverse = subprocess.run(['git', 'apply', '--reverse', '--check', str(patch)],
                                     cwd=staging, capture_output=True, text=True)
            if reverse.returncode:
                raise RuntimeError('Не удалось проверить применение ' + patch.name + ': ' + check.stderr)
        for relative in originals:
            planned[relative] = file_state(safe_target(staging, relative))
    return originals, planned


def apply_plan(originals, planned, checkout=CHECKOUT):
    for relative, previous in originals.items():
        if file_state(safe_target(checkout, relative)) != previous:
            raise RuntimeError('Файл изменился во время проверки: ' + str(relative))
    changes = {relative: desired for relative, desired in planned.items()
               if desired != originals[relative]}
    temporary = []
    directories = []
    prepared = {}
    replaced = []
    retained_backups = set()

    def temporary_copy(parent, state):
        if state is None:
            return None
        descriptor, name = tempfile.mkstemp(prefix='.concept-prepare-', dir=parent)
        path = Path(name)
        temporary.append(path)
        with os.fdopen(descriptor, 'wb') as stream:
            stream.write(state.content)
        path.chmod(state.mode)
        return path

    try:
        for relative, desired in changes.items():
            target = safe_target(checkout, relative)
            missing = []
            parent = target.parent
            while not parent.exists():
                missing.append(parent)
                parent = parent.parent
            for parent in reversed(missing):
                parent.mkdir()
                directories.append(parent)
            prepared[relative] = (temporary_copy(target.parent, desired),
                                  temporary_copy(target.parent, originals[relative]))
        for relative in changes:
            if file_state(safe_target(checkout, relative)) != originals[relative]:
                raise RuntimeError('Файл изменился перед записью: ' + str(relative))
        for relative, desired in changes.items():
            target = safe_target(checkout, relative)
            updated, _ = prepared[relative]
            if desired is None:
                target.unlink()
            else:
                os.replace(updated, target)
            replaced.append(relative)
    except Exception as error:
        failed_restores = []
        for relative in reversed(replaced):
            target = safe_target(checkout, relative)
            _, backup = prepared[relative]
            try:
                if backup is None:
                    target.unlink(missing_ok=True)
                else:
                    os.replace(backup, target)
            except OSError:
                failed_restores.append(str(relative))
                if backup is not None:
                    retained_backups.add(backup)
        if failed_restores:
            raise RuntimeError('Не удалось восстановить файлы: ' + ', '.join(failed_restores)
                               + '. Сохранены резервные копии: '
                               + ', '.join(map(str, sorted(retained_backups)))) from error
        raise
    finally:
        for path in temporary:
            if path not in retained_backups:
                path.unlink(missing_ok=True)
        for directory in reversed(directories):
            try:
                directory.rmdir()
            except OSError:
                pass
    return len(changes)


def prepare(integrate=False, checkout=CHECKOUT, root=ROOT):
    """Вызывать под upstream_lock, удерживая её до окончания клиентской сборки."""
    lock = json.loads((root / 'upstream.lock.json').read_text())
    if not (checkout / '.git').exists():
        checkout.mkdir(parents=True, exist_ok=True)
        subprocess.run(['git', 'init', str(checkout)], check=True)
        git('remote', 'add', 'origin', lock['repository'], checkout=checkout)
        git('fetch', '--depth=1', 'origin', lock['commit'], checkout=checkout)
        git('checkout', '--detach', lock['commit'], checkout=checkout)
    verify_pinned(checkout, root)
    plan = integration_plan(checkout, root) if integrate else None
    git('submodule', 'update', '--init', '--recursive', '--depth=1', '--jobs=2', checkout=checkout)
    if not integrate:
        print('Зафиксированная официальная основа подготовлена.')
        return
    count = apply_plan(*plan, checkout=checkout)
    print('Общие компоненты и клиентские подключения подготовлены. Изменено файлов:', count)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--integrate', action='store_true')
    args = parser.parse_args()
    with upstream_lock():
        prepare(args.integrate)


if __name__ == '__main__':
    main()
