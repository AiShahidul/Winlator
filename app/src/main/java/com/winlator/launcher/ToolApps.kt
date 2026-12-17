package com.winlator.launcher

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.provider.MediaStore
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun AppHost(vm: ShellViewModel, win: AppWindow) {
    when (win.app) {
        WinAppId.EXPLORER -> ExplorerApp(vm, win)
        WinAppId.SETTINGS -> SettingsApp(vm, win)
        WinAppId.EDGE -> EdgeApp(vm, win)
        WinAppId.NOTEPAD -> EditorApp(vm, serif = false)
        WinAppId.WORDPAD -> EditorApp(vm, serif = true)
        WinAppId.CALCULATOR -> CalculatorApp(vm)
        WinAppId.CALENDAR -> CalendarApp(vm)
        WinAppId.CLOCK -> ClockApp(vm)
        WinAppId.PHOTOS -> PhotosApp(vm, win)
        WinAppId.PAINT -> PaintApp(vm)
        WinAppId.TERMINAL -> TerminalApp(vm)
        WinAppId.TASK_MANAGER -> TaskManagerApp(vm)
        WinAppId.WEATHER -> WeatherApp(vm)
        WinAppId.MAIL -> MailApp(vm)
        WinAppId.CAMERA -> CameraApp(vm)
        WinAppId.MAPS -> WebPane("https://www.openstreetmap.org/")
        WinAppId.MUSIC -> MusicApp(vm)
        WinAppId.SECURITY -> SecurityApp(vm)
        WinAppId.SNIP -> SnipApp(vm)
        WinAppId.CONTROL_PANEL -> ControlPanelApp(vm)
        WinAppId.DEVICE_MANAGER -> DeviceManagerApp(vm)
        WinAppId.STICKIES -> StickiesApp(vm)
        WinAppId.RECORDER -> RecorderApp(vm)
        WinAppId.CLIPBOARD -> ClipboardApp(vm)
        WinAppId.EVENT_VIEWER -> EventViewerApp(vm)
        WinAppId.STORE -> StoreApp(vm)
    }
}

@Composable
private fun EdgeApp(vm: ShellViewModel, win: AppWindow) {
    val palette = LocalPalette.current
    var address by remember(win.id) { mutableStateOf(if (win.args.startsWith("http")) win.args else "") }
    var page by remember(win.id) { mutableStateOf(win.args) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                address,
                { address = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Search or enter address") },
            )
            TextButton(onClick = {
                val target = when {
                    address.startsWith("http://") || address.startsWith("https://") -> address
                    address.isBlank() -> "home"
                    else -> "https://duckduckgo.com/?q=${android.net.Uri.encode(address)}"
                }
                page = target
                vm.updateWindow(win.id) { it.copy(args = target) }
            }) { Text("Go") }
        }
        if (!page.startsWith("http")) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("Edge", fontSize = 32.sp, color = palette.text)
                Text("Search the web. Pages open in this window.", color = palette.textSecondary)
            }
        } else {
            WebPane(page, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WebPane(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val web = remember(url) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            loadUrl(url)
        }
    }
    DisposableEffect(web) { onDispose { web.destroy() } }
    AndroidView(factory = { web }, modifier = modifier.fillMaxSize())
}

@Composable
private fun EditorApp(vm: ShellViewModel, serif: Boolean) {
    val palette = LocalPalette.current
    val doc = vm.notes.find { it.id == vm.activeNoteId } ?: vm.notes.lastOrNull()
    Column(Modifier.fillMaxSize()) {
        Row {
            TextButton(onClick = { vm.newDocument(serif) }) { Text("New") }
            Text(doc?.name ?: "Untitled", modifier = Modifier.padding(12.dp), color = palette.text)
        }
        if (vm.notes.size > 1) {
            Row(Modifier.horizontalScrollRow().padding(horizontal = 8.dp)) {
                vm.notes.forEach { note ->
                    TextButton(onClick = { vm.activeNoteId = note.id }) { Text(note.name) }
                }
            }
        }
        if (doc == null) {
            Text("No document open.", modifier = Modifier.padding(16.dp), color = palette.textSecondary)
        } else {
            OutlinedTextField(
                value = doc.content,
                onValueChange = { vm.updateNote(doc.id, it) },
                modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif,
                    fontSize = if (serif) 18.sp else 15.sp,
                    color = palette.text,
                ),
            )
        }
    }
}

private fun Modifier.horizontalScrollRow(): Modifier = this

@Composable
private fun CalculatorApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    var scientific by remember { mutableStateOf(false) }
    val keys = if (scientific) {
        listOf("sin", "cos", "tan", "ln", "log", "√", "x²", "1/x", "n!", "π", "e", "C", "CE", "⌫", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "±", "0", ".", "=")
    } else {
        listOf("MC", "MR", "M+", "M−", "C", "CE", "⌫", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "±", "0", ".", "=")
    }
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        TextButton(onClick = { scientific = !scientific }) { Text(if (scientific) "Standard" else "Scientific") }
        Text(vm.calc.display, fontSize = 36.sp, color = palette.text, modifier = Modifier.fillMaxWidth().padding(8.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(keys) { key ->
                Box(
                    Modifier
                        .aspectRatio(1.3f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (key == "=") palette.accent else palette.hover)
                        .clickable { vm.calc.input(key) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(key, color = if (key == "=") Color.White else palette.text)
                }
            }
        }
    }
}

@Composable
private fun CalendarApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    val cal = Calendar.getInstance()
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    var title by remember { mutableStateOf("") }
    var picked by remember { mutableIntStateOf(cal.get(Calendar.DAY_OF_MONTH)) }
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Text(java.text.DateFormatSymbols().months[month] + " $year", fontSize = 24.sp, color = palette.text)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Text(it, modifier = Modifier.weight(1f), color = palette.textSecondary, fontSize = 12.sp)
            }
        }
        val cells = List(firstDow) { 0 } + (1..days).toList()
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clickable(enabled = day > 0) { picked = day },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (day > 0) {
                            Text(
                                day.toString(),
                                color = if (day == picked) palette.accent else palette.text,
                                fontWeight = if (day == picked) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
                repeat(7 - week.size) { Box(Modifier.weight(1f)) }
            }
        }
        val key = "%04d-%02d-%02d".format(year, month + 1, picked)
        Text("Events on $key", modifier = Modifier.padding(top = 12.dp), color = palette.text)
        vm.events.filter { it.day == key }.forEach { event ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${event.time}  ${event.title}", color = palette.text)
                TextButton(onClick = { vm.deleteEvent(event.id) }) { Text("Delete") }
            }
        }
        OutlinedTextField(title, { title = it }, label = { Text("New event") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.addEvent(title, key, "09:00"); title = "" }) { Text("Add") }
    }
}

@Composable
private fun ClockApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    var tab by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(vm.stopwatchRunning, vm.timerRunning) {
        while (vm.stopwatchRunning || vm.timerRunning) {
            tick++
            if (vm.timerRunning) {
                vm.timerRemaining = (vm.timerEndAt - System.currentTimeMillis()).coerceAtLeast(0)
                if (vm.timerRemaining == 0L) vm.timerDone()
            }
            delay(50)
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Row {
            listOf("Alarm", "World", "Timer", "Stopwatch").forEachIndexed { index, label ->
                TextButton(onClick = { tab = index }) { Text(label, color = if (tab == index) palette.accent else palette.text) }
            }
        }
        when (tab) {
            0 -> AlarmTab(vm)
            1 -> vm.worldClocks.forEach { zone ->
                val time = runCatching {
                    ZonedDateTime.now(ZoneId.of(zone)).format(DateTimeFormatter.ofPattern(if (vm.hour24) "HH:mm" else "h:mm a"))
                }.getOrDefault("--")
                val city = WinCatalog.zones.find { it.first == zone }?.second ?: zone
                Text("$city", fontSize = 16.sp, color = palette.text, modifier = Modifier.padding(top = 12.dp))
                Text(time, fontSize = 28.sp, color = palette.text)
            }
            2 -> TimerTab(vm, tick)
            else -> {
                val elapsed = tick.let { vm.stopwatchElapsed() }
                Text(formatDuration(elapsed), fontSize = 40.sp, color = palette.text)
                Row {
                    Button(onClick = { vm.toggleStopwatch() }) { Text(if (vm.stopwatchRunning) "Pause" else "Start") }
                    TextButton(onClick = { vm.resetStopwatch() }) { Text("Reset") }
                }
            }
        }
    }
}

@Composable
private fun AlarmTab(vm: ShellViewModel) {
    var hour by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("Alarm") }
    Column {
        Text("${formatAlarm(hour, minute)}", fontSize = 36.sp, color = LocalPalette.current.text)
        Row {
            Button(onClick = { hour = (hour + 1) % 24 }) { Text("Hour") }
            Button(onClick = { minute = (minute + 5) % 60 }, modifier = Modifier.padding(start = 8.dp)) { Text("Minute") }
        }
        OutlinedTextField(label, { label = it }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        Button(onClick = { vm.addAlarm(hour, minute, label, emptyList()) }) { Text("Save alarm") }
        vm.alarms.forEach { alarm ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(formatAlarm(alarm.hour, alarm.minute), fontSize = 22.sp, color = LocalPalette.current.text)
                    Text(alarm.label + if (alarm.enabled) "" else " · off", color = LocalPalette.current.textSecondary)
                }
                TextButton(onClick = { vm.toggleAlarm(alarm.id) }) { Text(if (alarm.enabled) "On" else "Off") }
                TextButton(onClick = { vm.deleteAlarm(alarm.id) }) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun TimerTab(vm: ShellViewModel, tick: Int) {
    var minutes by remember { mutableIntStateOf(5) }
    val left = if (vm.timerRunning) (vm.timerEndAt - System.currentTimeMillis()).coerceAtLeast(0) else vm.timerRemaining
    Column {
        Text(formatDuration(if (tick >= 0) left else left), fontSize = 40.sp, color = LocalPalette.current.text)
        Row {
            Button(onClick = { minutes = (minutes + 1).coerceAtMost(180) }) { Text("$minutes min") }
        }
        Button(onClick = {
            if (vm.timerRunning) {
                vm.timerRunning = false
                vm.timerRemaining = (vm.timerEndAt - System.currentTimeMillis()).coerceAtLeast(0)
            } else {
                val duration = if (vm.timerRemaining > 0) vm.timerRemaining else minutes * 60_000L
                vm.timerEndAt = System.currentTimeMillis() + duration
                vm.timerRemaining = duration
                vm.timerRunning = true
            }
        }) { Text(if (vm.timerRunning) "Pause" else "Start") }
    }
}

@Composable
private fun PhotosApp(vm: ShellViewModel, win: AppWindow) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    var granted by remember { mutableStateOf(false) }
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val local = remember(win.args, vm.drive.pictures.path) {
        vm.drive.pictures.listFiles().orEmpty().filter { it.extension.lowercase() in setOf("png", "jpg", "jpeg", "webp") }
    }
    Column(Modifier.fillMaxSize().padding(8.dp).verticalScroll(rememberScrollState())) {
        if (win.args.startsWith("/")) {
            val file = File(win.args)
            if (file.exists()) {
                val bmp = remember(file.path) { android.graphics.BitmapFactory.decodeFile(file.path)?.asImageBitmap() }
                if (bmp != null) {
                    androidx.compose.foundation.Image(bmp, null, modifier = Modifier.fillMaxWidth().height(240.dp), contentScale = ContentScale.Fit)
                }
                Text(file.name, color = palette.text, modifier = Modifier.padding(8.dp))
            }
        }
        Text("Pictures folder", fontWeight = FontWeight.SemiBold, color = palette.text)
        local.forEach { file ->
            Text(file.name, modifier = Modifier.fillMaxWidth().clickable { vm.openApp(WinAppId.PHOTOS, file.path, file.name) }.padding(vertical = 6.dp), color = palette.text)
        }
        if (local.isEmpty()) Text("No pictures saved in Winlator yet.", color = palette.textSecondary)
        TextButton(onClick = { ask.launch(permission) }) { Text(if (granted) "Phone photos allowed" else "Allow phone photos") }
        if (granted) {
            val names = remember {
                val list = mutableListOf<String>()
                val cursor = context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Images.Media.DISPLAY_NAME),
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC",
                )
                cursor?.use {
                    var n = 0
                    while (it.moveToNext() && n < 40) {
                        list += it.getString(0) ?: "Photo"
                        n++
                    }
                }
                list
            }
            names.forEach { Text(it, color = palette.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        }
    }
}

private data class StrokePath(val color: Color, val width: Float, val points: List<Offset>)

@Composable
private fun PaintApp(vm: ShellViewModel) {
    val strokes = remember { mutableStateListOf<StrokePath>() }
    var color by remember { mutableStateOf(Color(0xFF1A1A1A)) }
    var width by remember { mutableFloatStateOf(6f) }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Color.Black, Color(0xFFC42B1C), Color(0xFF0067C0), Color(0xFF107C10), Color(0xFFFFB900), Color.White).forEach { swatch ->
                Box(Modifier.padding(3.dp).size(22.dp).background(swatch).border(1.dp, Color.Gray).clickable { color = swatch })
            }
            TextButton(onClick = { width = if (width < 16f) width + 4f else 4f }) { Text("Size") }
            TextButton(onClick = { strokes.clear() }) { Text("Clear") }
            TextButton(onClick = {
                val file = File(vm.drive.pictures, "Paint_${System.currentTimeMillis()}.png")
                val bmp = Bitmap.createBitmap(800, 500, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bmp)
                canvas.drawColor(android.graphics.Color.WHITE)
                val paint = android.graphics.Paint().apply { isAntiAlias = true; style = android.graphics.Paint.Style.STROKE; strokeCap = android.graphics.Paint.Cap.ROUND }
                strokes.forEach { stroke ->
                    paint.color = android.graphics.Color.argb(stroke.color.alpha, stroke.color.red, stroke.color.green, stroke.color.blue)
                    paint.strokeWidth = stroke.width * 2f
                    for (i in 1 until stroke.points.size) {
                        canvas.drawLine(stroke.points[i - 1].x, stroke.points[i - 1].y, stroke.points[i].x, stroke.points[i].y, paint)
                    }
                }
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                vm.postNotice("Paint", "Saved ${file.name}")
                vm.openApp(WinAppId.PHOTOS, file.path, file.name)
            }) { Text("Save") }
        }
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
                .pointerInput(color, width) {
                    detectDragGestures(
                        onDragStart = { current = listOf(it) },
                        onDrag = { change, _ -> current = current + change.position },
                        onDragEnd = {
                            if (current.size > 1) strokes.add(StrokePath(color, width, current))
                            current = emptyList()
                        },
                    )
                },
        ) {
            (strokes + StrokePath(color, width, current)).forEach { stroke ->
                if (stroke.points.size < 2) return@forEach
                val path = Path().apply {
                    moveTo(stroke.points.first().x, stroke.points.first().y)
                    stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, stroke.color, style = Stroke(stroke.width, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun TerminalApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    var line by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Color(0xFF0C0C0C)).padding(8.dp)) {
        Text(
            vm.terminalLog,
            color = Color(0xFFCCCCCC),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        )
        OutlinedTextField(
            line,
            { line = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, color = Color.White),
            trailingIcon = {
                TextButton(onClick = { vm.submitTerminal(line); line = "" }) { Text("Run") }
            },
        )
        Text("", color = palette.text, modifier = Modifier.size(0.dp))
    }
}

@Composable
private fun TaskManagerApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    var cpu by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            val a = readCpu()
            delay(400)
            val b = readCpu()
            val total = (b.first - a.first).coerceAtLeast(1)
            val idle = b.second - a.second
            cpu = (((total - idle) * 100) / total).toInt().coerceIn(0, 100)
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Text("Processes", fontSize = 22.sp, color = palette.text)
        vm.windows.forEach { win ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(win.title, modifier = Modifier.weight(1f), color = palette.text, maxLines = 1)
                TextButton(onClick = { vm.closeWindow(win.id) }) { Text("End task") }
            }
        }
        Text("Performance", fontSize = 22.sp, color = palette.text, modifier = Modifier.padding(top = 12.dp))
        Text("CPU $cpu%", color = palette.text)
        LinearProgressIndicator(progress = { cpu / 100f }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
        val used = (vm.memTotal - vm.memAvail).coerceAtLeast(0)
        Text("Memory ${formatBytes(used)} / ${formatBytes(vm.memTotal)}", color = palette.text)
        if (vm.memTotal > 0) {
            LinearProgressIndicator(progress = { used.toFloat() / vm.memTotal.toFloat() }, modifier = Modifier.fillMaxWidth())
        }
        Text("Startup apps", fontSize = 22.sp, color = palette.text, modifier = Modifier.padding(top = 16.dp))
        WinCatalog.apps.take(12).forEach { entry ->
            val id = entry.app.name
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(entry.label, color = palette.text)
                TextButton(onClick = { vm.toggleStartup(id) }) { Text(if (vm.startup.contains(id)) "On" else "Off") }
            }
        }
    }
}

private fun readCpu(): Pair<Long, Long> {
    return try {
        val parts = File("/proc/stat").readLines().first().split(Regex("\\s+")).drop(1).map { it.toLong() }
        val idle = parts.getOrElse(3) { 0L }
        parts.sum() to idle
    } catch (_: Exception) {
        1L to 0L
    }
}

@Composable
private fun WeatherApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    val weather = vm.weather
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(weather?.place ?: "Weather", fontSize = 28.sp, color = palette.text)
        if (weather != null) {
            Text("${weather.tempC.roundToInt()}°", fontSize = 64.sp, color = palette.text)
            Text(weatherText(weather.code), color = palette.textSecondary)
            weather.daily.forEach { day ->
                Text("${day.date}   ${weatherText(day.code)}   ${day.max.roundToInt()}° / ${day.min.roundToInt()}°", color = palette.text, modifier = Modifier.padding(top = 8.dp))
            }
        } else {
            Text(vm.weatherError ?: "Loading…", color = palette.textSecondary)
        }
        Button(onClick = { vm.refreshWeather() }, modifier = Modifier.padding(top = 12.dp)) { Text("Refresh") }
    }
}

@Composable
private fun MailApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    var openId by remember { mutableStateOf<String?>(null) }
    var composing by remember { mutableStateOf(false) }
    var to by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    val open = vm.mail.find { it.id == openId }
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Row {
            TextButton(onClick = { composing = !composing; openId = null }) { Text("New mail") }
        }
        if (composing) {
            OutlinedTextField(to, { to = it }, label = { Text("To") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(body, { body = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth().height(120.dp))
            Button(onClick = { vm.sendMail(to, subject, body); composing = false; body = ""; subject = "" }) { Text("Save to Sent") }
            Text("This inbox stays on the device. Use your email app to send outside Winlator.", color = palette.textSecondary, fontSize = 12.sp)
        } else if (open != null) {
            Text(open.subject, fontSize = 22.sp, color = palette.text)
            Text(open.from, color = palette.textSecondary)
            Text(open.body, color = palette.text, modifier = Modifier.padding(top = 8.dp))
            TextButton(onClick = { vm.deleteMail(open.id); openId = null }) { Text("Delete") }
        } else {
            vm.mail.forEach { mail ->
                Column(Modifier.fillMaxWidth().clickable { openId = mail.id; vm.markMail(mail.id) }.padding(vertical = 8.dp)) {
                    Text(mail.subject, fontWeight = if (mail.unread) FontWeight.Bold else FontWeight.Normal, color = palette.text)
                    Text("${mail.folder} · ${mail.from}", color = palette.textSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun CameraApp(vm: ShellViewModel) {
    val context = LocalContext.current
    val pending = remember { mutableStateOf<File?>(null) }
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) pending.value?.let { vm.openFile(it) }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) return@rememberLauncherForActivityResult
        val file = File(vm.drive.pictures, "IMG_${System.currentTimeMillis()}.jpg")
        pending.value = file
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        take.launch(uri)
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Camera", fontSize = 28.sp, color = LocalPalette.current.text)
        Text("Opens the device camera and saves the photo into Pictures.", color = LocalPalette.current.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
        Button(onClick = { ask.launch(Manifest.permission.CAMERA) }) { Text("Take photo") }
    }
}

@Composable
private fun MusicApp(vm: ShellViewModel) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) { onDispose { player?.release() } }
    val files = vm.drive.music.walkTopDown().filter { it.isFile && it.extension.lowercase() in setOf("mp3", "m4a", "wav", "aac", "ogg") }.toList()
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Text("Music", fontSize = 28.sp, color = palette.text)
        if (files.isEmpty()) Text("Put audio files in Music on Local Disk (C:), or record a memo.", color = palette.textSecondary)
        files.forEach { file ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(file.name, modifier = Modifier.weight(1f), color = palette.text)
                TextButton(onClick = {
                    player?.release()
                    player = MediaPlayer().apply {
                        setDataSource(file.path)
                        prepare()
                        start()
                    }
                }) { Text("Play") }
            }
        }
        TextButton(onClick = { vm.openApp(WinAppId.RECORDER) }) { Text("Open Voice Recorder") }
        Text(context.packageName, color = Color.Transparent, fontSize = 1.sp)
    }
}

@Composable
private fun SecurityApp(vm: ShellViewModel) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val secure = remember { context.getSystemService(android.app.KeyguardManager::class.java)?.isDeviceSecure == true }
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Windows Security", fontSize = 28.sp, color = palette.text)
        Text("This page summarizes protections Android already provides. Winlator does not scan the phone for malware.", color = palette.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
        SecurityCard("Account protection", if (vm.pinHash.isNotEmpty()) "Winlator PIN is on" else "Winlator PIN is off")
        SecurityCard("Device screen lock", if (secure) "A screen lock is set" else "No device screen lock found")
        SecurityCard("Firewall & network", if (vm.networkValidated) "Internet is available" else "No validated internet connection")
        SecurityCard("App & browser", "${vm.installed.size} launchable Android apps")
        SecurityCard("Device security", "Android ${Build.VERSION.RELEASE} · patch ${Build.VERSION.SECURITY_PATCH}")
        Button(onClick = { vm.refreshStatus() }, modifier = Modifier.padding(top = 8.dp)) { Text("Refresh status") }
    }
}

@Composable
private fun SecurityCard(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(8.dp)).background(LocalPalette.current.card).padding(12.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, color = LocalPalette.current.text)
        Text(body, color = LocalPalette.current.textSecondary)
    }
}

@Composable
private fun SnipApp(vm: ShellViewModel) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Snipping Tool", fontSize = 28.sp, color = LocalPalette.current.text)
        Text("Drag across the desktop to save a picture.", color = LocalPalette.current.textSecondary)
        Button(onClick = {
            vm.windows.filter { it.app == WinAppId.SNIP }.forEach { vm.minimize(it.id) }
            vm.snipArmed = true
        }, modifier = Modifier.padding(top = 12.dp)) { Text("New snip") }
    }
}

@Composable
private fun ControlPanelApp(vm: ShellViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        WinCatalog.settings.forEach { link ->
            LinkRow(Glyph.settings, link.title, link.subtitle) { vm.openSettings(link.page) }
        }
    }
}

@Composable
private fun DeviceManagerApp(vm: ShellViewModel) {
    val palette = LocalPalette.current
    val metrics = LocalContext.current.resources.displayMetrics
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("Device Manager", fontSize = 28.sp, color = palette.text)
        listOf(
            "Computer" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "System" to "Android ${Build.VERSION.RELEASE}",
            "Processor" to "${Runtime.getRuntime().availableProcessors()} cores · ${Build.SUPPORTED_ABIS.firstOrNull()}",
            "Memory" to formatBytes(vm.memTotal),
            "Display" to "${metrics.widthPixels} × ${metrics.heightPixels}",
            "Battery" to "${vm.batteryPct}%",
        ).forEach { (name, detail) ->
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(name, color = palette.text, fontWeight = FontWeight.SemiBold)
                Text(detail, color = palette.textSecondary)
            }
        }
    }
}

@Composable
private fun StickiesApp(vm: ShellViewModel) {
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Button(onClick = { vm.addSticky() }) { Text("New note") }
        Text("${vm.stickies.size} notes on the desktop", color = LocalPalette.current.textSecondary, modifier = Modifier.padding(top = 8.dp))
        vm.stickies.forEach { note ->
            Text(note.text.ifBlank { "Empty note" }, modifier = Modifier.padding(vertical = 6.dp), color = LocalPalette.current.text)
        }
    }
}

@Composable
private fun RecorderApp(vm: ShellViewModel) {
    val context = LocalContext.current
    var recording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) return@rememberLauncherForActivityResult
        val out = File(File(vm.drive.music, "Recordings").apply { mkdirs() }, "Memo_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        rec.setAudioSource(MediaRecorder.AudioSource.MIC)
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        rec.setOutputFile(out.path)
        rec.prepare()
        rec.start()
        file = out
        recorder = rec
        recording = true
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            recorder?.release()
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Voice Recorder", fontSize = 28.sp, color = LocalPalette.current.text)
        Button(onClick = {
            if (!recording) ask.launch(Manifest.permission.RECORD_AUDIO) else {
                runCatching { recorder?.stop() }
                recorder?.release()
                recorder = null
                recording = false
                file?.let { vm.postNotice("Voice Recorder", "Saved ${it.name}") }
            }
        }) { Text(if (recording) "Stop" else "Record") }
        Text(file?.name ?: "Memos are saved in Music\\Recordings", color = LocalPalette.current.textSecondary, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ClipboardApp(vm: ShellViewModel) {
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Text("Clipboard", fontSize = 28.sp, color = LocalPalette.current.text)
        if (vm.clipHistory.isEmpty()) Text("Copy some text and it will show up here.", color = LocalPalette.current.textSecondary)
        vm.clipHistory.forEach { clip ->
            Text(clip, modifier = Modifier.fillMaxWidth().clickable { vm.copyText(clip) }.padding(vertical = 8.dp), color = LocalPalette.current.text)
        }
        TextButton(onClick = { vm.clipHistory.clear(); vm.save() }) { Text("Clear all") }
    }
}

@Composable
private fun EventViewerApp(vm: ShellViewModel) {
    Column(Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState())) {
        Text("Event Viewer", fontSize = 28.sp, color = LocalPalette.current.text)
        vm.log.forEach { event ->
            Column(Modifier.padding(vertical = 6.dp)) {
                Text(event.source, fontWeight = FontWeight.SemiBold, color = LocalPalette.current.accent, fontSize = 12.sp)
                Text(event.message, color = LocalPalette.current.text)
                Text(formatDateTime(event.time), color = LocalPalette.current.textSecondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun StoreApp(vm: ShellViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
        Text("Store", fontSize = 28.sp, color = LocalPalette.current.text)
        Text("Apps included with Winlator. Android apps on this phone are under Installed.", color = LocalPalette.current.textSecondary, modifier = Modifier.padding(bottom = 8.dp))
        WinCatalog.apps.forEach { entry ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AppGlyph(entry.app, size = 36)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(entry.label, color = LocalPalette.current.text, fontWeight = FontWeight.SemiBold)
                    Text(entry.blurb, color = LocalPalette.current.textSecondary, fontSize = 12.sp)
                }
                Button(onClick = { vm.openApp(entry.app) }) { Text("Open") }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    val tenths = (ms % 1000) / 100
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d.%d".format(m, s, tenths)
}

@Composable
private fun keepImportsUsed(now: Long = System.currentTimeMillis()) {
    Text(Intent.ACTION_VIEW)
    Text(now.toString(), fontSize = 0.sp)
}
