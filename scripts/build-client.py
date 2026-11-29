#!/usr/bin/env python3
import argparse
import importlib.util
import os
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('prepare_upstream', ROOT / 'scripts/prepare-upstream.py')
upstream = importlib.util.module_from_spec(spec)
sys.modules[spec.name] = upstream
spec.loader.exec_module(upstream)

GRADLE_COMMAND = '''
cd /workspace/.work/Telegram-Android
exec ./gradlew :TMessagesProj_App:assembleAfatDebug \\
  --no-daemon --no-parallel --max-workers=1 \\
  --init-script /workspace/scripts/native-limits.init.gradle \\
  "-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=512m" \\
  -Pkotlin.compiler.execution.strategy=in-process \\
  -Pandroid.injected.build.abi="$1" -Pandroid.buildOnlyTargetAbi=true "${@:2}"
'''


def build_command(abi, gradle_args, checkout=None):
    checkout = checkout or upstream.CHECKOUT
    if os.name == 'nt':
        java_home = os.environ.get('JAVA_HOME')
        sdk_home = os.environ.get('ANDROID_HOME')
        if not java_home or not sdk_home:
            raise RuntimeError('Сначала настройте JDK и SDK через scripts/windows-setup.ps1.')
        java = Path(java_home) / 'bin/java.exe'
        wrapper = checkout / 'gradle/wrapper/gradle-wrapper.jar'
        return [str(java), '-classpath', str(wrapper), 'org.gradle.wrapper.GradleWrapperMain',
                ':TMessagesProj_App:assembleAfatDebug', '--no-daemon', '--no-parallel', '--max-workers=1',
                '--init-script', str(ROOT / 'scripts/native-limits.init.gradle'),
                '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=512m',
                '-Pkotlin.compiler.execution.strategy=in-process',
                f'-Pandroid.injected.build.abi={abi}', '-Pandroid.buildOnlyTargetAbi=true', *gradle_args]
    return [str(ROOT / 'scripts/container.sh'), 'bash', '-c', GRADLE_COMMAND,
            'bash', abi, *gradle_args]


def run_build(command, lock, checkout=None, environment=None):
    if os.name == 'nt':
        process = subprocess.Popen(command, cwd=checkout or upstream.CHECKOUT, env=environment)
    else:
        process = subprocess.Popen(command, pass_fds=(lock.fileno(),))
    try:
        returncode = process.wait()
    except BaseException:
        if process.poll() is None:
            process.terminate()
            process.wait()
        raise
    if returncode:
        raise subprocess.CalledProcessError(returncode, command)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--checkout', type=Path, help='путь к подготовленной официальной основе на Windows')
    parser.add_argument('mode', choices=('baseline', 'integration'))
    parser.add_argument('abi', nargs='?', default='x86_64', choices=('x86_64', 'arm64-v8a'))
    parser.add_argument('gradle_args', nargs=argparse.REMAINDER)
    args = parser.parse_args()
    gradle_args = args.gradle_args
    if gradle_args[:1] == ['--']:
        gradle_args = gradle_args[1:]
    checkout = upstream.CHECKOUT
    environment = None
    if args.checkout is not None:
        if os.name != 'nt':
            parser.error('--checkout поддерживается в Windows. Linux использует .work/Telegram-Android внутри контейнера.')
        checkout = args.checkout.resolve()
        if not (checkout / '.git').exists():
            parser.error('--checkout должен указывать на уже подготовленную официальную основу.')
        if args.mode == 'integration':
            environment = os.environ.copy()
            environment['SPACES_CLIENT_CHECKOUT'] = str(checkout)
            environment['SPACES_SHARED_UI_ROOT'] = str(ROOT / 'concept-ui')
            gradle_args = ['--init-script', str(ROOT / 'scripts/client-shared-ui.init.gradle'), *gradle_args]
    with upstream.upstream_lock(checkout=checkout) as lock:
        if args.mode == 'integration':
            upstream.prepare(integrate=True, checkout=checkout, root=ROOT)
        else:
            upstream.verify_baseline(checkout=checkout, root=ROOT)
        run_build(build_command(args.abi, gradle_args, checkout=checkout), lock, checkout, environment)
        if args.mode == 'baseline':
            upstream.verify_baseline(checkout=checkout, root=ROOT)


if __name__ == '__main__':
    try:
        main()
    except RuntimeError as error:
        print(str(error), file=sys.stderr)
        sys.exit(1)
    except subprocess.CalledProcessError as error:
        sys.exit(error.returncode)
    except KeyboardInterrupt:
        sys.exit(130)
