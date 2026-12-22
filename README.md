# Phone Reset

A small Android app (Android 6 and up) that factory resets the phone it runs on, for phones whose Settings app is broken.

## Before you erase

- Back up what you need. A reset deletes everything on the phone.
- Know the email and password of the Google account on the phone. Android will probably ask for it after the reset, and this app does not bypass that.

## Which way to use

| What still works on the phone | Use |
|---|---|
| You can install an APK | This app, installed on the phone |
| USB debugging is already on | This app, installed with `install-via-usb.ps1` |
| Neither | Recovery mode, or google.com/android/find |

Allowing APK installs and turning on USB debugging are both done in Settings. If Settings will not open at all and neither was already allowed, this app cannot be installed. Use recovery mode.

## Install on the phone

1. Build the app (see **Build** below), then copy `app/build/outputs/apk/debug/app-debug.apk` to the phone and open it.
2. Allow the install if Android asks. Play Protect may warn about it because it is not from the Play Store.

## Install over USB

Connect only the phone you want to reset, then run:

```powershell
powershell -ExecutionPolicy Bypass -File .\install-via-usb.ps1
```

This also turns on the reset permission, so the phone does not need to show that screen. It does not erase anything.

## Reset

1. Open Phone Reset and tap **Turn on reset permission**.
2. Type `ERASE`, tap **Erase this phone**, then **Erase now**.

To uninstall the app without resetting, tap **Turn off reset permission** first.

## Recovery mode

1. Turn the phone off.
2. Hold Power and Volume Up until a menu or logo appears. The buttons vary by brand.
3. Choose **Wipe data/factory reset** with the volume keys and press Power.
4. Confirm, then choose **Reboot system now**.

## Build

```powershell
.\gradlew.bat assembleDebug
```

Keep `targetSdk` at 33. From 34, Android blocks a normal device-admin app from wiping the whole phone.
