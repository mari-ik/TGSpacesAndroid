"""Project approved Orbit bindings from the pinned web scenario into Java constants."""

import argparse
import hashlib
import json
from pathlib import Path

SOURCE = "ad52ca64637795552ec31cca39345ea9c89fc5b3"
DIGESTS = {
    "ru": "5ed7594bf190bd624f96595349cf67b1effe87303316ffdfbf18ca61b0c8ab43",
    "en": "91f31645dc4fb747886f7da32b19abc4634f1e27e0b08fc3ccbef1fe9c312479",
}


def project(raw, projected):
    store = raw["state"]["settings"]["assistants"]
    catalog = next(row for row in raw["catalogs"]["extensions"] if row["id"] == "orbit")
    if not catalog.get("catalogHidden"):
        raise ValueError("Orbit belongs to the space route only")
    spaces = {space["id"]: space for space in raw["state"]["spaces"]}
    bindings = {}
    for space in projected["spaces"]:
        if not space["hasAssistant"]:
            continue
        space_id = space["id"]
        if space["membership"] not in ("owner", "admin", "member"):
            raise ValueError(f"Unauthorized assistant route {space_id}")
        connection = next((entry for entry in store["connections"]
                           if entry["id"] == store["helpDefaults"].get(space_id)), None)
        if (connection is None or connection["assistantId"] != catalog["id"]
                or connection["contextType"] != "space" or connection["contextId"] != space_id
                or connection["spaceId"] != space_id or connection["mode"] != "manual"
                or connection["enabled"] is not True):
            raise ValueError(f"Missing approved Orbit binding for {space_id}")
        permissions = connection["permissions"]
        if permissions.get("readMessages") is not False or permissions.get("publishReplies") is not False:
            raise ValueError(f"Unsupported Orbit permissions for {space_id}")
        documents = {
            item["id"] for item in spaces[space_id]["hub"]["materials"]
            if not item.get("demoHidden") and not item.get("private")
            and item.get("visibility") != "private" and item.get("audience") != "private"
        }
        in_android = {item["id"] for item in space["materials"]}
        permitted = (connection["materialIds"] if permissions.get("readMaterials") else [])
        bindings[space_id] = [item for item in permitted if item in documents and item in in_android]
    return catalog["name"], bindings


def generated_source(name, bindings):
    def literal(text):
        return json.dumps(text, ensure_ascii=False)

    lines = [
        "package dev.enodia.spaces.demo;",
        "",
        "import java.util.Arrays;",
        "import java.util.Collections;",
        "import java.util.LinkedHashMap;",
        "import java.util.List;",
        "import java.util.Map;",
        "",
        "// Generated from the pinned scenario by export-orbit-fixture.py.",
        "final class OrbitFixture {",
        "    static final String NAME = " + literal(name) + ";",
        "    static final Map<String, List<String>> SCOPES;",
        "",
        "    static {",
        "        Map<String, List<String>> scopes = new LinkedHashMap<>();",
    ]
    for scope, materials in sorted(bindings.items()):
        arguments = ", ".join(literal(material) for material in materials)
        lines.append(f"        scopes.put({literal(scope)}, Collections.unmodifiableList(Arrays.asList({arguments})));")
    lines.extend([
        "        SCOPES = Collections.unmodifiableMap(scopes);",
        "    }",
        "",
        "    private OrbitFixture() {}",
        "}",
        "",
    ])
    return "\n".join(lines).encode("utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reference", type=Path, required=True)
    parser.add_argument("--spaces", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    resolved = None
    for language, expected in DIGESTS.items():
        snapshot = (args.reference / f"raw-{language}.json").read_bytes()
        if hashlib.sha256(snapshot).hexdigest() != expected:
            raise ValueError(f"Unexpected reference snapshot for {language}")
        projected = json.loads((args.spaces / f"spaces-{language}.json").read_text(encoding="utf-8"))
        if projected.get("sourceCommit") != SOURCE or projected.get("language") != language:
            raise ValueError(f"Unexpected Spaces fixture for {language}")
        binding = project(json.loads(snapshot), projected)
        if resolved is not None and resolved != binding:
            raise ValueError("Orbit bindings differ by language")
        resolved = binding
    if not resolved[1]:
        raise ValueError("No approved Orbit bindings found")
    output = generated_source(*resolved)
    if args.check:
        if args.output.read_bytes() != output:
            raise ValueError("Orbit fixture does not match the pinned reference")
    else:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_bytes(output)


if __name__ == "__main__":
    main()
