# Инструменты для Windows

```powershell
.\scripts\windows-demo.ps1 Build
.\scripts\windows-demo.ps1 Emulator
.\scripts\windows-demo.ps1 Preview
```

`Build` собирает APK, `Emulator` запускает AVD, `Preview` собирает и запускает демо в открытом AVD. При нестандартном расположении инструментов передайте `-SdkPath` и `-JavaHome`.

Для USB-установки сначала найдите устройство командой `Devices`:

```powershell
.\scripts\windows-demo.ps1 Devices
.\scripts\windows-demo.ps1 Install -Serial '<серийный номер>' -ApkPath '<путь к APK>'
```

Подготовка официальных исходников для проверки клиентской интеграции описана в [документации адаптеров](CLIENT-CONTRACTS.md).
