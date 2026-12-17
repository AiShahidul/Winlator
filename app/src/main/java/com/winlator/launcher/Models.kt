package com.winlator.launcher

import androidx.compose.ui.graphics.ImageBitmap

enum class Phase { BOOT, LOCK, DESKTOP, SHUTDOWN, RESTART }

enum class WinAppId {
    EXPLORER, EDGE, SETTINGS, STORE, NOTEPAD, WORDPAD, CALCULATOR, CALENDAR, CLOCK,
    PHOTOS, PAINT, TERMINAL, TASK_MANAGER, WEATHER, MAIL, CAMERA, MAPS, MUSIC,
    SECURITY, SNIP, CONTROL_PANEL, DEVICE_MANAGER, STICKIES, RECORDER, CLIPBOARD, EVENT_VIEWER,
}

enum class Snap { FLOAT, MAX, LEFT, RIGHT, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

enum class SortMode { NAME, DATE, SIZE, TYPE }

enum class HitKind { APP, ANDROID, SETTING, FILE, WEB }

enum class DeskKind { RECYCLE, FILE, FOLDER, SHORTCUT }

data class WindowBounds(
    val x: Float = 0.08f,
    val y: Float = 0.06f,
    val w: Float = 0.78f,
    val h: Float = 0.82f,
)

data class AppWindow(
    val id: String,
    val app: WinAppId,
    val title: String,
    val desktopId: Int,
    val minimized: Boolean = false,
    val snap: Snap = Snap.MAX,
    val z: Int = 0,
    val args: String = "",
    val bounds: WindowBounds = WindowBounds(),
)

data class VirtualDesktop(val id: Int, val name: String)

data class SearchHit(
    val title: String,
    val subtitle: String,
    val kind: HitKind,
    val key: String,
)

data class RecentItem(
    val title: String,
    val subtitle: String,
    val kind: HitKind,
    val key: String,
    val time: Long,
)

data class DeskItem(
    val key: String,
    val label: String,
    val kind: DeskKind,
    val path: String? = null,
    val app: WinAppId? = null,
    val args: String = "",
)

data class StickyNote(
    val id: String,
    val text: String,
    val x: Float,
    val y: Float,
    val color: Int,
)

data class TodoItem(val id: String, val text: String, val done: Boolean)

data class CalEvent(val id: String, val title: String, val day: String, val time: String)

data class AlarmItem(
    val id: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val label: String,
    val days: List<Int>,
)

data class MailMessage(
    val id: String,
    val from: String,
    val subject: String,
    val body: String,
    val time: Long,
    val unread: Boolean,
    val folder: String,
)

data class ShellLog(val time: Long, val source: String, val message: String)

data class NoteDoc(
    val id: String,
    val name: String,
    val path: String,
    val content: String,
    val modified: Long,
)

data class LaunchableApp(
    val label: String,
    val packageName: String,
    val activity: String,
    val icon: ImageBitmap?,
)

data class FileClip(val paths: List<String>, val cut: Boolean)

data class MenuEntry(
    val label: String,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    val onClick: (() -> Unit)? = null,
)

data class PopupMenu(val x: Float, val y: Float, val entries: List<MenuEntry>)

data class DayForecast(val date: String, val max: Double, val min: Double, val code: Int)

data class WeatherBundle(
    val place: String,
    val tempC: Double,
    val code: Int,
    val wind: Double,
    val daily: List<DayForecast>,
    val updated: Long,
)

data class SettingLink(val title: String, val subtitle: String, val page: String, val group: String)

object Pages {
    const val HOME = "home"
    const val SYSTEM = "system"
    const val DISPLAY = "display"
    const val SOUND = "sound"
    const val NOTIFICATIONS = "notifications"
    const val POWER = "power"
    const val STORAGE = "storage"
    const val CLIPBOARD = "clipboard"
    const val ABOUT = "about"
    const val BLUETOOTH = "bluetooth"
    const val NETWORK = "network"
    const val PERSONALIZATION = "personalization"
    const val BACKGROUND = "background"
    const val COLORS = "colors"
    const val THEMES = "themes"
    const val START = "start"
    const val TASKBAR = "taskbar"
    const val APPS = "apps"
    const val ACCOUNTS = "accounts"
    const val TIME = "time"
    const val ACCESSIBILITY = "accessibility"
    const val PRIVACY = "privacy"
    const val UPDATE = "update"
}

object WinCatalog {
    data class Entry(val app: WinAppId, val label: String, val blurb: String, val keywords: String)

    val apps = listOf(
        Entry(WinAppId.EXPLORER, "File Explorer", "Browse Local Disk (C:) and your folders.", "files folder this pc"),
        Entry(WinAppId.EDGE, "Edge", "Browse the web.", "browser internet web"),
        Entry(WinAppId.SETTINGS, "Settings", "Personalize Winlator and this device.", "system control"),
        Entry(WinAppId.STORE, "Store", "Open the apps that ship with Winlator.", "apps shop"),
        Entry(WinAppId.NOTEPAD, "Notepad", "Write plain text.", "text editor notes"),
        Entry(WinAppId.WORDPAD, "WordPad", "Write with a larger, serif page.", "document write"),
        Entry(WinAppId.CALCULATOR, "Calculator", "Standard and scientific calculator.", "math calc"),
        Entry(WinAppId.CALENDAR, "Calendar", "Month view and local events.", "date agenda"),
        Entry(WinAppId.CLOCK, "Clock", "Alarms, world clock, timer, and stopwatch.", "time alarm"),
        Entry(WinAppId.PHOTOS, "Photos", "Pictures on this device and in your Pictures folder.", "images gallery"),
        Entry(WinAppId.PAINT, "Paint", "Draw and save a picture.", "draw sketch"),
        Entry(WinAppId.TERMINAL, "Terminal", "A small command window for your Winlator drive.", "cmd powershell console"),
        Entry(WinAppId.TASK_MANAGER, "Task Manager", "Windows, performance, and startup apps.", "processes cpu ram"),
        Entry(WinAppId.WEATHER, "Weather", "Local forecast from Open-Meteo.", "temperature rain"),
        Entry(WinAppId.MAIL, "Mail", "Local inbox stored on this device.", "email message"),
        Entry(WinAppId.CAMERA, "Camera", "Take a photo with the device camera.", "photo capture"),
        Entry(WinAppId.MAPS, "Maps", "OpenStreetMap in a window.", "location map"),
        Entry(WinAppId.MUSIC, "Music", "Play audio from this device.", "songs player"),
        Entry(WinAppId.SECURITY, "Windows Security", "A summary of protections Android already provides.", "defender virus firewall"),
        Entry(WinAppId.SNIP, "Snipping Tool", "Capture a region of the desktop.", "screenshot snip"),
        Entry(WinAppId.CONTROL_PANEL, "Control Panel", "Classic icons for the same settings.", "control panel"),
        Entry(WinAppId.DEVICE_MANAGER, "Device Manager", "Hardware and system details for this phone.", "devices hardware"),
        Entry(WinAppId.STICKIES, "Sticky Notes", "Notes that stay on the desktop.", "sticky reminder"),
        Entry(WinAppId.RECORDER, "Voice Recorder", "Record a voice memo.", "mic audio"),
        Entry(WinAppId.CLIPBOARD, "Clipboard", "Recent text copied on this device.", "paste clip"),
        Entry(WinAppId.EVENT_VIEWER, "Event Viewer", "What Winlator has been doing.", "log events"),
    )

    fun entry(app: WinAppId) = apps.first { it.app == app }
    fun label(app: WinAppId) = entry(app).label

    val multiWindow = setOf(WinAppId.EXPLORER, WinAppId.EDGE)

    val settings = listOf(
        SettingLink("Display", "Brightness, night light, text size", Pages.DISPLAY, "System"),
        SettingLink("Sound", "Volume", Pages.SOUND, "System"),
        SettingLink("Notifications", "Focus assist and banners", Pages.NOTIFICATIONS, "System"),
        SettingLink("Power", "Battery and power mode", Pages.POWER, "System"),
        SettingLink("Storage", "Drive and recycle bin", Pages.STORAGE, "System"),
        SettingLink("Clipboard", "Clipboard history", Pages.CLIPBOARD, "System"),
        SettingLink("About", "Device and Winlator version", Pages.ABOUT, "System"),
        SettingLink("Bluetooth & devices", "Paired devices and Bluetooth settings", Pages.BLUETOOTH, "Bluetooth"),
        SettingLink("Network & internet", "Wi-Fi, mobile data, and adapters", Pages.NETWORK, "Network"),
        SettingLink("Background", "Desktop wallpaper", Pages.BACKGROUND, "Personalization"),
        SettingLink("Colors", "Light, dark, and accent color", Pages.COLORS, "Personalization"),
        SettingLink("Themes", "Wallpaper, color, and mode together", Pages.THEMES, "Personalization"),
        SettingLink("Start", "Pins and recommendations", Pages.START, "Personalization"),
        SettingLink("Taskbar", "Alignment, auto-hide, and buttons", Pages.TASKBAR, "Personalization"),
        SettingLink("Installed apps", "Android apps on this device", Pages.APPS, "Apps"),
        SettingLink("Accounts", "Your name, PIN, and sign-in", Pages.ACCOUNTS, "Accounts"),
        SettingLink("Date & time", "Clock format and world clocks", Pages.TIME, "Time"),
        SettingLink("Accessibility", "Text size, contrast, motion", Pages.ACCESSIBILITY, "Accessibility"),
        SettingLink("Privacy & security", "What stays on this device", Pages.PRIVACY, "Privacy"),
        SettingLink("Windows Update", "Winlator version and GitHub", Pages.UPDATE, "Update"),
    )

    val homeCards = listOf(
        Pages.SYSTEM to "System",
        Pages.BLUETOOTH to "Bluetooth & devices",
        Pages.NETWORK to "Network & internet",
        Pages.PERSONALIZATION to "Personalization",
        Pages.APPS to "Apps",
        Pages.ACCOUNTS to "Accounts",
        Pages.TIME to "Time & language",
        Pages.ACCESSIBILITY to "Accessibility",
        Pages.PRIVACY to "Privacy & security",
        Pages.UPDATE to "Windows Update",
    )

    fun parent(page: String): String = when (page) {
        Pages.DISPLAY, Pages.SOUND, Pages.NOTIFICATIONS, Pages.POWER, Pages.STORAGE, Pages.CLIPBOARD, Pages.ABOUT -> Pages.SYSTEM
        Pages.BACKGROUND, Pages.COLORS, Pages.THEMES, Pages.START, Pages.TASKBAR -> Pages.PERSONALIZATION
        Pages.SYSTEM, Pages.BLUETOOTH, Pages.NETWORK, Pages.PERSONALIZATION, Pages.APPS,
        Pages.ACCOUNTS, Pages.TIME, Pages.ACCESSIBILITY, Pages.PRIVACY, Pages.UPDATE -> Pages.HOME
        else -> Pages.HOME
    }

    val wallpapers = listOf("Bloom", "Sunrise", "Midnight", "Aurora", "Coast", "Glow")

    val accents = listOf(
        0xFF0067C0.toInt(),
        0xFF6B4EFF.toInt(),
        0xFFE3008C.toInt(),
        0xFFE81123.toInt(),
        0xFFFF8C00.toInt(),
        0xFFFFB900.toInt(),
        0xFF107C10.toInt(),
        0xFF00B7C3.toInt(),
    )

    val zones = listOf(
        "Asia/Dhaka" to "Dhaka",
        "Asia/Dubai" to "Dubai",
        "Asia/Kolkata" to "Kolkata",
        "Asia/Tokyo" to "Tokyo",
        "Asia/Singapore" to "Singapore",
        "Europe/London" to "London",
        "Europe/Paris" to "Paris",
        "America/New_York" to "New York",
        "America/Los_Angeles" to "Los Angeles",
        "Australia/Sydney" to "Sydney",
        "Africa/Cairo" to "Cairo",
        "Pacific/Auckland" to "Auckland",
    )
}

fun weatherText(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Mostly clear"
    3 -> "Cloudy"
    45, 48 -> "Fog"
    51, 53, 55, 56, 57 -> "Drizzle"
    61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
    71, 73, 75, 77, 85, 86 -> "Snow"
    95, 96, 99 -> "Thunderstorm"
    else -> "Mixed"
}
