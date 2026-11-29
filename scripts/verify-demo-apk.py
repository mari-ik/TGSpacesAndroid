#!/usr/bin/env python3
"""Verify the packaged offline demo manifest with Android SDK aapt2."""

from __future__ import annotations

import argparse
from dataclasses import dataclass, field
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
import zipfile


PACKAGE = "dev.enodia.spaces.demo"
ANDROID_NS = "http://schemas.android.com/apk/res/android"
FORBIDDEN_COMPONENTS = {
    "service", "provider", "receiver", "activity-alias", "instrumentation",
}


class VerificationError(Exception):
    pass


@dataclass
class Node:
    tag: str
    indent: int
    attributes: dict[str, str] = field(default_factory=dict)
    children: list["Node"] = field(default_factory=list)

    def walk(self):
        yield self
        for child in self.children:
            yield from child.walk()


def parse_xmltree(output: str) -> Node:
    """Read aapt2 Debug::DumpXml nodes, retaining unknown attribute values."""
    roots: list[Node] = []
    stack: list[Node] = []
    namespaces: dict[str, str] = {}
    for line_number, line in enumerate(output.splitlines(), 1):
        if not line.strip():
            continue
        if "\t" in line[: len(line) - len(line.lstrip())]:
            raise VerificationError("Unexpected tab indentation in xmltree output")
        indent = len(line) - len(line.lstrip(" "))
        content = line.strip()
        if content.startswith("N: "):
            match = re.fullmatch(r"N: ([^=\s]*)=([^\s]+)(?: \(line=\d+\))?", content)
            if not match:
                raise VerificationError(f"Unrecognised namespace at xmltree line {line_number}")
            prefix, uri = match.groups()
            if prefix in namespaces and namespaces[prefix] != uri:
                raise VerificationError("Namespace redefinition is not supported")
            namespaces[prefix] = uri
            continue
        if content.startswith("E: "):
            match = re.fullmatch(r"E: ([^\s(]+)(?: \(line=\d+\))?", content)
            if not match:
                raise VerificationError(f"Unrecognised element at xmltree line {line_number}")
            node = Node(match.group(1), indent)
            while stack and stack[-1].indent >= indent:
                stack.pop()
            if stack:
                stack[-1].children.append(node)
            else:
                roots.append(node)
            stack.append(node)
            continue
        if content.startswith("A: "):
            match = re.fullmatch(r"A: ([^\s=(]+)(?:\(0x[0-9a-fA-F]+\))?=(.*)", content)
            if not match or not stack or indent <= stack[-1].indent:
                raise VerificationError(f"Unrecognised attribute at xmltree line {line_number}")
            name, value = match.groups()
            if name.startswith(ANDROID_NS + ":"):
                name = "android:" + name[len(ANDROID_NS) + 1 :]
            elif ":" in name:
                prefix, local_name = name.split(":", 1)
                if prefix == "android" and namespaces.get(prefix) != ANDROID_NS:
                    raise VerificationError("Android attribute prefix has no valid namespace binding")
                if namespaces.get(prefix) == ANDROID_NS:
                    name = "android:" + local_name
            if name in stack[-1].attributes:
                raise VerificationError(f"Duplicate manifest attribute: {name}")
            stack[-1].attributes[name] = value
            continue
        if re.fullmatch(r"T: '\s*'", content):
            continue
        raise VerificationError(f"Unrecognised xmltree record at line {line_number}")
    if len(roots) != 1 or roots[0].tag != "manifest":
        raise VerificationError("Expected exactly one manifest root")
    return roots[0]


def string_attribute(node: Node, name: str) -> str:
    value = node.attributes.get(name)
    if value is None:
        raise VerificationError(f"Missing {node.tag} attribute: {name}")
    match = re.fullmatch(r'("(?:[^"\\]|\\.)*")(?: \(Raw: ".*"\))?', value)
    if not match:
        raise VerificationError(f"Expected a literal string for {node.tag} {name}")
    try:
        result = json.loads(match.group(1))
    except json.JSONDecodeError as error:
        raise VerificationError(f"Invalid literal string for {node.tag} {name}") from error
    if not isinstance(result, str) or any(ord(char) < 32 for char in result):
        raise VerificationError(f"Invalid string for {node.tag} {name}")
    return result


def boolean_attribute(node: Node, name: str) -> bool:
    value = node.attributes.get(name)
    if value is None:
        raise VerificationError(f"Missing explicit {node.tag} attribute: {name}")
    value = re.sub(r' \(Raw: ".*"\)$', "", value)
    if value in {"true", "false"}:
        return value == "true"
    match = re.fullmatch(r"\(type 0x12\)0x([0-9a-fA-F]{1,8})", value)
    if match:
        return int(match.group(1), 16) != 0
    raise VerificationError(f"Unrecognised boolean for {node.tag} {name}")


def class_name(value: str) -> str:
    if value.startswith("."):
        return PACKAGE + value
    return value if "." in value else PACKAGE + "." + value


def verify_manifest(root: Node, badging: str) -> str:
    if string_attribute(root, "package") != PACKAGE:
        raise VerificationError("Unexpected APK package name")
    packages = re.findall(r"^package: name='([^']+)'", badging, re.MULTILINE)
    if packages != [PACKAGE]:
        raise VerificationError("Badging package is missing, ambiguous, or mismatched")
    if re.search(r"^(?:uses-permission[^:]*|permission):", badging, re.MULTILINE):
        raise VerificationError("APK badging reports a permission")
    for node in root.walk():
        if node.tag.startswith("uses-permission") or node.tag in {
            "permission", "permission-tree", "permission-group",
        }:
            raise VerificationError(f"Offline APK must declare no permissions: {node.tag}")
        if node.tag in FORBIDDEN_COMPONENTS:
            raise VerificationError(f"Forbidden APK component: {node.tag}")
    applications = [node for node in root.children if node.tag == "application"]
    if len(applications) != 1:
        raise VerificationError("Expected exactly one application")
    application = applications[0]
    if "android:debuggable" in application.attributes and boolean_attribute(application, "android:debuggable"):
        raise VerificationError("APK must not enable app debugging")
    if boolean_attribute(application, "android:allowBackup"):
        raise VerificationError("Application backup must be explicitly disabled")
    if boolean_attribute(application, "android:usesCleartextTraffic"):
        raise VerificationError("Cleartext traffic must be explicitly disabled")
    if any(name in application.attributes for name in {
        "android:backupAgent", "android:manageSpaceActivity", "android:process",
        "android:sharedUserId", "android:zygotePreloadName",
    }) or "android:sharedUserId" in root.attributes:
        raise VerificationError("Unexpected backup, process, shared UID, or storage management hook")
    if "android:appComponentFactory" in application.attributes:
        if string_attribute(application, "android:appComponentFactory") != "android.app.AppComponentFactory":
            raise VerificationError("A custom app component factory is not allowed")
    if "android:name" in application.attributes:
        name = class_name(string_attribute(application, "android:name"))
        if name != "android.app.Application" and not name.startswith(PACKAGE + "."):
            raise VerificationError("Application class must belong to the demo package")
    for node in application.children:
        if node.tag != "activity":
            raise VerificationError(f"Unexpected application child: {node.tag}")
    activities = [node for node in application.children if node.tag == "activity"]
    if len(activities) != 1:
        raise VerificationError("Expected exactly one launcher activity")
    activity = activities[0]
    launcher = class_name(string_attribute(activity, "android:name"))
    if not launcher.startswith(PACKAGE + "."):
        raise VerificationError("Launcher activity must belong to the demo package")
    if not boolean_attribute(activity, "android:exported"):
        raise VerificationError("The launcher activity must be explicitly exported")
    if "android:process" in activity.attributes:
        raise VerificationError("The launcher must run in the default process")
    if len(activity.children) != 1 or activity.children[0].tag != "intent-filter":
        raise VerificationError("The launcher must have exactly one launcher intent filter")
    intent_filter = activity.children[0]
    actions = [string_attribute(node, "android:name") for node in intent_filter.children if node.tag == "action"]
    categories = [string_attribute(node, "android:name") for node in intent_filter.children if node.tag == "category"]
    if len(intent_filter.children) != 2 or actions != ["android.intent.action.MAIN"] or categories != ["android.intent.category.LAUNCHER"]:
        raise VerificationError("Only the MAIN/LAUNCHER entry point is allowed")
    launchers = re.findall(r"^launchable-activity: name='([^']+)'", badging, re.MULTILINE)
    if len(launchers) != 1 or class_name(launchers[0]) != launcher:
        raise VerificationError("Badging launcher is missing, ambiguous, or mismatched")
    return launcher


def dump(aapt2: str, arguments: list[str]) -> str:
    try:
        result = subprocess.run(
            [aapt2, "dump", *arguments], capture_output=True, text=True,
            encoding="utf-8", errors="strict", timeout=30, check=False,
        )
    except (OSError, subprocess.TimeoutExpired, UnicodeError) as error:
        raise VerificationError(f"Could not run aapt2: {type(error).__name__}") from error
    if result.returncode != 0:
        raise VerificationError(f"aapt2 dump failed with exit code {result.returncode}")
    if not result.stdout.strip() or len(result.stdout) > 5_000_000:
        raise VerificationError("aapt2 returned empty or unexpectedly large output")
    return result.stdout


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--aapt2", required=True, help="Path to SDK build-tools aapt2")
    parser.add_argument("apk", type=Path, help="The final demo APK to inspect")
    arguments = parser.parse_args()
    apk = arguments.apk.resolve()
    try:
        if not apk.is_file() or apk.stat().st_size == 0:
            raise VerificationError("APK does not exist or is empty")
        with zipfile.ZipFile(apk) as archive:
            if archive.namelist().count("AndroidManifest.xml") != 1:
                raise VerificationError("APK must contain exactly one AndroidManifest.xml")
        xmltree = dump(arguments.aapt2, ["xmltree", str(apk), "--file", "AndroidManifest.xml"])
        badging = dump(arguments.aapt2, ["badging", str(apk)])
        launcher = verify_manifest(parse_xmltree(xmltree), badging)
        digest = hashlib.sha256()
        with apk.open("rb") as apk_file:
            for chunk in iter(lambda: apk_file.read(1024 * 1024), b""):
                digest.update(chunk)
    except (VerificationError, OSError, zipfile.BadZipFile) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1
    print(f"PASS: {PACKAGE}; launcher={launcher}; permissions=0; background components=0")
    print(f"SHA-256: {digest.hexdigest()}")
    print("Manifest restrictions verified. Code, runtime behaviour, and absence of embedded secrets require separate checks.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
