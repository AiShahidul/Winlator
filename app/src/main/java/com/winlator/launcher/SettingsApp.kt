package com.winlator.launcher

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun SettingsApp(vm: ShellViewModel, win: AppWindow) {
    val page = win.args.ifBlank { Pages.HOME }
    fun go(target: String) {
        vm.updateWindow(win.id) { it.copy(args = target, title = "Settings") }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 700.dp
        Row(Modifier.fillMaxSize()) {
            if (wide || page == Pages.HOME) {
                SettingsNav(
                    current = page,
                    onOpen = ::go,
                    modifier = Modifier.then(if (wide) Modifier.fillMaxWidth(0.34f) else Modifier.fillMaxWidth()),
                )
            }
            if (wide || page != Pages.HOME) {
                Column(Modifier.weight(1f).fillMaxSize()) {
                    if (page != Pages.HOME) {
                        TextButton(onClick = { go(WinCatalog.parent(page)) }) { Text("Back") }
                    }
                    SettingsBody(vm, page, ::go, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SettingsNav(current: String, onOpen: (String) -> Unit, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
        Text("Settings", fontSize = 28.sp, color = palette.text, modifier = Modifier.padding(12.dp))
        homeIcon(Pages.SYSTEM, "System", Glyph.settings, current, onOpen)
        homeIcon(Pages.BLUETOOTH, "Bluetooth & devices", Icons.Filled.Bluetooth, current, onOpen)
        homeIcon(Pages.NETWORK, "Network & internet", Icons.Filled.Wifi, current, onOpen)
        homeIcon(Pages.PERSONALIZATION, "Personalization", Icons.Filled.Palette, current, onOpen)
        homeIcon(Pages.APPS, "Apps", Icons.Filled.Apps, current, onOpen)
        homeIcon(Pages.ACCOUNTS, "Accounts", Icons.Filled.Person, current, onOpen)
        homeIcon(Pages.TIME, "Time & language", Icons.Filled.Schedule, current, onOpen)
        homeIcon(Pages.ACCESSIBILITY, "Accessibility", Glyph.speed, current, onOpen)
        homeIcon(Pages.PRIVACY, "Privacy & security", Icons.Filled.Security, current, onOpen)
        homeIcon(Pages.UPDATE, "Windows Update", Icons.Filled.Update, current, onOpen)
    }
}

@Composable
private fun homeIcon(page: String, label: String, icon: ImageVector, current: String, onOpen: (String) -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (current == page) palette.accent.copy(alpha = 0.15f) else Color.Transparent)
            .clickable { onOpen(page) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        androidx.compose.material3.Icon(icon, null, tint = palette.accent)
        Text(label, modifier = Modifier.padding(start = 12.dp), color = palette.text)
    }
}

@Composable
private fun SettingsBody(vm: ShellViewModel, page: String, go: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        when (page) {
            Pages.HOME -> {
                SectionTitle("Settings")
                Muted("System, devices, network, personalization, and apps.")
                WinCatalog.homeCards.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        row.forEach { (id, label) ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LocalPalette.current.card)
                                    .clickable { go(id) }
                                    .padding(12.dp),
                            ) { Text(label, color = LocalPalette.current.text) }
                        }
                    }
                }
            }
            Pages.SYSTEM -> {
                SectionTitle("System")
                SettingsGroup {
                    LinkRow(Glyph.brightness, "Display", "Night light, brightness, scale") { go(Pages.DISPLAY) }
                    LinkRow(Glyph.volume, "Sound", "Output volume") { go(Pages.SOUND) }
                    LinkRow(Glyph.notifications, "Notifications", "Focus assist") { go(Pages.NOTIFICATIONS) }
                    LinkRow(Glyph.power, "Power", "Battery") { go(Pages.POWER) }
                    LinkRow(Glyph.storage, "Storage", "Local Disk (C:)") { go(Pages.STORAGE) }
                    LinkRow(Glyph.paste, "Clipboard", "History") { go(Pages.CLIPBOARD) }
                    LinkRow(Glyph.info, "About", vm.pcName) { go(Pages.ABOUT) }
                }
            }
            Pages.DISPLAY -> {
                SectionTitle("Display")
                Muted("These controls change the Winlator desktop. Android display settings stay in the system app.")
                Text("Night light")
                Slider(vm.nightLight, { vm.nightLight = it; vm.save() })
                Text("Brightness for this desktop")
                Slider(if (vm.brightness < 0f) 0.7f else vm.brightness, { vm.brightness = it; vm.save() })
                Text("Text size")
                Slider(vm.textScale, { vm.textScale = it; vm.save() }, valueRange = 0.85f..1.4f)
                SettingsGroup {
                    ToggleRow("Animation effects", checked = vm.animations, onChecked = { vm.animations = it; vm.save() })
                    ToggleRow("Show desktop icons", checked = vm.showDesktopIcons, onChecked = { vm.showDesktopIcons = it; vm.save() })
                }
                Button(onClick = { openSystem(context, Settings.ACTION_DISPLAY_SETTINGS) }) { Text("Android display settings") }
            }
            Pages.SOUND -> {
                SectionTitle("Sound")
                val audio = remember { context.getSystemService(android.media.AudioManager::class.java) }
                val max = audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                var level by remember { mutableStateOf(audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) / max.toFloat()) }
                Slider(level, {
                    level = it
                    audio.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (it * max).toInt(), 0)
                })
                Muted("Controls media volume on this device.")
            }
            Pages.NOTIFICATIONS -> {
                SectionTitle("Notifications")
                SettingsGroup {
                    ToggleRow("Focus assist", "Hides banners except alarms", vm.focusAssist) { vm.focusAssist = it; vm.save() }
                    ToggleRow("Show banners", null, vm.showNotificationBanners) { vm.showNotificationBanners = it; vm.save() }
                }
                TextButton(onClick = { vm.clearNotices() }) { Text("Clear notifications") }
            }
            Pages.POWER -> {
                SectionTitle("Power & battery")
                Muted("${vm.batteryPct}% ${if (vm.batteryCharging) "· charging" else ""}")
                SettingsGroup {
                    ToggleRow("Best power efficiency", "Turns off animation effects", !vm.animations) {
                        vm.animations = !it
                        vm.save()
                    }
                }
                Button(onClick = { vm.lock() }) { Text("Sleep") }
                Button(onClick = { openSystem(context, Settings.ACTION_BATTERY_SAVER_SETTINGS) }, modifier = Modifier.padding(top = 8.dp)) { Text("Android battery settings") }
            }
            Pages.STORAGE -> {
                SectionTitle("Storage")
                val driveStat = StatFs(vm.drive.root.path)
                val data = StatFs(android.os.Environment.getDataDirectory().path)
                Muted("Local Disk (C:) is stored in this app. ${formatBytes(folderSize(vm.drive.root))} used in the Winlator drive.")
                Text("Phone data: ${formatBytes(data.totalBytes - data.availableBytes)} used of ${formatBytes(data.totalBytes)}")
                Text("Winlator drive free: ${formatBytes(driveStat.availableBytes)}", modifier = Modifier.padding(top = 6.dp))
                Button(onClick = { vm.emptyRecycle() }, modifier = Modifier.padding(top = 12.dp)) { Text("Empty Recycle Bin") }
            }
            Pages.CLIPBOARD -> {
                SectionTitle("Clipboard")
                SettingsGroup {
                    ToggleRow("Clipboard history", "Keeps recent text on this device", vm.clipboardHistoryEnabled) {
                        vm.clipboardHistoryEnabled = it
                        vm.save()
                    }
                }
                vm.clipHistory.take(12).forEach { clip ->
                    Text(clip, maxLines = 2, modifier = Modifier.fillMaxWidth().clickable { vm.copyText(clip) }.padding(vertical = 8.dp))
                }
                TextButton(onClick = { vm.clipHistory.clear(); vm.save() }) { Text("Clear") }
            }
            Pages.ABOUT -> {
                SectionTitle("About")
                InfoLine("Device name", vm.pcName)
                InfoLine("Winlator", AppInfo.VERSION)
                InfoLine("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                InfoLine("Security patch", Build.VERSION.SECURITY_PATCH ?: "Unknown")
                InfoLine("Model", "${Build.MANUFACTURER} ${Build.MODEL}")
                InfoLine("Processor", Build.SUPPORTED_ABIS.joinToString())
                var name by remember { mutableStateOf(vm.pcName) }
                OutlinedTextField(name, { name = it }, label = { Text("Rename this PC") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                Button(onClick = { vm.pcName = name.ifBlank { vm.pcName }; vm.save() }) { Text("Rename") }
            }
            Pages.BLUETOOTH -> {
                SectionTitle("Bluetooth & devices")
                Muted(if (vm.bluetoothOn) "Bluetooth is on." else "Bluetooth is off. Android asks before a normal app can change it.")
                Button(onClick = { openSystem(context, Settings.ACTION_BLUETOOTH_SETTINGS) }) { Text("Open Bluetooth settings") }
            }
            Pages.NETWORK -> {
                SectionTitle("Network & internet")
                InfoLine("Wi-Fi", if (vm.wifiConnected) "Connected" else if (vm.wifiEnabled) "On" else "Off")
                InfoLine("Mobile", if (vm.cellular) "Connected" else "Not connected")
                InfoLine("Internet", if (vm.networkValidated) "Available" else "No validated connection")
                Button(onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= 29) {
                        Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                    } else {
                        Intent(Settings.ACTION_WIRELESS_SETTINGS)
                    }
                    openSystem(context, intent)
                }) { Text("Manage internet") }
            }
            Pages.PERSONALIZATION -> {
                SectionTitle("Personalization")
                SettingsGroup {
                    LinkRow(Glyph.wallpaper, "Background", WinCatalog.wallpapers[vm.wallpaperId]) { go(Pages.BACKGROUND) }
                    LinkRow(Glyph.palette, "Colors", if (vm.followSystem) "System" else if (vm.darkMode) "Dark" else "Light") { go(Pages.COLORS) }
                    LinkRow(Glyph.desktop, "Themes", "Combined looks") { go(Pages.THEMES) }
                    LinkRow(Glyph.apps, "Start", "Pins and recommendations") { go(Pages.START) }
                    LinkRow(Glyph.grid, "Taskbar", if (vm.taskbarCentered) "Center" else "Left") { go(Pages.TASKBAR) }
                }
            }
            Pages.BACKGROUND -> {
                SectionTitle("Background")
                WinCatalog.wallpapers.forEachIndexed { index, name ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.setWallpaper(index) }.padding(vertical = 6.dp),
                    ) {
                        Box(Modifier.size(72.dp, 44.dp).clip(RoundedCornerShape(6.dp))) { Wallpaper(index, Modifier.fillMaxSize()) }
                        Text(name + if (vm.wallpaperId == index) "  ·  current" else "", modifier = Modifier.padding(start = 12.dp), color = LocalPalette.current.text)
                    }
                }
            }
            Pages.COLORS -> {
                SectionTitle("Colors")
                SettingsGroup {
                    ToggleRow("Use system light and dark", checked = vm.followSystem) { vm.followSystem = it; vm.save() }
                    ToggleRow("Dark mode", checked = vm.darkMode) { vm.darkMode = it; vm.followSystem = false; vm.save() }
                    ToggleRow("Transparency effects", checked = vm.transparency) { vm.transparency = it; vm.save() }
                    ToggleRow("High contrast", checked = vm.highContrast) { vm.highContrast = it; vm.save() }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    WinCatalog.accents.forEachIndexed { index, color ->
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(color))
                                .clickable { vm.setAccent(index) },
                        )
                    }
                }
            }
            Pages.THEMES -> {
                SectionTitle("Themes")
                listOf(
                    "Bloom light" to { vm.followSystem = false; vm.darkMode = false; vm.setWallpaper(0); vm.setAccent(0) },
                    "Midnight" to { vm.followSystem = false; vm.darkMode = true; vm.setWallpaper(2); vm.setAccent(0) },
                    "Aurora" to { vm.followSystem = false; vm.darkMode = true; vm.setWallpaper(3); vm.setAccent(7) },
                    "Sunrise" to { vm.followSystem = false; vm.darkMode = false; vm.setWallpaper(1); vm.setAccent(4) },
                ).forEach { (label, apply) ->
                    Button(onClick = { apply() }, modifier = Modifier.padding(vertical = 4.dp)) { Text(label) }
                }
            }
            Pages.START -> {
                SectionTitle("Start")
                SettingsGroup {
                    ToggleRow("Show recommended", checked = vm.showRecommended) { vm.showRecommended = it; vm.save() }
                }
                Text("Pinned", modifier = Modifier.padding(top = 8.dp))
                vm.pinned.forEach { id ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(id.removePrefix("pkg:"), modifier = Modifier.padding(vertical = 6.dp))
                        TextButton(onClick = { vm.unpin(id) }) { Text("Unpin") }
                    }
                }
            }
            Pages.TASKBAR -> {
                SectionTitle("Taskbar")
                SettingsGroup {
                    ToggleRow("Center icons", checked = vm.taskbarCentered) { vm.taskbarCentered = it; vm.save() }
                    ToggleRow("Automatically hide", checked = vm.taskbarAutoHide) { vm.taskbarAutoHide = it; vm.taskbarRevealed = !it; vm.save() }
                    ToggleRow("Small taskbar", checked = vm.smallTaskbar) { vm.smallTaskbar = it; vm.save() }
                    ToggleRow("Search", checked = vm.showSearchButton) { vm.showSearchButton = it; vm.save() }
                    ToggleRow("Task view", checked = vm.showTaskViewButton) { vm.showTaskViewButton = it; vm.save() }
                    ToggleRow("Widgets", checked = vm.showWidgetsButton) { vm.showWidgetsButton = it; vm.save() }
                }
            }
            Pages.APPS -> {
                SectionTitle("Installed apps")
                Muted("${vm.installed.size} Android apps can be opened from Start.")
                TextButton(onClick = { vm.openApp(WinAppId.STORE) }) { Text("Open Store") }
                vm.installed.take(80).forEach { app ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(app.label, color = LocalPalette.current.text)
                        Row {
                            TextButton(onClick = { vm.openAndroid(app.packageName) }) { Text("Open") }
                            TextButton(onClick = { vm.pinId("pkg:${app.packageName}") }) { Text("Pin") }
                            TextButton(onClick = {
                                openSystem(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")))
                            }) { Text("Info") }
                            TextButton(onClick = {
                                openSystem(context, Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")))
                            }) { Text("Uninstall") }
                        }
                    }
                }
            }
            Pages.ACCOUNTS -> {
                SectionTitle("Accounts")
                var name by remember { mutableStateOf(vm.userName) }
                var pin by remember { mutableStateOf("") }
                OutlinedTextField(name, { name = it }, label = { Text("Your name") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { vm.userName = name.ifBlank { "User" }; vm.save() }) { Text("Save name") }
                Muted(if (vm.pinHash.isEmpty()) "Sign-in PIN is off." else "A PIN is required at the lock screen.")
                OutlinedTextField(pin, { pin = it }, label = { Text("New PIN (4 or more digits)") }, modifier = Modifier.fillMaxWidth())
                Row {
                    Button(onClick = { vm.setPin(pin); pin = "" }) { Text("Set PIN") }
                    TextButton(onClick = { vm.clearPin() }) { Text("Remove PIN") }
                }
                val secure = remember {
                    context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
                }
                Muted(if (secure) "This phone has a screen lock." else "This phone does not have a secure screen lock.")
                Button(onClick = { vm.signOut() }) { Text("Sign out") }
            }
            Pages.TIME -> {
                SectionTitle("Date & time")
                SettingsGroup {
                    ToggleRow("24-hour clock", checked = vm.hour24) { vm.hour24 = it; vm.save() }
                }
                Text("World clocks", modifier = Modifier.padding(top = 8.dp))
                WinCatalog.zones.forEach { (id, label) ->
                    ToggleRow(label, id, vm.worldClocks.contains(id)) { checked ->
                        vm.worldClocks = if (checked) (vm.worldClocks + id).distinct() else vm.worldClocks.filterNot { it == id }
                        vm.save()
                    }
                }
                Button(onClick = { openSystem(context, Settings.ACTION_DATE_SETTINGS) }) { Text("Android date settings") }
            }
            Pages.ACCESSIBILITY -> {
                SectionTitle("Accessibility")
                Text("Text size")
                Slider(vm.textScale, { vm.textScale = it; vm.save() }, valueRange = 0.85f..1.6f)
                SettingsGroup {
                    ToggleRow("Animation effects", checked = vm.animations) { vm.animations = it; vm.save() }
                    ToggleRow("High contrast", checked = vm.highContrast) { vm.highContrast = it; vm.save() }
                }
            }
            Pages.PRIVACY -> {
                SectionTitle("Privacy & security")
                Muted("Winlator does not send your files, PIN, clipboard, or mail anywhere. Weather uses Open-Meteo only when you refresh it. Edge loads the sites you open.")
                SettingsGroup {
                    ToggleRow("Clipboard history", checked = vm.clipboardHistoryEnabled) { vm.clipboardHistoryEnabled = it; vm.save() }
                }
                Button(onClick = { vm.openApp(WinAppId.SECURITY) }) { Text("Open Windows Security") }
            }
            Pages.UPDATE -> {
                SectionTitle("Windows Update")
                Muted("You're running Winlator ${AppInfo.VERSION}. Updates are published with the project source.")
                Button(onClick = { vm.openApp(WinAppId.EDGE, AppInfo.REPO_URL, "Edge") }) { Text("Open the project page") }
            }
            else -> {
                SectionTitle("Settings")
                TextButton(onClick = { go(Pages.HOME) }) { Text("Home") }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, color = LocalPalette.current.textSecondary, fontSize = 12.sp)
        Text(value, color = LocalPalette.current.text)
    }
}

private fun folderSize(file: File): Long {
    if (file.isFile) return file.length()
    return file.listFiles()?.sumOf { folderSize(it) } ?: 0L
}

private fun openSystem(context: android.content.Context, action: String) {
    openSystem(context, Intent(action))
}

private fun openSystem(context: android.content.Context, intent: Intent) {
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
