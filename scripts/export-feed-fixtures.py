#!/usr/bin/env python3
"""Project localized Live, wall and Saved Messages data from the pinned web export."""
import argparse
import hashlib
import json
from pathlib import Path
from drawable_assets import copy_drawable

from runpy import run_path
source_contract = run_path(str(Path(__file__).with_name("export-home-fixtures.py")))
SOURCE_COMMIT = source_contract["SOURCE_COMMIT"]
SOURCE_DIGESTS = source_contract["SOURCE_DIGESTS"]


def visible(item):
    return not any(item.get(key) for key in ("demoHidden", "hidden", "deleted"))


def owned_author(author_id, state):
    return author_id == state["profile"]["id"] or any(
        author_id == "sub:" + role["id"] for role in state["roles"]
    )


def role_archive_post(post, state):
    return ((post.get("roleId") or "personal") != "personal" and not post.get("spaceId")
            and owned_author(post.get("author", ""), state))


def publication_metadata(post, state, edition=None):
    author_id = post.get("author", "")
    source_id = ""
    source_name = (edition or {}).get("publisher", "")
    source_kind = ""
    for space in state["spaces"]:
        if visible(space) and any(item["id"] == post["id"] for item in space["hub"]["posts"]):
            source_kind, source_id, source_name = "space", space["id"], space["name"]
            break
    if not source_kind:
        if owned_author(author_id, state):
            source_kind = "profile"
            role_id = author_id[4:] if author_id.startswith("sub:") else post.get("roleId", "personal")
            role = next((role for role in state["roles"] if role["id"] == role_id and visible(role)), None)
            source_id = role["id"] if role else "personal"
            source_name = (role["profile"] if role else state["profile"])["name"]
        else:
            person = next((contact for contact in state["contacts"]
                           if contact["id"] == author_id and visible(contact)), None)
            if person:
                source_kind, source_id, source_name = "profile", author_id, person["name"]
    comments = post.get("comments") or (edition or {}).get("demoComments", [])
    return {
        "sourceKind": source_kind, "sourceId": source_id, "sourceName": source_name,
        "time": post.get("time", ""), "audience": post.get("audience", "public"),
        "text": post.get("text", ""),
        "likes": post.get("likes", 0), "liked": bool(post.get("liked")),
        "views": str(post.get("views", "")),
        "comments": [
            {"authorId": item.get("authorId", ""), "name": item.get("name", ""),
             "text": item["text"], "time": item.get("time", ""), "own": bool(item.get("own"))}
            for item in comments if visible(item) and item.get("text")
        ],
    }


def fixtures(reference, web, app):
    media = app / "res/drawable-nodpi"
    media.mkdir(parents=True, exist_ok=True)
    copied_assets = {}

    def project(value):
        if isinstance(value, dict):
            return {key: project(child) for key, child in value.items()
                    if key not in {"url", "href", "chatLink", "externalUrl", "auth"}}
        if isinstance(value, list):
            return [project(child) for child in value]
        if not isinstance(value, str) or not value.startswith("assets/"):
            return value
        path = (web / value).resolve()
        if not path.is_relative_to(web) or not path.is_file():
            raise ValueError(f"Missing pinned artwork: {value}")
        if path.suffix.lower() not in (".png", ".jpg", ".webp", ".jpeg"):
            raise ValueError(f"Unsupported image format in Live: {value}")
        key = "feed_" + hashlib.sha256(path.read_bytes()).hexdigest()[:20]
        if key not in copied_assets:
            suffix = ".jpg" if path.suffix.lower() == ".jpeg" else path.suffix.lower()
            copy_drawable(path, media / (key + suffix))
            copied_assets[key] = value
        return key

    result = {}
    for language, digest in SOURCE_DIGESTS.items():
        raw_file = reference / f"raw-{language}.json"
        payload = raw_file.read_bytes()
        if hashlib.sha256(payload).hexdigest() != digest:
            raise ValueError(f"Unrecognized source export: {raw_file}")
        raw = json.loads(payload)
        state = raw["state"]
        active_contexts = {"personal", *(role["id"] for role in state["roles"] if visible(role))}
        kits = {kit["id"]: kit for kit in raw["shortKits"]}
        visible_ids = raw["visibleLivePostIds"]
        if len(visible_ids) != len(set(visible_ids)) or any(key not in kits for key in visible_ids):
            raise ValueError(f"Invalid Live order in {language}")
        hubs = [
            dict(post, spaceId=space["id"]) for space in state["spaces"] if visible(space)
            for post in space["hub"]["posts"] if visible(post)
        ]
        canonical = {post["id"]: post for post in [*state["posts"], *hubs] if visible(post)}
        live = [dict(kits[key], metadata=publication_metadata(canonical[key], state, kits[key]))
                for key in visible_ids]
        wall = [
            dict(post, metadata=publication_metadata(post, state)) for post in state["posts"]
            if visible(post) and (post.get("roleId") in active_contexts or role_archive_post(post, state))
        ]
        spaces = [dict(post, metadata=publication_metadata(post, state)) for post in hubs]
        result[language] = project({
            "schemaVersion": 1,
            "referenceCommit": SOURCE_COMMIT,
            "language": language,
            "live": live,
            "wall": wall,
            "spaces": spaces,
            "collections": state["collections"],
            "savedChecklists": state["settings"]["organizer"]["checklists"],
            "notes": state["notes"],
        })
    for key in ("live", "wall", "spaces", "collections", "savedChecklists", "notes"):
        if [item["id"] for item in result["ru"][key]] != [item["id"] for item in result["en"][key]]:
            raise ValueError(f"Unmatched RU/EN entries in {key}")
    target = app / "assets/feed"
    target.mkdir(parents=True, exist_ok=True)
    documents = app / "assets/saved"
    documents.mkdir(parents=True, exist_ok=True)
    for language, data in result.items():
        for stem in ("project-brief", "travel-checklist"):
            filename = stem + (".en.txt" if language == "en" else ".txt")
            content = (web / "assets" / filename).read_text(encoding="utf-8")
            (documents / filename).write_text(content.rstrip("\n") + "\n", encoding="utf-8", newline="\n")
        (target / f"feed-{language}.json").write_text(
            json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")
    print(f"Projected {len(result['ru']['live'])} Live publications, {len(result['ru']['wall'])} wall records "
          f"and {len(copied_assets)} local illustrations.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reference", type=Path)
    parser.add_argument("web", type=Path)
    parser.add_argument("app", type=Path)
    args = parser.parse_args()
    fixtures(args.reference.resolve(), args.web.resolve(), args.app.resolve())


if __name__ == "__main__":
    main()
