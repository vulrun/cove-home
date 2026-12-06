package app.cove.home.data.layout

import app.cove.home.data.db.AppOverride
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.db.ItemType
import app.cove.home.data.db.PageEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * B1: manual export and import of the layout as JSON (through the Storage Access Framework).
 * Widgets are listed in the export but not restored: their ids belong to this device's widget host.
 */
object LayoutBackup {
    private const val VERSION = 1

    fun export(layout: Layout, overrides: List<AppOverride>): String {
        val root = JSONObject()
        root.put("format", "cove-home-layout")
        root.put("version", VERSION)
        root.put("pages", JSONArray().apply { layout.pages.forEach { put(JSONObject().put("id", it.id).put("rank", it.rank)) } })
        root.put("items", JSONArray().apply {
            layout.items.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id); put("type", i.type); put("container", i.container); put("parentId", i.parentId)
                    put("x", i.x); put("y", i.y); put("spanX", i.spanX); put("spanY", i.spanY); put("rank", i.rank)
                    i.component?.let { put("component", it) }
                    put("userSerial", i.userSerial)
                    i.title?.let { put("title", it) }
                    i.color?.let { put("color", it) }
                    put("opacity", i.opacity.toDouble())
                })
            }
        })
        root.put("overrides", JSONArray().apply {
            overrides.forEach { o ->
                put(JSONObject().put("key", o.key).apply {
                    o.label?.let { put("label", it) }
                    o.labelColor?.let { put("labelColor", it) }
                })
            }
        })
        return root.toString(2)
    }

    class Imported(val pages: List<PageEntity>, val items: List<ItemEntity>, val overrides: List<AppOverride>, val skippedWidgets: Int)

    fun parse(json: String): Imported {
        val root = JSONObject(json)
        require(root.optString("format") == "cove-home-layout") { "Not a Cove Home layout file" }
        val pagesJ = root.getJSONArray("pages")
        val pages = (0 until pagesJ.length()).map { pagesJ.getJSONObject(it) }
            .map { PageEntity(id = it.getLong("id"), rank = it.getInt("rank")) }
        val itemsJ = root.getJSONArray("items")
        var skipped = 0
        val all = (0 until itemsJ.length()).map { itemsJ.getJSONObject(it) }.map { o ->
            ItemEntity(
                id = o.getLong("id"), type = o.getInt("type"), container = o.getInt("container"), parentId = o.getLong("parentId"),
                x = o.getInt("x"), y = o.getInt("y"), spanX = o.getInt("spanX"), spanY = o.getInt("spanY"), rank = o.getInt("rank"),
                component = if (o.has("component")) o.getString("component") else null,
                userSerial = o.optLong("userSerial"),
                title = if (o.has("title")) o.getString("title") else null,
                color = if (o.has("color")) o.getInt("color") else null,
                opacity = o.optDouble("opacity", 1.0).toFloat(),
            )
        }
        val items = all.filter { if (it.type == ItemType.WIDGET) { skipped++; false } else true }
        val ovJ = root.optJSONArray("overrides") ?: JSONArray()
        val overrides = (0 until ovJ.length()).map { ovJ.getJSONObject(it) }.map {
            AppOverride(it.getString("key"), if (it.has("label")) it.getString("label") else null, if (it.has("labelColor")) it.getInt("labelColor") else null)
        }
        return Imported(pages, items, overrides, skipped)
    }
}
