#!/usr/bin/env python3
"""Exercise the consolidated Windows demo on an isolated Android emulator."""
import argparse
import json
import sys
from importlib import import_module
from pathlib import Path

gift = import_module("smoke-gifts")


class SpacesSmoke(gift.GiftSmoke):
    def action(self, caption, *, scroll=False):
        def node(tree):
            direct = tree.find(description=caption, clickable=True)
            if direct is not None:
                return direct
            found = next((view for view in tree.root.iter("node")
                          if view.get("package") == gift.PACKAGE and gift.rectangle(view)
                          and view.get("text", "").casefold() == caption.casefold()), None)
            while found is not None and found.get("clickable") != "true":
                found = tree.parents.get(found)
            return found

        if scroll:
            tree, button = self.find_with_scroll(node, caption)
        else:
            tree = self.wait(caption, lambda tree: node(tree) is not None)
            button = node(tree)
        self.tap(tree, button)

    def see(self, text):
        return self.wait(text, lambda tree: tree.find(text=text) is not None
                         or tree.find(description=text) is not None)

    def tap_text(self, caption):
        tree = self.see(caption)
        node = tree.find(text=caption)
        if node is None:
            node = tree.find(description=caption)
        left, top, right, bottom = gift.rectangle(node)
        self.adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))


    def start(self):
        self.adb("shell", "am", "force-stop", gift.PACKAGE)
        self.adb("shell", "am", "start", "-W", "-n", gift.COMPONENT)
        self.see("Быстрый доступ")

    def swipe_live(self, *, horizontal=False, forward=True):
        tree = self.hierarchy()
        if not horizontal:
            listing = next((node for node in tree.root.iter('node')
                            if node.get('class') == 'android.widget.ListView'
                            and node.get('scrollable') == 'true' and gift.rectangle(node)), None)
            if listing is not None:
                left, top, right, bottom = gift.rectangle(listing)
                x = round(left + (right - left) * .70)
                start, end = (.80, .22) if forward else (.22, .80)
                self.adb('shell', 'input', 'swipe', str(x), str(round(top + (bottom - top) * start)),
                         str(x), str(round(top + (bottom - top) * end)), '650')
                return
        scrollers = [gift.rectangle(node) for node in tree.root.iter("node")
                     if node.get("package") == gift.PACKAGE
                     and node.get("class") == "android.widget.ScrollView"
                     and node.get("scrollable") == "true" and gift.rectangle(node)]
        if not scrollers:
            raise gift.SmokeFailure("The Live publication pager is not visible")
        left, top, right, bottom = max(scrollers, key=lambda bounds:
                                       (bounds[2] - bounds[0]) * (bounds[3] - bounds[1]))
        width, height = right - left, bottom - top
        if horizontal:
            points = (left + width * .76, top + height * .47, left + width * .22, top + height * .47)
        else:
            x = right - width * .045
            start, finish = (.76, .24) if forward else (.24, .76)
            points = (x, top + height * start, x, top + height * finish)
        self.adb("shell", "input", "swipe", *(str(round(point)) for point in points), "310")


    def seek_live(self, caption, *, forward=True):
        for _ in range(15):
            tree = self.hierarchy()
            if tree.find(text=caption) is not None:
                return
            self.swipe_live(forward=forward)
        raise gift.SmokeFailure('Could not find Live publication: ' + caption)

    def run_checks(self):
        self.see_offline()

        print("Home and bilingual navigation", flush=True)
        self.start()
        self.action("Меню главной")
        self.tap_text("Язык")
        self.tap_text("English")
        self.see("Quick Access")
        self.action("Home menu")
        self.tap_text("Language")
        self.tap_text("Русский")
        self.see("Быстрый доступ")

        print("Open a local space from Quick Access", flush=True)
        self.action("Мои пространства")
        self.action("Открыть пространство: Лина Орлова · бизнес-коуч", scroll=True)
        self.see("Инфо")
        self.adb("shell", "input", "keyevent", "4")
        self.adb("shell", "input", "keyevent", "4")
        self.see("Быстрый доступ")

        print("Open the local profile and switch to Live", flush=True)
        self.action("Профиль")
        self.see("Лина Орлова")
        self.action("Live")
        self.see("9 новых форматов в ленте")
        self.action("9 новых форматов в ленте")
        self.see("Вернуться к ленте")
        self.action("Сохранить")
        self.finish_saved_check()

    def finish_saved_check(self):
        self.tap_text("Без списка")
        self.back()
        self.see("9 новых форматов в ленте")
        self.action("Главная")
        self.action("Избранное")
        self.see("Избранное")
        if "9 новых форматов" not in self.hierarchy().visible_summary():
            raise gift.SmokeFailure("The local saved list does not contain the Live publication")

        print("A new process resets the saved publication", flush=True)
        self.start()
        self.action("Избранное")
        if "9 новых форматов" in self.hierarchy().visible_summary():
            raise gift.SmokeFailure("Saved demo data persisted across a process restart")


    def run_catalog(self):
        self.see_offline()
        fixtures = Path(__file__).resolve().parents[1] / "concept-demo/src/main/assets/home/home-ru.json"
        data = json.loads(fixtures.read_text(encoding="utf-8"))
        captions = {item["id"]: item["name"] for item in data["catalog"]["entries"]}
        examples = data["assistants"]["conversations"]

        print("Home capability returns directly to the dashboard", flush=True)
        self.start()
        self.action("Кошелёк", scroll=True)
        self.see("Возможности Telegram")
        self.see("Wallet")
        self.back()
        self.see("Быстрый доступ")

        print("Mira opens directly and answers a bundled prompt", flush=True)
        self.start()
        self.action("Мой ассистент")
        self.see(captions["mira"])
        prompt = examples["mira"]["prompts"][0]
        self.action(prompt["question"], scroll=True)
        self.see(prompt["answer"])

        print("Writer configures Telegram mode and uses one local request", flush=True)
        self.start()
        self.action("Открыть каталог", scroll=True)
        self.action("Ассистенты")
        self.action(captions["writer"], scroll=True)
        self.action("Добавить")
        self.action("Подключить за 300 Stars", scroll=True)
        self.action(examples["writer"]["prompts"][0]["question"], scroll=True)
        self.see("Осталось запросов: 499 из 500")
        self.back()
        self.see(captions["writer"])
        self.back()
        self.see("Расширения")
        self.back()
        self.see("Быстрый доступ")
        self.action("Мой ассистент")
        self.see("Осталось запросов: 499 из 500")
        self.back()
        self.action("Профиль")
        self.action("Ассистент", scroll=True)
        self.see("Автоответы от моего имени")
        self.action(f"{captions['writer']}, Через Telegram · Автовыбор", scroll=True)
        self.see("Осталось запросов: 499 из 500")
        self.back()
        self.action("Выбрать ассистента", scroll=True)
        self.tap_text(captions["mira"])
        self.see(prompt["question"])
        self.back()
        self.action(f"{captions['mira']}, Задачи, сводки и работа с сервисами", scroll=True)
        self.see(prompt["question"])

        self.start()
        self.action("Мой ассистент")
        self.see(captions["mira"])

        print("Cocoon creates an offline node through the three setup steps", flush=True)
        self.start()
        self.action(captions["cocoon"], scroll=True)
        self.action("Открыть")
        self.action("Подключить сервер", scroll=True)
        self.see("Сервер, текущий шаг")
        self.action("Продолжить")
        self.see("Worker, текущий шаг")
        self.action("Worker готов", scroll=True)
        self.see("Кошелёк, текущий шаг")
        self.action("Подключить узел")
        self.see("Сервер подключён")
        self.action("Открыть панель")
        self.see("3 активных узла")
        self.see("Демонстрационный график начислений за 30 дней, рост на 12 процентов. Открыть активность")
        self.action("Узлы")
        self.see("GPU-сервер 3")


    def swipe_strip(self, node):
        left, top, right, bottom = gift.rectangle(node)
        y = (top + bottom) // 2
        self.adb("shell", "input", "swipe", str(right - 16), str(y), str(left + 16), str(y), "420")

    def run_shortcuts(self):
        self.see_offline()
        path = Path(__file__).resolve().parents[1] / "concept-demo/src/main/assets/spaces/spaces-ru.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        space = next(item for item in data["spaces"] if item["id"] == "creator-studio")
        material = next(item for item in space["materials"] if item["id"] == "world-books-rules")

        print("Add the book club to Quick Access and open it from Home", flush=True)
        self.start()
        self.action("Настроить")
        self.action("Пространства", scroll=True)
        self.action(space["name"], scroll=True)
        self.action("Сохранить", scroll=True)
        tree = self.see("Быстрый доступ")
        strip = next((row for row in tree.root.iter("node") if self.scroll_strip(row)), None)
        if strip is not None:
            self.swipe_strip(strip)
        self.action(space["name"])
        self.see("Инфо")

        print("Orbit opens an authorized local material from a bundled reply", flush=True)
        tree = self.hierarchy()
        if tree.find(text="Ассистент по материалам") is None:
            actions = tree.find(text="Написать администратору")
            while actions is not None and not self.scroll_strip(actions):
                actions = tree.parents.get(actions)
            if actions is not None:
                self.swipe_strip(actions)
        self.action("Ассистент по материалам", scroll=True)
        self.action("Где найти материалы?", scroll=True)
        self.see("Вот материалы, с которых удобно начать. Откройте нужный документ.")
        self.action(material["title"], scroll=True)
        self.see(material["title"])
        if material.get("content"):
            self.see(material["content"])

    @staticmethod
    def scroll_strip(row):
        return (row.get("class") == "android.widget.HorizontalScrollView"
                and row.get("scrollable") == "true" and gift.rectangle(row))

    def see_offline(self):
        if self.adb("shell", "settings", "get", "global", "airplane_mode_on") != "1":
            raise gift.SmokeFailure("The dedicated AVD must be in airplane mode")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--adb", type=Path, required=True)
    parser.add_argument("--suite", choices=("navigation", "catalog", "shortcuts", "all"), default="all")
    args = parser.parse_args()
    try:
        smoke = SpacesSmoke(args.serial, 30, 38, args.adb)
        if args.suite in ("navigation", "all"):
            smoke.run_checks()
        if args.suite in ("catalog", "all"):
            smoke.run_catalog()
        if args.suite in ("shortcuts", "all"):
            smoke.run_shortcuts()
    except gift.SmokeFailure as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1
    print(f"PASS: {args.suite} suite in airplane mode")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
