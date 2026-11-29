"""Project the approved offline web fixtures into Android profile data."""

import argparse
import hashlib
import json
from pathlib import Path
import re
from drawable_assets import copy_drawable

COMMIT = "ad52ca64637795552ec31cca39345ea9c89fc5b3"
DIGESTS = {
    "ru": "5ed7594bf190bd624f96595349cf67b1effe87303316ffdfbf18ca61b0c8ab43",
    "en": "91f31645dc4fb747886f7da32b19abc4634f1e27e0b08fc3ccbef1fe9c312479",
}
SPACES = ("personal", "design", "astra-team", "creator-studio")
EXISTING = {
    "assets/avatar-lina.jpg": "avatar_lina",
    "assets/avatar-artem.jpg": "home_avatar_artem",
    "assets/spaces/lina-monaco.webp": "space_lina",
}
GIFT_ART = {
    "balance": "gift_balance",
    "diamond-ring": "gift_ring",
    "growth-point": "gift_growth",
    "heart-locket": "gift_heart",
    "eternal-rose": "gift_rose",
    "toy-bear": "gift_bear",
}
GIFT_NAMES = {
    "heart-locket": "Heart Locket",
    "diamond-ring": "Diamond Ring",
    "eternal-rose": "Eternal Rose",
    "toy-bear": "Toy Bear",
}
ICONS = ("arrow", "back", "bookmark", "bot", "check", "down", "image", "layers",
         "more", "phone", "share", "video")


def artwork(path, web, target, manifest):
    if not isinstance(path, str) or not path.startswith("assets/"):
        return ""
    source = (web / path).resolve()
    if not source.is_relative_to((web / "assets").resolve()):
        raise ValueError(f"Invalid asset path: {path}")
    if source.suffix.lower() not in {".jpg", ".jpeg", ".png", ".webp"}:
        return ""
    name = EXISTING.get(path) or "identity_" + re.sub(r"[^a-z0-9]+", "_", source.stem.lower())
    digest = hashlib.sha256(source.read_bytes()).hexdigest()
    asset = {"source": path, "sha256": digest}
    if name in manifest and manifest[name] != asset:
        raise ValueError(f"Asset name is ambiguous: {name}")
    manifest[name] = asset
    if path not in EXISTING:
        copy_drawable(source, target / (name + source.suffix.lower()))
    return name


def preference(source, subprofile):
    rule = source.get("profileAccess", {})
    return {
        "audience": rule.get("audience", "everyone" if source.get("publicProfile", True) else "nobody"),
        "contexts": rule.get("contextIds", ["personal"]),
        "wall": not subprofile and source.get("publicProfile", True),
        "career": source.get("showCareer", True) and not subprofile,
        "spaces": source.get("showSpaces", True),
        "mainLink": source.get("showMainProfile", False),
        "gifts": source.get("showGifts", True),
    }


def web_context_tones(web):
    source = (web / "communication-model.js").read_text(encoding="utf-8")
    tones = re.search(r"\bconst tones\s*=\s*\{([^}]+)\}", source)
    fallback = re.search(r'tones\[id\]\s*\|\|\s*"(#[0-9a-fA-F]{6})"', source)
    if not tones or not fallback:
        raise ValueError("Unable to read the pinned web context palette")
    palette = dict(re.findall(r'([a-zA-Z0-9_]+)\s*:\s*"(#[0-9a-fA-F]{6})"', tones.group(1)))
    if "personal" not in palette:
        raise ValueError("The pinned web context palette has no personal tone")
    return palette, fallback.group(1)


def export(reference, language, art, header_tones, fallback_tone):
    source = (reference / f"raw-{language}.json").read_bytes()
    if hashlib.sha256(source).hexdigest() != DIGESTS[language]:
        raise ValueError(f"Unexpected snapshot for {language}")
    snapshot = json.loads(source)
    state = snapshot["state"]
    settings = state["settings"]
    items = {gift["id"]: gift for gift in settings["gifts"]["items"]}
    published = {space["id"]: space for space in state["spaces"] if not space.get("demoHidden")}
    if set(published) != set(SPACES):
        raise ValueError("The available spaces no longer match the pinned profile slice")
    spaces = [
        {"id": sid, "title": published[sid]["name"], "description": published[sid]["description"],
         "image": art(published[sid].get("logo")), "tint": published[sid].get("color", ""),
         "public": published[sid]["visibility"] == "public"}
        for sid in SPACES
    ]

    def decoration(gift_id, person_id):
        if not gift_id:
            return ""
        item = items[gift_id]
        if item["ownerType"] != "profile" or item["ownerId"] != person_id:
            raise ValueError(f"Gift owner mismatch: {gift_id}")
        return GIFT_ART[item["designId"]]

    def person(profile, identity_id, identity_label, preferences, own, subprofile, space_ids, gift_source):
        owner_id = profile["id"]
        return {
            "id": identity_id,
            "owned": own,
            "subprofile": subprofile,
            "identityLabel": identity_label,
            **{key: profile.get(key, "") for key in
               ("name", "username", "occupation", "bio", "about", "city", "status", "emojiStatus")},
            "tint": profile.get("color", ""),
            "photo": art(profile.get("avatar")),
            "nameGift": decoration(gift_source.get("statusGiftId"), owner_id),
            "avatarGift": decoration(gift_source.get("avatarGiftId"), owner_id),
            "nameGiftId": gift_source.get("statusGiftId") or "",
            "avatarGiftId": gift_source.get("avatarGiftId") or "",
            "privacy": preference(preferences, subprofile),
            "websiteLabel": profile.get("website", "").removeprefix("https://"),
            "interests": [tag.strip() for tag in profile.get("interests", "").split(",") if tag.strip()],
            "skills": profile.get("skills", []),
            "experience": profile.get("experience", []),
            "openToWork": profile.get("openToWork", False),
            "spaceIds": list(dict.fromkeys(sid for sid in space_ids if sid in published)),
            "contextIds": profile.get("contextIds", []),
            "savedContact": profile.get("saved", False),
        }

    profiles = []
    roles = {role["id"]: role for role in state["roles"]}
    for identity in snapshot["presentation"]["identities"]:
        identity_id, profile = identity["id"], identity["profile"]
        main = identity_id == "personal"
        exported = person(
            profile, identity_id, identity["label"], settings if main else profile.get("preferences", {}),
            True, not main, (sid for sid in SPACES if published[sid].get("roleId", "personal") == identity_id),
            settings["gifts"] if main else {},
        )
        gradient = roles.get(identity_id, {}).get("gradientColor", "")
        exported["headerTint"] = gradient if isinstance(gradient, str) and re.fullmatch(
            r"#[0-9a-fA-F]{6}", gradient,
        ) else header_tones.get(identity_id, fallback_tone)
        profiles.append(exported)

    for contact in snapshot["presentation"]["contacts"]:
        profile = contact["profile"]
        ids = [*profile.get("spaceIds", []), *(item["spaceId"] for item in profile.get("memberships", []))]
        profiles.append(person(
            profile, contact["id"], "", profile.get("privacy", {}), False,
            profile.get("kind") == "subprofile", ids, profile,
        ))
    if len({profile["id"] for profile in profiles}) != len(profiles):
        raise ValueError("Duplicate profile IDs")

    contacts = {profile["id"] for profile in profiles if not profile["owned"]}
    releases = {release["id"]: release for release in settings["gifts"]["releases"]
                if release["status"] == "published"}
    gifts = []
    for gift in items.values():
        if gift["ownerType"] != "profile" or any(gift.get(flag) for flag in ("demoHidden", "hidden", "deleted")):
            continue
        design = gift["designId"]
        owner = gift["ownerId"]
        if design not in GIFT_ART or owner not in contacts | {"lina"}:
            continue
        release = releases.get(gift.get("releaseId"))
        gifts.append({
            "id": gift["id"],
            "profileId": "personal" if owner == "lina" else owner,
            "title": release["name"] if release else GIFT_NAMES[design],
            "author": published[release["spaceId"]]["name"] if release else "Telegram",
            "authorSpaceId": release["spaceId"] if release else "design",
            "artwork": GIFT_ART[design],
            "visible": bool(gift.get("visible")),
            "onShowcase": bool(gift.get("visible") and gift.get("featured")),
        })
    posts = [
        {"id": item["id"], "authorId": "personal" if item["author"] == "lina" else item["author"],
         "text": item["text"], "time": item["time"], "image": art(next(iter(item.get("images", [])), "")),
         "audience": item.get("audience", "public"),
         "likes": item.get("likes", 0), "comments": len(item.get("comments", [])),
         "liked": item.get("liked", False)}
        for item in state["posts"]
        if item.get("roleId", "personal") == "personal" and not item.get("spaceId")
        and (item["author"] == "lina" or item["author"] in contacts)
    ]
    return {"referenceCommit": COMMIT, "language": language, "profiles": profiles, "spaces": spaces,
            "posts": posts, "gifts": gifts}


def icons(web, images):
    source = (web / "ui-kit.js").read_text(encoding="utf-8")
    images.mkdir(parents=True, exist_ok=True)
    for key in ICONS:
        path = re.search(rf'^  {key}:\s*"([^"]+)"', source, re.MULTILINE).group(1)
        vector = (
            '<vector xmlns:android="http://schemas.android.com/apk/res/android" '
            'android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">\n'
            '    <path android:fillColor="#00000000" android:strokeColor="#FFFFFFFF" android:strokeWidth="1.7" '
            f'android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{path}" />\n'
            '</vector>\n'
        )
        (images / f"identity_ic_{key}.xml").write_text(vector, encoding="utf-8", newline="\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reference-dir", type=Path, required=True)
    parser.add_argument("--web-root", type=Path, required=True)
    parser.add_argument("--output-root", type=Path, required=True)
    args = parser.parse_args()
    web = args.web_root / "web"
    module = args.output_root / "concept-demo/src/main"
    data = module / "assets/identity"
    images = module / "res/drawable-nodpi"
    data.mkdir(parents=True, exist_ok=True)
    images.mkdir(parents=True, exist_ok=True)
    icons(web, module / "res/drawable")
    manifest = {}
    header_tones, fallback_tone = web_context_tones(web)
    exports = {}
    for language in DIGESTS:
        exports[language] = export(args.reference_dir, language,
                                   lambda path: artwork(path, web, images, manifest), header_tones, fallback_tone)
    for key in ("profiles", "spaces", "posts", "gifts"):
        if [item["id"] for item in exports["ru"][key]] != [item["id"] for item in exports["en"][key]]:
            raise ValueError(f"Profile export identifiers differ between languages: {key}")
    for language, result in exports.items():
        (data / f"profile-{language}.json").write_text(
            json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n",
        )
    docs = args.output_root / "docs"
    docs.mkdir(parents=True, exist_ok=True)
    (docs / "identity-assets.json").write_text(
        json.dumps({"referenceCommit": COMMIT, "assets": manifest}, indent=2) + "\n",
        encoding="utf-8", newline="\n",
    )


if __name__ == "__main__":
    main()
