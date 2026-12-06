package app.cove.home.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** What an [ItemEntity] is. */
object ItemType {
    const val APP = 0
    const val FOLDER = 1
    const val WIDGET = 2
    const val APPS_BUTTON = 3
}

/** Where an [ItemEntity] lives. */
object Container {
    /** A home-screen page; [ItemEntity.parentId] is the page id. */
    const val DESKTOP = 0
    /** The favourites row; [ItemEntity.x] is the slot. */
    const val HOTSEAT = 1
    /** Inside a folder; [ItemEntity.parentId] is the folder's id, [ItemEntity.rank] the order. */
    const val FOLDER = 2
    /** The Apps screen (folders and custom order); [ItemEntity.rank] is the slot. */
    const val DRAWER = 3
}

@Entity(tableName = "items", indices = [Index("container", "parentId")])
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: Int,
    val container: Int,
    val parentId: Long = 0,
    val x: Int = 0,
    val y: Int = 0,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val rank: Int = 0,
    /** Flattened ComponentName of an app, or the provider of a widget. */
    val component: String? = null,
    val userSerial: Long = 0,
    val appWidgetId: Int = -1,
    /** Folder name. */
    val title: String? = null,
    /** Folder colour (ARGB), null for the default. */
    val color: Int? = null,
    val opacity: Float = 1f,
)

@Entity(tableName = "pages")
data class PageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rank: Int,
)

/** Per-app label and label colour chosen by the user (H13). Applies on Home and Apps screens. */
@Entity(tableName = "app_overrides")
data class AppOverride(
    @PrimaryKey val key: String,
    val label: String?,
    val labelColor: Int?,
)

fun appKey(component: String, userSerial: Long) = "$component#$userSerial"

val ItemEntity.appKey: String? get() = if (type == ItemType.APP) component?.let { appKey(it, userSerial) } else null
