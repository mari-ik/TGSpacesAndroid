#!/usr/bin/env python3
"""Exercise profile, publication and access changes on the dedicated offline AVD."""
import argparse
import sys
from importlib import import_module
from pathlib import Path

spaces = import_module("smoke-spaces")
gift = spaces.gift


class ConceptSmoke(spaces.SpacesSmoke):
    def profile(self):
        self.start()
        self.action("Профиль")
        self.see("Лина Орлова")


    def chooser(self):
        tree, node = self.find_with_scroll(
            lambda tree: next((node for node in tree.root.iter("node")
                               if node.get("content-desc", "").startswith("Выбрать профиль, ")
                               and gift.rectangle(node)), None),
            "profile chooser", forward=False)
        self.tap(tree, node)


    def hide_keyboard(self):
        self.adb("shell", "input", "keyevent", "4")


    def check_subprofile(self):
        print("Create subprofile and keep draft through rotation", flush=True)
        self.profile()
        self.chooser()
        self.action("Создать субпрофиль")
        field = self.wait("occupation field", lambda tree: tree.find(description="Должность") is not None)
        self.tap(field, field.find(description="Должность"))
        self.adb("shell", "input", "text", "DemoRole")
        self.hide_keyboard()
        old_auto = self.adb("shell", "settings", "get", "system", "accelerometer_rotation")
        old_rotation = self.adb("shell", "settings", "get", "system", "user_rotation")
        try:
            self.adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
            self.rotate(1)
            self.rotate(0)
            self.see("DemoRole")
        finally:
            for key, value in (("user_rotation", old_rotation), ("accelerometer_rotation", old_auto)):
                if value == "null":
                    self.adb("shell", "settings", "delete", "system", key)
                else:
                    self.adb("shell", "settings", "put", "system", key, value)
        self.action("Создать", scroll=True)
        self.see("DemoRole")
        self.action("Меню профиля")
        self.tap_text("Удалить субпрофиль")
        self.action("Удалить")
        tree = self.see("Лина Орлова")
        if tree.find(text="DemoRole") is not None:
            raise gift.SmokeFailure("The deleted subprofile is still selected")


    def check_career_and_privacy(self):
        print("Career portfolio, guest wall setting and profile sharing", flush=True)
        self.profile()
        self.action("Карьера", scroll=True)
        self.action("Nova — трекер привычек", scroll=True)
        self.action("Открыть пространство проекта")
        self.see("Лина Орлова · бизнес-коуч")
        self.back()
        tree, menu = self.find_with_scroll(
            lambda tree: tree.find(description="Меню профиля", clickable=True), "profile menu", forward=False)
        self.tap(tree, menu)
        self.tap_text("Поделиться профилем")
        self.see("Демонстрационный QR-код")
        self.back()
        self.action("Меню профиля")
        self.tap_text("Приватность и доступ")
        wall, node = self.find_with_scroll(lambda tree: tree.find(text="Показывать стену"), "wall visibility")
        if node.get("checked") == "true":
            self.tap(wall, node)
        self.action("Сохранить")
        self.action("Меню профиля")
        self.tap_text("Просмотр как гость")
        self.action("Стена", scroll=True)
        self.see("Это личное пространство")
        self.action("Завершить")


    def check_rotation(self, *captions):
        old_auto = self.adb("shell", "settings", "get", "system", "accelerometer_rotation")
        old_rotation = self.adb("shell", "settings", "get", "system", "user_rotation")
        try:
            self.adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
            self.rotate(1)
            for caption in captions:
                self.see(caption)
            self.rotate(0)
        finally:
            for setting, value in (("user_rotation", old_rotation), ("accelerometer_rotation", old_auto)):
                if value == "null":
                    self.adb("shell", "settings", "delete", "system", setting)
                else:
                    self.adb("shell", "settings", "put", "system", setting, value)


    def check_live(self):
        title = "5 мест, которые стоит посетить в Китае"
        reply = "OfflineReplyCheck"
        print("Shared discussion from Live back to its profile wall", flush=True)
        self.start()
        self.action("Live")
        self.see("9 новых форматов в ленте")
        self.swipe_live(horizontal=True)
        self.tap_text("Расскажите подробнее")
        tree = self.see("Вернуться к ленте")
        if tree.find(description="Главная", clickable=True) is not None:
            raise gift.SmokeFailure("The regular tab bar is visible in the Live reader")
        self.check_rotation("Вернуться к ленте", "Расскажите подробнее")
        self.swipe_live()
        self.see(title)
        self.action("Вернуться к ленте")
        self.see("Расскажите подробнее")
        self.see("Меню Live")
        self.seek_live(title)
        self.action("Комментарии · 3")
        self.see("В чат")
        self.action("Комментарий…")
        self.adb("shell", "input", "text", reply)
        self.action("Добавить ответ")
        self.see("Комментарии · 4")
        self.action("В чат")
        self.see(reply)
        self.action("Открыть публикацию: " + title)
        self.see("Артём Соколов")
        self.action("Комментарии · 4", scroll=True)
        self.see(title)
        self.see(reply)


    def check_live_compose(self):
        print("Publish a poll for Live and keep a private record on the wall", flush=True)
        public = "OfflineLivePoll"
        private = "OfflinePrivateRecord"
        self.start()
        self.action("Live")
        self.action("Создать публикацию")
        self.see("Новая публикация")
        self.action("Формат: Запись")
        self.tap_text("Опрос\nОдин голос и общие результаты")
        self.action("Заголовок", scroll=True)
        self.adb("shell", "input", "text", public)
        self.action("Варианты ответа", scroll=True)
        self.adb("shell", "input", "text", "FirstOption")
        self.hide_keyboard()
        self.action("Опубликовать", scroll=True)
        self.see("Добавьте хотя бы два варианта")
        self.action("Варианты ответа", scroll=True)
        self.adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
        self.adb("shell", "input", "keyevent", "KEYCODE_ENTER")
        self.adb("shell", "input", "text", "SecondOption")
        self.hide_keyboard()
        self.check_rotation("Новая публикация")
        self.action("Опубликовать", scroll=True)
        self.see(public)

        self.action("Live")
        self.see("9 новых форматов в ленте")
        self.seek_live(public)
        self.action("FirstOption", scroll=True)
        self.wait("vote on the new poll", lambda tree: any(
            node.get("content-desc") == "FirstOption" and node.get("selected") == "true"
            for node in tree.root.iter("node")))

        self.action("Создать публикацию")
        self.action("Кому видно: Всем", scroll=True)
        self.tap_text("Только мне")
        self.find_with_scroll(lambda tree: next((node for node in tree.root.iter("node")
                              if node.get("text") == "Показывать в рекомендациях"
                              and node.get("enabled") == "false" and gift.rectangle(node)), None),
                              "private recommendation setting")
        self.action("Заголовок — необязательно", scroll=True)
        self.adb("shell", "input", "text", private)
        self.action("Текст", scroll=True)
        self.adb("shell", "input", "text", "LocalOnly")
        self.hide_keyboard()
        self.action("Опубликовать", scroll=True)
        self.see(private)
        self.action("Live")
        self.seek_live("9 новых форматов в ленте", forward=False)

        self.start()
        self.action("Live")
        self.seek_live("5 мест, которые стоит посетить в Китае")

        self.action("Главная")
        self.action("Меню главной")
        self.tap_text("Язык")
        self.tap_text("English")
        self.see("Quick Access")
        self.action("Live")
        self.action("Create publication")
        self.see("New publication")
        self.see("Format: Post")


    def check_space_compose(self):
        print("Create from the space menu and Feed with the actual space selected", flush=True)
        owned = "Лина Орлова · бизнес-коуч"
        member = "Кольца власти · рабочий чат"
        title = "OfflineSpacePost"
        author = "От чьего лица: " + owned
        self.start()
        self.action("Мои пространства")
        self.action("Открыть пространство: " + owned, scroll=True)
        self.action("Меню пространства")
        self.tap_text("Создать публикацию")
        self.see("Новая публикация")
        self.see(author)
        self.action("Закрыть")
        self.wait("return to Space overview", lambda tree: any(
            node.get("content-desc") == "Обзор" and node.get("selected") == "true"
            for node in tree.root.iter("node")))

        self.action("Лента")
        self.action("Создать пост")
        self.see(author)
        self.action("Заголовок — необязательно", scroll=True)
        self.adb("shell", "input", "text", title)
        self.action("Текст", scroll=True)
        self.adb("shell", "input", "text", "LocalSpacePostBody")
        self.hide_keyboard()
        self.action("Опубликовать", scroll=True)
        self.see(title)
        self.see("Создать пост")
        self.back()
        self.see("Пространства")

        self.action("Открыть пространство: " + member, scroll=True)
        self.action("Лента")
        if self.hierarchy().find(description="Создать пост", clickable=True) is not None:
            raise gift.SmokeFailure("A regular member received the Space Feed composer")
        self.action("Меню пространства")
        tree = self.see("Настройка видимости чатов")
        if tree.find(text="Создать публикацию") is not None or tree.find(description="Создать публикацию") is not None:
            raise gift.SmokeFailure("A regular member received the space menu composer")
        self.back()


    def check_wall_photos(self):
        print("Open exact wall photos without losing the parent publication", flush=True)
        self.profile()
        self.action("Стена", scroll=True)
        title = "Ещё немного кадров из поездки. Это место точно в списке «вернуться» 🏔️"
        self.action("Открыть фотографию 2 из 3", scroll=True)
        self.see("Фотография 2 из 3")
        old_auto = self.adb("shell", "settings", "get", "system", "accelerometer_rotation")
        old_rotation = self.adb("shell", "settings", "get", "system", "user_rotation")
        try:
            self.adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
            self.rotate(1)
            self.see("Фотография 2 из 3")
            self.rotate(0)
        finally:
            for name, value in (("user_rotation", old_rotation), ("accelerometer_rotation", old_auto)):
                if value == "null":
                    self.adb("shell", "settings", "delete", "system", name)
                else:
                    self.adb("shell", "settings", "put", "system", name, value)
        self.back()
        self.find_with_scroll(lambda tree: tree.find(text=title), title)
        self.tap_text(title)
        self.see(title)
        self.action("Открыть фотографию 3 из 3", scroll=True)
        self.see("Фотография 3 из 3")
        self.back()


    def check_room_access(self):
        print("Return skips a closed conversation after leaving its space", flush=True)
        self.start()
        self.action("Мои пространства")
        self.action("Открыть пространство: Кольца власти · рабочий чат", scroll=True)
        self.action("Поделиться пространством", scroll=True)
        self.see("Демонстрационный QR-код")
        self.action("Скопировать ссылку")
        self.action("Закрыть")

        self.action("Фильтры чатов пространства", scroll=True)
        self.tap_text("Непрочитанные")
        self.action("Сценарный отдел, Непрочитанных: 7", scroll=True)
        self.see("Тогда пришлите актуальную сцену, пожалуйста. У меня он пока объясняет, что такое сплав.")
        self.see("Сообщение в демо…")
        self.back()
        self.see("Нет непрочитанных")
        self.action("Фильтры чатов пространства", scroll=True)
        self.tap_text("Непрочитанные")
        self.action("Сценарный отдел", scroll=True)
        self.action("Открыть пространство: Сценарный отдел")
        self.action("Меню пространства", scroll=True)
        self.action("Выйти из пространства")
        self.see("Доступ по приглашению")
        self.back()
        tree = self.see("Доступ по приглашению")
        if tree.find(text="Сообщение в демо…") is not None:
            raise gift.SmokeFailure("Back reopened the private conversation")


    def check_vote(self):
        print("Changing the poll answer replaces the original vote", flush=True)
        self.start()
        self.action("Live")
        self.seek_live("Что читаем после «Пиранези»?")
        self.action("Что читаем после «Пиранези»?")
        self.see("Вернуться к ленте")
        self.action("Тень ветра", scroll=True)
        tree, second = self.find_with_scroll(
            lambda tree: next((node for node in tree.root.iter("node")
                               if node.get("content-desc") == "Имя ветра"
                               and node.get("clickable") == "true"), None), "second poll option")
        self.tap(tree, second)
        tree = self.wait("updated poll selection", lambda tree: any(
            node.get("content-desc") == "Имя ветра" and node.get("selected") == "true"
            for node in tree.root.iter("node")))
        if any(node.get("content-desc") == "Тень ветра" and node.get("selected") == "true" for node in tree.root.iter("node")):
            raise gift.SmokeFailure("The previous poll option remained selected")

        self.back()
        self.seek_live("AGI: достаточно ли нынешнего фундамента?")
        self.action("AGI: достаточно ли нынешнего фундамента?")
        self.see("Вернуться к ленте")
        first = "Слайд 2: Нынешнего фундамента может хватить"
        second = "Слайд 3: Выразительность не гарантирует обучаемость"
        self.action(first)
        self.action("Мне ближе этот взгляд", scroll=True)
        self.see("Ваш выбор")
        self.action(second)
        self.action("Мне ближе этот взгляд", scroll=True)
        self.see("Ваш выбор")
        self.action(first)
        self.action("Мне ближе этот взгляд", scroll=True)


    def long_press_caption(self, caption):
        def find_caption(tree):
            node = tree.find(text=caption)
            return node if node is not None else tree.find(description=caption)

        tree, node = self.find_with_scroll(find_caption, caption)
        left, top, right, bottom = gift.rectangle(node)
        x, y = str((left + right) // 2), str((top + bottom) // 2)
        self.adb("shell", "input", "swipe", x, y, x, y, "650")

    def check_saved_message(self):
        print("Save a message directly, assign a new list and reopen its source", flush=True)
        message = "Конечно, пришлю точки и расскажу, куда лучше заехать."
        saved_caption = "Артём Соколов\n" + message
        list_name = "QA-Saved"
        self.start()
        self.action("Артём Соколов")
        self.long_press_caption(message)
        self.tap_text("В заметки")
        self.tap_text("Без списка")
        self.see("Открыть профиль: Артём Соколов")
        self.back()
        self.action("Избранное")
        self.see(saved_caption)

        self.action("Вид избранного")
        self.tap_text("По спискам")
        self.action("Создать список", scroll=True)
        self.action("Название списка")
        self.adb("shell", "input", "text", list_name)
        self.action("Зелёный")
        self.action("Готово")
        self.see(list_name)
        self.action("Все материалы")
        self.long_press_caption(saved_caption)
        self.tap_text("Выбрать списки")
        self.tap_text(list_name)
        self.action("Готово")
        self.action("Вид избранного")
        self.tap_text("По спискам")
        self.action(list_name, scroll=True)
        self.action(saved_caption, scroll=True)
        self.see("Открыть профиль: Артём Соколов")
        self.see(message)

        self.start()
        self.action("Избранное")
        self.action("Тип материала: Все материалы")
        self.tap_text("Чек-листы")
        self.see("Подготовка к поездке")
        self.action("Проверить снаряжение", scroll=True)
        self.see("2 из 3 выполнено")
        self.action("Тип материала: Чек-листы")
        self.tap_text("Файлы")
        self.action("Концепция пространства\nТекстовый документ · пример", scroll=True)
        self.see("Концепция пространства")
        self.back()
        self.action("Вид избранного")
        self.tap_text("По спискам")
        appearance = "Оформление списка «Книги»"
        self.action(appearance, scroll=True)
        self.see("Оформление списка")
        self.action("Розовый", scroll=True)
        self.action("Сердце", scroll=True)
        self.action("Сохранить", scroll=True)
        self.action(appearance, scroll=True)
        self.wait("saved custom list appearance", lambda tree: {"Розовый", "Сердце"}.issubset(
            node.get("content-desc") for node in tree.root.iter("node") if node.get("selected") == "true"))
        self.back()


    def check_avatar_shortcuts(self):
        print("Open profiles and spaces from the avatar strips", flush=True)
        chooser = "Выбрать профиль: Лина Орлова"
        contact = "Открыть профиль: Артём Соколов"
        expand = "Показать аватары и выбор профиля"

        self.start()
        self.action("Чаты")
        self.action(chooser)
        self.see("Лина О.")
        self.back()
        self.action(contact)
        self.see("@artem_demo")
        self.back()
        self.see(contact)

        self.swipe(self.hierarchy(), True)
        self.action(expand)
        self.see(contact)

        self.action("Пространства")
        space = "Открыть пространство: Telegram"

        def strip_space(tree):
            profile = tree.find(description=chooser, clickable=True)
            avatar = tree.find(description=space, clickable=True)
            if profile is not None and avatar is not None:
                if gift.rectangle(avatar)[1] < gift.rectangle(profile)[3]:
                    return avatar
            return None

        tree = self.wait("Telegram shortcut beside the profile chooser", lambda tree: strip_space(tree) is not None)
        self.tap(tree, strip_space(tree))
        self.see("Меню пространства")
        self.see("Telegram")
        self.back()
        self.wait("return to the space avatar strip", lambda tree: strip_space(tree) is not None)

    def check_wall_quote(self):
        print("Keep and publish a quote draft through rotation", flush=True)
        self.profile()
        self.action("Что нового?", scroll=True)
        self.see("Новая публикация")
        self.action("Заголовок — необязательно")
        self.adb("shell", "input", "text", "OfflineQuoteTitle")
        self.action("Текст")
        self.adb("shell", "input", "text", "OfflineQuoteBody")
        self.hide_keyboard()
        self.action("Цитата", scroll=True)
        old_auto = self.adb("shell", "settings", "get", "system", "accelerometer_rotation")
        old_rotation = self.adb("shell", "settings", "get", "system", "user_rotation")
        try:
            self.adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
            self.rotate(1)
            self.rotate(0)
            self.wait("restored quote style", lambda tree: tree.find(text="Цитата", checked=True) is not None)
            self.see("OfflineQuoteTitle")
            self.see("OfflineQuoteBody")
            self.action("Опубликовать", scroll=True)
            self.see("OfflineQuoteTitle")
            self.see("OfflineQuoteBody")
        finally:
            for setting, value in (("user_rotation", old_rotation), ("accelerometer_rotation", old_auto)):
                if value == "null":
                    self.adb("shell", "settings", "delete", "system", setting)
                else:
                    self.adb("shell", "settings", "put", "system", setting, value)


    def check_catalog_affordance(self):
        print("Disabled directory actions do not activate the content beneath them", flush=True)

        def inactive_action(caption, page_marker):
            tree = self.see(caption)
            button = tree.find(description=caption)
            if button is None or button.get("enabled") != "false":
                raise gift.SmokeFailure(caption + " should be announced as inactive")
            self.tap_text(caption)
            self.see(page_marker)
            self.see(caption)

        self.start()
        self.action("Чаты")
        inactive_action("Создать чат", "Меню чатов")
        self.action("Главная")
        self.action("Мои пространства")
        inactive_action("Создать пространство", "Закреплённые")

    def check_premium_panel(self):
        print("Telegram Premium can be dismissed and reopened", flush=True)
        self.start()
        for dismiss in (lambda: self.action("Закрыть"), self.back):
            self.action("Premium", scroll=True)
            self.see("Telegram Premium")
            dismiss()
            self.wait("closed Telegram Premium", lambda tree: tree.find(text="Telegram Premium") is None)
            self.see("Premium")


    def check_role_archive(self):
        print("The historical role publication is visible in Saved and opens offline", flush=True)
        self.start()
        self.action("Избранное")
        self.action("Тип материала: Все материалы")
        self.tap_text("Архив ролей")
        self.see("3 материала")
        body = ("Новая концепция для North: больше воздуха, ясная типографика и фокус на работе команды. "
                "Собираем обратную связь.")
        tree, node = self.find_with_scroll(lambda tree: tree.find(text=body), body)
        self.see("Лина Орлова")
        self.tap(tree, node)
        self.see(body)
        self.see("Открыть фотографию 1 из 1")


    def check_room_preferences(self):
        print("Space room following and notifications are independent", flush=True)
        room = "Сценарный отдел"
        following = "Показывать в общем списке чатов"
        notifications = "Уведомления"
        menu = "Меню чата"

        def directory_room(tree):
            for node in tree.root.iter("node"):
                label = node.get("content-desc", "")
                if node.get("clickable") == "true" and (label == room or label.startswith(room + ", ")):
                    return node
            return None

        def open_from_list():
            self.action("Чаты")
            tree, chat = self.find_with_scroll(directory_room, room)
            self.tap(tree, chat)
            self.see(menu)

        def check_toggles(followed, notified):
            self.action(menu)
            self.wait(f"room following={followed} notifications={notified}", lambda tree:
                      tree.find(description=following, checked=followed, clickable=True) is not None
                      and tree.find(description=notifications, checked=notified, clickable=True) is not None)

        self.start()
        open_from_list()
        check_toggles(True, True)
        self.action(notifications)
        check_toggles(True, False)
        self.action(following)
        self.check_rotation(menu)
        check_toggles(False, False)
        self.back()
        self.back()
        self.see("Фильтры чатов")
        previous_view = None
        for _ in range(6):
            tree = self.hierarchy()
            if directory_room(tree) is not None:
                raise gift.SmokeFailure("The unfollowed Space room is still listed")
            view = tree.visible_summary()
            if view == previous_view or not any(node.get("scrollable") == "true" for node in tree.root.iter("node")):
                break
            previous_view = view
            self.swipe(tree, True)

        self.action("Главная")
        self.action("Мои пространства")
        self.action("Открыть пространство: Кольца власти · рабочий чат", scroll=True)
        self.action(room, scroll=True)
        check_toggles(False, False)
        self.action(following)
        check_toggles(True, False)

        self.start()
        open_from_list()
        check_toggles(True, True)
        self.back()


    def check_reply_bots(self):
        print("Auto-replies share account settings and reset with the demo process", flush=True)
        self.start()
        self.action("Мой ассистент")
        self.action("Меню ассистента")
        self.tap_text("Автоответы от моего имени")
        self.see("Разрешённые чаты")
        self.action("Артём Соколов", scroll=True)
        self.action("Подключить автоответы", scroll=True)
        self.see("Сейчас: Ответчик.")
        self.action("Поставить на паузу", scroll=True)
        self.see("Сейчас: Ответчик · на паузе.")
        self.back()
        self.back()
        self.action("Профиль")
        self.action("Ассистент", scroll=True)
        self.action("Автоответы от моего имени", scroll=True)
        self.see("Сейчас: Ответчик · на паузе.")
        self.start()
        self.action("Мой ассистент")
        self.action("Меню ассистента")
        self.tap_text("Автоответы от моего имени")
        self.action("Подключить автоответы", scroll=True)
        self.see("Выберите хотя бы один личный чат")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--adb", type=Path, required=True)
    parser.add_argument("--group", choices=("all", "profile", "career", "reading", "access", "vote", "reply", "saved", "stories", "quote", "compose", "space-compose", "catalog-panels", "archive", "room-preferences"),
                        default="all")
    args = parser.parse_args()
    smoke = ConceptSmoke(args.serial, 30, 18, args.adb)
    checks = {
        "profile": (smoke.check_subprofile, smoke.check_career_and_privacy),
        "career": (smoke.check_career_and_privacy,),
        "reading": (smoke.check_live, smoke.check_wall_photos),
        "access": (smoke.check_room_access,),
        "vote": (smoke.check_vote,),
        "reply": (smoke.check_reply_bots,),
        "saved": (smoke.check_saved_message,),
        "stories": (smoke.check_avatar_shortcuts,),
        "quote": (smoke.check_wall_quote,),
        "compose": (smoke.check_live_compose,),
        "space-compose": (smoke.check_space_compose,),
        "catalog-panels": (smoke.check_catalog_affordance, smoke.check_premium_panel),
        "archive": (smoke.check_role_archive,),
        "room-preferences": (smoke.check_room_preferences,),
    }
    groups = ("profile", "reading", "access", "vote", "reply", "saved", "stories", "quote", "compose", "space-compose", "catalog-panels", "archive", "room-preferences") if args.group == "all" else (args.group,)
    try:
        smoke.see_offline()
        for group in groups:
            for check in checks[group]:
                check()
    except gift.SmokeFailure as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1
    print(f"PASS: {args.group} concept scenarios", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
