"""Project the pinned chat histories and offline artwork used by the Android demo."""

import argparse
import hashlib
import json
import re
from drawable_assets import copy_drawable, drawable_file
from pathlib import Path

SOURCE_COMMIT = "ad52ca64637795552ec31cca39345ea9c89fc5b3"
DIGESTS = {
    "ru": "5ed7594bf190bd624f96595349cf67b1effe87303316ffdfbf18ca61b0c8ab43",
    "en": "91f31645dc4fb747886f7da32b19abc4634f1e27e0b08fc3ccbef1fe9c312479",
}
TINTS = {"purple": "#796ca0", "blue": "#54728f", "pink": "#9a6787"}

STORY_ARTWORK = {
    "assets/books.jpg": "feed_d0d8a3af212241dbdc6d",
    "assets/cabin.jpg": "feed_e35387073ed48b8ab001",
    "assets/cover.jpg": "identity_career_trail_cover",
    "assets/forest.jpg": "feed_7a774783a8646b899994",
    "assets/lake.jpg": "identity_lake",
    "assets/workspace.jpg": "identity_workspace",
}
CONTEXT_TINT = {"astra": "#b69af2", "north": "#8bc3a7", "creator": "#d69cc5"}


def project_stories(state, raw_spaces, spaces, contacts, artwork, language):
    artwork.shared.update(STORY_ARTWORK)
    results = []
    existing = set()
    for story in state["stories"]:
        if not visible(story):
            continue
        space_id = story.get("spaceId", "")
        is_space = story.get("publisherType") == "space"
        publisher = space_id if is_space else story.get("contactId")
        if (is_space and publisher not in spaces) or (not is_space and publisher not in contacts):
            continue
        role = raw_spaces.get(space_id, {}).get("roleId") or story.get("roleId") or "personal"
        results.append({
            "id": story["id"], "publisher": publisher, "space": is_space, "context": role,
            "image": artwork.drawable(story["image"]), "time": story["time"], "text": story["text"],
            "seen": bool(story.get("seen")),
        })
        existing.add(story["id"])
    for space_id, space in spaces.items():
        story_id = "context-story-" + space_id
        if story_id in existing or not raw_spaces[space_id].get("hub", {}).get("demoWorldRevision"):
            continue
        results.append({
            "id": story_id, "publisher": space_id, "space": True, "context": space["roleId"],
            "image": space["logo"], "time": "Today" if language == "en" else "Сегодня",
            "text": space["description"], "seen": bool(state["settings"].get("spaceStorySeen", {}).get(story_id)),
        })
    return results


def visible(record):
    return not any(record.get(flag) for flag in ("demoHidden", "hidden", "deleted"))


class Artwork:
    def __init__(self, web_root, drawable_dir, check):
        self.web_root = web_root.resolve()
        self.drawable_dir = drawable_dir
        self.check = check
        self.sources = {}
        self.shared = {}

    def drawable(self, relative):
        if not relative:
            return ""
        if relative in self.shared:
            return self.shared[relative]
        source = (self.web_root / relative).resolve()
        if not source.is_relative_to(self.web_root) or source.suffix not in {".png", ".webp", ".jpg"}:
            return ""
        key = "message_" + re.sub(r"[^a-z0-9]+", "_", source.stem.lower()).strip("_")
        if key in self.sources and self.sources[key] != source:
            raise ValueError(f"Duplicate message asset {key}")
        self.sources[key] = source
        return key

    def write(self):
        if not self.check:
            self.drawable_dir.mkdir(parents=True, exist_ok=True)
        for key, source in sorted(self.sources.items()):
            target = self.drawable_dir / (key + source.suffix)
            if self.check:
                if source.read_bytes() != drawable_file(target).read_bytes():
                    raise ValueError(f"Incorrect copy: {target}")
            else:
                copy_drawable(source, target)


def project_message(message, artwork):
    return {
        "id": message["id"],
        "text": message.get("text", ""),
        "title": message.get("title", ""),
        "time": message.get("time", ""),
        "date": message.get("dateLabel", ""),
        "sender": message.get("sender", ""),
        "forwardedFrom": message.get("forwardedFrom", ""),
        "photo": artwork.drawable(message.get("image")),
        "own": bool(message.get("own")),
    }


def needs_reply(thread, context, state):
    kind = thread["kind"]
    if kind == "channel":
        return False
    profile = state["profile"]
    role = next((entry["profile"] for entry in state["roles"] if entry["id"] == context), profile)
    names = {person["name"].split()[0].lower() for person in (profile, role) if person.get("name")}
    handles = {"@" + person["username"].lstrip("@").lower()
               for person in (profile, role) if person.get("username")}
    prefix = thread["id"] + ":"
    for key, history in state["messages"].items():
        if key != thread["id"] and not key.startswith(prefix):
            continue
        messages = [message for message in history if visible(message)]
        sent = {message["id"] for message in messages if message.get("own")}
        last_own = max((index for index, message in enumerate(messages) if message.get("own")), default=-1)
        for message in messages[last_own + 1:]:
            if kind == "direct":
                return True
            mentions = [item if isinstance(item, str) else item.get("id")
                        for item in (message.get("mentions") or [])]
            reply = message.get("replyTo")
            reply = reply.get("id") if isinstance(reply, dict) else reply
            content = message.get("text", "").lower()
            if profile["id"] in mentions or reply in sent or handles.intersection(re.findall(r"@?\w+", content)):
                return True
            if any(content.startswith(name) and re.match(r"[\s,!?»:]", content[len(name):]) for name in names):
                return True
    return False


def project_thread(thread, context, name, space, visible_at_start, can_write, artwork, state):
    thread_id = thread["id"]
    return {
        "id": thread_id,
        "kind": thread["kind"],
        "context": context,
        "spaceId": space["id"] if space else "",
        "spaceName": space["name"] if space else "",
        "name": name,
        "artwork": artwork.drawable(space.get("logo")) if space else "",
        "tint": TINTS.get(space.get("color", ""), "#54728f") if space else "#54728f",
        "visibleAtStart": visible_at_start,
        "canWrite": can_write,
        "needsReply": needs_reply(thread, context, state),
        "pinned": bool(thread.get("pinned")),
        "muted": bool(thread.get("muted")),
        "unread": int(thread.get("unread") or 0),
        "order": int(thread.get("order") or 0),
        "messages": [project_message(message, artwork)
                     for message in state["messages"].get(thread_id, []) if visible(message)],
    }


def project(raw, spaces, artwork, language, tag_ids):
    state = raw["state"]
    contexts = {entry["id"] for entry in raw["presentation"]["identities"]}
    contacts = {entry["id"]: entry["profile"] for entry in raw["presentation"]["contacts"]}
    raw_rooms = {entry["id"]: entry for entry in state["spaces"]}
    raw_chats = {entry["id"]: entry for entry in state["chats"]}
    for space in spaces["spaces"]:
        source_logo = raw_rooms[space["id"]].get("logo")
        if source_logo and space["logo"]:
            artwork.shared[source_logo] = space["logo"]
    threads = []
    for thread in state["chats"]:
        context = thread.get("roleId") or "personal"
        if thread["kind"] == "direct" and context in contexts and visible(thread) and thread["id"] in contacts:
            threads.append(project_thread(thread, context, contacts[thread["id"]]["name"],
                                          None, True, True, artwork, state))

    for space in spaces["spaces"]:
        source = raw_rooms[space["id"]]
        nested = {room["id"]: room for room in source["chats"]}
        folders = {folder["id"]: folder for folder in source.get("hub", {}).get("folders", [])}
        following = space["following"]
        for room in space["rooms"]:
            if not room["memberReadable"]:
                continue
            room_id = room["id"]
            room_info = nested[room_id]
            thread = {**raw_chats.get(room_id, {}), **room}
            mode = following["mode"]
            followed = (mode == "all" or mode == "written" and room["written"]
                        or mode == "selected" and room_id in following["ids"])
            can_write = room["kind"] == "group"
            if can_write and source.get("membership") not in ("owner", "admin"):
                can_write = room_info.get("access", {}).get("write") != "admins"
                for folder_id in room["folderIds"]:
                    seen = set()
                    while folder_id in folders and folder_id not in seen:
                        seen.add(folder_id)
                        folder = folders[folder_id]
                        if folder.get("access", {}).get("write") == "admins":
                            can_write = False
                        folder_id = folder.get("parentId")
            threads.append(project_thread(thread, space["roleId"], room["name"], source,
                                          followed, can_write, artwork, state))

    roles = {role["id"]: role for role in state["roles"]}
    for thread in threads:
        context = thread["context"]
        tint = roles.get(context, {}).get("gradientColor") or CONTEXT_TINT.get(context, "#bda0f4")
        thread["contextTint"] = "" if context == "personal" else tint
    stories = project_stories(state, raw_rooms, {space["id"]: space for space in spaces["spaces"]},
                             contacts, artwork, language)
    known = {thread["id"] for thread in threads}
    if len(known) != len(threads) or not {"artem", "sofia", "ivan", "design-feedback"} <= known:
        raise ValueError("Missing or duplicated conversation fixtures")
    return {
        "schemaVersion": 1,
        "sourceCommit": SOURCE_COMMIT,
        "language": language,
        "threads": threads,
        "stories": stories,
        "contacts": {contact_id: {"tags": [{"id": tag_ids[label], "label": label}
                                          for label in (contact.get("tags") or [])],
                                  "online": (contact.get("status") or "").lower() in ("онлайн", "online")}
                     for contact_id, contact in contacts.items() if contact.get("saved") is not False},
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reference", type=Path, required=True)
    parser.add_argument("--space-fixtures", type=Path, required=True)
    parser.add_argument("--web-root", type=Path, required=True)
    parser.add_argument("--android-main", type=Path, required=True)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    asset_dir = args.android_main / "assets" / "messaging"
    artwork = Artwork(args.web_root, args.android_main / "res" / "drawable-nodpi", args.check)
    structure = None
    if not args.check:
        asset_dir.mkdir(parents=True, exist_ok=True)
    sources = {}
    for language, expected in DIGESTS.items():
        source = (args.reference / f"raw-{language}.json").read_bytes()
        if hashlib.sha256(source).hexdigest() != expected:
            raise ValueError(f"Unexpected source digest for {language}")
        sources[language] = json.loads(source)
    tags = {language: {entry["id"]: entry["profile"].get("tags") or []
                       for entry in raw["presentation"]["contacts"]}
            for language, raw in sources.items()}
    originals = sorted({label for values in tags["ru"].values() for label in values})
    tag_ids = {"ru": {label: f"tag_{index}" for index, label in enumerate(originals)}, "en": {}}
    for key, labels in tags["ru"].items():
        translated = tags["en"][key]
        if len(labels) != len(translated):
            raise ValueError(f"Contact {key} has inconsistent tags between locales")
        for original, label in zip(labels, translated):
            tag = tag_ids["ru"][original]
            if tag_ids["en"].setdefault(label, tag) != tag:
                raise ValueError(f"Ambiguous translated contact tag {label}")
    for language, raw in sources.items():
        spaces = json.loads((args.space_fixtures / f"spaces-{language}.json").read_text(encoding="utf-8"))
        if spaces.get("sourceCommit") != SOURCE_COMMIT or spaces.get("language") != language:
            raise ValueError("Space fixtures must come from the same snapshot and language")
        result = project(raw, spaces, artwork, language, tag_ids[language])
        ids = ([story["id"] for story in result["stories"]], {
            thread["id"]: [message["id"] for message in thread["messages"]] for thread in result["threads"]
        })
        if structure is not None and structure != ids:
            raise ValueError("Conversation identities differ by language")
        structure = ids
        body = (json.dumps(result, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
        target = asset_dir / f"messages-{language}.json"
        if args.check:
            if target.read_bytes() != body:
                raise ValueError(f"Expected fixture content differs at {target}")
        else:
            target.write_bytes(body)
    artwork.write()


if __name__ == "__main__":
    main()
