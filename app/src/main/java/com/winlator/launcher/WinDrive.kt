package com.winlator.launcher

import android.content.Context
import org.json.JSONObject
import java.io.File

class WinDrive(context: Context) {
    val root: File = File(context.getExternalFilesDir(null), "SystemDrive").apply { mkdirs() }
    val desktop: File = File(root, "Users/User/Desktop").apply { mkdirs() }
    val documents: File = File(root, "Users/User/Documents").apply { mkdirs() }
    val downloads: File = File(root, "Users/User/Downloads").apply { mkdirs() }
    val pictures: File = File(root, "Users/User/Pictures").apply { mkdirs() }
    val music: File = File(root, "Users/User/Music").apply { mkdirs() }
    val videos: File = File(root, "Users/User/Videos").apply { mkdirs() }
    val recycle: File = File(root, "\$Recycle.Bin").apply { mkdirs() }
    private val metaFile: File = File(recycle, "meta.json")

    fun display(file: File): String {
        val rel = file.canonicalFile.relativeToOrNull(root.canonicalFile)?.path ?: file.name
        return "C:\\" + rel.replace("/", "\\")
    }

    fun isInside(file: File): Boolean {
        val rootPath = root.canonicalFile.path
        val path = file.canonicalFile.path
        return path == rootPath || path.startsWith(rootPath + File.separator)
    }

    fun seed() {
        File(documents, "Notes").mkdirs()
        File(music, "Recordings").mkdirs()
        val marker = File(root, ".initialized")
        if (marker.exists()) return
        File(desktop, "Welcome.txt").writeText(
            """
            Welcome to Winlator
            ===================

            This desktop is a Windows 11-style launcher for Android.
            It is not Windows, and it is not affiliated with Microsoft.

            Try these:
            - Open Start from the taskbar
            - Browse Local Disk (C:) in File Explorer
            - Pin Android apps from Start > All apps
            - Change the wallpaper in Settings > Personalization

            Your files, PIN, and settings stay on this device.
            """.trimIndent(),
        )
        File(desktop, "Edge.lnk").writeText(shortcutText(WinAppId.EDGE, "home"))
        File(desktop, "File Explorer.lnk").writeText(shortcutText(WinAppId.EXPLORER, desktop.path))
        marker.writeText("1")
    }

    fun readMeta(): JSONObject {
        if (!metaFile.exists()) return JSONObject()
        return try {
            JSONObject(metaFile.readText())
        } catch (_: Exception) {
            JSONObject()
        }
    }

    fun writeMeta(obj: JSONObject) {
        metaFile.writeText(obj.toString())
    }

    fun recycle(file: File): Boolean {
        if (!file.exists() || !isInside(file) || file.canonicalFile.path.startsWith(recycle.canonicalFile.path)) {
            return false
        }
        val stored = "${System.currentTimeMillis()}_${file.name}"
        val dest = File(recycle, stored)
        val ok = file.renameTo(dest) || file.copyRecursively(dest, overwrite = true).also { if (it) file.deleteRecursively() }
        if (!ok) return false
        val meta = readMeta()
        meta.put(stored, file.canonicalFile.path)
        writeMeta(meta)
        return true
    }

    fun restore(stored: File): Boolean {
        val meta = readMeta()
        val original = meta.optString(stored.name, "")
        if (original.isBlank()) return false
        val dest = File(original)
        dest.parentFile?.mkdirs()
        val target = if (dest.exists()) File(dest.parentFile, "Restored ${dest.name}") else dest
        val ok = stored.renameTo(target)
        if (ok) {
            meta.remove(stored.name)
            writeMeta(meta)
        }
        return ok
    }

    fun emptyRecycle() {
        recycle.listFiles()?.forEach { if (it.name != "meta.json") it.deleteRecursively() }
        writeMeta(JSONObject())
    }

    fun uniqueName(dir: File, name: String): File {
        if (!File(dir, name).exists()) return File(dir, name)
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 2
        while (File(dir, "$base ($i)$ext").exists()) i++
        return File(dir, "$base ($i)$ext")
    }
}

fun shortcutText(app: WinAppId, args: String = ""): String {
    return "WinlatorShortcut\napp=${app.name}\nargs=$args\n"
}

fun parseShortcut(file: File): Pair<WinAppId, String>? {
    if (!file.isFile) return null
    val text = try {
        file.readText()
    } catch (_: Exception) {
        return null
    }
    if (!text.startsWith("WinlatorShortcut")) return null
    val map = text.lineSequence().mapNotNull {
        val i = it.indexOf('=')
        if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
    }.toMap()
    val app = map["app"]?.let { runCatching { WinAppId.valueOf(it) }.getOrNull() } ?: return null
    return app to (map["args"] ?: "")
}
