package app.cove.home.ui.drawer

import app.cove.home.data.AppInfo
import app.cove.home.data.db.AppOverride
import app.cove.home.data.db.ItemType
import app.cove.home.data.db.appKey
import app.cove.home.data.layout.Layout
import app.cove.home.data.settings.DrawerSort
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.ui.DrawerEntry
import java.text.Collator
import java.text.Normalizer

/** Builds the Apps screen: a list of slots, with null for gaps in custom order (A3, A5). */
object DrawerModel {
    fun build(
        apps: Map<String, AppInfo>,
        layout: Layout,
        settings: LauncherSettings,
        overrides: Map<String, AppOverride>,
    ): List<DrawerEntry?> {
        val collator = Collator.getInstance()
        fun label(a: AppInfo) = overrides[a.key]?.label ?: a.label
        val hidden = settings.hiddenApps
        val inFolders = layout.drawerFolderAppKeys
        val alphabetical = settings.drawerSort == DrawerSort.ALPHABETICAL
        val byName = labelOrder(settings.drawerCaseSensitive)

        val drawerItems = layout.drawer
        val folders = drawerItems.filter { it.type == ItemType.FOLDER }.map { f ->
            val kids = layout.children(f.id).mapNotNull { c -> c.component?.let { apps[appKey(it, c.userSerial)] } }
                .filter { it.key !in hidden }
            // In alphabetical order the apps inside each folder follow the same order.
            DrawerEntry.Folder(f, if (alphabetical) kids.sortedWith(compareBy(byName) { label(it) }) else kids)
        }.filter { it.apps.isNotEmpty() }
        val appItems = drawerItems.filter { it.type == ItemType.APP }
            .associateBy { appKey(it.component ?: "", it.userSerial) }
        // With a work profile, work apps get their own tab (A7).
        val hasWork = apps.values.any { it.isWork }
        val topApps = apps.values.filter { it.key !in hidden && it.key !in inFolders && !(hasWork && it.isWork) }
            .map { DrawerEntry.App(it, appItems[it.key], label(it)) }

        if (alphabetical) {
            val order = compareBy<DrawerEntry, String>(byName) { it.label }
            return if (settings.drawerFoldersFirst) folders.sortedWith(order) + topApps.sortedWith(order)
            else (folders + topApps).sortedWith(order)
        }
        val slots = HashMap<Int, DrawerEntry>()
        val unplaced = mutableListOf<DrawerEntry>()
        fun place(e: DrawerEntry, rank: Int?) {
            if (rank == null || rank < 0 || slots.containsKey(rank)) unplaced += e else slots[rank] = e
        }
        folders.sortedBy { it.folder.rank }.forEach { place(it, it.folder.rank) }
        topApps.sortedBy { it.item?.rank ?: Int.MAX_VALUE }.forEach { place(it, it.item?.rank) }
        var next = (slots.keys.maxOrNull() ?: -1) + 1
        unplaced.sortedWith { a, b -> collator.compare(a.label, b.label) }.forEach { slots[next++] = it }
        val size = (slots.keys.maxOrNull() ?: -1) + 1
        return List(size) { slots[it] }
    }

    /**
     * Name order for the Apps screen and its folders. Case-insensitive follows the language's
     * alphabet. Case-sensitive puts capitals first, as in A–Z then a–z, so "Zoom" comes before
     * "eBay"; letters of the same case still follow the language's alphabet.
     */
    fun labelOrder(caseSensitive: Boolean): Comparator<String> {
        val collator = Collator.getInstance().apply { strength = Collator.SECONDARY }
        if (!caseSensitive) return Comparator { a, b -> collator.compare(a, b) }
        return Comparator { a, b ->
            val n = minOf(a.length, b.length)
            for (i in 0 until n) {
                val x = a[i]
                val y = b[i]
                if (x == y) continue
                val ux = x.isUpperCase()
                val uy = y.isUpperCase()
                if (ux != uy && x.isLetter() && y.isLetter()) return@Comparator if (ux) -1 else 1
                val c = collator.compare(x.toString(), y.toString())
                if (c != 0) return@Comparator c
            }
            a.length - b.length
        }
    }

    fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

    /**
     * Search results (S1 basics): labels only, the label's start first, then any word's start,
     * then (from two letters on) anywhere in the label. Hidden apps are included (H14).
     */
    fun search(apps: Collection<AppInfo>, query: String, label: (AppInfo) -> String): List<AppInfo> {
        val q = normalize(query.trim())
        if (q.isEmpty()) return emptyList()
        val collator = Collator.getInstance()
        return apps.mapNotNull { a ->
            val l = normalize(label(a))
            when {
                l.startsWith(q) -> 0 to a
                l.split(' ', '-', '_', '.', '&', '(').any { it.startsWith(q) } -> 1 to a
                q.length >= 2 && l.contains(q) -> 2 to a
                else -> null
            }
        }.sortedWith(compareBy<Pair<Int, AppInfo>> { it.first }.thenComparator { x, y -> collator.compare(label(x.second), label(y.second)) })
            .map { it.second }
    }
}
