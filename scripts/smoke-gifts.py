#!/usr/bin/env python3
"""Exercise the installed first-component demo through its live Android UI."""

import argparse
import re
import shlex
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
PACKAGE = "dev.enodia.spaces.demo"
COMPONENT = PACKAGE + "/.MainActivity"
REMOTE_XML = "/sdcard/spaces-gifts-smoke.xml"
BOUNDS = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


class SmokeFailure(RuntimeError):
    pass


def rectangle(node):
    match = BOUNDS.fullmatch(node.get("bounds", ""))
    if not match:
        return None
    left, top, right, bottom = map(int, match.groups())
    return (left, top, right, bottom) if right > left and bottom > top else None


class Hierarchy:
    def __init__(self, raw):
        try:
            self.root = ET.fromstring(raw)
        except ET.ParseError as error:
            raise SmokeFailure("UIAutomator returned invalid XML: " + str(error)) from error
        self.parents = {child: parent for parent in self.root.iter() for child in parent}

    def find(self, *, text=None, description=None, checked=None, clickable=None, within=None):
        for node in (within if within is not None else self.root).iter("node"):
            if node.get("package") != PACKAGE or rectangle(node) is None:
                continue
            if text is not None and node.get("text") != text:
                continue
            if description is not None and node.get("content-desc") != description:
                continue
            if checked is not None and (node.get("checkable") != "true"
                                        or node.get("checked") != str(checked).lower()):
                continue
            if clickable is not None and node.get("clickable") != str(clickable).lower():
                continue
            return node
        return None

    def checkbox(self, text):
        node = self.find(text=text)
        return node if node is not None and node.get("checkable") == "true" else None

    def section(self, label, showcase_description):
        node = self.find(text=label)
        while node is not None:
            if self.find(description=showcase_description, within=node) is not None:
                return node
            node = self.parents.get(node)
        return None

    def visible_summary(self):
        values = []
        for node in self.root.iter("node"):
            value = node.get("text") or node.get("content-desc")
            if value and value not in values:
                values.append(value)
        return " | ".join(values[:18])


class GiftSmoke:
    def __init__(self, serial, command_timeout, wait_timeout, adb_binary=None):
        self.serial = serial
        self.command_timeout = command_timeout
        self.wait_timeout = wait_timeout
        self.adb_binary = adb_binary
        self.system_failure = False
        self.artifacts = ROOT / ".work/smoke-gifts"
        self.artifacts.mkdir(parents=True, exist_ok=True)

    def adb(self, *arguments):
        prefix = [str(self.adb_binary)] if self.adb_binary is not None else [
            str(ROOT / "scripts/emulator.sh"), "adb"]
        command = [*prefix, "-s", self.serial, *arguments]
        try:
            result = subprocess.run(command, capture_output=True, text=True,
                                    encoding="utf-8", timeout=self.command_timeout)
        except subprocess.TimeoutExpired as error:
            raise SmokeFailure(f"ADB command exceeded {self.command_timeout}s: {shlex.join(command)}") from error
        if result.returncode:
            detail = (result.stderr or result.stdout).strip()[:600]
            raise SmokeFailure(f"ADB command failed ({result.returncode}): {shlex.join(command)}\n{detail}")
        return result.stdout.strip()

    def hierarchy(self):
        output = self.adb("shell", "uiautomator", "dump", REMOTE_XML)
        if "ERROR" in output or "Killed" in output:
            raise SmokeFailure("UIAutomator could not capture the live interface: " + output)
        raw = self.adb("exec-out", "cat", REMOTE_XML)
        (self.artifacts / "last.xml").write_text(raw, encoding="utf-8")
        tree = Hierarchy(raw)
        for node in tree.root.iter("node"):
            resource = node.get("resource-id", "")
            text = node.get("text", "").casefold()
            fatal_text = any(fragment in text for fragment in [
                "isn't responding", "is not responding", "keeps stopping", "has stopped",
                "не отвечает", "постоянно останавливается", "снова произошел сбой",
                "снова произошёл сбой", "приложение остановлено",
            ])
            if "/aerr_" in resource or (node.get("package") == "android" and fatal_text):
                self.system_failure = True
                raise SmokeFailure("Android crash/ANR dialog is visible and was left open: "
                                   + tree.visible_summary())
        return tree

    def wait(self, description, predicate):
        deadline = time.monotonic() + self.wait_timeout
        latest = None
        while time.monotonic() < deadline:
            latest = self.hierarchy()
            if predicate(latest):
                return latest
            time.sleep(.25)
        summary = latest.visible_summary() if latest else "No hierarchy captured"
        raise SmokeFailure(f"Timed out waiting for {description}. Visible: {summary}")

    def tap(self, tree, node):
        if node is None:
            raise SmokeFailure("Cannot tap a missing interface element")
        while node.get("clickable") != "true" and node in tree.parents:
            node = tree.parents[node]
        bounds = rectangle(node)
        if bounds is None or node.get("clickable") != "true" or node.get("enabled") != "true":
            raise SmokeFailure("The selected interface element is not enabled and clickable")
        left, top, right, bottom = bounds
        self.adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))

    def swipe(self, tree, forward):
        scrollers = [node for node in tree.root.iter("node")
                     if node.get("package") == PACKAGE and node.get("class") == "android.widget.ScrollView"
                     and node.get("scrollable") == "true" and rectangle(node)]
        if not scrollers:
            raise SmokeFailure("A required UI element is absent and the visible interface has no vertical scroller")
        node = max(scrollers, key=lambda item: (rectangle(item)[2] - rectangle(item)[0])
                   * (rectangle(item)[3] - rectangle(item)[1]))
        left, top, right, bottom = rectangle(node)
        x = (left + right) // 2
        first = top + round((bottom - top) * (.8 if forward else .2))
        last = top + round((bottom - top) * (.2 if forward else .8))
        self.adb("shell", "input", "swipe", str(x), str(first), str(x), str(last), "250")

    def find_with_scroll(self, selector, description, *, forward=True):
        for attempt in range(6):
            tree = self.hierarchy()
            node = selector(tree)
            if node is not None:
                return tree, node
            if attempt < 5:
                self.swipe(tree, forward)
        raise SmokeFailure("Could not find " + description + ": " + tree.visible_summary())

    def rotate(self, rotation):
        self.adb("shell", "settings", "put", "system", "user_rotation", str(rotation))
        self.wait("display rotation " + str(rotation), lambda tree: tree.root.get("rotation") == str(rotation))

    def run(self):
        old_auto = self.adb("shell", "settings", "get", "system", "accelerometer_rotation")
        old_rotation = self.adb("shell", "settings", "get", "system", "user_rotation")
        try:
            self.adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
            self.adb("shell", "settings", "put", "system", "user_rotation", "0")
            self.run_checks()
        finally:
            had_error = sys.exc_info()[0] is not None
            cleanup_errors = []
            for key, value in [("user_rotation", old_rotation), ("accelerometer_rotation", old_auto)]:
                try:
                    if value == "null":
                        self.adb("shell", "settings", "delete", "system", key)
                    else:
                        self.adb("shell", "settings", "put", "system", key, value)
                except (SmokeFailure, OSError) as error:
                    cleanup_errors.append(f"{key}={value}: {error}")
            if cleanup_errors:
                message = "Could not restore Android rotation settings: " + "; ".join(cleanup_errors)
                if had_error:
                    print(message, file=sys.stderr)
                else:
                    raise SmokeFailure(message)
        print("PASS: canonical profile gifts, placement rotation, restart reset and local brand claim", flush=True)

    def tap_caption(self, caption):
        def candidate(tree):
            direct = tree.find(description=caption, clickable=True)
            if direct is not None:
                return direct
            node = tree.find(text=caption)
            while node is not None and node.get("clickable") != "true":
                node = tree.parents.get(node)
            return node

        tree, node = self.find_with_scroll(candidate, caption)
        self.tap(tree, node)

    def see(self, caption):
        return self.wait(caption, lambda tree: tree.find(text=caption) is not None
                         or tree.find(description=caption) is not None)

    def open_demo(self):
        self.adb("shell", "am", "force-stop", PACKAGE)
        self.adb("shell", "am", "start", "-W", "-n", COMPONENT)
        self.see("Быстрый доступ")

    def avatar_placement(self, expected):
        self.find_with_scroll(lambda tree: tree.find(text="На аватарке", checked=expected),
                              "gift avatar placement " + str(expected))

    def back(self):
        self.adb("shell", "input", "keyevent", "4")

    def run_checks(self):
        if self.adb("shell", "settings", "get", "global", "airplane_mode_on") != "1":
            raise SmokeFailure("The dedicated Android test device must be in airplane mode")
        print("Gift catalog and the separate owner gallery", flush=True)
        self.open_demo()
        self.tap_caption("Подарки")
        self.see("Подарки Telegram")
        self.see("Купить в Telegram")
        self.see("Примеры подарков")
        self.back()
        self.tap_caption("Профиль")
        self.tap_caption("Подарки. Посмотреть все")
        self.tap_caption("Блокировки близко")
        self.avatar_placement(True)
        self.tap_caption("На аватарке")
        self.avatar_placement(False)
        self.rotate(1)
        self.avatar_placement(False)
        self.rotate(0)
        self.avatar_placement(False)

        print("A new process restores the initial profile gift", flush=True)
        self.open_demo()
        self.tap_caption("Профиль")
        self.tap_caption("Подарки. Посмотреть все")
        self.tap_caption("Блокировки близко")
        self.avatar_placement(True)

        print("Claim one brand gift into the personal collection without payment", flush=True)
        self.open_demo()
        self.tap_caption("Мои пространства")
        self.tap_caption("Открыть пространство: Лина Орлова · бизнес-коуч")
        self.tap_caption("Коллекция бренда")
        self.see("Легенды")
        self.see("Блокировки близко")
        self.find_with_scroll(lambda tree: tree.find(text="Символы роста"), "Symbols of Growth")
        self.tap_caption("Кофе на Патриках")
        self.tap_caption("Получить")
        self.tap_caption("Добавить в мою коллекцию")
        self.see("Подарок получен")
        self.tap_caption("Открыть подарок")
        self.see("На витрине")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", type=Path, help="Path to adb or adb.exe; otherwise use scripts/emulator.sh adb")
    parser.add_argument("--serial", default="emulator-5554")
    parser.add_argument("--command-timeout", type=float, default=25)
    parser.add_argument("--wait-timeout", type=float, default=35)
    args = parser.parse_args()
    if args.command_timeout <= 0 or args.wait_timeout <= 0:
        parser.error("Timeouts must be positive")
    smoke = GiftSmoke(args.serial, args.command_timeout, args.wait_timeout, adb_binary=args.adb)
    try:
        smoke.run()
    except (SmokeFailure, OSError, KeyError) as error:
        print("FAIL: " + str(error), file=sys.stderr)
        print("The current interface was left open for inspection. Last hierarchy: "
              + str(smoke.artifacts / "last.xml"), file=sys.stderr)
        if smoke.system_failure:
            print("No Android crash/ANR button was pressed.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
