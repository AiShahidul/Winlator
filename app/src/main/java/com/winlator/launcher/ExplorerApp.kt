package com.winlator.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun ExplorerApp(vm: ShellViewModel, win: AppWindow) {
    val palette = LocalPalette.current
    val args = win.args.ifBlank { vm.drive.desktop.path }
    var selected by remember(win.id) { mutableStateOf(setOf<String>()) }
    var prompt by remember { mutableStateOf<String?>(null) }
    var promptValue by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<File?>(null) }

    fun go(path: String, title: String) {
        selected = emptySet()
        vm.updateWindow(win.id) { it.copy(args = path, title = title) }
    }

    val crumbs = when (args) {
        "quick" -> "Quick access"
        "pc" -> "This PC"
        else -> vm.drive.display(File(args))
    }

    Column(Modifier.fillMaxSize().padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = {
                when (args) {
                    "quick" -> go("pc", "This PC")
                    "pc" -> Unit
                    else -> {
                        val file = File(args)
                        if (file.canonicalPath == vm.drive.root.canonicalPath) go("pc", "This PC")
                        else go(file.parent ?: vm.drive.root.path, File(file.parent ?: vm.drive.root.path).name)
                    }
                }
            }) { Text("Up") }
            Text(crumbs, color = palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), fontSize = 13.sp)
            TextButton(onClick = { vm.refreshDesktop() }) { Text("Refresh") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton(onClick = { prompt = "folder"; promptValue = "New folder" }) { Text("New folder") }
            TextButton(onClick = { prompt = "file"; promptValue = "New Text Document.txt" }) { Text("New file") }
            TextButton(enabled = selected.isNotEmpty(), onClick = { vm.fileClip = FileClip(selected.toList(), false) }) { Text("Copy") }
            TextButton(enabled = selected.isNotEmpty(), onClick = { vm.fileClip = FileClip(selected.toList(), true) }) { Text("Cut") }
            TextButton(enabled = vm.fileClip != null && args != "quick" && args != "pc", onClick = {
                vm.pasteInto(File(args))
            }) { Text("Paste") }
            TextButton(enabled = selected.size == 1 && args != "quick" && args != "pc", onClick = {
                renameTarget = File(selected.first())
                promptValue = renameTarget?.name ?: ""
                prompt = "rename"
            }) { Text("Rename") }
            TextButton(enabled = selected.isNotEmpty(), onClick = {
                vm.deletePaths(selected.toList())
                selected = emptySet()
            }) { Text("Delete") }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            when (args) {
                "quick" -> {
                    quickPlaces(vm).forEach { (label, path) ->
                        ExplorerRow(label, "Folder", selected.contains(path), onClick = {
                            selected = setOf(path)
                            go(path, label)
                        })
                    }
                }
                "pc" -> {
                    ExplorerRow("Local Disk (C:)", "Drive", false, onClick = { go(vm.drive.root.path, "Local Disk (C:)") })
                    ExplorerRow("Quick access", "Places", false, onClick = { go("quick", "Quick access") })
                    ExplorerRow("Recycle Bin", if (vm.recycleFull) "Contains items" else "Empty", false, onClick = {
                        go(vm.drive.recycle.path, "Recycle Bin")
                    })
                }
                else -> {
                    val dir = File(args)
                    if (!dir.isDirectory) {
                        Text("This folder is not available.", color = palette.textSecondary, modifier = Modifier.padding(12.dp))
                    } else {
                        val inRecycle = dir.canonicalPath.startsWith(vm.drive.recycle.canonicalPath)
                        val files = dir.listFiles().orEmpty().filter { it.name != "meta.json" && !it.name.startsWith(".") }
                            .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                        if (files.isEmpty()) Text("This folder is empty.", color = palette.textSecondary, modifier = Modifier.padding(12.dp))
                        files.forEach { file ->
                            val meta = if (file.isDirectory) "Folder" else formatBytes(file.length())
                            ExplorerRow(file.name, meta, selected.contains(file.path), onClick = {
                                selected = setOf(file.path)
                            }, onOpen = {
                                if (file.isDirectory) go(file.path, file.name) else vm.openFile(file)
                            })
                            if (inRecycle && file.isFile) {
                                TextButton(onClick = { vm.restoreFile(file) }) { Text("Restore ${file.name.substringAfter('_', file.name)}") }
                            }
                        }
                    }
                }
            }
        }
        val count = if (args == "quick" || args == "pc") "" else "${File(args).listFiles()?.count { !it.name.startsWith(".") && it.name != "meta.json" } ?: 0} items"
        Text(count, color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(4.dp))
    }

    if (prompt != null) {
        AlertDialog(
            onDismissRequest = { prompt = null },
            title = {
                Text(
                    when (prompt) {
                        "folder" -> "New folder"
                        "file" -> "New text document"
                        else -> "Rename"
                    },
                )
            },
            text = { OutlinedTextField(promptValue, { promptValue = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val parent = if (args == "quick" || args == "pc") vm.drive.desktop else File(args)
                    when (prompt) {
                        "folder" -> vm.createFolder(parent, promptValue)
                        "file" -> vm.createTextFile(parent, promptValue)
                        "rename" -> renameTarget?.let { vm.renameFile(it, promptValue) }
                    }
                    prompt = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { prompt = null }) { Text("Cancel") } },
        )
    }
}

private fun quickPlaces(vm: ShellViewModel) = listOf(
    "Desktop" to vm.drive.desktop.path,
    "Downloads" to vm.drive.downloads.path,
    "Documents" to vm.drive.documents.path,
    "Pictures" to vm.drive.pictures.path,
    "Music" to vm.drive.music.path,
    "Videos" to vm.drive.videos.path,
)

@Composable
private fun ExplorerRow(
    title: String,
    meta: String,
    selected: Boolean,
    onClick: () -> Unit,
    onOpen: () -> Unit = onClick,
) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .then(if (selected) Modifier else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (title.endsWith(".lnk")) "↗" else if (meta == "Folder" || meta == "Drive" || meta == "Places") "▣" else "▤", color = palette.accent)
        Column(Modifier.weight(1f).padding(start = 10.dp).clickable { onOpen() }) {
            Text(title.removeSuffix(".lnk"), color = if (selected) palette.accent else palette.text, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, color = palette.textSecondary, fontSize = 12.sp)
        }
    }
}
