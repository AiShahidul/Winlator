package com.winlator.launcher

import android.graphics.Bitmap
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ShellRoot(vm: ShellViewModel) {
    val palette = LocalPalette.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            if (vm.timerRunning && System.currentTimeMillis() >= vm.timerEndAt) vm.timerDone()
            delay(250)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF071428))
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    event.isCtrlPressed && event.isShiftPressed && event.key == Key.Escape -> {
                        vm.openApp(WinAppId.TASK_MANAGER); true
                    }
                    event.key == Key.Escape -> {
                        vm.closePanels(); true
                    }
                    event.key == Key.Search -> {
                        vm.toggleSearch(); true
                    }
                    else -> false
                }
            },
    ) {
        when (vm.phase) {
            Phase.BOOT, Phase.RESTART -> BootScreen(if (vm.phase == Phase.RESTART) "Restarting" else "Starting Winlator") { vm.finishBoot() }
            Phase.SHUTDOWN -> BootScreen("Shutting down") {}
            Phase.LOCK -> LockScreen(vm, now)
            Phase.DESKTOP -> DesktopShell(vm, now)
        }
        if (vm.ringingLabel != null) AlarmOverlay(vm)
        if (vm.phase == Phase.DESKTOP) {
            BackHandler {
                when {
                    vm.contextMenu != null -> vm.contextMenu = null
                    vm.runOpen -> vm.runOpen = false
                    vm.snipArmed -> vm.snipArmed = false
                    vm.anyPanel() || vm.previewKey != null || vm.powerMenu || vm.userMenu -> vm.closePanels()
                    else -> {
                        val top = vm.windows.filter { it.desktopId == vm.currentDesktop && !it.minimized }.maxByOrNull { it.z }
                        if (top != null) vm.minimize(top.id)
                    }
                }
            }
        }
        Text("", color = palette.text, modifier = Modifier.size(0.dp))
    }
}

@Composable
private fun BootScreen(caption: String, onSkip: () -> Unit) {
    Box(Modifier.fillMaxSize().clickable { onSkip() }) {
        Wallpaper(0, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            WinMark(Modifier.size(72.dp))
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
            Text(caption, color = Color.White, modifier = Modifier.padding(top = 16.dp), fontSize = 14.sp)
        }
    }
}

@Composable
private fun LockScreen(vm: ShellViewModel, now: Long) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var showPad by remember { mutableStateOf(vm.pinHash.isNotEmpty()) }
    Box(Modifier.fillMaxSize()) {
        Wallpaper(vm.wallpaperId, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(formatClock(now, vm.hour24), color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Light)
            Text(formatDateLong(now), color = Color.White.copy(alpha = 0.9f), fontSize = 18.sp)
        }
        Column(
            Modifier.align(Alignment.Center).padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(vm.userName.take(1).uppercase(), color = Color.White, fontSize = 28.sp)
            }
            Text(vm.userName, color = Color.White, fontSize = 20.sp, modifier = Modifier.padding(top = 8.dp))
            if (!showPad) {
                TextButton(onClick = {
                    if (vm.pinHash.isEmpty()) vm.trySignIn("") else showPad = true
                }) { Text("Sign in", color = Color.White, fontSize = 16.sp) }
            } else {
                Text(
                    if (error) "Wrong PIN" else "PIN",
                    color = if (error) Color(0xFFFFB4AB) else Color.White,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text("•".repeat(pin.length).ifEmpty { " " }, color = Color.White, fontSize = 22.sp)
                PinPad(onDigit = {
                    if (pin.length < 8) pin += it
                    error = false
                }, onBack = { pin = pin.dropLast(1) }, onOk = {
                    if (!vm.trySignIn(pin)) {
                        error = true
                        pin = ""
                    }
                })
            }
        }
        Text(
            "${vm.batteryPct}%  ${if (vm.wifiConnected) "Wi-Fi" else if (vm.cellular) "Cellular" else "Offline"}",
            color = Color.White,
            modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun PinPad(onDigit: (String) -> Unit, onBack: () -> Unit, onOk: () -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "OK")
    Column(Modifier.padding(top = 8.dp)) {
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                row.forEach { key ->
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable {
                                when (key) {
                                    "⌫" -> onBack()
                                    "OK" -> onOk()
                                    else -> onDigit(key)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) { Text(key, color = Color.White, fontSize = 18.sp) }
                }
            }
        }
    }
}

@Composable
private fun AlarmOverlay(vm: ShellViewModel) {
    Box(Modifier.fillMaxSize().background(Color(0xEE0B1C3D)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(glyphFor(WinAppId.CLOCK), null, tint = Color.White, modifier = Modifier.size(48.dp))
            Text(vm.ringingLabel ?: "Alarm", color = Color.White, fontSize = 32.sp, modifier = Modifier.padding(top = 12.dp))
            Row(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { vm.snoozeAlarm() }) { Text("Snooze", color = Color.White) }
                TextButton(onClick = { vm.dismissAlarm() }) { Text("Dismiss", color = Color.White) }
            }
        }
    }
}

@Composable
private fun DesktopShell(vm: ShellViewModel, now: Long) {
    val palette = LocalPalette.current
    val view = LocalView.current
    var snipRect by remember { mutableStateOf<Rect?>(null) }
    var dragRect by remember { mutableStateOf<Rect?>(null) }
    var banner by remember { mutableStateOf<ShellNotice?>(null) }
    val barHeight = when {
        vm.taskbarAutoHide && !vm.taskbarRevealed && !vm.anyPanel() -> 6.dp
        vm.smallTaskbar -> 40.dp
        else -> 48.dp
    }
    LaunchedEffect(vm.notices.firstOrNull()?.id, vm.showNotificationBanners) {
        val notice = vm.notices.firstOrNull() ?: return@LaunchedEffect
        if (!vm.showNotificationBanners || vm.focusAssist) return@LaunchedEffect
        banner = notice
        delay(4200)
        if (banner?.id == notice.id) banner = null
    }
    LaunchedEffect(snipRect) {
        val rect = snipRect ?: return@LaunchedEffect
        delay(70)
        captureSnip(view, rect, vm)
        snipRect = null
    }
    Box(Modifier.fillMaxSize().navigationBarsPadding()) {
        Wallpaper(vm.wallpaperId, Modifier.fillMaxSize())
        if (vm.nightLight > 0f) {
            Box(Modifier.fillMaxSize().background(Color(0xFFFF9A3C).copy(alpha = vm.nightLight * 0.38f)))
        }
        Box(
            Modifier.fillMaxSize().padding(bottom = barHeight).pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        vm.closePanels()
                        vm.selectedDesktop = emptySet()
                    },
                    onLongPress = { offset ->
                        vm.contextMenu = PopupMenu(offset.x, offset.y, desktopMenu(vm))
                    },
                )
            },
        )
        if (vm.showDesktopIcons) {
            DesktopIcons(vm, Modifier.fillMaxSize().padding(bottom = barHeight).padding(8.dp))
        }
        StickiesLayer(vm, Modifier.fillMaxSize().padding(bottom = barHeight))
        WindowLayer(vm, Modifier.fillMaxSize().padding(bottom = barHeight))
        if (vm.widgetsOpen) WidgetsBoard(vm, Modifier.align(Alignment.CenterStart).padding(start = 8.dp, bottom = barHeight + 8.dp))
        if (vm.startOpen) StartMenu(vm, Modifier.align(Alignment.BottomCenter).padding(bottom = barHeight + 8.dp))
        if (vm.searchOpen) SearchPanel(vm, Modifier.align(Alignment.BottomCenter).padding(bottom = barHeight + 8.dp))
        if (vm.actionOpen) ActionCenter(vm, now, Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = barHeight + 8.dp))
        if (vm.taskViewOpen) TaskViewOverlay(vm, Modifier.fillMaxSize().padding(bottom = barHeight))
        if (vm.winXOpen) WinXMenu(vm, Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = barHeight + 8.dp))
        if (vm.previewKey != null) PreviewPopup(vm, Modifier.align(Alignment.BottomCenter).padding(bottom = barHeight + 8.dp))
        Taskbar(vm, now, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(barHeight))
        banner?.let { notice ->
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = barHeight + 12.dp)
                    .widthIn(max = 320.dp)
                    .flyout(palette, vm.transparency)
                    .clickable { vm.actionOpen = true; banner = null }
                    .padding(12.dp),
            ) {
                Text(notice.title, fontWeight = FontWeight.SemiBold, color = palette.text)
                Text(notice.body, color = palette.textSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (vm.volumeFlyout) VolumeFlyout(vm, Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = barHeight + 8.dp))
        if (vm.runOpen) RunDialog(vm)
        vm.contextMenu?.let { menu ->
            MenuPopup(menu) { vm.contextMenu = null }
        }
        if (vm.snipArmed) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { dragRect = Rect(it, it) },
                            onDrag = { change, _ ->
                                val start = dragRect?.topLeft ?: change.position
                                dragRect = Rect(start, change.position)
                            },
                            onDragEnd = {
                                snipRect = dragRect
                                dragRect = null
                                vm.snipArmed = false
                            },
                            onDragCancel = { dragRect = null },
                        )
                    },
            ) {
                dragRect?.let { rect ->
                    val left = min(rect.left, rect.right)
                    val top = min(rect.top, rect.bottom)
                    Box(
                        Modifier
                            .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                            .size(
                                width = with(LocalDensity.current) { kotlin.math.abs(rect.width).toDp() },
                                height = with(LocalDensity.current) { kotlin.math.abs(rect.height).toDp() },
                            )
                            .border(2.dp, Color.White),
                    )
                }
                Text("Drag to snip. Release to save.", color = Color.White, modifier = Modifier.align(Alignment.TopCenter).padding(16.dp))
            }
        }
    }
}

private fun captureSnip(view: View, rect: Rect, vm: ShellViewModel) {
    if (view.width <= 0 || view.height <= 0) return
    val left = min(rect.left, rect.right).roundToInt().coerceIn(0, view.width - 1)
    val top = min(rect.top, rect.bottom).roundToInt().coerceIn(0, view.height - 1)
    val right = max(rect.left, rect.right).roundToInt().coerceIn(left + 1, view.width)
    val bottom = max(rect.top, rect.bottom).roundToInt().coerceIn(top + 1, view.height)
    val width = right - left
    val height = bottom - top
    if (width < 8 || height < 8) return
    val full = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    view.draw(android.graphics.Canvas(full))
    val crop = Bitmap.createBitmap(full, left, top, width, height)
    val file = File(vm.drive.pictures, "Snip_${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
    full.recycle()
    crop.recycle()
    vm.openApp(WinAppId.PHOTOS, file.path, file.name)
    vm.postNotice("Snipping Tool", "Saved ${file.name}")
}

private fun desktopMenu(vm: ShellViewModel) = listOf(
    MenuEntry("View") {},
    MenuEntry(if (vm.iconScale == 2) "Large icons" else "Medium icons") {
        vm.iconScale = if (vm.iconScale == 2) 1 else 2
        vm.save()
    },
    MenuEntry("Sort by name") { vm.sortMode = SortMode.NAME; vm.refreshDesktop(); vm.save() },
    MenuEntry("Sort by date") { vm.sortMode = SortMode.DATE; vm.refreshDesktop(); vm.save() },
    MenuEntry("Refresh") { vm.refreshDesktop() },
    MenuEntry("New folder") { vm.createFolder(vm.drive.desktop, "New folder") },
    MenuEntry("New text document") { vm.createTextFile(vm.drive.desktop, "New Text Document.txt") },
    MenuEntry(if (vm.showDesktopIcons) "Hide desktop icons" else "Show desktop icons") {
        vm.showDesktopIcons = !vm.showDesktopIcons
        vm.save()
    },
    MenuEntry("Next desktop background") {
        vm.setWallpaper((vm.wallpaperId + 1) % WinCatalog.wallpapers.size)
    },
    MenuEntry("Personalize") { vm.openSettings(Pages.BACKGROUND) },
    MenuEntry("Display settings") { vm.openSettings(Pages.DISPLAY) },
)

@Composable
private fun DesktopIcons(vm: ShellViewModel, modifier: Modifier) {
    val cell = when (vm.iconScale) {
        0 -> 84.dp
        2 -> 116.dp
        else -> 100.dp
    }
    BoxWithConstraints(modifier) {
        val columns = max(1, (maxWidth / cell).toInt())
        val rows = max(1, (maxHeight / (cell + 8.dp)).toInt())
        vm.desktopItems.take(columns * rows).forEachIndexed { index, item ->
            val col = index / rows
            val row = index % rows
            Box(Modifier.offset(x = cell * col, y = (cell + 4.dp) * row).width(cell)) {
                IconCaption(
                    label = item.label,
                    selected = vm.selectedDesktop.contains(item.key),
                    onWallpaper = true,
                    onClick = {
                        vm.selectedDesktop = setOf(item.key)
                        vm.openDesk(item)
                    },
                    onLongClick = {
                        vm.selectedDesktop = setOf(item.key)
                        vm.contextMenu = PopupMenu(0f, 80f, iconMenu(vm, item))
                    },
                ) {
                    when (item.kind) {
                        DeskKind.RECYCLE -> Icon(
                            if (vm.recycleFull) Glyph.delete else Glyph.deleteEmpty,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                        DeskKind.SHORTCUT -> AppGlyph(item.app ?: WinAppId.EXPLORER, size = 40)
                        DeskKind.FOLDER -> Icon(Glyph.folder, null, tint = Color(0xFFFFD15C), modifier = Modifier.size(36.dp))
                        DeskKind.FILE -> Icon(Glyph.image, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
    }
}

private fun iconMenu(vm: ShellViewModel, item: DeskItem): List<MenuEntry> {
    val open = MenuEntry("Open") { vm.openDesk(item) }
    if (item.kind == DeskKind.RECYCLE) {
        return listOf(open, MenuEntry("Empty Recycle Bin", danger = true) { vm.emptyRecycle() })
    }
    val file = item.path?.let { File(it) }
    return listOf(
        open,
        MenuEntry("Pin to Start", enabled = item.app != null) {
            item.app?.let { vm.pinId(it.name) }
        },
        MenuEntry("Delete", danger = true, enabled = file != null) {
            file?.let { vm.deletePaths(listOf(it.path)) }
        },
    )
}

@Composable
private fun StickiesLayer(vm: ShellViewModel, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        vm.stickies.forEach { note ->
            val x = maxWidth * note.x
            val y = maxHeight * note.y
            Column(
                Modifier
                    .offset(x, y)
                    .width(180.dp)
                    .shadowish()
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(note.color))
                    .pointerInput(note.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val parentW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                            val parentH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                            vm.updateSticky(
                                note.id,
                                x = (note.x + drag.x / parentW).coerceIn(0f, 0.75f),
                                y = (note.y + drag.y / parentH).coerceIn(0f, 0.75f),
                            )
                        }
                    }
                    .padding(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("×", modifier = Modifier.clickable { vm.deleteSticky(note.id) }, fontSize = 16.sp)
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = note.text,
                    onValueChange = { vm.updateSticky(note.id, text = it) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = Color(0xFF1A1A1A)),
                    modifier = Modifier.height(90.dp).fillMaxWidth(),
                )
            }
        }
    }
}

private fun Modifier.shadowish(): Modifier = this.border(1.dp, Color(0x22000000))

@Composable
private fun WindowLayer(vm: ShellViewModel, modifier: Modifier) {
    val open = vm.windows.filter { it.desktopId == vm.currentDesktop && !it.minimized }.sortedBy { it.z }
    BoxWithConstraints(modifier) {
        open.forEach { win ->
            val bounds = when (win.snap) {
                Snap.MAX -> WindowBounds(0f, 0f, 1f, 1f)
                Snap.LEFT -> WindowBounds(0f, 0f, 0.5f, 1f)
                Snap.RIGHT -> WindowBounds(0.5f, 0f, 0.5f, 1f)
                Snap.TOP_LEFT -> WindowBounds(0f, 0f, 0.5f, 0.5f)
                Snap.TOP_RIGHT -> WindowBounds(0.5f, 0f, 0.5f, 0.5f)
                Snap.BOTTOM_LEFT -> WindowBounds(0f, 0.5f, 0.5f, 0.5f)
                Snap.BOTTOM_RIGHT -> WindowBounds(0.5f, 0.5f, 0.5f, 0.5f)
                Snap.FLOAT -> win.bounds
            }
            val density = LocalDensity.current
            WindowFrame(
                vm = vm,
                win = win,
                modifier = Modifier
                    .offset(maxWidth * bounds.x, maxHeight * bounds.y)
                    .size(maxWidth * bounds.w, maxHeight * bounds.h),
                parentWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f),
                parentHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f),
            )
        }
    }
}

@Composable
private fun WindowFrame(
    vm: ShellViewModel,
    win: AppWindow,
    modifier: Modifier,
    parentWidthPx: Float,
    parentHeightPx: Float,
) {
    val palette = LocalPalette.current
    var snapMenu by remember(win.id) { mutableStateOf(false) }
    val shape = if (win.snap == Snap.MAX) RoundedCornerShape(0.dp) else RoundedCornerShape(8.dp)
    Column(
        modifier
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.stroke, shape)
            .pointerInput(win.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    vm.focus(win.id)
                }
            },
    ) {
        Row(
            Modifier.fillMaxWidth().height(36.dp).background(palette.mica),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppGlyph(win.app, Modifier.padding(start = 10.dp), size = 18)
            Text(
                win.title,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .pointerInput(win.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            vm.dragBy(win.id, drag.x / parentWidthPx, drag.y / parentHeightPx)
                        }
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp,
                color = palette.text,
            )
            TitleButton(Glyph.minimize, palette) { vm.minimize(win.id) }
            TitleButton(if (win.snap == Snap.MAX) Glyph.maximize else Glyph.maximize, palette, onLong = { snapMenu = !snapMenu }) {
                vm.toggleMax(win.id)
            }
            TitleButton(Glyph.close, palette, danger = true) { vm.closeWindow(win.id) }
        }
        if (snapMenu) {
            Row(Modifier.background(palette.mica).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Snap.LEFT, Snap.RIGHT, Snap.TOP_LEFT, Snap.TOP_RIGHT, Snap.BOTTOM_LEFT, Snap.BOTTOM_RIGHT, Snap.MAX).forEach { snap ->
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .border(1.dp, palette.accent, RoundedCornerShape(4.dp))
                            .clickable { vm.applySnap(win.id, snap); snapMenu = false },
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AppHost(vm, win)
            if (win.snap == Snap.FLOAT) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .pointerInput(win.id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                vm.resizeBy(win.id, drag.x / parentWidthPx, drag.y / parentHeightPx)
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun TitleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: WinPalette,
    danger: Boolean = false,
    onLong: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    PressBox(onClick = onClick, onLongClick = onLong, modifier = Modifier.width(46.dp).fillMaxHeight()) {
        Box(Modifier.matchParentSize().background(if (danger) Color.Transparent else Color.Transparent), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (danger) palette.text else palette.text, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun Taskbar(vm: ShellViewModel, now: Long, modifier: Modifier) {
    val palette = LocalPalette.current
    if (vm.taskbarAutoHide && !vm.taskbarRevealed && !vm.anyPanel()) {
        Box(modifier.clickable { vm.revealTaskbar() }.background(palette.accent.copy(alpha = 0.35f)))
        return
    }
    val bg = if (vm.transparency) palette.mica else palette.card
    Row(
        modifier.background(bg).border(width = 1.dp, color = palette.stroke),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!vm.taskbarCentered) Spacer(Modifier.width(4.dp))
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (vm.taskbarCentered) Arrangement.Center else Arrangement.Start,
        ) {
            TaskButton(vm.startOpen, { vm.toggleStart() }, { vm.toggleWinX() }) {
                WinMark(Modifier.size(16.dp), palette.accent)
            }
            if (vm.showSearchButton) {
                TaskButton(vm.searchOpen, { vm.toggleSearch() }) {
                    Icon(Glyph.search, null, tint = palette.text, modifier = Modifier.size(18.dp))
                }
            }
            if (vm.showTaskViewButton) {
                TaskButton(vm.taskViewOpen, { vm.toggleTaskView() }) {
                    Icon(Glyph.grid, null, tint = palette.text, modifier = Modifier.size(18.dp))
                }
            }
            if (vm.showWidgetsButton) {
                TaskButton(vm.widgetsOpen, { vm.toggleWidgets() }) {
                    Icon(Glyph.widgets, null, tint = palette.text, modifier = Modifier.size(18.dp))
                }
            }
            val pinnedApps = vm.pinned.mapNotNull { id ->
                if (id.startsWith("pkg:")) null else runCatching { WinAppId.valueOf(id) }.getOrNull()
            }
            pinnedApps.forEach { app ->
                val selected = vm.windows.any { it.app == app && it.desktopId == vm.currentDesktop && !it.minimized }
                TaskButton(selected, { vm.onTaskbarApp(app) }, { vm.previewKey = app.name }) {
                    AppGlyph(app, size = 22)
                }
            }
            vm.pinned.filter { it.startsWith("pkg:") }.forEach { id ->
                val pkg = id.removePrefix("pkg:")
                val app = vm.installed.find { it.packageName == pkg }
                TaskButton(false, { vm.openAndroid(pkg) }, { vm.unpin(id) }) {
                    if (app?.icon != null) BitmapGlyph(app.icon, size = 22) else Icon(Glyph.apps, null, modifier = Modifier.size(18.dp))
                }
            }
            vm.windows.filter { it.desktopId == vm.currentDesktop && it.app !in pinnedApps }.map { it.app }.distinct().forEach { app ->
                val selected = vm.windows.any { it.app == app && !it.minimized && it.desktopId == vm.currentDesktop }
                TaskButton(selected, { vm.onTaskbarApp(app) }) { AppGlyph(app, size = 22) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrayIcon(if (vm.wifiConnected) Glyph.wifi else Glyph.wifiOff, palette) { vm.toggleAction() }
            if (vm.bluetoothOn) TrayIcon(Glyph.bluetooth, palette) { vm.openSettings(Pages.BLUETOOTH) }
            TrayIcon(if (vm.batteryCharging) Glyph.batteryCharge else Glyph.battery, palette) { vm.toggleAction() }
            Column(
                Modifier.clickable { vm.toggleAction() }.padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(formatClock(now, vm.hour24), color = palette.text, fontSize = 12.sp)
                Text(formatDateLong(now).substringAfter(", ").take(18), color = palette.text, fontSize = 11.sp)
            }
            Box(Modifier.width(6.dp).fillMaxHeight().clickable { vm.showDesktop() }.background(palette.stroke))
        }
    }
}

@Composable
private fun TrayIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, palette: WinPalette, onClick: () -> Unit) {
    Box(Modifier.size(32.dp).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = palette.text, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun StartMenu(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(
        modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth(0.96f)
            .height(560.dp)
            .flyout(palette, vm.transparency),
    ) {
        OutlinedTextField(
            value = vm.searchQuery,
            onValueChange = { vm.searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            placeholder = { Text("Search for apps, settings, and documents") },
            singleLine = true,
            leadingIcon = { Icon(Glyph.search, null) },
        )
        if (vm.searchQuery.isNotBlank()) {
            SearchResults(vm, vm.search(vm.searchQuery), Modifier.weight(1f).padding(horizontal = 12.dp))
        } else if (vm.startAllApps) {
            AllAppsList(vm, Modifier.weight(1f))
        } else {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                FlyoutLabel("Pinned")
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.startAllApps = true }) { Text("All apps") }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(92.dp),
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                contentPadding = PaddingValues(8.dp),
            ) {
                items(vm.pinned, key = { it }) { id ->
                    if (id.startsWith("pkg:")) {
                        val app = vm.installed.find { it.packageName == id.removePrefix("pkg:") }
                        IconCaption(app?.label ?: id, onClick = { vm.openPin(id) }, onLongClick = { vm.unpin(id) }) {
                            if (app?.icon != null) BitmapGlyph(app.icon, size = 36) else AppGlyph(WinAppId.STORE, size = 36)
                        }
                    } else {
                        val app = runCatching { WinAppId.valueOf(id) }.getOrNull() ?: return@items
                        IconCaption(WinCatalog.label(app), onClick = { vm.openPin(id) }, onLongClick = { vm.unpin(id) }) {
                            AppGlyph(app, size = 36)
                        }
                    }
                }
            }
            if (vm.showRecommended && vm.recent.isNotEmpty()) {
                FlyoutLabel("Recommended", Modifier.padding(horizontal = 20.dp))
                vm.recent.take(4).forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.activate(SearchHit(item.title, item.subtitle, item.kind, item.key)) }.padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Glyph.folder, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(item.title, color = palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.subtitle, color = palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        Hairline()
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).clickable { vm.userMenu = !vm.userMenu }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Glyph.account, null, tint = palette.text, modifier = Modifier.size(22.dp))
                Text(vm.userName, modifier = Modifier.padding(start = 8.dp), color = palette.text)
            }
            if (vm.userMenu) {
                Column(Modifier.padding(end = 8.dp)) {
                    TextButton(onClick = { vm.openSettings(Pages.ACCOUNTS) }) { Text("Account settings") }
                    TextButton(onClick = { vm.lock() }) { Text("Lock") }
                    TextButton(onClick = { vm.signOut() }) { Text("Sign out") }
                }
            }
            Box(Modifier.padding(end = 12.dp)) {
                PressBox(onClick = { vm.powerMenu = !vm.powerMenu }, modifier = Modifier.size(40.dp)) {
                    Icon(Glyph.power, null, tint = palette.text, modifier = Modifier.align(Alignment.Center).size(18.dp))
                }
                if (vm.powerMenu) {
                    Column(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(y = (-44).dp)
                            .width(180.dp)
                            .flyout(palette, vm.transparency),
                    ) {
                        TextButton(onClick = { vm.lock() }, modifier = Modifier.fillMaxWidth()) { Text("Sleep") }
                        TextButton(onClick = { vm.shutdown() }, modifier = Modifier.fillMaxWidth()) { Text("Shut down") }
                        TextButton(onClick = { vm.restart() }, modifier = Modifier.fillMaxWidth()) { Text("Restart") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllAppsList(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
        TextButton(onClick = { vm.startAllApps = false }) { Text("Back") }
        val rows = buildList {
            WinCatalog.apps.forEach { add(it.label to it.app.name) }
            vm.installed.forEach { add(it.label to "pkg:${it.packageName}") }
        }.sortedBy { it.first.lowercase() }
        var letter = ""
        rows.forEach { (label, id) ->
            val next = label.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
            if (next != letter) {
                letter = next
                Text(letter, color = palette.textSecondary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp, top = 8.dp))
            }
            Row(
                Modifier.fillMaxWidth().clickable { vm.openPin(id) }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (id.startsWith("pkg:")) {
                    val icon = vm.installed.find { it.packageName == id.removePrefix("pkg:") }?.icon
                    if (icon != null) BitmapGlyph(icon, size = 24) else AppGlyph(WinAppId.STORE, size = 24)
                } else {
                    AppGlyph(WinAppId.valueOf(id), size = 24)
                }
                Text(label, modifier = Modifier.padding(start = 12.dp), color = palette.text)
            }
        }
    }
}

@Composable
private fun SearchPanel(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(
        modifier.widthIn(max = 680.dp).fillMaxWidth(0.96f).height(520.dp).flyout(palette, vm.transparency).padding(12.dp),
    ) {
        OutlinedTextField(
            value = vm.searchQuery,
            onValueChange = { vm.searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Type here to search") },
            singleLine = true,
            leadingIcon = { Icon(Glyph.search, null) },
        )
        SearchResults(vm, vm.search(vm.searchQuery), Modifier.weight(1f).padding(top = 8.dp))
    }
}

@Composable
private fun SearchResults(vm: ShellViewModel, hits: List<SearchHit>, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(modifier.verticalScroll(rememberScrollState())) {
        if (hits.isEmpty()) Text("Start typing to search apps, settings, and files.", color = palette.textSecondary, modifier = Modifier.padding(12.dp))
        hits.forEach { hit ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { vm.activate(hit) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val icon = when (hit.kind) {
                    HitKind.APP -> glyphFor(runCatching { WinAppId.valueOf(hit.key) }.getOrDefault(WinAppId.STORE))
                    HitKind.SETTING -> Glyph.settings
                    HitKind.FILE -> Glyph.folder
                    HitKind.WEB -> Glyph.publicIcon
                    HitKind.ANDROID -> Glyph.apps
                }
                Icon(icon, null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Column(Modifier.padding(start = 10.dp)) {
                    Text(hit.title, color = palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(hit.subtitle, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun WidgetsBoard(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    var todoText by remember { mutableStateOf("") }
    Column(
        modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.86f)
            .flyout(palette, vm.transparency)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Widgets", fontSize = 22.sp, color = palette.text)
        WidgetCard {
            val weather = vm.weather
            Text(weather?.place ?: "Weather", fontWeight = FontWeight.SemiBold, color = palette.text)
            if (weather != null) {
                Text("${weather.tempC.roundToInt()}°", fontSize = 42.sp, color = palette.text)
                Text("${weatherText(weather.code)}  ·  wind ${weather.wind.roundToInt()} km/h", color = palette.textSecondary)
                weather.daily.take(4).forEach { day ->
                    Text("${day.date.takeLast(5)}   ${day.max.roundToInt()}° / ${day.min.roundToInt()}°  ${weatherText(day.code)}", color = palette.text, fontSize = 13.sp)
                }
            } else {
                Text(vm.weatherError ?: "Loading forecast…", color = palette.textSecondary)
            }
            TextButton(onClick = { vm.refreshWeather() }) { Text("Refresh") }
        }
        WidgetCard {
            Text("To Do", fontWeight = FontWeight.SemiBold, color = palette.text)
            vm.todos.take(6).forEach { item ->
                Row(Modifier.fillMaxWidth().clickable { vm.toggleTodo(item.id) }.padding(vertical = 4.dp)) {
                    Text(if (item.done) "☑" else "☐", color = palette.accent)
                    Text(item.text, modifier = Modifier.padding(start = 8.dp), color = if (item.done) palette.textSecondary else palette.text)
                }
            }
            OutlinedTextField(todoText, { todoText = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Add a task") }, singleLine = true)
            TextButton(onClick = { vm.addTodo(todoText); todoText = "" }) { Text("Add") }
        }
        WidgetCard {
            Text("Calendar", fontWeight = FontWeight.SemiBold, color = palette.text)
            val upcoming = vm.events.sortedBy { it.day }.take(4)
            if (upcoming.isEmpty()) Text("No events yet.", color = palette.textSecondary)
            upcoming.forEach { Text("${it.day} ${it.time}  ${it.title}", color = palette.text, fontSize = 13.sp) }
            TextButton(onClick = { vm.openApp(WinAppId.CALENDAR) }) { Text("Open Calendar") }
        }
        WidgetCard {
            Text("Tips", fontWeight = FontWeight.SemiBold, color = palette.text)
            Text("Right-click the desktop for a new folder. Long-press Start for the power user menu.", color = palette.textSecondary, fontSize = 13.sp)
        }
    }
}

@Composable
private fun WidgetCard(content: @Composable () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.card).border(1.dp, palette.stroke, RoundedCornerShape(8.dp)).padding(12.dp),
        content = { content() },
    )
}

@Composable
private fun ActionCenter(vm: ShellViewModel, now: Long, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(
        modifier.width(340.dp).height(560.dp).flyout(palette, vm.transparency).padding(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTile("Wi-Fi", vm.wifiEnabled, Glyph.wifi) { vm.openSettings(Pages.NETWORK) }
            QuickTile("Bluetooth", vm.bluetoothOn, Glyph.bluetooth) { vm.openSettings(Pages.BLUETOOTH) }
            QuickTile("Airplane", false, Glyph.airplane) { vm.openSettings(Pages.NETWORK) }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTile("Battery saver", vm.focusAssist, Glyph.battery) { vm.focusAssist = !vm.focusAssist; vm.save() }
            QuickTile("Night light", vm.nightLight > 0.05f, Glyph.night) {
                vm.nightLight = if (vm.nightLight > 0.05f) 0f else 0.45f
                vm.save()
            }
            QuickTile("Focus", vm.focusAssist, Glyph.focus) { vm.focusAssist = !vm.focusAssist; vm.save() }
        }
        Text("Brightness", color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        Slider(
            value = if (vm.brightness < 0f) 0.7f else vm.brightness,
            onValueChange = { vm.brightness = it; vm.save() },
        )
        Text("Notifications", color = palette.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (vm.notices.isEmpty()) Text("No new notifications", color = palette.textSecondary, modifier = Modifier.padding(vertical = 12.dp))
            vm.notices.take(8).forEach { notice ->
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(notice.title, color = palette.text, fontWeight = FontWeight.Medium)
                    Text(notice.body, color = palette.textSecondary, fontSize = 12.sp)
                }
            }
        }
        Text(formatDateLong(now), color = palette.text, modifier = Modifier.padding(top = 6.dp))
        Row {
            TextButton(onClick = { vm.clearNotices() }) { Text("Clear all") }
            TextButton(onClick = { vm.openSettings(Pages.NOTIFICATIONS) }) { Text("Manage") }
        }
    }
}

@Composable
private fun QuickTile(label: String, on: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .width(100.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (on) palette.accent else palette.hover)
            .clickable { onClick() }
            .padding(10.dp),
    ) {
        Icon(icon, null, tint = if (on) Color.White else palette.text, modifier = Modifier.size(18.dp))
        Text(label, color = if (on) Color.White else palette.text, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun TaskViewOverlay(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(modifier.background(Color.Black.copy(alpha = 0.45f)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            vm.desktops.forEach { desk ->
                TextButton(onClick = { vm.switchDesktop(desk.id) }) {
                    Text(desk.name, color = if (desk.id == vm.currentDesktop) palette.accent else Color.White)
                }
            }
            TextButton(onClick = { vm.newDesktop() }) { Text("New desktop", color = Color.White) }
            Spacer(Modifier.weight(1f))
            if (vm.desktops.size > 1) TextButton(onClick = { vm.closeDesktop(vm.currentDesktop) }) { Text("Close desktop", color = Color.White) }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            vm.windows.filter { it.desktopId == vm.currentDesktop }.forEach { win ->
                Column(
                    Modifier
                        .width(220.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .clickable { vm.focus(win.id); vm.taskViewOpen = false }
                        .padding(12.dp),
                ) {
                    AppGlyph(win.app, size = 28)
                    Text(win.title, color = palette.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                    Text(if (win.minimized) "Minimized" else "Open", color = palette.textSecondary, fontSize = 12.sp)
                    TextButton(onClick = { vm.closeWindow(win.id) }) { Text("Close") }
                }
            }
            if (vm.windows.none { it.desktopId == vm.currentDesktop }) {
                Text("No open windows on this desktop.", color = Color.White, modifier = Modifier.padding(top = 24.dp))
            }
        }
    }
}

@Composable
private fun WinXMenu(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    val items = listOf(
        "Apps and Features" to { vm.openSettings(Pages.APPS) },
        "Power Options" to { vm.openSettings(Pages.POWER) },
        "Event Viewer" to { vm.openApp(WinAppId.EVENT_VIEWER) },
        "System" to { vm.openSettings(Pages.ABOUT) },
        "Device Manager" to { vm.openApp(WinAppId.DEVICE_MANAGER) },
        "Network Connections" to { vm.openSettings(Pages.NETWORK) },
        "Disk Management" to { vm.openSettings(Pages.STORAGE) },
        "Terminal" to { vm.openApp(WinAppId.TERMINAL) },
        "Task Manager" to { vm.openApp(WinAppId.TASK_MANAGER) },
        "Settings" to { vm.openApp(WinAppId.SETTINGS) },
        "File Explorer" to { vm.openApp(WinAppId.EXPLORER) },
        "Search" to { vm.toggleSearch() },
        "Run" to { vm.runOpen = true; vm.winXOpen = false },
        "Desktop" to { vm.showDesktop() },
    )
    Column(modifier.width(260.dp).flyout(palette, vm.transparency).verticalScroll(rememberScrollState())) {
        items.forEach { (label, action) ->
            Text(
                label,
                modifier = Modifier.fillMaxWidth().clickable { action() }.padding(horizontal = 14.dp, vertical = 9.dp),
                color = palette.text,
                fontSize = 13.sp,
            )
        }
        Hairline()
        Text("Shut down or sign out", color = palette.textSecondary, modifier = Modifier.padding(14.dp), fontSize = 12.sp)
        listOf("Sign out" to { vm.signOut() }, "Lock" to { vm.lock() }, "Shut down" to { vm.shutdown() }, "Restart" to { vm.restart() }).forEach { (label, action) ->
            Text(label, modifier = Modifier.fillMaxWidth().clickable { action() }.padding(horizontal = 22.dp, vertical = 8.dp), color = palette.text)
        }
    }
}

@Composable
private fun PreviewPopup(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    val app = runCatching { WinAppId.valueOf(vm.previewKey ?: "") }.getOrNull()
    Column(modifier.width(240.dp).flyout(palette, vm.transparency).padding(8.dp)) {
        vm.windows.filter { app != null && it.app == app }.forEach { win ->
            Row(
                Modifier.fillMaxWidth().clickable { vm.focus(win.id); vm.previewKey = null }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppGlyph(win.app, size = 20)
                Text(win.title, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1, color = palette.text)
                Text("×", modifier = Modifier.clickable { vm.closeWindow(win.id) }, color = palette.text)
            }
        }
        TextButton(onClick = { vm.previewKey = null }) { Text("Close") }
    }
}

@Composable
private fun VolumeFlyout(vm: ShellViewModel, modifier: Modifier) {
    val palette = LocalPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val audio = remember { context.getSystemService(android.media.AudioManager::class.java) }
    val max = audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    var level by remember(vm.volumeTick) { mutableIntStateOf(audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)) }
    Column(modifier.width(220.dp).flyout(palette, vm.transparency).padding(12.dp)) {
        Text("Volume", color = palette.text, fontSize = 12.sp)
        Slider(
            value = level / max.toFloat(),
            onValueChange = {
                level = (it * max).roundToInt()
                audio.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, level, 0)
            },
        )
    }
}

@Composable
private fun RunDialog(vm: ShellViewModel) {
    val palette = LocalPalette.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
        Column(Modifier.width(420.dp).flyout(palette, false).padding(16.dp)) {
            Text("Run", fontWeight = FontWeight.SemiBold, color = palette.text)
            Text("Type the name of a program, folder, or web page.", color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
            OutlinedTextField(vm.runText, { vm.runText = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("notepad") })
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { vm.runOpen = false }) { Text("Cancel") }
                TextButton(onClick = { vm.runCommand(vm.runText) }) { Text("OK") }
            }
        }
    }
}

@Composable
private fun MenuPopup(menu: PopupMenu, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } }) {
        val density = LocalDensity.current
        val maxX = with(density) { (maxWidth - 230.dp).toPx() }.coerceAtLeast(0f)
        val maxY = with(density) { (maxHeight - 280.dp).toPx() }.coerceAtLeast(0f)
        Column(
            Modifier
                .offset { IntOffset(menu.x.coerceIn(0f, maxX).roundToInt(), menu.y.coerceIn(0f, maxY).roundToInt()) }
                .width(220.dp)
                .flyout(palette, true),
        ) {
            menu.entries.forEach { entry ->
                Text(
                    entry.label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = entry.enabled) {
                            entry.onClick?.invoke()
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = when {
                        !entry.enabled -> palette.textSecondary
                        entry.danger -> palette.danger
                        else -> palette.text
                    },
                    fontSize = 13.sp,
                )
            }
        }
    }
}

