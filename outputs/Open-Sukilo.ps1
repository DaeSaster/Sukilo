# Open the local test copy only on Sukilo's dedicated emulator.
param(
    [ValidateSet('host', 'software')]
    [string]$Graphics = 'host'
)

$ErrorActionPreference = 'Stop'
$folder = Get-Item -LiteralPath $PSScriptRoot
if ($folder.LinkType -eq 'Junction') { $folder = Get-Item -LiteralPath ($folder.Target | Select-Object -First 1) }
$root = $folder.Parent.FullName
. (Join-Path $root 'tools\Enter-Sukilo.ps1')
$avdName = 'Sukilo_API_37'
$apk = Join-Path $root 'outputs\Sukilo-0.2.1-debug.apk'
if (-not (Test-Path -LiteralPath $apk)) {
    $apk = Join-Path $root 'android\app\build\outputs\apk\debug\app-debug.apk'
}
if (-not (Test-Path -LiteralPath $apk)) { throw 'Build the debug APK in Android Studio first.' }

function Find-SukiloEmulator {
    foreach ($entry in (adb.exe devices)) {
        if ($entry -match '^(emulator-\d+)\s+device$') {
            $serial = $Matches[1]
            $name = adb.exe -s $serial emu avd name | Select-Object -First 1
            if ($name -and $name.Trim() -eq $avdName) { return $serial }
        }
    }
}

$device = Find-SukiloEmulator
if (-not $device) {
    $emulator = Join-Path $env:ANDROID_HOME 'emulator\emulator.exe'
    if ($avdName -notin (& $emulator -list-avds)) { throw "Create $avdName in Android Studio first." }
    Write-Output 'Opening the virtual phone. Please wait for Android to start.'
    Start-Process -FilePath $emulator -WindowStyle Normal -ArgumentList @(
        '-avd', $avdName, '-gpu', $Graphics, '-no-audio', '-no-boot-anim'
    )
}
$deadline = (Get-Date).AddMinutes(4)
do {
    if ((Get-Date) -ge $deadline) { throw 'Android did not finish starting. Check Device Manager.' }
    Start-Sleep -Seconds 2
    $device = Find-SukiloEmulator
} until ($device -and ((adb.exe -s $device shell getprop sys.boot_completed) -eq '1'))

adb.exe -s $device install -r $apk
if ($LASTEXITCODE) { throw 'Installation failed. Keep the existing app and its records intact.' }
adb.exe -s $device shell am start -W -n com.sukilo.pos.debug/com.sukilo.pos.MainActivity
if ($LASTEXITCODE) { throw 'Android could not open the test app.' }
