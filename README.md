# TG Spaces Android

[Русский](README.ru.md)

An interactive Android demo of a UX concept for Telegram: home navigation, personal profiles and community spaces.

[Download APK](https://github.com/mari-ik/TGSpacesAndroid/releases/latest) · [Web prototype](https://tg.enodia.ru/?lang=en) · [Video walkthroughs](https://tg.enodia.ru/demo-clips/?lang=en) · [Web source](https://github.com/mari-ik/TGSpacesWeb)

I am keeping this repository as the contest concept. [TGMara](https://github.com/mari-ik/TGMara) is my experiment with a real, unofficial Telegram client for Android that I use myself. I am bringing the demo's ideas to the features Telegram supports, iterating and trying things out. Built for my own Android — iPhone fans still have the demo.

In daily use, I found the Chats / Communities switch convenient: it makes communities immediately visible among ordinary conversations and helps me understand what they are for and how to use them.

Subprofiles give me another layer for grouping chats, channels, and communities on top of existing folders. For now, they only filter my own view; other users still see the same account. Presenting myself differently to others remains an idea in the concept.

I also found saving messages to Saved Messages in one action, visual folders, and creating lists useful in everyday use.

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
