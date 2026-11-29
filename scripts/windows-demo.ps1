#requires -Version 5.1
[CmdletBinding()]
param(
    [ValidateSet('Check', 'Build', 'Preview', 'Verify', 'Emulator', 'Install', 'Start', 'Smoke', 'Stop', 'StopEmulator', 'Devices')]
    [string]$Action = 'Check',
    [string]$SdkPath,
    [string]$JavaHome,
    [string]$PythonPath,
    [string]$Serial,
    [string]$ApkPath,
    [ValidateRange(5554, 5682)][int]$Port = 5580,
    [ValidateRange(2048, 16384)][int]$MemoryMb = 3072,
    [switch]$Headless,
    [switch]$ReadOnly
)

$ErrorActionPreference = 'Stop'
if ($Port % 2 -ne 0) { throw 'Порт эмулятора должен быть чётным.' }
if (-not $Serial) { $Serial = "emulator-$Port" }
if ($ApkPath -and $Action -notin @('Verify', 'Install')) {
    throw 'Параметр -ApkPath используется с Verify или Install.'
}
$tools = & (Join-Path $PSScriptRoot 'windows-setup.ps1') -SdkPath $SdkPath -JavaHome $JavaHome `
    -PythonPath $PythonPath -RequireEmulator:($Action -eq 'Emulator') -Quiet
$apk = if ($ApkPath) {
    $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($ApkPath)
} else {
    Join-Path $tools.ProjectRoot 'concept-demo\build\outputs\apk\debug\concept-demo-debug.apk'
}
$package = 'dev.enodia.spaces.demo'

function Invoke-Checked([string]$Executable, [string[]]$Arguments) {
    $previousPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $Executable @Arguments 2>&1 | ForEach-Object { $_.ToString() } | Out-Host
        $code = $LASTEXITCODE
    } finally { $ErrorActionPreference = $previousPreference }
    if ($code -ne 0) { throw "Команда завершилась с кодом $code`: $Executable" }
}

function Read-Adb([string[]]$Arguments) {
    $previousPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $output = & $tools.Adb @Arguments 2>$null
        if ($LASTEXITCODE -eq 0) { return ($output -join "`n").Trim() }
        return ''
    } finally { $ErrorActionPreference = $previousPreference }
}

function Build-Demo([string[]]$Options) {
    Push-Location $tools.ProjectRoot
    try {
        Invoke-Checked (Join-Path $tools.ProjectRoot 'gradlew.bat') (@(':concept-demo:assembleDebug') + $Options)
    } finally { Pop-Location }
}

function Start-Demo {
    param([switch]$WaitForLaunch)
    $launcher = @('-s', $Serial, 'shell', 'am', 'start')
    if ($WaitForLaunch) { $launcher += '-W' }
    $launcher += @('-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER',
        '-f', '0x10200000', '-n', "$package/.MainActivity")
    Invoke-Checked $tools.Adb $launcher
}

function Test-Apk {
    if (-not (Test-Path -LiteralPath $apk -PathType Leaf)) {
        if ($ApkPath) { throw "APK не найден по указанному пути: $apk" }
        throw 'APK не найден. Сначала выполните windows-demo.ps1 Build.'
    }
    $arguments = @($tools.PythonPrefix) + @('-X', 'utf8', (Join-Path $PSScriptRoot 'verify-demo-apk.py'), '--aapt2', $tools.Aapt2, $apk)
    Invoke-Checked $tools.Python $arguments
}

function Get-EmulatorName {
    $result = Read-Adb @('-s', "emulator-$Port", 'emu', 'avd', 'name')
    return ($result -split "`r?`n" | Where-Object { $_ -and $_ -ne 'OK' } | Select-Object -First 1)
}

switch ($Action) {
    'Check' {
        Write-Host 'Среда сборки готова: JDK 17, Python 3.10+, Android SDK 36 и build-tools 36.0.0.'
        Write-Host 'Для проверки аппаратного ускорения: windows-demo.ps1 Emulator.'
    }
    'Build' {
        Invoke-Checked $tools.Python (@($tools.PythonPrefix) + @('-B', '-m', 'unittest', 'discover', '-s', $PSScriptRoot, '-p', 'test_*.py'))
        Build-Demo @(':concept-demo:testDebugUnitTest', ':concept-ui:testDebugUnitTest', ':concept-demo:lintDebug', ':concept-ui:lintDebug', '--no-daemon', '--no-parallel', '--max-workers=1', '--stacktrace')
        Test-Apk
        Write-Host "APK: $apk"
    }
    'Preview' {
        if ((Read-Adb @('-s', $Serial, 'shell', 'getprop', 'sys.boot_completed')) -ne '1') {
            throw "Устройство $Serial недоступно или ещё загружается. Откройте нужный эмулятор и проверьте список командой Devices."
        }
        Build-Demo @('--daemon', '--offline')
        Invoke-Checked $tools.Adb @('-s', $Serial, 'install', '-r', $apk)
        Start-Demo -WaitForLaunch
    }
    'Verify' { Test-Apk }
    'Devices' { Invoke-Checked $tools.Adb @('devices') }
    'Install' {
        Test-Apk
        Invoke-Checked $tools.Adb @('-s', $Serial, 'install', '-r', $apk)
    }
    'Start' { Start-Demo }
    'Smoke' {
        Test-Apk
        foreach ($test in @('smoke-gifts.py', 'smoke-spaces.py', 'smoke-concept.py')) {
            $arguments = @($tools.PythonPrefix) + @('-X', 'utf8', (Join-Path $PSScriptRoot $test), '--adb', $tools.Adb, '--serial', $Serial)
            Invoke-Checked $tools.Python $arguments
        }
    }
    'Stop' { Invoke-Checked $tools.Adb @('-s', $Serial, 'shell', 'am', 'force-stop', $package) }
    'StopEmulator' {
        $name = Get-EmulatorName
        if ($name -ne $tools.AvdName) { throw "На порту $Port не найден наш эмулятор $($tools.AvdName). Другие устройства не останавливаем." }
        Invoke-Checked $tools.Adb @('-s', "emulator-$Port", 'emu', 'kill')
    }
    'Emulator' {
        if ($env:PROCESSOR_ARCHITECTURE -ne 'AMD64' -and $env:PROCESSOR_ARCHITEW6432 -ne 'AMD64') {
            throw 'Этот профиль использует x86_64 и рассчитан на Windows x64 с процессором Intel/AMD.'
        }
        if ((Read-Adb @('devices')) -match ("(?m)^emulator-" + $Port + '\s')) { throw "Порт $Port уже занят устройством. Проверьте Devices или укажите другой чётный -Port." }
        Invoke-Checked $tools.Emulator @('-accel-check')
        $config = Join-Path $tools.AvdPath 'config.ini'
        if ($ReadOnly) {
            if (-not (Test-Path -LiteralPath $config -PathType Leaf)) {
                throw 'Сначала создайте AVD обычным запуском команды Emulator.'
            }
        } else {
            New-Item -ItemType Directory -Path $tools.AvdHome -Force | Out-Null
            New-Item -ItemType Directory -Path $env:ANDROID_USER_HOME -Force | Out-Null
            if (-not (Test-Path -LiteralPath (Join-Path $tools.AvdHome ($tools.AvdName + '.ini')) -PathType Leaf)) {
                if (-not $tools.AvdManager -or -not (Test-Path -LiteralPath $tools.AvdManager -PathType Leaf)) {
                    throw 'Для создания AVD нужен Android SDK Command-line Tools. Установите пакет через Android Studio SDK Manager.'
                }
                $previousPreference = $ErrorActionPreference
                $ErrorActionPreference = 'Continue'
                try {
                    'no' | & $tools.AvdManager create avd --name $tools.AvdName --package $tools.SystemImage --path $tools.AvdPath 2>&1 | Out-Host
                    $code = $LASTEXITCODE
                } finally { $ErrorActionPreference = $previousPreference }
                if ($code -ne 0) { throw "Не удалось создать AVD, код $code. Существующий AVD не перезаписывался." }
            }
            $lines = @(Get-Content -LiteralPath $config)
            $settings = [ordered]@{
                'hw.lcd.width' = '720'; 'hw.lcd.height' = '1544'; 'hw.lcd.density' = '280'
                'hw.ramSize' = "$MemoryMb"; 'hw.cpu.ncore' = '2'; 'hw.keyboard' = 'yes'
                'hw.gpu.enabled' = 'yes'; 'hw.gpu.mode' = 'auto'; 'disk.dataPartition.size' = '2G'
            }
            $normalized = New-Object 'System.Collections.Generic.List[string]'
            $seen = @{}
            foreach ($line in $lines) {
                $parts = $line -split '=', 2
                if ($parts.Count -eq 2) {
                    $key = $parts[0].Trim()
                    $value = $parts[1].Trim()
                    if ($settings.Contains($key)) {
                        if (-not $seen.ContainsKey($key)) {
                            $normalized.Add("$key=$($settings[$key])")
                            $seen[$key] = $true
                        }
                        continue
                    }
                }
                $normalized.Add($line)
            }
            foreach ($key in $settings.Keys) {
                if (-not $seen.ContainsKey($key)) { $normalized.Add("$key=$($settings[$key])") }
            }
            [IO.File]::WriteAllLines($config, [string[]]$normalized, (New-Object Text.UTF8Encoding($false)))
        }
        $stdout = Join-Path $tools.AvdHome "emulator-$Port.stdout.log"
        $stderr = Join-Path $tools.AvdHome "emulator-$Port.stderr.log"
        $gpuMode = if ($Headless) { 'software' } else { 'auto' }
        $launchArgs = @(
            '-avd', $tools.AvdName, '-port', "$Port", '-accel', 'on', '-gpu', $gpuMode,
            '-memory', "$MemoryMb", '-cores', '2', '-no-snapshot', '-no-audio', '-no-boot-anim',
            '-no-metrics', '-camera-back', 'none', '-camera-front', 'none'
        )
        if ($ReadOnly) { $launchArgs += '-read-only' }
        $launchOptions = @{}
        if ($Headless) {
            $launchArgs += '-no-window'
            $launchOptions.WindowStyle = 'Hidden'
        }
        $process = Start-Process @launchOptions -FilePath $tools.Emulator -WorkingDirectory $tools.ProjectRoot -PassThru `
            -RedirectStandardOutput $stdout -RedirectStandardError $stderr -ArgumentList $launchArgs
        $deadline = (Get-Date).AddSeconds(240)
        do {
            if ((Read-Adb @('-s', "emulator-$Port", 'shell', 'getprop', 'sys.boot_completed')) -eq '1') {
                Write-Host "Эмулятор готов: emulator-$Port, экран 720 x 1544, плотность 280 dpi."
                return
            }
            if ($process.HasExited) { throw "Эмулятор завершился. Лог: $stderr" }
            Start-Sleep -Seconds 2
        } while ((Get-Date) -lt $deadline)
        throw "Эмулятор не загрузился за 240 секунд. Логи: $($tools.AvdHome). Остановка: windows-demo.ps1 StopEmulator -Port $Port."
    }
}
