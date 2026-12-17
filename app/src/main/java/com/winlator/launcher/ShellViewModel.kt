package com.winlator.launcher

import android.app.Application
import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.location.Geocoder
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.NetworkInterface
import java.net.URL
import java.security.MessageDigest
import java.util.Calendar
import java.util.UUID
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

data class ShellNotice(val id: String, val title: String, val body: String, val time: Long)

class ShellViewModel(app: Application) : AndroidViewModel(app) {
    val drive = WinDrive(app)

    var phase by mutableStateOf(Phase.BOOT)
    var userName by mutableStateOf("User")
    var pcName by mutableStateOf(Build.MODEL ?: "Winlator")
    var pinHash by mutableStateOf("")
    var pinSalt by mutableStateOf("")
    var followSystem by mutableStateOf(true)
    var darkMode by mutableStateOf(false)
    var accentIndex by mutableIntStateOf(0)
    var wallpaperId by mutableIntStateOf(0)
    var transparency by mutableStateOf(true)
    var nightLight by mutableFloatStateOf(0f)
    var taskbarCentered by mutableStateOf(true)
    var taskbarAutoHide by mutableStateOf(false)
    var taskbarRevealed by mutableStateOf(true)
    var smallTaskbar by mutableStateOf(false)
    var showDesktopIcons by mutableStateOf(true)
    var iconScale by mutableIntStateOf(1)
    var sortMode by mutableStateOf(SortMode.NAME)
    var hour24 by mutableStateOf(false)
    var textScale by mutableFloatStateOf(1f)
    var animations by mutableStateOf(true)
    var focusAssist by mutableStateOf(false)
    var highContrast by mutableStateOf(false)
    var showRecommended by mutableStateOf(true)
    var showWidgetsButton by mutableStateOf(true)
    var showSearchButton by mutableStateOf(true)
    var showTaskViewButton by mutableStateOf(true)
    var brightness by mutableFloatStateOf(-1f)
    var clipboardHistoryEnabled by mutableStateOf(true)
    var showNotificationBanners by mutableStateOf(true)

    var startOpen by mutableStateOf(false)
    var startAllApps by mutableStateOf(false)
    var searchOpen by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    var widgetsOpen by mutableStateOf(false)
    var actionOpen by mutableStateOf(false)
    var taskViewOpen by mutableStateOf(false)
    var winXOpen by mutableStateOf(false)
    var powerMenu by mutableStateOf(false)
    var userMenu by mutableStateOf(false)
    var runOpen by mutableStateOf(false)
    var runText by mutableStateOf("")
    var clipboardOpen by mutableStateOf(false)
    var contextMenu by mutableStateOf<PopupMenu?>(null)
    var previewKey by mutableStateOf<String?>(null)
    var volumeFlyout by mutableStateOf(false)
    var volumeTick by mutableIntStateOf(0)
    var snipArmed by mutableStateOf(false)

    var desktops by mutableStateOf(listOf(VirtualDesktop(1, "Desktop 1")))
    var currentDesktop by mutableIntStateOf(1)
    val windows = mutableStateListOf<AppWindow>()
    private var zCounter = 1
    private var shownIds: List<String>? = null
    private var startupLaunched = false

    val pinned = mutableStateListOf<String>()
    val startup = mutableStateListOf<String>()
    val recent = mutableStateListOf<RecentItem>()
    val desktopItems = mutableStateListOf<DeskItem>()
    var recycleFull by mutableStateOf(false)
    var selectedDesktop by mutableStateOf(setOf<String>())
    var fileClip by mutableStateOf<FileClip?>(null)

    val stickies = mutableStateListOf<StickyNote>()
    val todos = mutableStateListOf<TodoItem>()
    val events = mutableStateListOf<CalEvent>()
    val alarms = mutableStateListOf<AlarmItem>()
    val mail = mutableStateListOf<MailMessage>()
    val log = mutableStateListOf<ShellLog>()
    val notices = mutableStateListOf<ShellNotice>()
    val notes = mutableStateListOf<NoteDoc>()
    var activeNoteId by mutableStateOf<String?>(null)
    val clipHistory = mutableStateListOf<String>()
    val installed = mutableStateListOf<LaunchableApp>()
    var worldClocks by mutableStateOf(listOf("Asia/Dhaka", "Europe/London"))

    var weather by mutableStateOf<WeatherBundle?>(null)
    var weatherError by mutableStateOf<String?>(null)
    var batteryPct by mutableIntStateOf(100)
    var batteryCharging by mutableStateOf(false)
    var wifiConnected by mutableStateOf(false)
    var wifiEnabled by mutableStateOf(false)
    var cellular by mutableStateOf(false)
    var networkValidated by mutableStateOf(false)
    var bluetoothOn by mutableStateOf(false)
    var memTotal by mutableLongStateOf(0L)
    var memAvail by mutableLongStateOf(0L)

    var ringingId by mutableStateOf<String?>(null)
    var ringingLabel by mutableStateOf<String?>(null)

    var terminalCwd by mutableStateOf("")
    var terminalLog by mutableStateOf("Winlator Terminal\nType help to see commands.\n")

    val calc = CalcEngine()
    var stopwatchRunning by mutableStateOf(false)
    var stopwatchAccum by mutableLongStateOf(0L)
    var stopwatchStartedAt by mutableLongStateOf(0L)
    var timerRunning by mutableStateOf(false)
    var timerEndAt by mutableLongStateOf(0L)
    var timerRemaining by mutableLongStateOf(0L)

    private val prefs = app.getSharedPreferences("winlator", Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var volumeJob: Job? = null
    private var hideTaskbarJob: Job? = null
    private val clipboard = app.getSystemService(ClipboardManager::class.java)
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString().orEmpty()
        if (text.isBlank()) return@OnPrimaryClipChangedListener
        mainHandler.post { pushClip(text) }
    }

    init {
        terminalCwd = drive.desktop.path
        drive.seed()
        loadState()
        alarms.clear()
        alarms.addAll(AlarmCenter.load(app))
        refreshDesktop()
        AlarmEvents.onFired = { id, label -> viewModelScope.launch { ring(id, label) } }
        clipboard?.addPrimaryClipChangedListener(clipListener)
        viewModelScope.launch {
            loadInstalled()
            refreshWeather()
        }
        viewModelScope.launch {
            while (true) {
                refreshStatus()
                delay(5000)
            }
        }
        viewModelScope.launch {
            delay(1500)
            if (phase == Phase.BOOT) finishBoot()
        }
        addLog("Shell", "Winlator started")
    }

    override fun onCleared() {
        AlarmEvents.onFired = null
        clipboard?.removePrimaryClipChangedListener(clipListener)
        super.onCleared()
    }

    fun accentColor() = androidx.compose.ui.graphics.Color(WinCatalog.accents[accentIndex.coerceIn(0, WinCatalog.accents.lastIndex)])

    fun finishBoot() {
        if (pinHash.isNotEmpty()) phase = Phase.LOCK else enterDesktop()
    }

    fun trySignIn(pin: String): Boolean {
        if (pinHash.isNotEmpty() && sha(pin) != pinHash) return false
        enterDesktop()
        return true
    }

    fun enterDesktop() {
        phase = Phase.DESKTOP
        if (!startupLaunched) {
            startupLaunched = true
            startup.toList().forEach { openPin(it) }
        }
        addLog("Shell", "Signed in as $userName")
    }

    fun lock() {
        closePanels()
        phase = Phase.LOCK
        addLog("Shell", "Locked")
    }

    fun signOut() {
        windows.clear()
        closePanels()
        phase = Phase.LOCK
        addLog("Shell", "Signed out")
    }

    fun shutdown() {
        closePanels()
        phase = Phase.SHUTDOWN
        viewModelScope.launch {
            delay(1700)
            phase = Phase.LOCK
        }
    }

    fun restart() {
        closePanels()
        phase = Phase.RESTART
        viewModelScope.launch {
            delay(900)
            phase = Phase.BOOT
            delay(1400)
            finishBoot()
        }
    }

    fun closePanels() {
        startOpen = false
        startAllApps = false
        searchOpen = false
        widgetsOpen = false
        actionOpen = false
        taskViewOpen = false
        winXOpen = false
        powerMenu = false
        userMenu = false
        runOpen = false
        clipboardOpen = false
        contextMenu = null
        previewKey = null
    }

    fun toggleStart() = exclusive { startOpen = !startOpen }
    fun toggleSearch() = exclusive { searchOpen = !searchOpen }
    fun toggleWidgets() = exclusive { widgetsOpen = !widgetsOpen }
    fun toggleAction() = exclusive { actionOpen = !actionOpen }
    fun toggleTaskView() = exclusive { taskViewOpen = !taskViewOpen }
    fun toggleWinX() = exclusive { winXOpen = !winXOpen }

    private inline fun exclusive(block: () -> Unit) {
        val snapshot = PanelSnapshot(startOpen, searchOpen, widgetsOpen, actionOpen, taskViewOpen, winXOpen)
        closePanels()
        block()
        if (snapshot.same(startOpen, searchOpen, widgetsOpen, actionOpen, taskViewOpen, winXOpen)) {
            closePanels()
        }
    }

    fun revealTaskbar() {
        taskbarRevealed = true
        hideTaskbarJob?.cancel()
        hideTaskbarJob = viewModelScope.launch {
            delay(3500)
            if (taskbarAutoHide && !anyPanel()) taskbarRevealed = false
        }
    }

    fun anyPanel() = startOpen || searchOpen || widgetsOpen || actionOpen || taskViewOpen || winXOpen || runOpen || clipboardOpen

    fun pokeVolume() {
        volumeFlyout = true
        volumeTick++
        volumeJob?.cancel()
        volumeJob = viewModelScope.launch {
            delay(1600)
            volumeFlyout = false
        }
    }

    fun openApp(app: WinAppId, args: String = defaultArgs(app), title: String? = null) {
        closePanels()
        val resolvedTitle = title ?: WinCatalog.label(app)
        if (app !in WinCatalog.multiWindow) {
            val existing = windows.find { it.app == app }
            if (existing != null) {
                updateWindow(existing.id) {
                    it.copy(
                        args = args.ifEmpty { it.args },
                        title = title ?: it.title,
                        minimized = false,
                        desktopId = currentDesktop,
                        z = ++zCounter,
                    )
                }
                pushRecent(resolvedTitle, "App", HitKind.APP, app.name)
                return
            }
        } else {
            val existing = windows.find { it.app == app && it.args == args && args.isNotEmpty() }
            if (existing != null) {
                focus(existing.id)
                pushRecent(resolvedTitle, "App", HitKind.APP, app.name)
                return
            }
        }
        val widthDp = getApplication<Application>().resources.configuration.screenWidthDp
        val snap = if (widthDp < 700) Snap.MAX else Snap.FLOAT
        val index = windows.size
        windows.add(
            AppWindow(
                id = "${app.name}-${UUID.randomUUID()}",
                app = app,
                title = resolvedTitle,
                desktopId = currentDesktop,
                snap = snap,
                z = ++zCounter,
                args = args,
                bounds = WindowBounds(0.08f + 0.015f * (index % 6), 0.05f + 0.02f * (index % 6)),
            ),
        )
        pushRecent(resolvedTitle, "App", HitKind.APP, app.name)
        addLog("Apps", "Opened ${WinCatalog.label(app)}")
    }

    fun openPin(id: String) {
        if (id.startsWith("pkg:")) openAndroid(id.removePrefix("pkg:"))
        else runCatching { openApp(WinAppId.valueOf(id)) }
    }

    fun openAndroid(packageName: String) {
        closePanels()
        val launch = getApplication<Application>().packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { getApplication<Application>().startActivity(launch) }
            val label = installed.find { it.packageName == packageName }?.label ?: packageName
            pushRecent(label, "Android app", HitKind.ANDROID, packageName)
        }
    }

    fun openSettings(page: String) = openApp(WinAppId.SETTINGS, page, "Settings")

    fun updateWindow(id: String, transform: (AppWindow) -> AppWindow) {
        val i = windows.indexOfFirst { it.id == id }
        if (i >= 0) windows[i] = transform(windows[i])
    }

    fun focus(id: String) {
        updateWindow(id) { it.copy(z = ++zCounter, minimized = false) }
    }

    fun closeWindow(id: String) {
        windows.removeAll { it.id == id }
    }

    fun minimize(id: String) = updateWindow(id) { it.copy(minimized = true) }

    fun toggleMax(id: String) = updateWindow(id) { w ->
        if (w.snap == Snap.MAX) w.copy(snap = Snap.FLOAT) else w.copy(snap = Snap.MAX)
    }

    fun applySnap(id: String, snap: Snap) = updateWindow(id) { it.copy(snap = snap, minimized = false, z = ++zCounter) }

    fun dragBy(id: String, dx: Float, dy: Float) {
        updateWindow(id) { w ->
            val b = if (w.snap == Snap.FLOAT) w.bounds else WindowBounds(0.1f, 0.08f, 0.72f, 0.75f)
            w.copy(
                snap = Snap.FLOAT,
                bounds = b.copy(
                    x = (b.x + dx).coerceIn(-0.15f, 0.8f),
                    y = (b.y + dy).coerceIn(0f, 0.8f),
                ),
            )
        }
    }

    fun resizeBy(id: String, dw: Float, dh: Float) {
        updateWindow(id) { w ->
            val b = if (w.snap == Snap.FLOAT) w.bounds else WindowBounds()
            w.copy(
                snap = Snap.FLOAT,
                bounds = b.copy(
                    w = (b.w + dw).coerceIn(0.32f, 1f),
                    h = (b.h + dh).coerceIn(0.32f, 1f),
                ),
            )
        }
    }

    fun onTaskbarApp(app: WinAppId) {
        val open = windows.filter { it.app == app && it.desktopId == currentDesktop }
        when {
            open.isEmpty() -> openApp(app)
            open.size > 1 -> previewKey = app.name
            open[0].minimized || windows.maxByOrNull { it.z }?.id != open[0].id -> focus(open[0].id)
            else -> minimize(open[0].id)
        }
    }

    fun showDesktop() {
        val open = windows.filter { it.desktopId == currentDesktop && !it.minimized }.map { it.id }
        if (open.isNotEmpty()) {
            shownIds = open
            open.forEach { id -> updateWindow(id) { it.copy(minimized = true) } }
        } else {
            shownIds?.forEach { id -> updateWindow(id) { it.copy(minimized = false) } }
            shownIds = null
        }
    }

    fun newDesktop() {
        val id = desktops.maxOf { it.id } + 1
        desktops = desktops + VirtualDesktop(id, "Desktop $id")
        currentDesktop = id
    }

    fun switchDesktop(id: Int) {
        currentDesktop = id
        taskViewOpen = false
    }

    fun closeDesktop(id: Int) {
        if (desktops.size <= 1) return
        windows.removeAll { it.desktopId == id }
        desktops = desktops.filterNot { it.id == id }
        if (currentDesktop == id) currentDesktop = desktops.first().id
    }

    fun search(q: String): List<SearchHit> {
        val query = q.trim()
        if (query.isEmpty()) return emptyList()
        val needle = query.lowercase()
        val hits = mutableListOf<SearchHit>()
        WinCatalog.apps.filter {
            it.label.lowercase().contains(needle) || it.keywords.lowercase().contains(needle)
        }.forEach { hits += SearchHit(it.label, "App", HitKind.APP, it.app.name) }
        installed.filter { it.label.lowercase().contains(needle) }.take(10).forEach {
            hits += SearchHit(it.label, it.packageName, HitKind.ANDROID, it.packageName)
        }
        WinCatalog.settings.filter {
            it.title.lowercase().contains(needle) || it.subtitle.lowercase().contains(needle)
        }.forEach { hits += SearchHit(it.title, "Settings · ${it.subtitle}", HitKind.SETTING, it.page) }
        if (needle.length >= 2) walkFiles(drive.root, needle, hits, 0)
        hits += SearchHit("Search the web for “$query”", "Opens in Edge", HitKind.WEB, "https://duckduckgo.com/?q=${Uri.encode(query)}")
        return hits.take(40)
    }

    fun activate(hit: SearchHit) {
        when (hit.kind) {
            HitKind.APP -> openApp(WinAppId.valueOf(hit.key))
            HitKind.ANDROID -> openAndroid(hit.key)
            HitKind.SETTING -> openSettings(hit.key)
            HitKind.FILE -> openFile(File(hit.key))
            HitKind.WEB -> openApp(WinAppId.EDGE, hit.key, "Edge")
        }
    }

    fun runCommand(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        runOpen = false
        val lower = text.lowercase()
        val setting = when (lower) {
            "ms-settings:", "ms-settings:home" -> Pages.HOME
            "ms-settings:display" -> Pages.DISPLAY
            "ms-settings:sound", "ms-settings:apps-volume" -> Pages.SOUND
            "ms-settings:network", "ms-settings:network-status" -> Pages.NETWORK
            "ms-settings:bluetooth" -> Pages.BLUETOOTH
            "ms-settings:personalization", "ms-settings:personalization-background" -> Pages.BACKGROUND
            "ms-settings:colors" -> Pages.COLORS
            "ms-settings:taskbar" -> Pages.TASKBAR
            "ms-settings:apps" -> Pages.APPS
            "ms-settings:dateandtime" -> Pages.TIME
            "ms-settings:windowsupdate" -> Pages.UPDATE
            "ms-settings:privacy" -> Pages.PRIVACY
            "ms-settings:about" -> Pages.ABOUT
            else -> null
        }
        when {
            setting != null -> openSettings(setting)
            lower.startsWith("http://") || lower.startsWith("https://") -> openApp(WinAppId.EDGE, text, "Edge")
            lower in setOf("calc", "calculator") -> openApp(WinAppId.CALCULATOR)
            lower == "notepad" -> openApp(WinAppId.NOTEPAD)
            lower == "wordpad" -> openApp(WinAppId.WORDPAD)
            lower in setOf("cmd", "powershell", "wt", "terminal") -> openApp(WinAppId.TERMINAL)
            lower in setOf("explorer", "files") -> openApp(WinAppId.EXPLORER)
            lower in setOf("taskmgr") -> openApp(WinAppId.TASK_MANAGER)
            lower in setOf("control") -> openApp(WinAppId.CONTROL_PANEL)
            lower == "settings" -> openApp(WinAppId.SETTINGS)
            lower.startsWith("start ") -> runCommand(text.substring(6))
            File(text).exists() -> openFile(File(text))
            else -> {
                val builtin = WinCatalog.apps.firstOrNull {
                    it.label.equals(text, true) || it.app.name.equals(text, true)
                }
                val androidApp = installed.firstOrNull { it.label.equals(text, true) }
                when {
                    builtin != null -> openApp(builtin.app)
                    androidApp != null -> openAndroid(androidApp.packageName)
                    else -> openApp(WinAppId.EDGE, "https://duckduckgo.com/?q=${Uri.encode(text)}", "Edge")
                }
            }
        }
    }

    fun submitTerminal(line: String) {
        val cwd = File(terminalCwd.ifBlank { drive.desktop.path })
        terminalLog += "\nPS ${drive.display(cwd)}> $line"
        val output = execTerminal(cwd, line.trim())
        if (output.isNotEmpty()) terminalLog += "\n$output"
        if (terminalLog.length > 20000) terminalLog = terminalLog.takeLast(16000)
    }

    private fun execTerminal(cwd: File, line: String): String {
        if (line.isEmpty()) return ""
        val parts = line.split(Regex("\\s+"), limit = 2)
        val cmd = parts[0].lowercase()
        val arg = parts.getOrNull(1)?.trim().orEmpty()
        return when (cmd) {
            "help" -> "help, cls, dir, ls, cd, pwd, type, echo, ver, date, time, systeminfo, hostname, whoami, vol, start, calc, notepad, explorer, tasklist, ipconfig, mem, exit"
            "cls", "clear" -> {
                terminalLog = ""
                ""
            }
            "pwd" -> drive.display(cwd)
            "dir", "ls" -> listDir(if (arg.isBlank()) cwd else resolvePath(cwd, arg))
            "cd" -> {
                val next = if (arg.isBlank()) drive.desktop else resolvePath(cwd, arg)
                if (next.isDirectory && drive.isInside(next)) {
                    terminalCwd = next.path
                    ""
                } else {
                    "Cannot find path."
                }
            }
            "type", "cat", "get-content" -> {
                val file = resolvePath(cwd, arg)
                when {
                    arg.isBlank() -> "Usage: type <file>"
                    !file.isFile -> "File not found."
                    else -> try {
                        file.readText().take(8000)
                    } catch (_: Exception) {
                        "Cannot read file."
                    }
                }
            }
            "echo" -> arg
            "ver" -> "Winlator ${AppInfo.VERSION}  Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            "date", "time" -> formatDateTime(System.currentTimeMillis())
            "hostname" -> pcName
            "whoami" -> "$pcName\\$userName"
            "vol" -> "Volume in drive C is Winlator"
            "systeminfo", "mem" -> systemInfoText()
            "ipconfig" -> ipConfigText()
            "tasklist" -> if (windows.isEmpty()) "No Winlator windows are open." else windows.joinToString("\n") {
                "${it.title}\t${if (it.minimized) "Minimized" else "Running"}"
            }
            "start" -> {
                runCommand(arg.ifBlank { "explorer" })
                ""
            }
            "calc" -> {
                openApp(WinAppId.CALCULATOR)
                ""
            }
            "notepad" -> {
                openApp(WinAppId.NOTEPAD)
                ""
            }
            "explorer" -> {
                openApp(WinAppId.EXPLORER, if (arg.isBlank()) cwd.path else resolvePath(cwd, arg).path)
                ""
            }
            "exit" -> {
                windows.filter { it.app == WinAppId.TERMINAL }.forEach { closeWindow(it.id) }
                ""
            }
            else -> "'$cmd' is not recognized. Type help."
        }
    }

    fun refreshDesktop() {
        val count = drive.recycle.listFiles()?.count { it.name != "meta.json" && !it.name.startsWith(".") } ?: 0
        recycleFull = count > 0
        val items = mutableListOf<DeskItem>()
        items += DeskItem("recycle", "Recycle Bin", DeskKind.RECYCLE, drive.recycle.path)
        val files = drive.desktop.listFiles()?.filter { !it.name.startsWith(".") }.orEmpty()
        val sorted = when (sortMode) {
            SortMode.NAME -> files.sortedBy { it.name.lowercase() }
            SortMode.DATE -> files.sortedByDescending { it.lastModified() }
            SortMode.SIZE -> files.sortedByDescending { if (it.isDirectory) -1L else it.length() }
            SortMode.TYPE -> files.sortedWith(compareBy({ it.extension.lowercase() }, { it.name.lowercase() }))
        }
        sorted.forEach { file ->
            val shortcut = parseShortcut(file)
            items += when {
                shortcut != null -> DeskItem(file.path, file.nameWithoutExtension, DeskKind.SHORTCUT, file.path, shortcut.first, shortcut.second)
                file.isDirectory -> DeskItem(file.path, file.name, DeskKind.FOLDER, file.path)
                else -> DeskItem(file.path, file.name, DeskKind.FILE, file.path)
            }
        }
        desktopItems.clear()
        desktopItems.addAll(items)
    }

    fun openDesk(item: DeskItem) {
        when (item.kind) {
            DeskKind.RECYCLE -> openApp(WinAppId.EXPLORER, drive.recycle.path, "Recycle Bin")
            DeskKind.FOLDER -> openApp(WinAppId.EXPLORER, item.path ?: drive.desktop.path, item.label)
            DeskKind.SHORTCUT -> {
                val app = item.app ?: return
                openApp(app, item.args.ifEmpty { defaultArgs(app) })
            }
            DeskKind.FILE -> item.path?.let { openFile(File(it)) }
        }
    }

    fun openFile(file: File) {
        if (!file.exists()) return
        val shortcut = parseShortcut(file)
        if (shortcut != null) {
            openApp(shortcut.first, shortcut.second.ifEmpty { defaultArgs(shortcut.first) })
            return
        }
        if (file.isDirectory) {
            openApp(WinAppId.EXPLORER, file.path, file.name)
            return
        }
        when (file.extension.lowercase()) {
            "txt", "md", "log", "json" -> openText(file, false)
            "png", "jpg", "jpeg", "webp", "gif", "bmp" -> openApp(WinAppId.PHOTOS, file.path, file.name)
            else -> openApp(WinAppId.EXPLORER, file.parent ?: drive.desktop.path)
        }
        pushRecent(file.name, drive.display(file), HitKind.FILE, file.path)
    }

    fun openText(file: File, wordpad: Boolean) {
        val text = try {
            file.readText()
        } catch (_: Exception) {
            ""
        }
        val existing = notes.indexOfFirst { it.path == file.path }
        val doc = NoteDoc(if (existing >= 0) notes[existing].id else nid(), file.name, file.path, text, System.currentTimeMillis())
        if (existing >= 0) notes[existing] = doc else notes.add(doc)
        activeNoteId = doc.id
        val app = if (wordpad) WinAppId.WORDPAD else WinAppId.NOTEPAD
        openApp(app, doc.id, "${file.name} - ${WinCatalog.label(app)}")
    }

    fun updateNote(id: String, content: String) {
        val i = notes.indexOfFirst { it.id == id }
        if (i < 0) return
        val doc = notes[i].copy(content = content, modified = System.currentTimeMillis())
        notes[i] = doc
        runCatching { File(doc.path).writeText(content) }
    }

    fun newDocument(wordpad: Boolean) {
        val dir = File(drive.documents, "Notes").apply { mkdirs() }
        val file = drive.uniqueName(dir, if (wordpad) "Document.txt" else "New Text Document.txt")
        file.writeText("")
        openText(file, wordpad)
    }

    fun createFolder(parent: File, name: String) {
        val clean = name.trim().replace(Regex("[\\\\/:*?\"<>|]"), "").ifBlank { "New folder" }
        drive.uniqueName(parent, clean).mkdirs()
        refreshDesktop()
    }

    fun createTextFile(parent: File, name: String) {
        val clean = name.trim().ifBlank { "New Text Document.txt" }
        val fileName = if (clean.endsWith(".txt")) clean else "$clean.txt"
        drive.uniqueName(parent, fileName).writeText("")
        refreshDesktop()
    }

    fun createShortcut(parent: File, app: WinAppId, label: String) {
        val file = drive.uniqueName(parent, "$label.lnk")
        file.writeText(shortcutText(app, defaultArgs(app)))
        refreshDesktop()
    }

    fun renameFile(file: File, name: String) {
        val clean = name.trim()
        if (clean.isEmpty() || !drive.isInside(file)) return
        val dest = File(file.parentFile, clean)
        if (dest.exists()) return
        file.renameTo(dest)
        refreshDesktop()
    }

    fun deletePaths(paths: List<String>) {
        paths.forEach { path ->
            val file = File(path)
            if (!drive.isInside(file)) return@forEach
            if (file.canonicalPath.startsWith(drive.recycle.canonicalPath)) file.deleteRecursively()
            else drive.recycle(file)
        }
        refreshDesktop()
        addLog("Explorer", "Moved ${paths.size} item(s) to the Recycle Bin")
    }

    fun restoreFile(file: File) {
        drive.restore(file)
        refreshDesktop()
    }

    fun emptyRecycle() {
        drive.emptyRecycle()
        refreshDesktop()
        addLog("Explorer", "Emptied the Recycle Bin")
    }

    fun pasteInto(dir: File) {
        val clip = fileClip ?: return
        if (!drive.isInside(dir)) return
        clip.paths.forEach { path ->
            val src = File(path)
            if (!src.exists() || !drive.isInside(src)) return@forEach
            val dest = drive.uniqueName(dir, src.name)
            if (src.isDirectory) src.copyRecursively(dest, overwrite = true) else src.copyTo(dest, overwrite = true)
            if (clip.cut) src.deleteRecursively()
        }
        if (clip.cut) fileClip = null
        refreshDesktop()
    }

    fun pinId(id: String) {
        if (pinned.contains(id)) return
        pinned.add(id)
        save()
    }

    fun unpin(id: String) {
        pinned.remove(id)
        save()
    }

    fun toggleStartup(id: String) {
        if (startup.contains(id)) startup.remove(id) else startup.add(id)
        save()
    }

    fun setAccent(index: Int) {
        accentIndex = index
        save()
    }

    fun setWallpaper(id: Int) {
        wallpaperId = id
        save()
    }

    fun setPin(pin: String) {
        if (pin.length < 4) return
        if (pinSalt.isBlank()) pinSalt = UUID.randomUUID().toString()
        pinHash = sha(pin)
        save()
        addLog("Accounts", "Sign-in PIN updated")
    }

    fun clearPin() {
        pinHash = ""
        save()
    }

    fun addSticky() {
        val colors = intArrayOf(0xFFFFF4B3.toInt(), 0xFFD7F5E8.toInt(), 0xFFD6E6FF.toInt(), 0xFFFFD6E8.toInt())
        stickies.add(StickyNote(nid(), "", 0.55f, 0.12f + 0.04f * (stickies.size % 5), colors[stickies.size % colors.size]))
        save()
    }

    fun updateSticky(id: String, text: String? = null, x: Float? = null, y: Float? = null) {
        val i = stickies.indexOfFirst { it.id == id }
        if (i < 0) return
        val s = stickies[i]
        stickies[i] = s.copy(text = text ?: s.text, x = x ?: s.x, y = y ?: s.y)
        save()
    }

    fun deleteSticky(id: String) {
        stickies.removeAll { it.id == id }
        save()
    }

    fun addTodo(text: String) {
        if (text.isBlank()) return
        todos.add(0, TodoItem(nid(), text.trim(), false))
        save()
    }

    fun toggleTodo(id: String) {
        val i = todos.indexOfFirst { it.id == id }
        if (i >= 0) todos[i] = todos[i].copy(done = !todos[i].done)
        save()
    }

    fun addEvent(title: String, day: String, time: String) {
        if (title.isBlank()) return
        events.add(CalEvent(nid(), title.trim(), day, time))
        save()
    }

    fun deleteEvent(id: String) {
        events.removeAll { it.id == id }
        save()
    }

    fun addAlarm(hour: Int, minute: Int, label: String, days: List<Int>) {
        val item = AlarmItem(nid(), hour, minute, true, label.ifBlank { "Alarm" }, days)
        alarms.add(item)
        persistAlarms()
        postNotice("Alarm set", "${formatAlarm(hour, minute)} · ${item.label}")
    }

    fun toggleAlarm(id: String) {
        val i = alarms.indexOfFirst { it.id == id }
        if (i < 0) return
        alarms[i] = alarms[i].copy(enabled = !alarms[i].enabled)
        persistAlarms()
    }

    fun deleteAlarm(id: String) {
        alarms.removeAll { it.id == id }
        AlarmCenter.cancel(getApplication(), id)
        persistAlarms()
    }

    fun sendMail(to: String, subject: String, body: String) {
        mail.add(0, MailMessage(nid(), userName, subject.ifBlank { "(no subject)" }, "To: $to\n\n$body", System.currentTimeMillis(), false, "Sent"))
        save()
    }

    fun markMail(id: String) {
        val i = mail.indexOfFirst { it.id == id }
        if (i >= 0 && mail[i].unread) {
            mail[i] = mail[i].copy(unread = false)
            save()
        }
    }

    fun deleteMail(id: String) {
        mail.removeAll { it.id == id }
        save()
    }

    fun ring(id: String, label: String) {
        ringingId = id
        ringingLabel = label
        if (phase == Phase.BOOT || phase == Phase.SHUTDOWN || phase == Phase.RESTART) phase = Phase.DESKTOP
        postNotice("Alarm", label)
    }

    fun dismissAlarm() {
        ringingId = null
        ringingLabel = null
        AlarmCenter.stopVibrate(getApplication())
    }

    fun snoozeAlarm() {
        val label = ringingLabel ?: "Alarm"
        dismissAlarm()
        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
        addAlarm(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), "Snooze · $label", emptyList())
    }

    fun timerDone() {
        timerRunning = false
        timerRemaining = 0
        if (!focusAssist) {
            AlarmCenter.notify(getApplication(), 42, "Timer", "Time's up", fullScreen = false, alarmId = null)
        }
        postNotice("Timer", "Time's up")
        AlarmCenter.vibrate(getApplication())
        ringingLabel = "Timer"
        ringingId = "timer"
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) { fetchWeather() }
            if (bundle != null) {
                weather = bundle
                weatherError = null
            } else if (weather == null) {
                weatherError = "Weather is unavailable right now."
            }
        }
    }

    fun refreshStatus() {
        val app = getApplication<Application>()
        val bm = app.getSystemService(BatteryManager::class.java)
        batteryPct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        batteryCharging = bm.isCharging
        val cm = app.getSystemService(ConnectivityManager::class.java)
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        cellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        networkValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        wifiEnabled = try {
            app.getSystemService(WifiManager::class.java).isWifiEnabled
        } catch (_: Exception) {
            wifiConnected
        }
        bluetoothOn = try {
            BluetoothAdapter.getDefaultAdapter()?.isEnabled == true
        } catch (_: SecurityException) {
            false
        }
        val am = app.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        memTotal = info.totalMem
        memAvail = info.availMem
    }

    fun postNotice(title: String, body: String) {
        notices.add(0, ShellNotice(nid(), title, body, System.currentTimeMillis()))
        while (notices.size > 30) notices.removeAt(notices.lastIndex)
        if (showNotificationBanners && !focusAssist) {
            AlarmCenter.notify(getApplication(), title.hashCode(), title, body, fullScreen = false, alarmId = null)
        }
    }

    fun clearNotices() {
        notices.clear()
    }

    fun pushClip(text: String) {
        if (!clipboardHistoryEnabled) return
        if (clipHistory.firstOrNull() == text) return
        clipHistory.add(0, text)
        while (clipHistory.size > 20) clipHistory.removeAt(clipHistory.lastIndex)
        save()
    }

    fun copyText(text: String) {
        val cm = clipboard ?: return
        cm.setPrimaryClip(android.content.ClipData.newPlainText("Winlator", text))
        pushClip(text)
    }

    fun stopwatchElapsed(): Long {
        val extra = if (stopwatchRunning) System.currentTimeMillis() - stopwatchStartedAt else 0L
        return stopwatchAccum + extra
    }

    fun toggleStopwatch() {
        if (stopwatchRunning) {
            stopwatchAccum = stopwatchElapsed()
            stopwatchRunning = false
        } else {
            stopwatchStartedAt = System.currentTimeMillis()
            stopwatchRunning = true
        }
    }

    fun resetStopwatch() {
        stopwatchRunning = false
        stopwatchAccum = 0
        stopwatchStartedAt = 0
    }

    private fun persistAlarms() {
        AlarmCenter.save(getApplication(), alarms)
        alarms.forEach { AlarmCenter.scheduleOne(getApplication(), it) }
    }

    private fun defaultArgs(app: WinAppId): String = when (app) {
        WinAppId.EXPLORER -> drive.desktop.path
        WinAppId.EDGE -> "home"
        WinAppId.SETTINGS -> Pages.HOME
        WinAppId.PHOTOS -> ""
        else -> ""
    }

    private fun pushRecent(title: String, subtitle: String, kind: HitKind, key: String) {
        recent.removeAll { it.key == key && it.kind == kind }
        recent.add(0, RecentItem(title, subtitle, kind, key, System.currentTimeMillis()))
        while (recent.size > 12) recent.removeAt(recent.lastIndex)
        save()
    }

    private fun addLog(source: String, message: String) {
        log.add(0, ShellLog(System.currentTimeMillis(), source, message))
        while (log.size > 80) log.removeAt(log.lastIndex)
        save()
    }

    private suspend fun loadInstalled() {
        val raw = withContext(Dispatchers.IO) {
            val pm = getApplication<Application>().packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = if (Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == getApplication<Application>().packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString() ?: pkg
                val bitmap = try {
                    drawableToBitmap(info.loadIcon(pm), 96)
                } catch (_: Exception) {
                    null
                }
                Triple(label, pkg, info.activityInfo.name) to bitmap
            }
        }
        installed.clear()
        installed.addAll(
            raw.map { (meta, bitmap) ->
                LaunchableApp(meta.first, meta.second, meta.third, bitmap?.asImageBitmap())
            }.sortedBy { it.label.lowercase() },
        )
    }

    private fun fetchWeather(): WeatherBundle? {
        return try {
            val app = getApplication<Application>()
            var lat = 23.8103
            var lon = 90.4125
            var place = "Dhaka"
            if (ContextCompat.checkSelfPermission(app, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                val lm = app.getSystemService(LocationManager::class.java)
                val loc = try {
                    lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                        ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                } catch (_: SecurityException) {
                    null
                }
                if (loc != null) {
                    lat = loc.latitude
                    lon = loc.longitude
                    place = try {
                        @Suppress("DEPRECATION")
                        Geocoder(app).getFromLocation(lat, lon, 1)?.firstOrNull()?.locality ?: "Current location"
                    } catch (_: Exception) {
                        "Current location"
                    }
                }
            }
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=5"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            val dates = daily.getJSONArray("time")
            val maxes = daily.getJSONArray("temperature_2m_max")
            val mins = daily.getJSONArray("temperature_2m_min")
            val codes = daily.getJSONArray("weather_code")
            val days = buildList {
                for (i in 0 until dates.length()) {
                    add(DayForecast(dates.getString(i), maxes.getDouble(i), mins.getDouble(i), codes.getInt(i)))
                }
            }
            WeatherBundle(
                place = place,
                tempC = current.getDouble("temperature_2m"),
                code = current.getInt("weather_code"),
                wind = current.getDouble("wind_speed_10m"),
                daily = days,
                updated = System.currentTimeMillis(),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun walkFiles(dir: File, needle: String, hits: MutableList<SearchHit>, depth: Int) {
        if (depth > 4 || hits.size > 18) return
        if (dir.canonicalPath.startsWith(drive.recycle.canonicalPath)) return
        val children = dir.listFiles() ?: return
        for (file in children) {
            if (file.name.startsWith(".")) continue
            if (file.name.lowercase().contains(needle)) {
                hits += SearchHit(file.name, drive.display(file), HitKind.FILE, file.path)
            }
            if (file.isDirectory) walkFiles(file, needle, hits, depth + 1)
            if (hits.size > 18) return
        }
    }

    private fun resolvePath(cwd: File, arg: String): File {
        val normalized = arg.replace("/", "\\")
        if (normalized.length >= 2 && normalized[1] == ':') {
            val rest = normalized.drop(2).trimStart('\\').replace("\\", "/")
            return File(drive.root, rest)
        }
        return File(cwd, normalized.replace("\\", "/"))
    }

    private fun listDir(dir: File): String {
        if (!dir.isDirectory) return "Directory not found."
        val files = dir.listFiles()?.filter { !it.name.startsWith(".") }.orEmpty().sortedBy { it.name.lowercase() }
        if (files.isEmpty()) return "Directory is empty."
        return files.joinToString("\n") { file ->
            val kind = if (file.isDirectory) "<DIR>" else formatBytes(file.length())
            "${file.name}\t$kind"
        }
    }

    private fun systemInfoText(): String {
        val stat = StatFs(drive.root.path)
        return buildString {
            appendLine("Host Name: $pcName")
            appendLine("User: $userName")
            appendLine("OS: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Winlator: ${AppInfo.VERSION}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("CPU ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("Processors: ${Runtime.getRuntime().availableProcessors()}")
            appendLine("Memory: ${formatBytes(memTotal - memAvail)} used / ${formatBytes(memTotal)}")
            appendLine("Drive C: ${formatBytes(stat.totalBytes)} total, ${formatBytes(stat.availableBytes)} free")
        }.trimEnd()
    }

    private fun ipConfigText(): String {
        val lines = mutableListOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "No adapters."
            for (nif in interfaces) {
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses.toList().filter { !it.isLoopbackAddress }.map { it.hostAddress }
                if (addrs.isEmpty()) continue
                lines += "${nif.displayName}: ${addrs.joinToString()}"
            }
        } catch (_: Exception) {
            return "Cannot read adapters."
        }
        return if (lines.isEmpty()) "No active adapters." else lines.joinToString("\n")
    }

    private fun sha(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$pinSalt:$pin".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun nid() = UUID.randomUUID().toString()

    private fun applyDefaults() {
        pinned.clear()
        pinned.addAll(
            listOf(
                "EXPLORER", "EDGE", "STORE", "SETTINGS", "PHOTOS", "MAIL", "CALCULATOR", "NOTEPAD",
                "CALENDAR", "CLOCK", "PAINT", "WEATHER", "TERMINAL", "MUSIC", "MAPS", "SECURITY",
            ),
        )
    }

    private fun seedContent() {
        stickies.add(StickyNote(nid(), "Welcome to Winlator.\nYour notes stay on this device.", 0.58f, 0.08f, 0xFFFFF4B3.toInt()))
        todos.add(TodoItem(nid(), "Open Start and look around", false))
        todos.add(TodoItem(nid(), "Pin an Android app you use", false))
        mail.add(
            MailMessage(
                nid(),
                "Winlator",
                "Welcome to your desktop",
                "Winlator is a Windows 11-style launcher. Files, mail, and your PIN stay on this device. Open File Explorer to see Local Disk (C:).",
                System.currentTimeMillis(),
                true,
                "Inbox",
            ),
        )
        mail.add(
            MailMessage(
                nid(),
                "Tips",
                "Make it yours",
                "Settings > Personalization changes the wallpaper, accent color, and taskbar. Start > All apps lists Android apps installed on this phone.",
                System.currentTimeMillis() - 3_600_000,
                true,
                "Inbox",
            ),
        )
    }

    private fun loadState() {
        val raw = prefs.getString("state", null)
        if (raw == null) {
            applyDefaults()
            seedContent()
            save()
            return
        }
        try {
            val o = JSONObject(raw)
            userName = o.optString("userName", userName)
            pcName = o.optString("pcName", pcName)
            pinHash = o.optString("pinHash", "")
            pinSalt = o.optString("pinSalt", "")
            followSystem = o.optBoolean("followSystem", true)
            darkMode = o.optBoolean("darkMode", false)
            accentIndex = o.optInt("accentIndex", 0)
            wallpaperId = o.optInt("wallpaperId", 0)
            transparency = o.optBoolean("transparency", true)
            nightLight = o.optDouble("nightLight", 0.0).toFloat()
            taskbarCentered = o.optBoolean("taskbarCentered", true)
            taskbarAutoHide = o.optBoolean("taskbarAutoHide", false)
            smallTaskbar = o.optBoolean("smallTaskbar", false)
            showDesktopIcons = o.optBoolean("showDesktopIcons", true)
            iconScale = o.optInt("iconScale", 1)
            sortMode = runCatching { SortMode.valueOf(o.optString("sortMode", "NAME")) }.getOrDefault(SortMode.NAME)
            hour24 = o.optBoolean("hour24", false)
            textScale = o.optDouble("textScale", 1.0).toFloat()
            animations = o.optBoolean("animations", true)
            focusAssist = o.optBoolean("focusAssist", false)
            highContrast = o.optBoolean("highContrast", false)
            showRecommended = o.optBoolean("showRecommended", true)
            showWidgetsButton = o.optBoolean("showWidgetsButton", true)
            showSearchButton = o.optBoolean("showSearchButton", true)
            showTaskViewButton = o.optBoolean("showTaskViewButton", true)
            brightness = o.optDouble("brightness", -1.0).toFloat()
            clipboardHistoryEnabled = o.optBoolean("clipboardHistoryEnabled", true)
            showNotificationBanners = o.optBoolean("showNotificationBanners", true)
            pinned.clear()
            pinned.addAll(o.optJSONArray("pinned").strings().ifEmpty { emptyList() })
            if (!o.has("pinned")) applyDefaults()
            startup.clear(); startup.addAll(o.optJSONArray("startup").strings())
            worldClocks = o.optJSONArray("worldClocks").strings().ifEmpty { worldClocks }
            clipHistory.clear(); clipHistory.addAll(o.optJSONArray("clips").strings())
            recent.clear()
            o.optJSONArray("recent")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val r = arr.getJSONObject(i)
                    val kind = runCatching { HitKind.valueOf(r.getString("kind")) }.getOrNull() ?: continue
                    recent.add(RecentItem(r.getString("title"), r.optString("subtitle"), kind, r.getString("key"), r.optLong("time")))
                }
            }
            stickies.clear()
            o.optJSONArray("stickies")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    stickies.add(StickyNote(s.getString("id"), s.optString("text"), s.optDouble("x").toFloat(), s.optDouble("y").toFloat(), s.optInt("color")))
                }
            }
            todos.clear()
            o.optJSONArray("todos")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val t = arr.getJSONObject(i)
                    todos.add(TodoItem(t.getString("id"), t.getString("text"), t.optBoolean("done")))
                }
            }
            events.clear()
            o.optJSONArray("events")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONObject(i)
                    events.add(CalEvent(e.getString("id"), e.getString("title"), e.getString("day"), e.optString("time")))
                }
            }
            mail.clear()
            o.optJSONArray("mail")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val m = arr.getJSONObject(i)
                    mail.add(MailMessage(m.getString("id"), m.getString("from"), m.getString("subject"), m.getString("body"), m.getLong("time"), m.optBoolean("unread"), m.optString("folder", "Inbox")))
                }
            }
            log.clear()
            o.optJSONArray("log")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONObject(i)
                    log.add(ShellLog(e.getLong("time"), e.getString("source"), e.getString("message")))
                }
            }
        } catch (_: Exception) {
            applyDefaults()
        }
    }

    fun save() {
        val o = JSONObject()
        o.put("userName", userName)
        o.put("pcName", pcName)
        o.put("pinHash", pinHash)
        o.put("pinSalt", pinSalt)
        o.put("followSystem", followSystem)
        o.put("darkMode", darkMode)
        o.put("accentIndex", accentIndex)
        o.put("wallpaperId", wallpaperId)
        o.put("transparency", transparency)
        o.put("nightLight", nightLight.toDouble())
        o.put("taskbarCentered", taskbarCentered)
        o.put("taskbarAutoHide", taskbarAutoHide)
        o.put("smallTaskbar", smallTaskbar)
        o.put("showDesktopIcons", showDesktopIcons)
        o.put("iconScale", iconScale)
        o.put("sortMode", sortMode.name)
        o.put("hour24", hour24)
        o.put("textScale", textScale.toDouble())
        o.put("animations", animations)
        o.put("focusAssist", focusAssist)
        o.put("highContrast", highContrast)
        o.put("showRecommended", showRecommended)
        o.put("showWidgetsButton", showWidgetsButton)
        o.put("showSearchButton", showSearchButton)
        o.put("showTaskViewButton", showTaskViewButton)
        o.put("brightness", brightness.toDouble())
        o.put("clipboardHistoryEnabled", clipboardHistoryEnabled)
        o.put("showNotificationBanners", showNotificationBanners)
        o.put("pinned", JSONArray(pinned.toList()))
        o.put("startup", JSONArray(startup.toList()))
        o.put("worldClocks", JSONArray(worldClocks))
        o.put("clips", JSONArray(clipHistory.toList()))
        o.put("recent", JSONArray().apply {
            recent.forEach { put(JSONObject().put("title", it.title).put("subtitle", it.subtitle).put("kind", it.kind.name).put("key", it.key).put("time", it.time)) }
        })
        o.put("stickies", JSONArray().apply {
            stickies.forEach { put(JSONObject().put("id", it.id).put("text", it.text).put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("color", it.color)) }
        })
        o.put("todos", JSONArray().apply {
            todos.forEach { put(JSONObject().put("id", it.id).put("text", it.text).put("done", it.done)) }
        })
        o.put("events", JSONArray().apply {
            events.forEach { put(JSONObject().put("id", it.id).put("title", it.title).put("day", it.day).put("time", it.time)) }
        })
        o.put("mail", JSONArray().apply {
            mail.forEach {
                put(JSONObject().put("id", it.id).put("from", it.from).put("subject", it.subject).put("body", it.body).put("time", it.time).put("unread", it.unread).put("folder", it.folder))
            }
        })
        o.put("log", JSONArray().apply {
            log.take(40).forEach { put(JSONObject().put("time", it.time).put("source", it.source).put("message", it.message)) }
        })
        prefs.edit().putString("state", o.toString()).apply()
    }

    private fun JSONArray?.strings(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) add(optString(i))
        }.filter { it.isNotEmpty() }
    }
}

private data class PanelSnapshot(
    val start: Boolean,
    val search: Boolean,
    val widgets: Boolean,
    val action: Boolean,
    val task: Boolean,
    val winx: Boolean,
) {
    fun same(start: Boolean, search: Boolean, widgets: Boolean, action: Boolean, task: Boolean, winx: Boolean): Boolean {
        return this.start == start && this.search == search && this.widgets == widgets && this.action == action && this.task == task && this.winx == winx
    }
}

fun formatAlarm(hour: Int, minute: Int): String {
    val am = if (hour < 12) "AM" else "PM"
    val hr = if (hour % 12 == 0) 12 else hour % 12
    return "%d:%02d %s".format(hr, minute, am)
}

class CalcEngine {
    var display by mutableStateOf("0")
    var memory by mutableStateOf(0.0)
    private var acc: Double? = null
    private var op: String? = null
    private var fresh = true

    fun input(key: String) {
        when (key) {
            "C" -> {
                display = "0"; acc = null; op = null; fresh = true
            }
            "CE" -> {
                display = "0"; fresh = true
            }
            "⌫" -> {
                display = if (display.length <= 1 || (display.length == 2 && display.startsWith("-"))) "0" else display.dropLast(1)
                fresh = false
            }
            "±" -> display = if (display.startsWith("-")) display.drop(1) else if (display != "0") "-$display" else display
            "." -> if (!display.contains('.')) display += "."
            "%" -> display = formatNum(number() / 100.0)
            "π" -> {
                display = formatNum(Math.PI); fresh = true
            }
            "e" -> {
                display = formatNum(Math.E); fresh = true
            }
            "x²" -> {
                display = formatNum(number() * number()); fresh = true
            }
            "√" -> {
                display = formatNum(sqrt(number())); fresh = true
            }
            "1/x" -> {
                val n = number()
                display = if (n == 0.0) "Cannot divide by zero" else formatNum(1.0 / n)
                fresh = true
            }
            "sin" -> {
                display = formatNum(sin(Math.toRadians(number()))); fresh = true
            }
            "cos" -> {
                display = formatNum(cos(Math.toRadians(number()))); fresh = true
            }
            "tan" -> {
                display = formatNum(kotlin.math.tan(Math.toRadians(number()))); fresh = true
            }
            "ln" -> {
                display = formatNum(ln(number())); fresh = true
            }
            "log" -> {
                display = formatNum(kotlin.math.log10(number())); fresh = true
            }
            "n!" -> {
                val n = number().toInt()
                display = if (n < 0 || n > 20 || n.toDouble() != number()) "Invalid" else formatNum(factorial(n).toDouble())
                fresh = true
            }
            "+", "−", "×", "÷" -> {
                applyPending()
                acc = number()
                op = key
                fresh = true
            }
            "=" -> {
                applyPending()
                op = null
                acc = null
                fresh = true
            }
            "MC" -> memory = 0.0
            "MR" -> {
                display = formatNum(memory); fresh = true
            }
            "M+" -> memory += number()
            "M−" -> memory -= number()
            else -> {
                if (fresh || display == "0" || display == "Cannot divide by zero" || display == "Invalid") {
                    display = key
                    fresh = false
                } else if (display.length < 16) {
                    display += key
                }
            }
        }
    }

    private fun applyPending() {
        val operator = op ?: return
        val left = acc ?: return
        val right = number()
        val result = when (operator) {
            "+" -> left + right
            "−" -> left - right
            "×" -> left * right
            "÷" -> if (right == 0.0) Double.NaN else left / right
            else -> right
        }
        display = if (result.isNaN()) "Cannot divide by zero" else formatNum(result)
        acc = if (result.isNaN()) null else result
    }

    private fun number(): Double = display.toDoubleOrNull() ?: 0.0

    private fun factorial(n: Int): Long {
        var v = 1L
        for (i in 2..n) v *= i
        return v
    }

    private fun formatNum(n: Double): String {
        if (n.isNaN() || n.isInfinite()) return "Invalid"
        val rounded = kotlin.math.round(n * 1e10) / 1e10
        return if (rounded % 1.0 == 0.0 && kotlin.math.abs(rounded) < 1e15) rounded.toLong().toString() else rounded.toString()
    }
}

private fun drawableToBitmap(drawable: android.graphics.drawable.Drawable, size: Int): android.graphics.Bitmap {
    if (drawable is android.graphics.drawable.BitmapDrawable && drawable.bitmap != null) {
        return android.graphics.Bitmap.createScaledBitmap(drawable.bitmap, size, size, true)
    }
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
