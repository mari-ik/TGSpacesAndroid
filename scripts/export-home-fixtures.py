"""Project the pinned bilingual web exports into offline Android Home fixtures."""

import argparse
import hashlib
import json
import re
from pathlib import Path, PurePosixPath


SOURCE_COMMIT = "ad52ca64637795552ec31cca39345ea9c89fc5b3"
SOURCE_DIGESTS = {
    "ru": "5ed7594bf190bd624f96595349cf67b1effe87303316ffdfbf18ca61b0c8ab43",
    "en": "91f31645dc4fb747886f7da32b19abc4634f1e27e0b08fc3ccbef1fe9c312479",
}
WEB_SOURCE_DIGESTS = {
    "assistant-directory.js": "5d8cdbb28f2eda5e28342089beac43d3bbb3492ed7a57ee5f66aed74af3d76e5",
    "assistant-model-connection.js": "adaa07e44ca05a2240a4d75cc73e91698f1b206c5aa07358c361157ba6c3371c",
    "locales/en.json": "205b515c6f9bb51ae1eadb47ea6c5a9fea6878079a69b97af27121f946c40d5c",
}
DEFAULT_SHORTCUTS = ["spaces", "chat:artem", "saved", "assistant", "updates"]
KINDS = ("miniapps", "bots", "assistants")
PERSONAL_ASSISTANTS = ("mira", "writer")
TRANSLATABLE = re.compile(r"i18nText\('([^'\\]*)'\)")


def require(condition, message):
    if not condition:
        raise ValueError(message)


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write_or_check(path, data, check):
    encoded = (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
    if check:
        require(path.is_file() and path.read_bytes() == encoded, f"Fixture differs: {path}")
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(encoded)


def read_reference(directory, language):
    manifest = read_json(directory / "manifest.json")
    require(manifest["sourceCommit"] == SOURCE_COMMIT, "Unexpected web commit")
    entry = manifest["files"][language]
    expected_name = f"raw-{language}.json"
    require(entry["file"] == expected_name, "Unexpected export path")
    payload = (directory / expected_name).read_bytes()
    digest = hashlib.sha256(payload).hexdigest()
    require(digest == SOURCE_DIGESTS[language] == entry["sha256"], f"Wrong {language} snapshot")
    require(len(payload) == entry["bytes"], f"Wrong {language} snapshot length")
    snapshot = json.loads(payload)
    require(snapshot["language"] == language, f"Wrong language in {expected_name}")
    return snapshot


def validate_web_sources(web):
    for path, expected in WEB_SOURCE_DIGESTS.items():
        actual = hashlib.sha256((web / path).read_bytes()).hexdigest()
        require(actual == expected, f"Unexpected pinned web source: {path}")


def assistant_strings(web):
    source = (web / "assistant-directory.js").read_text(encoding="utf-8")
    prompts, _, _ = source.partition(" function conversation(")
    prompts = prompts.rsplit(" const prompts=", 1)[1]
    _, _, tail = source.partition("}else answer=(a.id==='writer'?")
    answers = tail.split(")[index];", 1)[0]
    question_groups = TRANSLATABLE.findall(prompts)
    answer_groups = TRANSLATABLE.findall(answers)
    require(len(question_groups) == 9 and len(answer_groups) == 6, "Unexpected prompt layout")
    question_groups = question_groups[3:]
    plan_source = (web / "assistant-model-connection.js").read_text(encoding="utf-8")
    plan_values = re.search(
        r"ASSISTANT_MODEL_PLAN=Object\.freeze\(\{priceStars:(\d+),periodDays:(\d+),requests:(\d+)\}\)",
        plan_source,
    )
    require(plan_values is not None, "Missing assistant plan in web reference")
    plan = dict(zip(("priceStars", "periodDays", "requests"), map(int, plan_values.groups())))
    require(plan == {"priceStars": 300, "periodDays": 30, "requests": 500}, "Unexpected plan")
    prompts = {}
    for index, key in enumerate(("writer", "mira")):
        first = index * 3
        prompts[key] = zip(question_groups[first:first + 3], answer_groups[first:first + 3])
    return plan, {key: list(pairs) for key, pairs in prompts.items()}


def asset(assets, web, name, path):
    if not path:
        return None
    relative = PurePosixPath(path)
    require(
        relative.parts[0] == "assets" and ".." not in relative.parts,
        f"Unexpected local asset path: {path}",
    )
    file = web.joinpath(*relative.parts)
    require(file.is_file(), f"Missing asset: {path}")
    entry = {"source": f"web/{relative}", "sha256": hashlib.sha256(file.read_bytes()).hexdigest()}
    require(name not in assets or assets[name] == entry, f"Asset key collision: {name}")
    assets[name] = entry
    return name


def home(snapshot, translate, assets, web):
    state = snapshot["state"]
    contacts = {contact["id"]: contact for contact in state["contacts"]}
    chats = {chat["id"]: chat for chat in state["chats"]}
    artem = contacts["artem"]
    updates = chats["design-feedback"]
    require(updates["spaceId"] == "design", "Unexpected Telegram updates source")
    require(snapshot["initialDashboard"]["shortcuts"] == DEFAULT_SHORTCUTS, "Unexpected defaults")
    require(
        (snapshot["initialUi"]["section"], snapshot["initialUi"]["homeTab"]) == ("home", "overview"),
        "Unexpected default route",
    )
    shortcut_details = {
        "spaces": ("Мои пространства", "Все мои пространства", "layers", "spaces"),
        "chat:artem": (artem["name"], "Личный чат", "chat", "chat:artem"),
        "saved": ("Сохранённое", "Заметки и списки", "bookmark", "saved"),
        "assistant": ("Мой ассистент", "Личный помощник", "bot", "assistant:personal"),
        "updates": ("Обновления Telegram", "Telegram", "send", "chat:design-feedback"),
    }
    shortcuts = []
    for key in DEFAULT_SHORTCUTS:
        title, subtitle, icon, destination = shortcut_details[key]
        label = title if key == "chat:artem" else translate(title)
        if key == "saved" and snapshot["language"] == "ru":
            label = "Избранное"
        shortcuts.append({
            "id": key,
            "label": label,
            "subtitle": translate(subtitle),
            "icon": icon,
            "destination": destination,
            "logo": asset(assets, web, "home_avatar_artem", artem["avatar"]) if key == "chat:artem" else None,
            "unread": (updates["unread"] if key == "updates" else
                       chats["artem"]["unread"] if key == "chat:artem" else 0),
        })
    features = []
    for key, title, summary, icon, destination in (
        ("premium", "Premium", "Подписка Telegram", "sparkle", "info:premium"),
        ("stars", "Stars", "Покупки и подарки", "star", "info:stars"),
        ("gifts", "Подарки", "Полученные", "gift", "profile-gifts"),
        ("wallet", "Кошелёк", "TON и крипто", "ton", "market:miniapps:wallet"),
        ("fragment", "Fragment", "Имена и номера", "fragment", "info:fragment"),
        ("cocoon", "Cocoon", "Вычисления", "ton", "market:miniapps:cocoon"),
    ):
        installed = key in state["settings"]["installedApps"] if key in ("wallet", "cocoon") else None
        features.append({
            "id": key,
            "title": translate(title),
            "summary": translate(summary),
            "icon": icon,
            "destination": destination,
            "installed": installed,
            "logo": asset(assets, web, "home_cocoon", "assets/home/cocoon.svg") if key == "cocoon" else None,
        })
    categories = [
        {"id": key, "label": translate(label), "kind": kind, "tag": translate(tag), "icon": icon}
        for key, label, kind, tag, icon in (
            ("bots", "Боты", "bots", "", "chat"),
            ("miniapps", "Мини-аппы", "miniapps", "", "grid"),
            ("assistants", "Ассистенты", "assistants", "", "sparkle"),
            ("work", "Работа", "bots", "Планирование", "briefcase"),
        )
    ]
    return {
        "shortcuts": shortcuts,
        "features": features,
        "marketBanner": {
            "title": translate("Telegram под ваши задачи"),
            "subtitle": translate("Боты, мини-аппы и ассистенты"),
            "logo": asset(assets, web, "home_market_puzzle", "assets/home/puzzle.svg"),
        },
        "marketCategories": categories,
    }


def catalog(snapshot, assets, web):
    settings = snapshot["state"]["settings"]
    installed = {
        "miniapps": settings["installedApps"],
        "bots": settings["installedBots"],
        "assistants": settings["installedExternalAssistants"] + settings["assistants"]["installed"],
    }
    require(installed == {"miniapps": ["trail", "focus", "wallet"], "bots": [], "assistants": ["mira"]},
            "Unexpected installed catalog")
    entries = []
    seen = set()
    for item in snapshot["catalogs"]["extensions"]:
        kind = item["type"]
        key = item["id"]
        identity = (kind, key)
        require(kind in KINDS and identity not in seen, f"Unexpected catalog entry: {identity}")
        seen.add(identity)
        if item.get("catalogHidden") or (kind == "assistants" and key not in PERSONAL_ASSISTANTS):
            continue
        public = kind == "assistants" or not item.get("legacy")
        if not public and key not in installed[kind]:
            continue
        reviews = [
            {"author": review["author"], "rating": review["rating"], "date": review["date"], "text": review["text"]}
            for review in item.get("reviews", [])
        ]
        entries.append({
            "id": key,
            "kind": kind,
            "public": public,
            "name": item["name"],
            "tagline": item["tagline"],
            "description": item["description"],
            "icon": item["icon"],
            "logo": asset(assets, web, f"extension_{key}", item.get("logo")),
            "tint": item["tint"],
            "letter": item.get("letter"),
            "developer": item["developer"],
            "official": bool(item.get("officialTelegram")),
            "tags": item["tags"],
            "searchNames": item.get("searchNames", []),
            "username": item.get("username"),
            "rating": float(item.get("rating") or 4.7),
            "ratingCount": item.get("ratingCount") or 1400,
            "downloads": item.get("downloads") or 98000,
            "rankingDownloads": item.get("downloads") or 0,
            "rankingRating": float(item.get("rating") or 0),
            "features": item["features"],
            "previewTasks": item.get("previewTasks", []),
            "reviews": reviews,
        })
    require(
        [item["id"] for item in entries if item["kind"] == "assistants"] == list(PERSONAL_ASSISTANTS),
        "Unexpected public assistants",
    )
    counts = {kind: sum(item["public"] and item["kind"] == kind for item in entries) for kind in KINDS}
    require(counts == {"miniapps": 5, "bots": 6, "assistants": 2}, f"Unexpected public catalog: {counts}")
    return {"defaultKind": "miniapps", "entries": entries, "installed": installed}


def assistants(snapshot, translate, plan, prompts):
    state = snapshot["state"]
    settings = state["settings"]["assistants"]
    require(not settings["preferred"] and "modelConnection" not in settings, "Unexpected assistant state")
    return {
        "scopeId": f"profile:{state['profile']['id']}",
        "preferredId": "mira",
        "plan": plan,
        "modes": [
            {"id": key, "title": translate(title), "subtitle": translate(subtitle), "icon": icon}
            for key, title, subtitle, icon in (
                ("telegram", "Через Telegram", "Без API-ключа", "send"),
                ("own", "Своё подключение", "Ваш сервис и модель", "sliders"),
            )
        ],
        "conversations": {
            key: {
                "requiresModel": key == "writer",
                "prompts": [
                    {"id": index, "question": translate(question), "answer": translate(answer)}
                    for index, (question, answer) in enumerate(prompts[key])
                ],
            }
            for key in PERSONAL_ASSISTANTS
        },
    }


def validate_pair(ru, en):
    for section in ("shortcuts", "features", "marketCategories"):
        require(
            [item["id"] for item in ru["home"][section]] == [item["id"] for item in en["home"][section]],
            f"Language-dependent Home identities in {section}",
        )
    catalog_identities = [
        [
            (entry["kind"], entry["id"], entry["public"], entry["official"], entry["logo"])
            for entry in project["catalog"]["entries"]
        ]
        for project in (ru, en)
    ]
    require(catalog_identities[0] == catalog_identities[1], "Language-dependent catalog identities")
    require(ru["catalog"]["installed"] == en["catalog"]["installed"], "Language-dependent installation")
    require(ru["assistants"]["scopeId"] == en["assistants"]["scopeId"], "Language-dependent assistant scope")
    for key in PERSONAL_ASSISTANTS:
        ru_prompts = ru["assistants"]["conversations"][key]["prompts"]
        en_prompts = en["assistants"]["conversations"][key]["prompts"]
        require(
            len(ru_prompts) == len(en_prompts) == 3 and all(
                left["question"] != right["question"] and left["answer"] != right["answer"]
                for left, right in zip(ru_prompts, en_prompts)
            ),
            f"Missing bilingual examples for {key}",
        )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reference-dir", required=True, type=Path)
    parser.add_argument("--web-root", required=True, type=Path, help="Pinned web checkout or git archive root")
    parser.add_argument("--output-dir", required=True, type=Path)
    parser.add_argument("--check", action="store_true", help="Verify outputs without writing")
    args = parser.parse_args()

    web = args.web_root / "web"
    validate_web_sources(web)
    english = read_json(web / "locales" / "en.json")
    plan, prompts = assistant_strings(web)
    assets = {}
    projects = {}
    for language in SOURCE_DIGESTS:
        snapshot = read_reference(args.reference_dir, language)

        def translate(message, language=language):
            return english.get(message, message) if language == "en" else message

        projects[language] = {
            "schemaVersion": 1,
            "referenceCommit": SOURCE_COMMIT,
            "language": language,
            "home": home(snapshot, translate, assets, web),
            "catalog": catalog(snapshot, assets, web),
            "assistants": assistants(snapshot, translate, plan, prompts),
        }
    validate_pair(projects["ru"], projects["en"])
    for language, project in projects.items():
        write_or_check(args.output_dir / f"home-{language}.json", project, args.check)
    write_or_check(
        args.output_dir / "home-assets.json",
        {
            "schemaVersion": 1,
            "referenceCommit": SOURCE_COMMIT,
            "referenceSha256": SOURCE_DIGESTS,
            "webSourceSha256": WEB_SOURCE_DIGESTS,
            "assets": assets,
        },
        args.check,
    )


if __name__ == "__main__":
    main()
