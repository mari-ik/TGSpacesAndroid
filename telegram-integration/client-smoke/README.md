# Офлайн-проверка общих компонентов в официальном клиенте

Используется debug-вариант закреплённого Telegram Android для x86_64 и Android 17 AVD в авиарежиме. Тест открывает обычную Activity клиента и создаёт вымышленные записи в локальном кэше изолированного эмулятора.

Из штатного меню вымышленного профиля тест открывает общую витрину. Проверяются пустой кэш, два вымышленных подарка с резервным значком и фильтрация скрытого подарка. Активных аккаунтов нет до и после прогона.

Тест проверяет ограничения `PublicationCard` для защищённого текста и спойлера, а затем открывает предпросмотр из штатного контекстного меню вымышленного сообщения в `ChatActivity`. Действие источника возвращает в тот же чат и выделяет исходное сообщение. Журнал отдельно показывает, если тест подал запись через обработчик локальной истории или открыл штатное меню на уже отображённой записи.

Подготовьте зафиксированные исходники командой `python3 scripts/prepare-upstream.py`. Затем из корня проекта:

```powershell
$tools = .\scripts\windows-setup.ps1 -Quiet
$prefix = $tools.PythonPrefix
$checkout = (Resolve-Path '.work/Telegram-Android').Path
$smoke = (Resolve-Path 'telegram-integration/client-smoke').Path
$env:SPACES_CLIENT_SMOKE_SOURCE = $smoke
& $tools.Python @prefix -B -X utf8 scripts/build-client.py --checkout $checkout integration x86_64 -- `
  --offline --init-script "$smoke/client-smoke.init.gradle" ':TMessagesProj_App:assembleAfatDebugAndroidTest'
```

Основной и тестовый APK лежат в `.work/Telegram-Android/TMessagesProj_App/build/intermediates/apk`, соответственно в `afat/debug` и `androidTest/afat/debug`. Используйте имена файлов и `applicationId` из соседних `output-metadata.json`.

```powershell
adb -s $serial install -r -t $clientApk
adb -s $serial install -r -t $testApk
adb -s $serial shell am instrument -w -r "$testPackage/org.telegram.ui.concept.test.GiftClientSmoke"
```

Признак прохождения — `INSTRUMENTATION_RESULT: status=passed`. Тест также печатает, какие этапы выполнены.
