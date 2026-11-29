# Сборка Android-демо

Требуются JDK 17, Android SDK Platform 36 и Build-Tools 36.0.0. Укажите путь к SDK через `ANDROID_HOME` или `sdk.dir` в `local.properties`.

```sh
python3 -B -m unittest discover -s scripts -p 'test_*.py'
./gradlew :concept-demo:testDebugUnitTest :concept-ui:testDebugUnitTest :concept-demo:lintDebug :concept-ui:lintDebug :concept-demo:assembleDebug
```

На Windows `scripts\windows-demo.ps1 -Action Build` выполняет те же проверки. APK находится в `concept-demo/build/outputs/apk/debug/concept-demo-debug.apk`.

- [Проверка APK](SAFETY.md)
- [Клиентская интеграция](CLIENT-CONTRACTS.md)
- [Команды для Windows](WINDOWS.md)

GitHub проверяет изменения в **Actions → Build concept demo**. Прогон также можно запустить вручную: он выполняет тесты и проверку исходников, собирает демонстрацию и сохраняет APK с контрольной суммой на 14 дней.

## Ресурсы

В `concept-ui/src/main/res/drawable-nodpi/` хранятся альфа-маски исходного `web/assets/harry-potter-pattern.svg` редакции 10. Ширина повтора соответствует эталонным 660 CSS-пикселям. `ChatAppearance` подбирает маску 2× или 4× по физической ширине повтора, рисует рисунок и градиенты нативно и кэширует готовые кадры в пределах 40 МиБ. Кадры до 5 млн пикселей рисуются в разрешении окна. Ключи палитр комнат берутся из закреплённого веб-экспорта и входят в локальные данные RU/EN.

Маска 4× получена захватом исходного SVG шириной 660 CSS-пикселей на прозрачном фоне в headless Chromium с `--window-size=660,1320 --force-device-scale-factor=4`. От снимка 2640 × 5280 отрезаны две прозрачные строки снизу по пропорциям исходника 600 × 1199,51. Альфа-канал перенесён в белый RGBA и сохранён в lossless WebP с побайтовой проверкой альфа-канала.

Шрифт `concept-demo/src/main/res/font/wall_quote_caveat.ttf` получен распаковкой исходного `web/assets/fonts/caveat.woff2` стандартным конвертером, карта из 753 знаков совпадает. Лицензия сохранена в `concept-demo/src/main/assets/licenses/caveat-OFL.txt`. [Конвертер WOFF2](https://fonttools.readthedocs.io/en/latest/ttLib/woff2.html)
