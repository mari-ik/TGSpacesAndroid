"""Copy pinned artwork while preserving shared Android drawable aliases."""

from pathlib import Path
import re
import shutil
from xml.etree import ElementTree


def drawable_file(target: Path) -> Path:
    resources = target.parent.parent
    manifest = resources / "values" / "artwork_aliases.xml"
    if not manifest.is_file():
        return target
    aliases = {}
    for item in ElementTree.parse(manifest).getroot():
        if item.tag != "drawable" and not (item.tag == "item" and item.get("type") == "drawable"):
            continue
        reference = (item.text or "").strip()
        if not re.fullmatch(r"@drawable/[a-z][a-z0-9_]*", reference):
            raise ValueError(f"Invalid artwork alias: {item.get('name')}")
        aliases[item.attrib["name"]] = reference.removeprefix("@drawable/")
    name = target.stem
    if name not in aliases:
        return target
    visited = set()
    while name in aliases:
        if name in visited:
            raise ValueError(f"Cyclic artwork alias: {target.stem}")
        visited.add(name)
        name = aliases[name]
    candidates = sorted(target.parent.glob(name + ".*"))
    if len(candidates) != 1:
        raise ValueError(f"Artwork alias target is missing or ambiguous: {name}")
    return candidates[0]


def copy_drawable(source: Path, target: Path) -> None:
    canonical = drawable_file(target)
    if canonical != target:
        if source.read_bytes() != canonical.read_bytes():
            raise ValueError(f"Pinned artwork differs from shared drawable: {target.stem}")
        return
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(source, target)
