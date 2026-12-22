# Installs Phone Reset over USB and turns on its reset permission, for phones
# whose Settings app cannot show the permission screen.
# It never erases anything: you still type ERASE and confirm on the phone.

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'

if (-not (Test-Path $adb)) { Write-Host "adb was not found at $adb"; exit 1 }
if (-not (Test-Path $apk)) { Write-Host "Build the app first: .\gradlew.bat assembleDebug"; exit 1 }

$phones = @(& $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\tdevice$' })
if ($phones.Count -ne 1) {
    Write-Host "Expected exactly one phone, found $($phones.Count)."
    Write-Host "Connect only the phone you want to reset, with USB debugging on, and accept the prompt on its screen."
    exit 1
}

& $adb install -r $apk
if ($LASTEXITCODE -ne 0) { Write-Host 'Install failed.'; exit 1 }

& $adb shell dpm set-active-admin com.resetapp/.ResetAdminReceiver
if ($LASTEXITCODE -ne 0) {
    Write-Host 'The app is installed, but the permission was not turned on. Try the button in the app.'
}

& $adb shell am start -n com.resetapp/.MainActivity
Write-Host 'Phone Reset is open on the phone. Finish there.'
