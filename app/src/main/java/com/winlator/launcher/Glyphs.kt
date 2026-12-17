package com.winlator.launcher

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

fun glyphFor(app: WinAppId): ImageVector = when (app) {
    WinAppId.EXPLORER -> Icons.Filled.Folder
    WinAppId.EDGE -> Icons.Filled.Public
    WinAppId.SETTINGS -> Icons.Filled.Settings
    WinAppId.STORE -> Icons.Filled.Store
    WinAppId.NOTEPAD -> Icons.Filled.Article
    WinAppId.WORDPAD -> Icons.Filled.Article
    WinAppId.CALCULATOR -> Icons.Filled.Calculate
    WinAppId.CALENDAR -> Icons.Filled.CalendarMonth
    WinAppId.CLOCK -> Icons.Filled.AccessTime
    WinAppId.PHOTOS -> Icons.Filled.Photo
    WinAppId.PAINT -> Icons.Filled.Brush
    WinAppId.TERMINAL -> Icons.Filled.Terminal
    WinAppId.TASK_MANAGER -> Icons.Filled.Speed
    WinAppId.WEATHER -> Icons.Filled.WbSunny
    WinAppId.MAIL -> Icons.Filled.Email
    WinAppId.CAMERA -> Icons.Filled.CameraAlt
    WinAppId.MAPS -> Icons.Filled.Map
    WinAppId.MUSIC -> Icons.Filled.MusicNote
    WinAppId.SECURITY -> Icons.Filled.Shield
    WinAppId.SNIP -> Icons.Filled.Videocam
    WinAppId.CONTROL_PANEL -> Icons.Filled.Tune
    WinAppId.DEVICE_MANAGER -> Icons.Filled.DeveloperBoard
    WinAppId.STICKIES -> Icons.Filled.StickyNote2
    WinAppId.RECORDER -> Icons.Filled.Mic
    WinAppId.CLIPBOARD -> Icons.Filled.ContentPaste
    WinAppId.EVENT_VIEWER -> Icons.Filled.Article
}

fun glyphTint(app: WinAppId): Color = when (app) {
    WinAppId.EXPLORER -> Color(0xFFFFB900)
    WinAppId.EDGE -> Color(0xFF0F7BDB)
    WinAppId.SETTINGS -> Color(0xFF6B6B6B)
    WinAppId.STORE -> Color(0xFF0078D4)
    WinAppId.NOTEPAD -> Color(0xFF4A90D9)
    WinAppId.WORDPAD -> Color(0xFF2B579A)
    WinAppId.CALCULATOR -> Color(0xFF107C10)
    WinAppId.CALENDAR -> Color(0xFF0078D4)
    WinAppId.CLOCK -> Color(0xFF0078D4)
    WinAppId.PHOTOS -> Color(0xFFCA5010)
    WinAppId.PAINT -> Color(0xFF0F7B0F)
    WinAppId.TERMINAL -> Color(0xFF1A1A1A)
    WinAppId.TASK_MANAGER -> Color(0xFF0078D4)
    WinAppId.WEATHER -> Color(0xFF4CC2FF)
    WinAppId.MAIL -> Color(0xFF0F6CBD)
    WinAppId.CAMERA -> Color(0xFF5B5FC7)
    WinAppId.MAPS -> Color(0xFF107C10)
    WinAppId.MUSIC -> Color(0xFFE43BA6)
    WinAppId.SECURITY -> Color(0xFF107C10)
    WinAppId.SNIP -> Color(0xFF8E44AD)
    WinAppId.CONTROL_PANEL -> Color(0xFF0078D4)
    WinAppId.DEVICE_MANAGER -> Color(0xFF5C5C5C)
    WinAppId.STICKIES -> Color(0xFFF7D547)
    WinAppId.RECORDER -> Color(0xFFC239B3)
    WinAppId.CLIPBOARD -> Color(0xFF5B5FC7)
    WinAppId.EVENT_VIEWER -> Color(0xFF486860)
}

object Glyph {
    val search = Icons.Filled.Search
    val folder = Icons.Filled.Folder
    val folderOpen = Icons.Filled.FolderOpen
    val settings = Icons.Filled.Settings
    val close = Icons.Filled.Close
    val minimize = Icons.Filled.Remove
    val maximize = Icons.Filled.FilterNone
    val power = Icons.Filled.PowerSettingsNew
    val person = Icons.Filled.Person
    val account = Icons.Filled.AccountCircle
    val lock = Icons.Filled.Lock
    val notifications = Icons.Filled.Notifications
    val volume = Icons.Filled.VolumeUp
    val brightness = Icons.Filled.Brightness6
    val wifi = Icons.Filled.Wifi
    val wifiOff = Icons.Filled.WifiOff
    val bluetooth = Icons.Filled.Bluetooth
    val airplane = Icons.Filled.AirplanemodeActive
    val battery = Icons.Filled.BatteryFull
    val batteryCharge = Icons.Filled.BatteryChargingFull
    val cellular = Icons.Filled.SignalCellularAlt
    val widgets = Icons.Filled.Widgets
    val apps = Icons.Filled.Apps
    val grid = Icons.Filled.GridView
    val refresh = Icons.Filled.Refresh
    val copy = Icons.Filled.ContentCopy
    val cut = Icons.Filled.ContentCut
    val paste = Icons.Filled.ContentPaste
    val delete = Icons.Filled.Delete
    val deleteEmpty = Icons.Filled.DeleteOutline
    val computer = Icons.Filled.Computer
    val desktop = Icons.Filled.DesktopWindows
    val image = Icons.Filled.Image
    val info = Icons.Filled.Info
    val language = Icons.Filled.Language
    val dark = Icons.Filled.DarkMode
    val light = Icons.Filled.LightMode
    val palette = Icons.Filled.Palette
    val wallpaper = Icons.Filled.Wallpaper
    val security = Icons.Filled.Security
    val shield = Icons.Filled.Shield
    val cloud = Icons.Filled.Cloud
    val code = Icons.Filled.Code
    val memory = Icons.Filled.Memory
    val storage = Icons.Filled.Storage
    val speed = Icons.Filled.Speed
    val night = Icons.Filled.NightsStay
    val focus = Icons.Filled.DoNotDisturbOn
    val update = Icons.Filled.Update
    val bag = Icons.Filled.ShoppingBag
    val timer = Icons.Filled.Timer
    val air = Icons.Filled.Air
    val publicIcon = Icons.Filled.Public
}
