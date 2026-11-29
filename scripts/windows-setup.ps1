#requires -Version 5.1
[CmdletBinding()]
param(
    [string]$SdkPath,
    [string]$JavaHome,
    [string]$PythonPath,
    [switch]$AllowMissingPackages,
    [switch]$RequireEmulator,
    [switch]$Quiet
)

$ErrorActionPreference = 'Stop'
if ($env:OS -ne 'Windows_NT') { throw 'Нужна Windows и PowerShell 5.1 или новее.' }
$projectRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$workspaceRoot = Split-Path -Parent $projectRoot
$toolRoots = @($workspaceRoot, (Split-Path -Parent $workspaceRoot)) | Where-Object { $_ }

function Test-Runtime([string]$Executable, [string]$Arguments) {
    $info = New-Object System.Diagnostics.ProcessStartInfo
    $info.FileName = $Executable
    $info.Arguments = $Arguments
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.RedirectStandardOutput = $true
    $info.RedirectStandardError = $true
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = $info
    try {
        if (-not $process.Start()) { return $null }
        $stdout = $process.StandardOutput.ReadToEnd()
        $stderr = $process.StandardError.ReadToEnd()
        $process.WaitForExit()
        return [pscustomobject]@{ Code = $process.ExitCode; Output = $stdout + $stderr }
    } catch { return $null } finally { $process.Dispose() }
}

$javaCandidates = @()
if ($JavaHome) {
    $javaCandidates = @($JavaHome)
} else {
    $javaCandidates += @($env:JAVA_HOME, $env:JDK_HOME)
    foreach ($toolRoot in $toolRoots) {
        $javaCandidates += @(Get-Item -Path (Join-Path $toolRoot 'jdk-17*') -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending | Select-Object -ExpandProperty FullName)
    }
    $command = Get-Command java.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($command) { $javaCandidates += Split-Path (Split-Path $command.Source -Parent) -Parent }
    foreach ($pattern in @(
        "$env:ProgramFiles\Eclipse Adoptium\jdk-17*",
        "$env:ProgramFiles\Microsoft\jdk-17*",
        "$env:ProgramFiles\Java\jdk-17*",
        "$env:ProgramFiles\Amazon Corretto\jdk17*"
    )) {
        $javaCandidates += @(Get-Item -Path $pattern -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName)
    }
}
$selectedJava = $null
foreach ($candidate in @($javaCandidates | Where-Object { $_ } | Select-Object -Unique)) {
    $java = Join-Path $candidate 'bin\java.exe'
    if (-not (Test-Path -LiteralPath $java -PathType Leaf) -or
        -not (Test-Path -LiteralPath (Join-Path $candidate 'bin\javac.exe') -PathType Leaf)) { continue }
    $probe = Test-Runtime $java '-version'
    if ($probe -and $probe.Code -eq 0 -and $probe.Output -match '(?m)^(?:openjdk|java) (?:version )?"?17(?:[."]|\s)') {
        $selectedJava = [IO.Path]::GetFullPath($candidate)
        break
    }
}
if (-not $selectedJava) {
    throw 'Не найден JDK 17 с java.exe и javac.exe. Установите JDK 17 или укажите -JavaHome. См. docs/WINDOWS.md.'
}

$pythonCandidates = @()
if ($PythonPath) {
    $pythonCandidates += [pscustomobject]@{ Path = $PythonPath; Prefix = @() }
} else {
    foreach ($name in @('py.exe', 'python.exe', 'python3.exe')) {
        $command = Get-Command $name -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($command -and $command.Source -notmatch '\\WindowsApps\\') {
            $prefix = @()
            if ($name -eq 'py.exe') { $prefix = @('-3') }
            $pythonCandidates += [pscustomobject]@{ Path = $command.Source; Prefix = $prefix }
        }
    }
}
$selectedPython = $null
foreach ($candidate in $pythonCandidates) {
    if (-not (Test-Path -LiteralPath $candidate.Path -PathType Leaf)) { continue }
    $arguments = (($candidate.Prefix -join ' ') + ' -c "import sys; print(sys.version.split()[0]); sys.exit(0 if sys.version_info >= (3, 10) else 2)"').Trim()
    $probe = Test-Runtime $candidate.Path $arguments
    if ($probe -and $probe.Code -eq 0 -and $probe.Output.Trim() -match '^3\.\d+\.\d+') {
        $selectedPython = $candidate
        break
    }
}
if (-not $selectedPython) {
    throw 'Не найден Python 3.10 или новее. Установите Python либо укажите -PythonPath к настоящему python.exe, не ярлыку Microsoft Store.'
}

$sdkCandidates = @()
if ($SdkPath) {
    $sdkCandidates = @($SdkPath)
} else {
    $sdkCandidates += @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)
    $sdkCandidates += @($toolRoots | ForEach-Object { Join-Path $_ 'sdk' })
    if ($env:LOCALAPPDATA) { $sdkCandidates += Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
    $command = Get-Command adb.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($command) { $sdkCandidates += Split-Path (Split-Path $command.Source -Parent) -Parent }
}
$selectedSdk = $null
foreach ($candidate in @($sdkCandidates | Where-Object { $_ } | Select-Object -Unique)) {
    if ((Test-Path -LiteralPath (Join-Path $candidate 'cmdline-tools') -PathType Container) -or
        (Test-Path -LiteralPath (Join-Path $candidate 'platform-tools') -PathType Container) -or
        (Test-Path -LiteralPath (Join-Path $candidate 'platforms') -PathType Container)) {
        $selectedSdk = [IO.Path]::GetFullPath($candidate)
        break
    }
}
if (-not $selectedSdk) {
    throw 'Не найден Android SDK. Установите SDK через Android Studio, затем укажите -SdkPath. См. docs/WINDOWS.md.'
}

$sdkManager = $null
$avdManager = $null
$toolsDirectories = @((Join-Path $selectedSdk 'cmdline-tools\latest'))
$toolsDirectories += @(Get-ChildItem -LiteralPath (Join-Path $selectedSdk 'cmdline-tools') -Directory -ErrorAction SilentlyContinue |
    Sort-Object Name -Descending | Select-Object -ExpandProperty FullName)
foreach ($directory in $toolsDirectories) {
    if (Test-Path -LiteralPath (Join-Path $directory 'bin\sdkmanager.bat') -PathType Leaf) {
        $sdkManager = Join-Path $directory 'bin\sdkmanager.bat'
        $avdManager = Join-Path $directory 'bin\avdmanager.bat'
        break
    }
}
$required = [ordered]@{
    'platforms;android-36' = 'platforms\android-36\android.jar'
    'build-tools;36.0.0' = 'build-tools\36.0.0\aapt2.exe'
    'platform-tools' = 'platform-tools\adb.exe'
}
$systemImage = 'system-images;android-37.0;default;x86_64'
$avdName = 'spaces-api37-windows'
if ($RequireEmulator) {
    $required['emulator'] = 'emulator\emulator.exe'
    $required[$systemImage] = 'system-images\android-37.0\default\x86_64\system.img'
}
$missing = @($required.Keys | Where-Object {
    -not (Test-Path -LiteralPath (Join-Path $selectedSdk $required[$_]) -PathType Leaf)
})
if ($missing.Count -gt 0 -and -not $AllowMissingPackages) {
    throw ("В SDK отсутствуют пакеты: " + ($missing -join ', ') + '. Команды установки: docs/WINDOWS.md; для диагностики добавьте -AllowMissingPackages.')
}

$env:JAVA_HOME = $selectedJava
$env:ANDROID_HOME = $selectedSdk
$env:ANDROID_SDK_ROOT = $selectedSdk
if (-not $env:GRADLE_USER_HOME) {
    $env:GRADLE_USER_HOME = Join-Path $projectRoot '.work\gradle-windows-cache'
    $sdkParent = Split-Path -Parent $selectedSdk
    $sharedCache = Join-Path $sdkParent 'gradle-cache'
    if ($toolRoots -contains $sdkParent -and (Test-Path -LiteralPath $sharedCache -PathType Container)) {
        $env:GRADLE_USER_HOME = $sharedCache
    }
}
$env:TEMP = $env:TMP = Join-Path $projectRoot '.work\windows-temp'
New-Item -ItemType Directory -Path $env:TEMP -Force | Out-Null
$env:ANDROID_USER_HOME = Join-Path $projectRoot '.work\android-user-windows'
$env:ANDROID_AVD_HOME = Join-Path $projectRoot '.work\windows-avd'
$env:PATH = (Join-Path $selectedJava 'bin') + ';' + (Join-Path $selectedSdk 'platform-tools') + ';' + $env:PATH
if (-not $Quiet) {
    Write-Host "JDK 17: $selectedJava"
    Write-Host "Python: $($selectedPython.Path)"
    Write-Host "Android SDK: $selectedSdk"
    if ($missing.Count -gt 0) { Write-Warning ('Нужно установить: ' + ($missing -join ', ')) }
}
[pscustomobject]@{
    ProjectRoot = $projectRoot
    JavaHome = $selectedJava
    Python = $selectedPython.Path
    PythonPrefix = @($selectedPython.Prefix)
    SdkPath = $selectedSdk
    SdkManager = $sdkManager
    AvdManager = $avdManager
    Adb = Join-Path $selectedSdk 'platform-tools\adb.exe'
    Aapt2 = Join-Path $selectedSdk 'build-tools\36.0.0\aapt2.exe'
    Emulator = Join-Path $selectedSdk 'emulator\emulator.exe'
    AvdHome = $env:ANDROID_AVD_HOME
    SystemImage = $systemImage
    AvdName = $avdName
    AvdPath = Join-Path $env:ANDROID_AVD_HOME ($avdName + '.avd')
    MissingPackages = $missing
}
