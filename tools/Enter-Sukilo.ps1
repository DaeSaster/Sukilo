# Dot-source from the project root. Only updates the current PowerShell process.
$studioJava = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'
$sdkRoot = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
if (-not (Test-Path -LiteralPath (Join-Path $studioJava 'bin\java.exe'))) {
    throw "Studio JDK missing under $studioJava"
}
if (-not (Test-Path -LiteralPath (Join-Path $sdkRoot 'platform-tools\adb.exe'))) {
    throw "Android SDK missing under $sdkRoot"
}
$env:JAVA_HOME = $studioJava
$env:ANDROID_HOME = $sdkRoot
$toolPaths = @(
    "$studioJava\bin"
    "$sdkRoot\platform-tools"
    "$sdkRoot\cmdline-tools\latest\bin"
    "$sdkRoot\emulator"
)
$otherPaths = $env:Path.Split(';') | Where-Object { $_ -notin $toolPaths }
$env:Path = ($toolPaths + $otherPaths) -join ';'
Write-Output 'Sukilo Android tools are available for this shell.'
