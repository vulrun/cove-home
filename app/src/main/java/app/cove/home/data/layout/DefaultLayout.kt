package app.cove.home.data.layout

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import android.os.Process
import app.cove.home.R
import app.cove.home.data.AppInfo
import app.cove.home.data.db.Container
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.db.ItemType
import org.xmlpull.v1.XmlPullParser

/**
 * Reads res/xml/default_layout.xml. Entries name generic intents, so the layout
 * works on any device; entries whose app is missing are skipped.
 */
object DefaultLayout {
    private class Entry(val attrs: Map<String, String>)
    private class FolderEntry(val attrs: Map<String, String>, val children: List<Entry>)

    suspend fun load(context: Context, editor: LayoutEditor, apps: Map<String, AppInfo>) {
        val (favorites, folders) = parse(context)
        val pm = context.packageManager
        val mine = apps.values.filter { it.user == Process.myUserHandle() }
        val pageIds = mutableMapOf<Int, Long>()
        suspend fun page(n: Int): Long {
            while (editor.pages().size <= n) editor.appendPage()
            return pageIds.getOrPut(n) { editor.pages()[n].id }
        }
        page(0)
        val placed = mutableSetOf<String>()

        fun resolve(e: Entry): AppInfo? {
            val pkg = e.attrs["package"] ?: run {
                val intent = when {
                    e.attrs["action"] != null -> Intent(e.attrs["action"])
                    e.attrs["category"] != null -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, e.attrs["category"])
                    else -> return null
                }
                resolvePackage(pm, intent)
            } ?: return null
            return mine.filter { it.packageName == pkg && it.key !in placed }.minByOrNull { it.label }
        }

        suspend fun position(attrs: Map<String, String>, sx: Int = 1, sy: Int = 1): Pair<Long, Cell> {
            val p = page(attrs["page"]?.toIntOrNull() ?: 0)
            var x = attrs["x"]?.toIntOrNull() ?: 0
            var y = attrs["y"]?.toIntOrNull() ?: 0
            if (x < 0) x += editor.grid.cols
            if (y < 0) y += editor.grid.rows
            val occ = editor.occupancy(p)
            return if (occ.isFree(x, y, sx, sy)) p to Cell(x, y) else editor.findSpot(sx, sy, p)
        }

        for (f in folders) {
            val kids = f.children.mapNotNull { c -> resolve(c)?.also { placed += it.key } }
            if (kids.size < 2) { kids.forEach { placed -= it.key }; continue }
            val (pid, c) = position(f.attrs)
            val title = f.attrs["title"]?.let { t -> resolveString(context, t) } ?: context.getString(R.string.folder_default)
            val folderId = editor.insert(
                ItemEntity(type = ItemType.FOLDER, container = Container.DESKTOP, parentId = pid, x = c.x, y = c.y, title = title)
            )
            kids.forEachIndexed { i, a ->
                editor.insert(editor.newApp(AppRef(a.component.flattenToShortString(), a.userSerial), Container.FOLDER, folderId, rank = i))
            }
        }
        for (e in favorites) {
            val a = resolve(e) ?: continue
            placed += a.key
            val ref = AppRef(a.component.flattenToShortString(), a.userSerial)
            if (e.attrs["container"] == "hotseat") {
                val x = e.attrs["x"]?.toIntOrNull() ?: 0
                if (x < editor.grid.cols) editor.insert(editor.newApp(ref, Container.HOTSEAT, x = x))
            } else {
                val (pid, c) = position(e.attrs)
                editor.insert(editor.newApp(ref, Container.DESKTOP, pid, c.x, c.y))
            }
        }
    }

    /** Compiled XML stores "@string/x" as "@<resource id>". */
    fun resolveString(context: Context, value: String): String {
        if (!value.startsWith("@")) return value
        val ref = value.substring(1)
        val id = ref.toIntOrNull() ?: 0
        return if (id != 0) runCatching { context.getString(id) }.getOrDefault(value) else value
    }

    private fun resolvePackage(pm: PackageManager, intent: Intent): String? {
        val ri = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = ri?.activityInfo?.packageName
        // "android" is the chooser: no default yet, so take the first candidate.
        if (pkg != null && pkg != "android") return pkg
        return pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .firstOrNull { it.activityInfo.packageName != "android" }?.activityInfo?.packageName
    }

    private fun parse(context: Context): Pair<List<Entry>, List<FolderEntry>> {
        val favorites = mutableListOf<Entry>()
        val folders = mutableListOf<FolderEntry>()
        val p: XmlResourceParser = context.resources.getXml(R.xml.default_layout)
        var folderAttrs: Map<String, String>? = null
        var folderKids = mutableListOf<Entry>()
        p.use {
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG) {
                    val attrs = (0 until p.attributeCount).associate { i ->
                        // A compiled "@string/x" is a resource id: read the text now, while the id is current.
                        val res = p.getAttributeResourceValue(i, 0)
                        val text = if (res != 0) runCatching { context.getString(res) }.getOrNull() else null
                        p.getAttributeName(i) to (text ?: p.getAttributeValue(i))
                    }
                    when (p.name) {
                        "folder" -> { folderAttrs = attrs; folderKids = mutableListOf() }
                        "favorite" -> if (folderAttrs != null) folderKids += Entry(attrs) else favorites += Entry(attrs)
                    }
                } else if (ev == XmlPullParser.END_TAG && p.name == "folder") {
                    folders += FolderEntry(folderAttrs!!, folderKids)
                    folderAttrs = null
                }
                ev = p.next()
            }
        }
        return favorites to folders
    }
}
