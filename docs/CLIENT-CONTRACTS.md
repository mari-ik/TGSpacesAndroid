# Адаптеры для Telegram Android

`patches/001-gift-showcase.patch` подключает `GiftShowcaseView` из меню профиля. Адаптер использует готовый список подарков текущего профиля и открывает штатную карточку подарка.

`patches/002-publication-preview.patch` подключает `PublicationCard` из меню текстового сообщения. Кнопка источника возвращает к этому сообщению. Защищённые сообщения, секретные чаты, сообщения с таймером и вложения исключены.

Для сборки нужны Android SDK, NDK и CMake версий из `toolchain.lock.json`. Исходники Telegram загружаются из редакции, закреплённой в `upstream.lock.json`.

```sh
python3 scripts/prepare-upstream.py
python3 scripts/build-client.py integration x86_64
```

[Инструментальный тест](../telegram-integration/client-smoke/README.md)
