# Winlator

Winlator is a Windows 11-style launcher for Android. It gives the phone a desktop shell: boot and lock screens, a taskbar, Start menu, search, widgets, quick settings, virtual desktops, and resizable windows.

It is an independent app. It is not Windows, it does not include Windows, and it is not affiliated with Microsoft. It is also not the Wine-based app that shares this name.

## What you can do

- Use it as the Home screen, or open it from the app list
- Browse Local Disk (C:), which lives in this app's storage, including the Recycle Bin
- Open the apps that ship with the shell: Edge, File Explorer, Notepad, WordPad, Calculator, Calendar, Clock, Photos, Paint, Terminal, Task Manager, Weather, Mail, Camera, Maps, Music, Voice Recorder, Snipping Tool, Store, Settings, and more
- Launch Android apps installed on the device from Start, pin them, or open their system app info
- Change wallpaper, accent color, light or dark mode, taskbar alignment, and a sign-in PIN
- Set alarms that can ring after reboot

Wi-Fi, Bluetooth, and powering the phone off stay with Android. The quick settings open the system panels for those, because a normal app is not allowed to toggle them itself. Shut down and restart return to the Winlator lock screen.

Files, mail, notes, the PIN, and clipboard history stay on the device.

## Install

The release APK is published with this repository. On a phone with install from unknown sources allowed:

```bash
adb install -r apk/Winlator-1.0.0.apk
```

Open Winlator, or press Home and choose it as the launcher.

## Build

Install JDK 17 and Android SDK 35, then:

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. The release build is signed with the debug key so it can be installed for personal use.
