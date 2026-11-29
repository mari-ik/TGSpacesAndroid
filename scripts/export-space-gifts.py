#!/usr/bin/env python3
"""Export space-owned gifts and public brand collections from the pinned demo."""
import argparse
import hashlib
import json
from pathlib import Path

SOURCE = "ad52ca64637795552ec31cca39345ea9c89fc5b3"
HASHES = {
    "ru": "5ed7594bf190bd624f96595349cf67b1effe87303316ffdfbf18ca61b0c8ab43",
    "en": "91f31645dc4fb747886f7da32b19abc4634f1e27e0b08fc3ccbef1fe9c312479",
}
SPACES = {"design", "personal", "astra-team", "creator-studio"}
MEMBERS = {"owner", "admin", "member"}
ART = {
    "growth-point": ("gift_growth", "growth-point.webp"),
    "balance": ("gift_balance", "balance.webp"),
    "patriki-coffee": ("gift_coffee", "patriki-coffee.webp"),
    "heart-locket": ("gift_heart", "heart-locket-v2.webp"),
    "eternal-rose": ("gift_rose", "eternal-rose-v2.webp"),
    "toy-bear": ("gift_bear", "toy-bear-v2.webp"),
    "diamond-ring": ("gift_ring", "diamond-ring-v2.webp"),
}


def available(value):
    return not any(value.get(key) for key in ("demoHidden", "hidden", "deleted"))


def projection(raw, web, existing_art):
    state = raw["state"]
    store = state["settings"]["gifts"]
    spaces = {space["id"]: space for space in state["spaces"] if available(space)}
    if set(spaces) != SPACES:
        raise ValueError("Unexpected visible space directory")
    approved = {
        (app["id"], app["spaceId"])
        for app in store["applications"] if available(app) and app["status"] == "approved"
    }
    products = {}
    inventories = {key: [] for key in spaces}
    displays = store.get("spaceDisplays", {})
    for gift in raw["catalogs"]["standardGifts"]:
        gift_id = gift["id"]
        author = gift["authorId"]
        products[gift_id] = {
            "id": gift_id, "authorId": author, "author": gift["authorName"], "name": gift["name"],
            "caption": gift["caption"], "limited": False, "supply": 0, "issued": 0, "stars": 0,
        }
        validate_art(gift_id, gift["image"], web, existing_art)
    for edition in store["releases"]:
        space = spaces.get(edition.get("spaceId"))
        if (not space or not available(edition) or edition["status"] != "published"
                or (edition["applicationId"], space["id"]) not in approved
                or space["visibility"] != "public" and space["membership"] not in MEMBERS):
            continue
        issued, supply = edition["issued"], edition["supply"]
        if not (isinstance(issued, int) and isinstance(supply, int) and 0 <= issued <= supply):
            raise ValueError(f"Invalid edition supply: {edition['id']}")
        gift_id = edition["id"]
        if gift_id in products:
            raise ValueError(f"Duplicate edition: {gift_id}")
        products[gift_id] = {
            "id": gift_id, "authorId": space["id"], "author": space["name"], "name": edition["name"],
            "caption": edition["description"], "limited": True, "supply": supply,
            "issued": issued, "stars": edition["priceStars"],
        }
        validate_art(gift_id, edition["image"], web, existing_art)

    for item in store["items"]:
        if item["ownerType"] != "space" or item["ownerId"] not in spaces or not available(item):
            continue
        design = products.get(item["designId"])
        if not design or item.get("releaseId", "") != (design["id"] if design["limited"] else ""):
            raise ValueError(f"Invalid gift design reference: {item['id']}")
        serial = item.get("serial", 0)
        if design["limited"] and not 1 <= serial <= design["issued"]:
            raise ValueError(f"Invalid edition serial: {item['id']}")
        inventories[item["ownerId"]].append({
            "id": item["id"], "designId": design["id"], "sender": "" if item.get("anonymous") else item.get("fromName", ""),
            "anonymous": bool(item.get("anonymous")), "serial": serial,
            "visible": bool(item["visible"]), "showcase": bool(item["visible"] and item.get("featured")),
        })
    for space_id, items in inventories.items():
        items.sort(key=lambda item: products[item["designId"]]["authorId"] != space_id)

    for product in products.values():
        product["art"] = ART[product["id"]][0]
    return {
        "schemaVersion": 1, "language": raw["language"], "sourceCommit": SOURCE,
        "products": list(products.values()),
        "spaces": [
            {
                "id": space_id, "owned": inventories[space_id],
                "initialAvatar": displays.get(space_id, {}).get("avatarGiftId", ""),
                "initialName": displays.get(space_id, {}).get("statusGiftId", ""),
            }
            for space_id in spaces
        ],
    }


def validate_art(gift_id, reference, web, existing_art):
    resource, original = ART[gift_id]
    if reference != "assets/gifts/" + original:
        raise ValueError(f"Source artwork changed: {gift_id}")
    original_bytes = (web / reference).read_bytes()
    if original_bytes != (existing_art / (resource + ".webp")).read_bytes():
        raise ValueError(f"Existing Android artwork differs from reference: {resource}")


def identity(data):
    return (
        [(p["id"], p["authorId"], p["issued"], p["supply"], p["art"]) for p in data["products"]],
        [(s["id"], [(g["id"], g["designId"], g["serial"], g["visible"], g["showcase"])
                    for g in s["owned"]]) for s in data["spaces"]],
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reference", type=Path, required=True)
    parser.add_argument("--web", type=Path, required=True)
    parser.add_argument("--existing-art", type=Path, required=True)
    parser.add_argument("--demo-src", type=Path, required=True,
                        help="Output directory for the pinned base snapshot")
    args = parser.parse_args()
    datasets = {}
    for language, digest in HASHES.items():
        snapshot = (args.reference / f"raw-{language}.json").read_bytes()
        if hashlib.sha256(snapshot).hexdigest() != digest:
            raise ValueError("Pinned source drift: " + language)
        datasets[language] = projection(json.loads(snapshot), args.web, args.existing_art)
    if identity(datasets["ru"]) != identity(datasets["en"]):
        raise ValueError("Localized fixture identities differ")

    assets = args.demo_src / "assets/space-gifts"
    assets.mkdir(parents=True, exist_ok=True)
    for language, data in datasets.items():
        (assets / f"space-gifts-{language}.json").write_text(
            json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n"
        )


if __name__ == "__main__":
    main()
