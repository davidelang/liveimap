package org.dlang.liveimap.ui.toolbar

import org.dlang.liveimap.settings.Settings
import org.dlang.liveimap.settings.percentDecode
import org.dlang.liveimap.settings.percentEncode

/** Blank text and a blank icon are the default face and are not stored. "text" is a text button. */
data class ButtonFace(val text: String = "", val icon: String = "") {
    fun isBlank(): Boolean = text.isEmpty() && icon.isEmpty()
}

const val TEXT_ONLY_ICON = "text"

val toolbarIconOrder: List<String> = listOf(
    "refresh",
    "search",
    "filter",
    "email",
    "drafts",
    "flag",
    "drive_file_move",
    "delete",
    "unfold_less",
    "save",
    "restart_alt",
    "reply",
    "reply_all",
    "forward",
    "move",
    "spam",
    "redo",
    "code",
    "send",
    "sort",
    "image",
    "arrow_back",
    "more",
)

val toolbarIconTokens: Set<String> = toolbarIconOrder.toSet()

fun ButtonFace.canonical(): ButtonFace {
    val icon = if (icon.isEmpty() || icon == TEXT_ONLY_ICON || icon in toolbarIconTokens) icon else ""
    val next = ButtonFace(text, icon)
    return if (next.isBlank()) ButtonFace() else next
}

internal fun encodeFaces(faces: Map<out Enum<*>, ButtonFace>): String =
    faces.entries
        .map { (action, face) -> action to face.canonical() }
        .filter { !it.second.isBlank() }
        .joinToString(";") { (action, face) ->
            "${action.name},${percentEncode(face.icon)},${percentEncode(face.text)}"
        }

internal fun <A : Enum<A>> decodeFaces(text: String, values: List<A>): Map<A, ButtonFace> {
    if (text.isEmpty()) return emptyMap()
    val out = linkedMapOf<A, ButtonFace>()
    for (part in text.split(';')) {
        val bits = part.split(',')
        if (bits.size != 3) continue
        val action = values.firstOrNull { it.name == bits[0] } ?: continue
        val face = try {
            ButtonFace(icon = percentDecode(bits[1]), text = percentDecode(bits[2])).canonical()
        } catch (_: Exception) {
            continue
        }
        if (!face.isBlank()) out[action] = face
    }
    return out
}

internal fun <A> mergeStoredBar(
    toolbar: List<A>,
    overflow: List<A>,
    hidden: List<A>,
    defaultToolbar: List<A>,
    defaultOverflow: List<A>,
    defaultHidden: List<A>,
): Triple<List<A>, List<A>, List<A>> {
    if (toolbar.isEmpty() && overflow.isEmpty() && hidden.isEmpty()) {
        return Triple(defaultToolbar, defaultOverflow, defaultHidden)
    }
    val seen = HashSet<A>()
    val nextToolbar = toolbar.filter { seen.add(it) }.toMutableList()
    val nextOverflow = overflow.filter { seen.add(it) }.toMutableList()
    val nextHidden = hidden.filter { seen.add(it) }.toMutableList()
    val order = defaultToolbar + defaultOverflow + defaultHidden
    val indexOf = HashMap<A, Int>(order.size)
    order.forEachIndexed { index, action -> indexOf[action] = index }
    val sectionOf = HashMap<A, BarSection>(order.size)
    for (action in defaultToolbar) sectionOf[action] = BarSection.Toolbar
    for (action in defaultOverflow) sectionOf[action] = BarSection.Overflow
    for (action in defaultHidden) sectionOf[action] = BarSection.Hidden
    for (action in order) {
        if (!seen.add(action)) continue
        val list = when (sectionOf[action]) {
            BarSection.Toolbar -> nextToolbar
            BarSection.Hidden -> nextHidden
            else -> nextOverflow
        }
        val place = indexOf[action] ?: list.size
        var at = list.size
        for (index in list.indices) {
            val other = indexOf[list[index]]
            if (other != null && other > place) {
                at = index
                break
            }
        }
        list.add(at, action)
    }
    return Triple(nextToolbar, nextOverflow, nextHidden)
}

enum class IndexBarAction {
    Newest,
    Oldest,
    Arrival,
    Date,
    From,
    Subject,
    To,
    Cc,
    Size,
    Thread,
    OrderedSubject,
    OpenAt,
    Expunge,
    SelectAll,
    FolderInfo,
    Jump,
    NextUnread,
    MarkAllRead,
    Refresh,
    Search,
    Filter,
}

enum class BarSection {
    Toolbar,
    Overflow,
    Hidden,
}

private sealed interface DragLine<A> {
    class Header<A>(val section: BarSection) : DragLine<A>
    class Item<A>(val action: A) : DragLine<A>
}

fun <A> dragActions(
    toolbar: List<A>,
    overflow: List<A>,
    hidden: List<A>,
    from: Int,
    to: Int,
): Triple<List<A>, List<A>, List<A>> {
    val lines = ArrayList<DragLine<A>>(toolbar.size + overflow.size + hidden.size + 3)
    lines.add(DragLine.Header(BarSection.Toolbar))
    for (action in toolbar) lines.add(DragLine.Item(action))
    lines.add(DragLine.Header(BarSection.Overflow))
    for (action in overflow) lines.add(DragLine.Item(action))
    lines.add(DragLine.Header(BarSection.Hidden))
    for (action in hidden) lines.add(DragLine.Item(action))
    if (from !in lines.indices || to !in lines.indices || from == to || lines[from] is DragLine.Header<*>) {
        return Triple(toolbar, overflow, hidden)
    }
    val moved = lines.toMutableList()
    val item = moved.removeAt(from)
    moved.add(to.coerceIn(1, moved.size), item)
    val nextToolbar = ArrayList<A>()
    val nextOverflow = ArrayList<A>()
    val nextHidden = ArrayList<A>()
    var section = BarSection.Toolbar
    for (line in moved) {
        when (line) {
            is DragLine.Header -> section = line.section
            is DragLine.Item -> when (section) {
                BarSection.Toolbar -> nextToolbar.add(line.action)
                BarSection.Overflow -> nextOverflow.add(line.action)
                BarSection.Hidden -> nextHidden.add(line.action)
            }
        }
    }
    return Triple(nextToolbar, nextOverflow, nextHidden)
}

fun <A> dragLanding(
    toolbar: List<A>,
    overflow: List<A>,
    hidden: List<A>,
    from: Int,
    to: Int,
): Pair<A, BarSection>? {
    val (nextToolbar, nextOverflow, nextHidden) = dragActions(toolbar, overflow, hidden, from, to)
    if (nextToolbar == toolbar && nextOverflow == overflow && nextHidden == hidden) return null
    val lines = ArrayList<DragLine<A>>(toolbar.size + overflow.size + hidden.size + 3)
    lines.add(DragLine.Header(BarSection.Toolbar))
    for (action in toolbar) lines.add(DragLine.Item(action))
    lines.add(DragLine.Header(BarSection.Overflow))
    for (action in overflow) lines.add(DragLine.Item(action))
    lines.add(DragLine.Header(BarSection.Hidden))
    for (action in hidden) lines.add(DragLine.Item(action))
    val moved = when (val line = lines.getOrNull(from)) {
        is DragLine.Item -> line.action
        else -> return null
    }
    val section = when {
        moved in nextToolbar -> BarSection.Toolbar
        moved in nextOverflow -> BarSection.Overflow
        moved in nextHidden -> BarSection.Hidden
        else -> return null
    }
    return moved to section
}

private fun <A> moveSection(
    toolbar: List<A>,
    overflow: List<A>,
    hidden: List<A>,
    action: A,
    section: BarSection,
): Triple<List<A>, List<A>, List<A>>? {
    val current = when {
        action in toolbar -> BarSection.Toolbar
        action in overflow -> BarSection.Overflow
        action in hidden -> BarSection.Hidden
        else -> return null
    }
    if (current == section) return Triple(toolbar, overflow, hidden)
    val nextToolbar = toolbar.filterNot { it == action }
    val nextOverflow = overflow.filterNot { it == action }
    val nextHidden = hidden.filterNot { it == action }
    return when (section) {
        BarSection.Toolbar -> Triple(nextToolbar + action, nextOverflow, nextHidden)
        BarSection.Overflow -> Triple(nextToolbar, nextOverflow + action, nextHidden)
        BarSection.Hidden -> Triple(nextToolbar, nextOverflow, nextHidden + action)
    }
}

private fun <A> moveByDelta(
    toolbar: List<A>,
    overflow: List<A>,
    hidden: List<A>,
    action: A,
    delta: Int,
): Triple<List<A>, List<A>, List<A>>? {
    if (delta != -1 && delta != 1) return Triple(toolbar, overflow, hidden)
    val section = when {
        action in toolbar -> BarSection.Toolbar
        action in overflow -> BarSection.Overflow
        action in hidden -> BarSection.Hidden
        else -> return null
    }
    val list = when (section) {
        BarSection.Toolbar -> toolbar
        BarSection.Overflow -> overflow
        BarSection.Hidden -> hidden
    }
    val index = list.indexOf(action)
    if (index < 0) return null
    val target = index + delta
    if (target !in list.indices) return Triple(toolbar, overflow, hidden)
    val next = list.toMutableList()
    next.removeAt(index)
    next.add(target, action)
    return when (section) {
        BarSection.Toolbar -> Triple(next, overflow, hidden)
        BarSection.Overflow -> Triple(toolbar, next, hidden)
        BarSection.Hidden -> Triple(toolbar, overflow, next)
    }
}

private fun <A, L> applyMove(
    layout: L,
    toolbar: List<A>,
    overflow: List<A>,
    hidden: List<A>,
    moved: Triple<List<A>, List<A>, List<A>>?,
    build: (List<A>, List<A>, List<A>) -> L,
): L {
    if (moved == null) return layout
    if (moved.first === toolbar && moved.second === overflow && moved.third === hidden) return layout
    return build(moved.first, moved.second, moved.third)
}

data class IndexBarLayout(
    val toolbar: List<IndexBarAction>,
    val overflow: List<IndexBarAction>,
    val hidden: List<IndexBarAction>,
    val rows: Int = 2,
    val faces: Map<IndexBarAction, ButtonFace> = emptyMap(),
)

sealed interface IndexMenuEntry {
    data object Divider : IndexMenuEntry
    data class Action(val action: IndexBarAction) : IndexMenuEntry
    data object Customize : IndexMenuEntry
}

fun defaultIndexBar(): IndexBarLayout = IndexBarLayout(
    toolbar = listOf(IndexBarAction.Search),
    overflow = listOf(
        IndexBarAction.Newest,
        IndexBarAction.Oldest,
        IndexBarAction.Arrival,
        IndexBarAction.Date,
        IndexBarAction.From,
        IndexBarAction.Subject,
        IndexBarAction.To,
        IndexBarAction.Cc,
        IndexBarAction.Size,
        IndexBarAction.Thread,
        IndexBarAction.OrderedSubject,
        IndexBarAction.OpenAt,
        IndexBarAction.Expunge,
        IndexBarAction.SelectAll,
        IndexBarAction.FolderInfo,
        IndexBarAction.Jump,
        IndexBarAction.NextUnread,
        IndexBarAction.MarkAllRead,
        IndexBarAction.Refresh,
        IndexBarAction.Filter,
    ),
    hidden = emptyList(),
)

fun resetIndexBar(): IndexBarLayout = defaultIndexBar()

fun moveIndexAction(layout: IndexBarLayout, action: IndexBarAction, section: BarSection): IndexBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveSection(layout.toolbar, layout.overflow, layout.hidden, action, section)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun moveIndexActionBy(layout: IndexBarLayout, action: IndexBarAction, delta: Int): IndexBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveByDelta(layout.toolbar, layout.overflow, layout.hidden, action, delta)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun dragIndexLayout(layout: IndexBarLayout, from: Int, to: Int): IndexBarLayout {
    val (toolbar, overflow, hidden) = dragActions(layout.toolbar, layout.overflow, layout.hidden, from, to)
    return layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
}

fun indexFace(layout: IndexBarLayout, action: IndexBarAction, face: ButtonFace): IndexBarLayout {
    val next = face.canonical()
    val faces = if (next.isBlank()) layout.faces - action else layout.faces + (action to next)
    return layout.copy(faces = faces)
}

fun indexMenuTail(layout: IndexBarLayout): List<IndexMenuEntry> {
    val items = ArrayList<IndexMenuEntry>()
    for (action in layout.overflow) items.add(IndexMenuEntry.Action(action))
    items.add(IndexMenuEntry.Divider)
    items.add(IndexMenuEntry.Customize)
    return items
}

fun encodeIndexBar(layout: IndexBarLayout): String {
    val body = "T:${layout.toolbar.joinToString(",") { it.name }}" +
        "|O:${layout.overflow.joinToString(",") { it.name }}" +
        "|H:${layout.hidden.joinToString(",") { it.name }}"
    val faces = encodeFaces(layout.faces)
    return if (faces.isEmpty()) body else "$body|F:$faces"
}

fun parseIndexBar(value: String): IndexBarLayout {
    val faceAt = value.indexOf("|F:")
    val body = if (faceAt < 0) value else value.substring(0, faceAt)
    val faceText = if (faceAt < 0) "" else value.substring(faceAt + 3)
    val match = indexBarShape.matchEntire(body) ?: throw IllegalArgumentException("bad indexBar")
    val toolbar = parseIndexNames(match.groupValues[1])
    val overflow = parseIndexNames(match.groupValues[2])
    val hidden = parseIndexNames(match.groupValues[3])
    val base = defaultIndexBar()
    val (t, o, h) = mergeStoredBar(toolbar, overflow, hidden, base.toolbar, base.overflow, base.hidden)
    return IndexBarLayout(t, o, h, faces = decodeFaces(faceText, IndexBarAction.entries))
}

private val indexBarShape = Regex(
    "^T:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|O:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|H:([A-Za-z]+(?:,[A-Za-z]+)*)?$",
)

private fun parseIndexNames(text: String): List<IndexBarAction> {
    if (text.isEmpty()) return emptyList()
    return text.split(',').mapNotNull { name ->
        IndexBarAction.entries.firstOrNull { it.name == name } // F69: an unknown (newer) action is dropped
    }
}

enum class SelectionBarAction {
    SelectAll,
    MarkDeleted,
    MoveToTrash,
    DeletePermanently,
    MarkAnswered,
    MarkUnanswered,
    Undelete,
    Bounce,
    ForwardStyle,
    ClearSelection,
    Seen,
    Flag,
    Move,
    Delete,
}

data class SelectionBarLayout(
    val toolbar: List<SelectionBarAction>,
    val overflow: List<SelectionBarAction>,
    val hidden: List<SelectionBarAction>,
    val rows: Int = 2,
    val faces: Map<SelectionBarAction, ButtonFace> = emptyMap(),
)

sealed interface SelectionMenuEntry {
    data object Divider : SelectionMenuEntry
    data class Action(val action: SelectionBarAction) : SelectionMenuEntry
    data object Customize : SelectionMenuEntry
}

fun defaultSelectionBar(): SelectionBarLayout = SelectionBarLayout(
    toolbar = listOf(SelectionBarAction.Delete),
    overflow = listOf(
        SelectionBarAction.SelectAll,
        SelectionBarAction.MarkDeleted,
        SelectionBarAction.MoveToTrash,
        SelectionBarAction.DeletePermanently,
        SelectionBarAction.MarkAnswered,
        SelectionBarAction.MarkUnanswered,
        SelectionBarAction.Undelete,
        SelectionBarAction.Bounce,
        SelectionBarAction.ForwardStyle,
        SelectionBarAction.ClearSelection,
        SelectionBarAction.Seen,
        SelectionBarAction.Flag,
        SelectionBarAction.Move,
    ),
    hidden = emptyList(),
)

fun resetSelectionBar(): SelectionBarLayout = defaultSelectionBar()

fun moveSelectionAction(
    layout: SelectionBarLayout,
    action: SelectionBarAction,
    section: BarSection,
): SelectionBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveSection(layout.toolbar, layout.overflow, layout.hidden, action, section)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun moveSelectionActionBy(layout: SelectionBarLayout, action: SelectionBarAction, delta: Int): SelectionBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveByDelta(layout.toolbar, layout.overflow, layout.hidden, action, delta)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun dragSelectionLayout(layout: SelectionBarLayout, from: Int, to: Int): SelectionBarLayout {
    val (toolbar, overflow, hidden) = dragActions(layout.toolbar, layout.overflow, layout.hidden, from, to)
    return layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
}

fun selectionFace(layout: SelectionBarLayout, action: SelectionBarAction, face: ButtonFace): SelectionBarLayout {
    val next = face.canonical()
    val faces = if (next.isBlank()) layout.faces - action else layout.faces + (action to next)
    return layout.copy(faces = faces)
}

fun selectionMenuTail(layout: SelectionBarLayout): List<SelectionMenuEntry> {
    val items = ArrayList<SelectionMenuEntry>()
    for (action in layout.overflow) items.add(SelectionMenuEntry.Action(action))
    items.add(SelectionMenuEntry.Divider)
    items.add(SelectionMenuEntry.Customize)
    return items
}

fun encodeSelectionBar(layout: SelectionBarLayout): String {
    val body = "T:${layout.toolbar.joinToString(",") { it.name }}" +
        "|O:${layout.overflow.joinToString(",") { it.name }}" +
        "|H:${layout.hidden.joinToString(",") { it.name }}"
    val faces = encodeFaces(layout.faces)
    return if (faces.isEmpty()) body else "$body|F:$faces"
}

fun parseSelectionBar(value: String): SelectionBarLayout {
    val faceAt = value.indexOf("|F:")
    val body = if (faceAt < 0) value else value.substring(0, faceAt)
    val faceText = if (faceAt < 0) "" else value.substring(faceAt + 3)
    val match = selectionBarShape.matchEntire(body) ?: throw IllegalArgumentException("bad selectionBar")
    val toolbar = parseSelectionNames(match.groupValues[1])
    val overflow = parseSelectionNames(match.groupValues[2])
    val hidden = parseSelectionNames(match.groupValues[3])
    val base = defaultSelectionBar()
    val (t, o, h) = mergeStoredBar(toolbar, overflow, hidden, base.toolbar, base.overflow, base.hidden)
    return SelectionBarLayout(t, o, h, faces = decodeFaces(faceText, SelectionBarAction.entries))
}

private val selectionBarShape = Regex(
    "^T:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|O:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|H:([A-Za-z]+(?:,[A-Za-z]+)*)?$",
)

private fun parseSelectionNames(text: String): List<SelectionBarAction> {
    if (text.isEmpty()) return emptyList()
    return text.split(',').mapNotNull { name ->
        SelectionBarAction.entries.firstOrNull { it.name == name } // F69: an unknown (newer) action is dropped
    }
}

enum class FolderBarAction {
    Refresh,
    CollapseAll,
    SaveDefault,
    ResetDefault,
    Unsent,
}

data class FolderBarLayout(
    val toolbar: List<FolderBarAction>,
    val overflow: List<FolderBarAction>,
    val hidden: List<FolderBarAction>,
    val rows: Int = 2,
    val faces: Map<FolderBarAction, ButtonFace> = emptyMap(),
)

sealed interface FolderMenuEntry {
    data class Action(val action: FolderBarAction) : FolderMenuEntry
    data object Divider : FolderMenuEntry
    data object Customize : FolderMenuEntry
}

fun defaultFolderBar(): FolderBarLayout = FolderBarLayout(
    toolbar = listOf(FolderBarAction.Refresh),
    overflow = listOf(
        FolderBarAction.CollapseAll,
        FolderBarAction.SaveDefault,
        FolderBarAction.ResetDefault,
        FolderBarAction.Unsent,
    ),
    hidden = emptyList(),
)

fun resetFolderBar(): FolderBarLayout = defaultFolderBar()

fun moveFolderAction(
    layout: FolderBarLayout,
    action: FolderBarAction,
    section: BarSection,
): FolderBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveSection(layout.toolbar, layout.overflow, layout.hidden, action, section)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun moveFolderActionBy(layout: FolderBarLayout, action: FolderBarAction, delta: Int): FolderBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveByDelta(layout.toolbar, layout.overflow, layout.hidden, action, delta)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun dragFolderLayout(layout: FolderBarLayout, from: Int, to: Int): FolderBarLayout {
    val (toolbar, overflow, hidden) = dragActions(layout.toolbar, layout.overflow, layout.hidden, from, to)
    return layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
}

fun folderFace(layout: FolderBarLayout, action: FolderBarAction, face: ButtonFace): FolderBarLayout {
    val next = face.canonical()
    val faces = if (next.isBlank()) layout.faces - action else layout.faces + (action to next)
    return layout.copy(faces = faces)
}

fun folderMenu(layout: FolderBarLayout, showUnsent: Boolean): List<FolderMenuEntry> {
    val items = ArrayList<FolderMenuEntry>()
    for (action in layout.overflow) {
        if (action == FolderBarAction.Unsent && !showUnsent) continue
        items.add(FolderMenuEntry.Action(action))
    }
    items.add(FolderMenuEntry.Divider)
    items.add(FolderMenuEntry.Customize)
    return items
}

fun encodeFolderBar(layout: FolderBarLayout): String {
    val body = "T:${layout.toolbar.joinToString(",") { it.name }}" +
        "|O:${layout.overflow.joinToString(",") { it.name }}" +
        "|H:${layout.hidden.joinToString(",") { it.name }}"
    val faces = encodeFaces(layout.faces)
    return if (faces.isEmpty()) body else "$body|F:$faces"
}

fun parseFolderBar(value: String): FolderBarLayout {
    val faceAt = value.indexOf("|F:")
    val body = if (faceAt < 0) value else value.substring(0, faceAt)
    val faceText = if (faceAt < 0) "" else value.substring(faceAt + 3)
    val match = folderBarShape.matchEntire(body) ?: throw IllegalArgumentException("bad folderBar")
    val toolbar = parseFolderNames(match.groupValues[1])
    val overflow = parseFolderNames(match.groupValues[2])
    val hidden = parseFolderNames(match.groupValues[3])
    val base = defaultFolderBar()
    val (t, o, h) = mergeStoredBar(toolbar, overflow, hidden, base.toolbar, base.overflow, base.hidden)
    return FolderBarLayout(t, o, h, faces = decodeFaces(faceText, FolderBarAction.entries))
}

private val folderBarShape = Regex(
    "^T:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|O:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|H:([A-Za-z]+(?:,[A-Za-z]+)*)?$",
)

private fun parseFolderNames(text: String): List<FolderBarAction> {
    if (text.isEmpty()) return emptyList()
    return text.split(',').mapNotNull { name ->
        FolderBarAction.entries.firstOrNull { it.name == name } // F69: an unknown (newer) action is dropped
    }
}

enum class ReaderToolbarAction {
    MarkDeleted,
    MoveToTrash,
    DeletePermanently,
    Refresh,
    Reply,
    ReplyAll,
    Forward,
    Delete,
    Move,
    Spam,
    Bounce,
    Headers,
    Save,
    TakeAddress,
    FilterLike,
    OriginalColors,
    SenderImages,
    ListImages,
    ForwardStyle,
    BodyHeaders,
    Raw,
}

data class ReaderToolbarLayout(
    val toolbar: List<ReaderToolbarAction>,
    val overflow: List<ReaderToolbarAction>,
    val hidden: List<ReaderToolbarAction>,
    val rows: Int = 2,
    val faces: Map<ReaderToolbarAction, ButtonFace> = emptyMap(),
)

fun defaultReaderToolbar(): ReaderToolbarLayout = ReaderToolbarLayout(
    toolbar = listOf(ReaderToolbarAction.Reply, ReaderToolbarAction.Delete),
    overflow = listOf(
        ReaderToolbarAction.MarkDeleted,
        ReaderToolbarAction.MoveToTrash,
        ReaderToolbarAction.DeletePermanently,
        ReaderToolbarAction.Refresh,
        ReaderToolbarAction.ReplyAll,
        ReaderToolbarAction.Forward,
        ReaderToolbarAction.Move,
        ReaderToolbarAction.Spam,
        ReaderToolbarAction.Bounce,
        ReaderToolbarAction.Headers,
        ReaderToolbarAction.Save,
        ReaderToolbarAction.TakeAddress,
        ReaderToolbarAction.FilterLike,
        ReaderToolbarAction.OriginalColors,
        ReaderToolbarAction.SenderImages,
        ReaderToolbarAction.ListImages,
        ReaderToolbarAction.ForwardStyle,
        ReaderToolbarAction.BodyHeaders,
        ReaderToolbarAction.Raw,
    ),
    hidden = emptyList(),
)

fun resetReaderToolbar(): ReaderToolbarLayout = defaultReaderToolbar()

fun effectiveReaderToolbar(settings: Settings): ReaderToolbarLayout = effectiveReaderToolbar()

fun visibleReaderActions(
    actions: List<ReaderToolbarAction>,
    spamMailbox: String,
): List<ReaderToolbarAction> =
    if (spamMailbox.isEmpty()) {
        actions.filter { it != ReaderToolbarAction.Spam }
    } else {
        actions
    }

fun moveReaderAction(
    layout: ReaderToolbarLayout,
    action: ReaderToolbarAction,
    section: BarSection,
): ReaderToolbarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveSection(layout.toolbar, layout.overflow, layout.hidden, action, section)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun moveReaderActionBy(
    layout: ReaderToolbarLayout,
    action: ReaderToolbarAction,
    delta: Int,
): ReaderToolbarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveByDelta(layout.toolbar, layout.overflow, layout.hidden, action, delta)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun dragReaderLayout(layout: ReaderToolbarLayout, from: Int, to: Int): ReaderToolbarLayout {
    val (toolbar, overflow, hidden) = dragActions(layout.toolbar, layout.overflow, layout.hidden, from, to)
    return layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
}

fun readerFace(layout: ReaderToolbarLayout, action: ReaderToolbarAction, face: ButtonFace): ReaderToolbarLayout {
    val next = face.canonical()
    val faces = if (next.isBlank()) layout.faces - action else layout.faces + (action to next)
    return layout.copy(faces = faces)
}

fun encodeReaderToolbar(layout: ReaderToolbarLayout): String {
    val body = "T:${layout.toolbar.joinToString(",") { it.name }}" +
        "|O:${layout.overflow.joinToString(",") { it.name }}" +
        "|H:${layout.hidden.joinToString(",") { it.name }}"
    val faces = encodeFaces(layout.faces)
    return if (faces.isEmpty()) body else "$body|F:$faces"
}

fun parseReaderToolbar(value: String): ReaderToolbarLayout {
    val faceAt = value.indexOf("|F:")
    val body = if (faceAt < 0) value else value.substring(0, faceAt)
    val faceText = if (faceAt < 0) "" else value.substring(faceAt + 3)
    val match = readerToolbarShape.matchEntire(body) ?: throw IllegalArgumentException("bad readerToolbar")
    val toolbar = parseReaderToolbarNames(match.groupValues[1])
    val overflow = parseReaderToolbarNames(match.groupValues[2])
    val hidden = parseReaderToolbarNames(match.groupValues[3])
    val base = defaultReaderToolbar()
    val (t, o, h) = mergeStoredBar(toolbar, overflow, hidden, base.toolbar, base.overflow, base.hidden)
    return ReaderToolbarLayout(t, o, h, faces = decodeFaces(faceText, ReaderToolbarAction.entries))
}

private val readerToolbarShape = Regex(
    "^T:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|O:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|H:([A-Za-z]+(?:,[A-Za-z]+)*)?$",
)

private fun parseReaderToolbarNames(text: String): List<ReaderToolbarAction> {
    if (text.isEmpty()) return emptyList()
    return text.split(',').mapNotNull { name ->
        ReaderToolbarAction.entries.firstOrNull { it.name == name } // F69: an unknown (newer) action is dropped
    }
}

enum class ComposeBarAction {
    Postpone,
}

data class ComposeBarLayout(
    val toolbar: List<ComposeBarAction>,
    val overflow: List<ComposeBarAction>,
    val hidden: List<ComposeBarAction>,
    val rows: Int = 2,
    val faces: Map<ComposeBarAction, ButtonFace> = emptyMap(),
)

sealed interface ComposeMenuEntry {
    data class Action(val action: ComposeBarAction) : ComposeMenuEntry
    data object Divider : ComposeMenuEntry
    data object Customize : ComposeMenuEntry
}

fun defaultComposeBar(): ComposeBarLayout = ComposeBarLayout(
    toolbar = emptyList(),
    overflow = listOf(ComposeBarAction.Postpone),
    hidden = emptyList(),
)

fun resetComposeBar(): ComposeBarLayout = defaultComposeBar()

fun moveComposeAction(
    layout: ComposeBarLayout,
    action: ComposeBarAction,
    section: BarSection,
): ComposeBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveSection(layout.toolbar, layout.overflow, layout.hidden, action, section)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun moveComposeActionBy(
    layout: ComposeBarLayout,
    action: ComposeBarAction,
    delta: Int,
): ComposeBarLayout =
    applyMove(layout, layout.toolbar, layout.overflow, layout.hidden, moveByDelta(layout.toolbar, layout.overflow, layout.hidden, action, delta)) { toolbar, overflow, hidden ->
        layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
    }

fun dragComposeLayout(layout: ComposeBarLayout, from: Int, to: Int): ComposeBarLayout {
    val (toolbar, overflow, hidden) = dragActions(layout.toolbar, layout.overflow, layout.hidden, from, to)
    return layout.copy(toolbar = toolbar, overflow = overflow, hidden = hidden)
}

fun composeFace(layout: ComposeBarLayout, action: ComposeBarAction, face: ButtonFace): ComposeBarLayout {
    val next = face.canonical()
    val faces = if (next.isBlank()) layout.faces - action else layout.faces + (action to next)
    return layout.copy(faces = faces)
}

fun composeMenu(layout: ComposeBarLayout): List<ComposeMenuEntry> {
    val items = ArrayList<ComposeMenuEntry>()
    for (action in layout.overflow) items.add(ComposeMenuEntry.Action(action))
    items.add(ComposeMenuEntry.Divider)
    items.add(ComposeMenuEntry.Customize)
    return items
}

fun encodeComposeBar(layout: ComposeBarLayout): String {
    val body = "T:${layout.toolbar.joinToString(",") { it.name }}" +
        "|O:${layout.overflow.joinToString(",") { it.name }}" +
        "|H:${layout.hidden.joinToString(",") { it.name }}"
    val faces = encodeFaces(layout.faces)
    return if (faces.isEmpty()) body else "$body|F:$faces"
}

fun parseComposeBar(value: String): ComposeBarLayout {
    val faceAt = value.indexOf("|F:")
    val body = if (faceAt < 0) value else value.substring(0, faceAt)
    val faceText = if (faceAt < 0) "" else value.substring(faceAt + 3)
    val match = composeBarShape.matchEntire(body) ?: throw IllegalArgumentException("bad composeBar")
    val toolbar = parseComposeNames(match.groupValues[1])
    val overflow = parseComposeNames(match.groupValues[2])
    val hidden = parseComposeNames(match.groupValues[3])
    val base = defaultComposeBar()
    val (t, o, h) = mergeStoredBar(toolbar, overflow, hidden, base.toolbar, base.overflow, base.hidden)
    return ComposeBarLayout(t, o, h, faces = decodeFaces(faceText, ComposeBarAction.entries))
}

private val composeBarShape = Regex(
    "^T:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|O:([A-Za-z]+(?:,[A-Za-z]+)*)?\\|H:([A-Za-z]+(?:,[A-Za-z]+)*)?$",
)

private fun parseComposeNames(text: String): List<ComposeBarAction> {
    if (text.isEmpty()) return emptyList()
    return text.split(',').mapNotNull { name ->
        ComposeBarAction.entries.firstOrNull { it.name == name } // F69: an unknown (newer) action is dropped
    }
}

data class ToolbarPack(
    val rowSizes: List<Int>,
    val overflowsCap: Boolean,
)

fun packToolbar(itemCount: Int, slotsPerRow: Int, maxRows: Int): ToolbarPack {
    val slots = if (slotsPerRow < 1) 1 else slotsPerRow
    val rows = if (maxRows < 1) 1 else maxRows
    if (itemCount <= 0) return ToolbarPack(emptyList(), false)
    if (itemCount <= slots * rows) {
        val full = itemCount / slots
        val rem = itemCount % slots
        val sizes = ArrayList<Int>(if (rem == 0) full else full + 1)
        repeat(full) { sizes.add(slots) }
        if (rem != 0) sizes.add(rem)
        return ToolbarPack(sizes, false)
    }
    val sizes = ArrayList<Int>(rows)
    repeat(rows - 1) { sizes.add(slots) }
    sizes.add(itemCount - slots * (rows - 1))
    return ToolbarPack(sizes, true)
}
