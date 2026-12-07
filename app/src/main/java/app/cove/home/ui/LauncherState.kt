package app.cove.home.ui

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import app.cove.home.data.AppInfo
import app.cove.home.data.db.ItemEntity

/** Which surface an action or selection belongs to. */
enum class Surface { HOME, APPS }

/** The home screen's state machine: Normal, Edit (page overview) and Select. */
sealed interface HomeMode {
    data object Normal : HomeMode
    data object Edit : HomeMode
    data class Select(val surface: Surface) : HomeMode
}

/** What a long-press menu (quick options) is about. */
sealed interface PopupTarget {
    /** An item on the home screen, in favourites or in a home folder. */
    data class Item(val item: ItemEntity) : PopupTarget
    /** An app on the Apps screen; [item] is its drawer item (custom order or inside a drawer folder). */
    data class DrawerApp(val app: AppInfo, val item: ItemEntity?) : PopupTarget
    data class DrawerFolder(val folder: ItemEntity) : PopupTarget
    data class SearchResult(val app: AppInfo) : PopupTarget
}

data class PopupState(val target: PopupTarget, val anchor: Rect)

enum class QuickAction {
    SELECT, ADD_TO_HOME, SET_FAVOURITE, APP_INFO, UNINSTALL, REMOVE, EDIT_NAME, LOCATE,
    FOLDER_NAME, FOLDER_COLOR, DELETE_FOLDER, WIDGET_SETTINGS,
}

enum class SelectAction { ADD_TO_HOME, CREATE_FOLDER, MOVE_TO_FOLDER, DELETE_FOLDER, REMOVE, UNINSTALL }

sealed interface DialogState {
    data class EditLabel(val app: AppInfo) : DialogState
    data class EditFolderName(val folderId: Long, val current: String) : DialogState
    data class FolderColor(val folderId: Long) : DialogState
    data class DeleteFolder(val folderId: Long, val text: String) : DialogState
    /** Folders picked in select mode on the Apps screen. */
    data class DeleteFolders(val folderIds: List<Long>) : DialogState
    /** Apps picked in select mode on the Apps screen, waiting for a folder to move into. */
    data class MoveToFolder(val appKeys: List<String>) : DialogState
    data class DeletePage(val pageId: Long) : DialogState
    data class CleanUp(val surface: Surface) : DialogState
    data class FolderApps(val folderId: Long) : DialogState
}

/** Ask the UI to scroll a pager (for the Apps screen: to an entry index). [seq] makes repeated requests distinct. */
data class PageRequest(val index: Int, val animate: Boolean, val seq: Long = System.nanoTime())

/** Compose state of the launcher window. Lives in the ViewModel so it survives rotation. */
@Stable
class LauncherUi {
    var mode by mutableStateOf<HomeMode>(HomeMode.Normal)
    var drawerOpen by mutableStateOf(false)
    var drawerProgress by mutableFloatStateOf(0f)
    /** Open the Apps screen with the keyboard up (H22). */
    var searchFocus by mutableStateOf(false)
    var query by mutableStateOf("")
    var openFolderId by mutableStateOf<Long?>(null)
    /** D2: where the open folder's tile is, in root coordinates, for it to grow from and shrink into. */
    var folderOrigin by mutableStateOf<Rect?>(null)
    var popup by mutableStateOf<PopupState?>(null)
    var dialog by mutableStateOf<DialogState?>(null)
    var selection by mutableStateOf<Set<String>>(emptySet())
    var resizeItemId by mutableStateOf<Long?>(null)
    var widgetPicker by mutableStateOf(false)
    /** A10: the app key or "item:<id>" to pulse. */
    var locateKey by mutableStateOf<String?>(null)
    var announcement by mutableStateOf("")
    var homePageRequest by mutableStateOf<PageRequest?>(null)
    var drawerPageRequest by mutableStateOf<PageRequest?>(null)
    var currentHomePage by mutableIntStateOf(0)
    var currentDrawerPage by mutableIntStateOf(0)
    /** Apps screen tab: 0 personal, 1 work (A7). */
    var drawerTab by mutableIntStateOf(0)
    var folderPage by mutableIntStateOf(0)
}

// ---- drag and drop (H6, A6) ----

sealed interface DragPayload {
    data class Home(val item: ItemEntity) : DragPayload
    /** From the Apps screen. [app] is null for a drawer folder. */
    data class Drawer(val app: AppInfo?, val item: ItemEntity?) : DragPayload
}

enum class DragSource { WORKSPACE, HOTSEAT, FOLDER, DRAWER }

enum class DropTargetKind { APP_INFO, REMOVE, UNINSTALL }

sealed interface DropHover {
    data object None : DropHover
    data object NoSpace : DropHover
    data class Target(val kind: DropTargetKind) : DropHover
    data class Cell(val pageIndex: Int, val x: Int, val y: Int, val spanX: Int, val spanY: Int, val mergeWith: ItemEntity?) : DropHover
    data class Hotseat(val index: Int, val mergeWith: ItemEntity?) : DropHover
    data class FolderSlot(val folderId: Long, val index: Int) : DropHover
    data class DrawerSlot(val slot: Int, val mergeWith: DrawerEntry?) : DropHover
    /** Over the "drag here for Home screen" strip of the Apps screen. */
    data object AddToHome : DropHover
}

@Stable
class DragSession(
    val payload: DragPayload,
    val source: DragSource,
    val icon: ImageBitmap?,
    val label: String,
    /** Size of the dragged picture in px. */
    val visualSize: Size,
    /** Pointer position minus the picture's top-left. */
    val touchOffset: Offset,
    val start: Offset,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val widgetInfo: AppWidgetProviderInfo? = null,
) {
    var pos by mutableStateOf(start)
    var started by mutableStateOf(false)
    var dropped by mutableStateOf(false)
    var hover by mutableStateOf<DropHover>(DropHover.None)

    val homeItem: ItemEntity? get() = (payload as? DragPayload.Home)?.item
    val draggedId: Long? get() = when (payload) {
        is DragPayload.Home -> payload.item.id
        is DragPayload.Drawer -> payload.item?.id
    }
    val isAppLike: Boolean get() = when (payload) {
        is DragPayload.Home -> payload.item.type == app.cove.home.data.db.ItemType.APP
        is DragPayload.Drawer -> payload.app != null
    }
}

/** Where things are on screen (root px), written by layout callbacks and read while dragging. */
class DropZones {
    val pageGrids = HashMap<Int, Rect>()
    var hotseat: Rect = Rect.Zero
    var folderPanel: Rect? = null
    /** Folder and Apps screen grids per pager page. */
    val folderGrids = HashMap<Int, Rect>()
    val drawerGrids = HashMap<Int, Rect>()
    /** Rows of the Apps screen grid, and the visible part of it. */
    var drawerRows = 0
    var drawerViewport: Rect? = null
    var addToHome: Rect? = null
    val targets = HashMap<DropTargetKind, Rect>()
}

class DragController {
    var session by mutableStateOf<DragSession?>(null)
    /** M1: refs ("app:…", "item:…") of what was just dropped or resized; it lands without moving or fading. */
    var landed by mutableStateOf<Set<String>>(emptySet())
    val zones = DropZones()
}

// ---- Apps screen model ----

sealed interface DrawerEntry {
    val ref: String
    val label: String

    data class App(val app: AppInfo, val item: ItemEntity?, override val label: String) : DrawerEntry {
        override val ref: String get() = "app:${app.key}"
    }

    data class Folder(val folder: ItemEntity, val apps: List<AppInfo>) : DrawerEntry {
        override val ref: String get() = "item:${folder.id}"
        override val label: String get() = folder.title ?: Strings.FOLDER
    }
}
