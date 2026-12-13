# TG Spaces Android

[Русский](README.ru.md)

An interactive Android demo of a UX concept for Telegram: home navigation, personal profiles and community spaces.

[Download APK](https://github.com/mari-ik/TGSpacesAndroid/releases/latest) · [Web prototype](https://tg.enodia.ru/?lang=en) · [Video walkthroughs](https://tg.enodia.ru/demo-clips/?lang=en) · [Web source](https://github.com/mari-ik/TGSpacesWeb)

We are experimenting with a full Android client, **TG Mara**, with account sign-in and real Telegram data, in a [separate repository](https://github.com/mari-ik/TGMara). Development is in progress; no TG Mara APK is available yet.

## Using the demo

- Requires Android 8.0 or later.
- Uses bundled sample data. No Telegram account or API keys are required.
- Change language in the top header menu: **Language → Русский / English**.
- Demo actions are temporary. To start over, stop the app in Android settings and open it again.

Payments, AI model connections and Cocoon actions are simulated.

## Included scenarios

- **Home and tools:** customizable quick access, extension catalog, assistant setup and Cocoon.
- **Profiles:** subprofiles, privacy settings and guest preview.
- **Spaces:** overview, linked chats, materials and chat visibility settings.
- **Live:** reading formats, polls, comments and publication editor.
- **Saved Messages:** quick save, lists and filtering.
- **Gifts:** collections, showcase and placement on avatars or next to names.

## Source code

| Directory | Contents |
| --- | --- |
| [concept-demo/](concept-demo/) | Installable demo and sample data |
| [concept-ui/](concept-ui/) | Reusable native Android UI components |
| [telegram-integration/](telegram-integration/) | Adapters and patches for Telegram Android |

[Build from source](docs/BUILD.md) · [Client integration](docs/CLIENT-CONTRACTS.md) · [License](LICENSE) · [Attribution](NOTICE.md)
