#!/usr/bin/env python3
"""Project the pinned Telegram Spaces demo into stable, offline Android data."""
import argparse
import hashlib
import json
from pathlib import Path
from urllib.parse import urlparse
from drawable_assets import copy_drawable

SOURCE = "ad52ca64637795552ec31cca39345ea9c89fc5b3"
DIGESTS = {
    "ru": "5ed7594bf190bd624f96595349cf67b1effe87303316ffdfbf18ca61b0c8ab43",
    "en": "91f31645dc4fb747886f7da32b19abc4634f1e27e0b08fc3ccbef1fe9c312479",
}
SPACES = {"design", "personal", "astra-team", "creator-studio"}
MEMBERS = {"owner", "admin", "member"}
MODES = {"all", "selected", "written", "none"}
PALETTES = {
    "ice": ["#111c26", "#8dc9ed", "#143544", "#174254"],
    "turquoise": ["#121e20", "#85d5da", "#15383e", "#204c56"],
    "lavender": ["#151321", "#bda0f4", "#342147", "#43275e"],
    "dawn": ["#25191f", "#f1a7b8", "#472434", "#5b2d41"],
}
STRONG_ACCENTS = {
    "ice": "#3b789f", "turquoise": "#327f88", "lavender": "#8060b8", "dawn": "#a65970",
}


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def visible(entry):
    return not any(entry.get(key) for key in ("demoHidden", "hidden", "deleted"))


def local_asset(value, web, target):
    if not isinstance(value, str) or not value.startswith("assets/"):
        return ""
    source = web / value
    if not source.is_file() or not source.is_relative_to(web):
        raise ValueError(f"Missing source artwork: {value}")
    if source.suffix == ".svg":
        if value != "assets/brand-telegram.svg":
            raise ValueError(f"Unmapped vector artwork: {value}")
        return "spaces_telegram_mark"
    if source.suffix not in {".jpg", ".png", ".webp"}:
        raise ValueError(f"Unsupported source artwork: {value}")
    key = "spaces_" + hashlib.sha256(value.encode()).hexdigest()[:14]
    dest = target / "res/drawable-nodpi" / (key + source.suffix)
    dest.parent.mkdir(parents=True, exist_ok=True)
    copy_drawable(source, dest)
    return key


def restricted(entry, role, member, group_member_label):
    audience = entry.get("access", {})
    private = entry.get("private") or entry.get("visibility") == "private"
    if not private and audience.get("audience") != "roles":
        return False
    eligible = audience.get("roles", [])
    return not member or not {role, group_member_label}.intersection(eligible)


def room_data(space, state, strings):
    member = space["membership"] in MEMBERS
    privileged = space["membership"] in {"owner", "admin"}
    folders = {folder["id"]: folder for folder in space["hub"]["folders"]}
    records = {room["id"]: room for room in state["chats"]}
    messages = state["messages"]
    result = []
    for source in space["chats"]:
        room = dict(records.get(source["id"], {}), **source)
        if room.get("kind") == "direct" or not visible(room):
            continue
        containers = [folder["id"] for folder in folders.values() if room["id"] in folder.get("chatIds", [])]
        pending = list(containers)
        ancestors = set()
        while pending:
            folder_id = pending.pop()
            if not folder_id or folder_id in ancestors or folder_id not in folders:
                continue
            ancestors.add(folder_id)
            pending.append(folders[folder_id].get("parentId"))
        rules = [room, *(folders[folder_id] for folder_id in ancestors)]
        readable = privileged or not any(
            restricted(rule, space["role"], member, strings["member"]) for rule in rules
        )
        public_readable = space["visibility"] == "public" and not any(
            restricted(rule, space["role"], False, strings["member"]) for rule in rules
        )
        if not (readable or public_readable):
            continue
        topic_ids = [
            f'{room["id"]}:{topic["id"]}' for topic in room.get("topics", []) if visible(topic)
        ]
        conversation = [item for item in messages.get(room["id"], []) if visible(item)]
        last = conversation[-1] if conversation else {}
        written = (room["kind"] == "group" and any(
            item.get("own") is True and visible(item)
            for key in [room["id"], *topic_ids] for item in messages.get(key, [])
        ))
        result.append({
            "id": room["id"], "name": room["name"], "kind": room["kind"],
            "icon": room.get("icon", ""),
            "folderIds": containers, "memberReadable": readable, "publicReadable": public_readable,
            "summary": last.get("text") or room.get("text", ""), "unread": room.get("unread", 0),
            "pinned": bool(room.get("pinned")), "order": last.get("order") or room.get("order", 0),
            "written": written,
        })
    return sorted(result, key=lambda room: (room["pinned"], room["order"]), reverse=True)


def project(snapshot, web, target):
    locale = snapshot["language"]
    strings = {"member": "Участник" if locale == "ru" else "Member"}
    state = snapshot["state"]
    settings = state["settings"]
    context_names = {view["id"]: view["profile"]["name"] for view in snapshot["presentation"]["identities"]}
    contacts = state["contacts"]
    spaces = [space for space in state["spaces"] if visible(space)]
    if {space["id"] for space in spaces} != SPACES:
        raise ValueError("Visible spaces no longer match the pinned fixture contract")
    self_id = state["profile"]["id"]
    result = []
    for space in spaces:
        space_id = space["id"]
        hub = space["hub"]
        details = hub["details"]
        flags = space.get("headerActions", {})
        following = settings["chatFollowing"]["spaces"][space_id]
        if following["mode"] not in MODES:
            raise ValueError(f"Unknown following mode: {following}")
        folders = [
            {key: folder[key] for key in ("id", "name", "parentId", "collapsed")}
            for folder in hub["folders"] if visible(folder)
        ]
        rooms = room_data(space, state, strings)
        if not set(following["ids"]).issubset({room["id"] for room in rooms if room["memberReadable"]}):
            raise ValueError(f"Unknown initially selected conversation in {space_id}")
        posts = []
        for post in hub["posts"]:
            if not visible(post):
                continue
            short = post.get("short", {})
            posts.append({
                "id": post["id"], "title": short.get("title", ""),
                "format": short.get("type", ""), "text": post["text"],
                "time": post.get("time", ""), "membersOnly": post.get("audience") == "members",
                "cover": local_asset((post.get("images") or [short.get("cover")])[0], web, target),
            })
        materials = []
        for item in hub["materials"]:
            if not visible(item):
                continue
            materials.append({
                "id": item["id"], "title": item["title"], "kind": item["kind"],
                "content": item.get("content", ""), "pinned": bool(item.get("pinned")),
                "items": [{"text": row["text"], "done": bool(row.get("done"))} for row in item.get("items", [])],
            })
        contact_id = details.get("contactId", "") if flags.get("contact", True) else ""
        assistant = any(
            connection.get("contextType") == "space" and connection.get("spaceId") == space_id
            and connection.get("enabled") and connection.get("permissions", {}).get("readMaterials")
            for connection in settings["assistants"]["connections"]
        ) and flags.get("assistant", True)
        people = []
        for person in contacts:
            membership = next((entry for entry in person.get("memberships", []) if entry["spaceId"] == space_id), None)
            if membership or space_id in person.get("spaceIds", []):
                if not visible(person):
                    continue
                people.append({
                    "id": person["id"], "name": person["name"], "occupation": person.get("occupation", ""),
                    "role": (membership or {}).get("accessRole") or (membership or {}).get("role") or strings["member"],
                })
        role_id = space.get("roleId", "personal")
        result.append({
            "id": space_id, "name": space["name"], "description": space["description"],
            "about": hub.get("about") or space["description"], "membership": space["membership"],
            "role": space["role"], "roleId": role_id, "identityName": context_names[role_id],
            "members": str(space["members"]), "isPublic": space["visibility"] == "public",
            "colors": PALETTES[hub["appearance"]["palette"]], "chatPalette": hub["appearance"]["palette"],
            "logo": local_asset(space.get("logo"), web, target),
            "strongAccent": STRONG_ACCENTS[hub["appearance"]["palette"]],
            "headerPattern": hub["appearance"].get("mode") == "pattern",
            "contactId": contact_id, "contactIsSelf": bool(contact_id and contact_id == self_id),
            "hasAssistant": assistant, "following": following, "folders": folders, "rooms": rooms,
            "posts": posts, "polls": [poll for poll in hub["polls"] if visible(poll)],
            "materials": materials, "media": [local_asset(path, web, target) for path in hub["gallery"]],
            "tags": details.get("tags", []), "facts": [
                {"label": fact["label"], "value": fact["value"]} for fact in details.get("facts", [])
                if fact["value"].strip()
            ],
            "links": [
                {"title": link["title"], "url": link["url"]} for link in details.get("links", [])
                if urlparse(link["url"]).scheme in {"http", "https"}
            ],
            "hiddenBlocks": details.get("hiddenBlocks", []), "people": people,
        })
    return {"schemaVersion": 1, "language": locale, "sourceCommit": SOURCE, "spaces": result}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reference", type=Path, required=True)
    parser.add_argument("--web", type=Path, required=True)
    parser.add_argument("--demo-src", type=Path, required=True)
    args = parser.parse_args()
    manifest = read(args.reference / "manifest.json")
    if manifest["sourceCommit"] != SOURCE:
        raise ValueError("Source commit drift")
    output = args.demo_src / "assets/spaces"
    output.mkdir(parents=True, exist_ok=True)
    projects = {}
    for locale, digest in DIGESTS.items():
        path = args.reference / manifest["files"][locale]["file"]
        if hashlib.sha256(path.read_bytes()).hexdigest() != digest:
            raise ValueError(f"{locale} export drift: {path}")
        data = project(read(path), args.web.resolve(), args.demo_src)
        projects[locale] = data
        (output / f"spaces-{locale}.json").write_text(
            json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n"
        )
    for ru, en in zip(projects["ru"]["spaces"], projects["en"]["spaces"]):
        assert ru["id"] == en["id"]
        for key in ("rooms", "folders", "materials", "posts"):
            assert [row["id"] for row in ru[key]] == [row["id"] for row in en[key]], (ru["id"], key)


if __name__ == "__main__":
    main()
