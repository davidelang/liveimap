package org.dlang.liveimap.ui.toolbar
import org.dlang.liveimap.i18n.S
import org.dlang.liveimap.i18n.Phrase
import org.dlang.liveimap.i18n.phrase

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.horizontalScroll
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import org.dlang.liveimap.settings.ToolbarRevision
import org.dlang.liveimap.ui.LocalScreenAccounts
import org.dlang.liveimap.ui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import sh.calvin.reorderable.ReorderableColumn
import sh.calvin.reorderable.ReorderableListItemScope
import sh.calvin.reorderable.ReorderableListScope
import sh.calvin.reorderable.ReorderableListState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.WeakHashMap
import com.davidlang.liveimap.BuildConfig
import org.dlang.liveimap.settings.Settings
import org.dlang.liveimap.settings.DataStoreSettingsStore

enum class ToolbarScreen {
    Index,
    Selection,
    Folders,
    Reader,
    Compose,
}

private class ToolbarSettings(
    private val appContext: android.content.Context,
    private val scope: CoroutineScope,
) {
    var committed = false

    suspend fun load() = Unit

    private fun write(next: ToolbarRecord) {
        ToolbarStore.replace(next)
    }

    fun save() {
        scope.launch {
            try {
                ToolbarStore.save(appContext)
            } catch (_: org.dlang.liveimap.window.SettingsHeldElsewhere) {
                return@launch
            }
            committed = true
            ToolbarRevision.bump()
        }
    }

    fun persistIndex(next: IndexBarLayout) {
        write(ToolbarStore.record.copy(indexBar = next))
    }

    fun persistSelection(next: SelectionBarLayout) {
        write(ToolbarStore.record.copy(selectionBar = next))
    }

    fun persistFolder(next: FolderBarLayout) {
        write(ToolbarStore.record.copy(folderBar = next))
    }

    fun persistReader(next: ReaderToolbarLayout) {
        write(ToolbarStore.record.copy(readerToolbar = next))
    }

    fun persistCompose(next: ComposeBarLayout) {
        write(ToolbarStore.record.copy(composeBar = next))
    }

    fun writeIndexRows(next: Int) {
        val bar = ToolbarStore.record.indexBar
        if (next !in 1..4 || next == bar.rows) return
        write(ToolbarStore.record.copy(indexBar = bar.copy(rows = next)))
    }

    fun writeSelectionRows(next: Int) {
        val bar = ToolbarStore.record.selectionBar
        if (next !in 1..4 || next == bar.rows) return
        write(ToolbarStore.record.copy(selectionBar = bar.copy(rows = next)))
    }

    fun writeFolderRows(next: Int) {
        val bar = ToolbarStore.record.folderBar
        if (next !in 1..4 || next == bar.rows) return
        write(ToolbarStore.record.copy(folderBar = bar.copy(rows = next)))
    }

    fun writeReaderRows(next: Int) {
        val bar = ToolbarStore.record.readerToolbar ?: defaultReaderToolbar()
        if (next !in 1..4 || next == bar.rows) return
        write(ToolbarStore.record.copy(readerToolbar = bar.copy(rows = next)))
    }

    fun writeComposeRows(next: Int) {
        val bar = ToolbarStore.record.composeBar
        if (next !in 1..4 || next == bar.rows) return
        write(ToolbarStore.record.copy(composeBar = bar.copy(rows = next)))
    }
}

@Composable
fun ToolbarEditorScreen(screen: ToolbarScreen, scrollState: ScrollState) {
    val appContext = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val holder = remember(appContext, scope) { ToolbarSettings(appContext, scope) }
    LaunchedEffect(holder) { holder.load() }
    DisposableEffect(holder) {
        onDispose {
            if (!holder.committed) {
                ToolbarStore.install(org.dlang.liveimap.settings.SettingsHub.uiNow())
            }
        }
    }
    var announcement by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        Text(
            text = announcement,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        androidx.compose.material3.Button(onClick = { holder.save() }) {
            Text(S("Save"))
        }
        val loaded = ToolbarStore.record
        when (screen) {
        ToolbarScreen.Index -> SectionEditor(
            rowsIn = { section -> loaded.indexBar.actionsIn(section) },
            labelRes = ::indexBarActionRes,
            faceOf = { loaded.indexBar.faces[it] ?: ButtonFace() },
            onFace = { action, face -> holder.persistIndex(indexFace(ToolbarStore.record.indexBar, action, face)) },
            onMoveBy = { action, delta ->
                val current = ToolbarStore.record.indexBar
                holder.persistIndex(moveIndexActionBy(current, action, delta))
                movedBySentence(appContext, action, delta, ::indexBarActionRes)?.let { announcement = it }
            },
            onMoveTo = { action, target ->
                val current = ToolbarStore.record.indexBar
                holder.persistIndex(moveIndexAction(current, action, target))
                announcement = movedToSentence(appContext, action, target, ::indexBarActionRes)
            },
            onDrag = { from, to ->
                val current = ToolbarStore.record.indexBar
                val landing = dragLanding(current.toolbar, current.overflow, current.hidden, from, to)
                holder.persistIndex(dragIndexLayout(current, from, to))
                if (landing != null) {
                    val (action, section) = landing
                    announcement = movedToSentence(appContext, action, section, ::indexBarActionRes)
                }
            },
            onReset = { holder.persistIndex(resetIndexBar()) },
            toolbarRows = loaded.indexBar.rows,
            onToolbarRows = { next -> holder.writeIndexRows(next) },
            scrollState = scrollState,
        )
        ToolbarScreen.Selection -> SectionEditor(
            rowsIn = { section -> loaded.selectionBar.actionsIn(section) },
            labelRes = ::selectionBarActionRes,
            faceOf = { loaded.selectionBar.faces[it] ?: ButtonFace() },
            onFace = { action, face -> holder.persistSelection(selectionFace(ToolbarStore.record.selectionBar, action, face)) },
            onMoveBy = { action, delta ->
                val current = ToolbarStore.record.selectionBar
                holder.persistSelection(moveSelectionActionBy(current, action, delta))
                movedBySentence(appContext, action, delta, ::selectionBarActionRes)?.let { announcement = it }
            },
            onMoveTo = { action, target ->
                val current = ToolbarStore.record.selectionBar
                holder.persistSelection(moveSelectionAction(current, action, target))
                announcement = movedToSentence(appContext, action, target, ::selectionBarActionRes)
            },
            onDrag = { from, to ->
                val current = ToolbarStore.record.selectionBar
                val landing = dragLanding(current.toolbar, current.overflow, current.hidden, from, to)
                holder.persistSelection(dragSelectionLayout(current, from, to))
                if (landing != null) {
                    val (action, section) = landing
                    announcement = movedToSentence(appContext, action, section, ::selectionBarActionRes)
                }
            },
            onReset = { holder.persistSelection(resetSelectionBar()) },
            toolbarRows = loaded.selectionBar.rows,
            onToolbarRows = { next -> holder.writeSelectionRows(next) },
            scrollState = scrollState,
        )
        ToolbarScreen.Folders -> SectionEditor(
            rowsIn = { section -> loaded.folderBar.actionsIn(section) },
            labelRes = ::folderBarActionRes,
            faceOf = { loaded.folderBar.faces[it] ?: ButtonFace() },
            onFace = { action, face -> holder.persistFolder(folderFace(ToolbarStore.record.folderBar, action, face)) },
            onMoveBy = { action, delta ->
                val current = ToolbarStore.record.folderBar
                holder.persistFolder(moveFolderActionBy(current, action, delta))
                movedBySentence(appContext, action, delta, ::folderBarActionRes)?.let { announcement = it }
            },
            onMoveTo = { action, target ->
                val current = ToolbarStore.record.folderBar
                holder.persistFolder(moveFolderAction(current, action, target))
                announcement = movedToSentence(appContext, action, target, ::folderBarActionRes)
            },
            onDrag = { from, to ->
                val current = ToolbarStore.record.folderBar
                val landing = dragLanding(current.toolbar, current.overflow, current.hidden, from, to)
                holder.persistFolder(dragFolderLayout(current, from, to))
                if (landing != null) {
                    val (action, section) = landing
                    announcement = movedToSentence(appContext, action, section, ::folderBarActionRes)
                }
            },
            onReset = { holder.persistFolder(resetFolderBar()) },
            toolbarRows = loaded.folderBar.rows,
            onToolbarRows = { next -> holder.writeFolderRows(next) },
            scrollState = scrollState,
        )
        ToolbarScreen.Reader -> SectionEditor(
            rowsIn = { section -> effectiveReaderToolbar().actionsIn(section) },
            labelRes = ::readerToolbarActionRes,
            faceOf = { effectiveReaderToolbar().faces[it] ?: ButtonFace() },
            onFace = { action, face -> holder.persistReader(readerFace(effectiveReaderToolbar(), action, face)) },
            onMoveBy = { action, delta ->
                val current = effectiveReaderToolbar()
                holder.persistReader(moveReaderActionBy(current, action, delta))
                movedBySentence(appContext, action, delta, ::readerToolbarActionRes)?.let { announcement = it }
            },
            onMoveTo = { action, target ->
                val current = effectiveReaderToolbar()
                holder.persistReader(moveReaderAction(current, action, target))
                announcement = movedToSentence(appContext, action, target, ::readerToolbarActionRes)
            },
            onDrag = { from, to ->
                val current = effectiveReaderToolbar()
                val landing = dragLanding(current.toolbar, current.overflow, current.hidden, from, to)
                holder.persistReader(dragReaderLayout(current, from, to))
                if (landing != null) {
                    val (action, section) = landing
                    announcement = movedToSentence(appContext, action, section, ::readerToolbarActionRes)
                }
            },
            onReset = { holder.persistReader(resetReaderToolbar()) },
            toolbarRows = (loaded.readerToolbar ?: defaultReaderToolbar()).rows,
            onToolbarRows = { next -> holder.writeReaderRows(next) },
            scrollState = scrollState,
        )
        ToolbarScreen.Compose -> SectionEditor(
            rowsIn = { section -> loaded.composeBar.actionsIn(section) },
            labelRes = ::composeBarActionRes,
            faceOf = { loaded.composeBar.faces[it] ?: ButtonFace() },
            onFace = { action, face -> holder.persistCompose(composeFace(ToolbarStore.record.composeBar, action, face)) },
            onMoveBy = { action, delta ->
                val current = ToolbarStore.record.composeBar
                holder.persistCompose(moveComposeActionBy(current, action, delta))
                movedBySentence(appContext, action, delta, ::composeBarActionRes)?.let { announcement = it }
            },
            onMoveTo = { action, target ->
                val current = ToolbarStore.record.composeBar
                holder.persistCompose(moveComposeAction(current, action, target))
                announcement = movedToSentence(appContext, action, target, ::composeBarActionRes)
            },
            onDrag = { from, to ->
                val current = ToolbarStore.record.composeBar
                val landing = dragLanding(current.toolbar, current.overflow, current.hidden, from, to)
                holder.persistCompose(dragComposeLayout(current, from, to))
                if (landing != null) {
                    val (action, section) = landing
                    announcement = movedToSentence(appContext, action, section, ::composeBarActionRes)
                }
            },
            onReset = { holder.persistCompose(resetComposeBar()) },
            toolbarRows = loaded.composeBar.rows,
            onToolbarRows = { next -> holder.writeComposeRows(next) },
            scrollState = scrollState,
        )
        }
    }
}

@Composable
fun ToolbarEditorPage(
    screen: ToolbarScreen,
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInRoot()
                notePaneScroll(scroll, bounds.top, bounds.bottom)
            }
            .verticalScroll(scroll),
    ) {
        ToolbarEditorScreen(screen, scroll)
    }
}

private sealed interface EditorLine<out A> {
    val key: String

    data class Header<A>(val section: BarSection) : EditorLine<A> {
        override val key: String = "section-${section.name}"
    }

    data class Action<A>(val section: BarSection, val action: A, val index: Int, val count: Int) : EditorLine<A> {
        override val key: String = "action-${(action as Enum<*>).name}"
    }
}

@Composable
private fun <A : Enum<A>> SectionEditor(
    rowsIn: (BarSection) -> List<A>,
    labelRes: (A) -> Phrase,
    faceOf: (A) -> ButtonFace,
    onFace: (A, ButtonFace) -> Unit,
    onMoveBy: (A, Int) -> Unit,
    onMoveTo: (A, BarSection) -> Unit,
    onDrag: (Int, Int) -> Unit,
    onReset: () -> Unit,
    toolbarRows: Int,
    onToolbarRows: (Int) -> Unit,
    scrollState: ScrollState,
) {
    val lines = buildList {
        for (section in BarSection.entries) {
            add(EditorLine.Header(section))
            val rows = rowsIn(section)
            rows.forEachIndexed { index, action ->
                add(EditorLine.Action(section, action, index, rows.size))
            }
        }
    }
    val drag = rememberUpdatedState(onDrag)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReorderableColumn(
            list = lines,
            onSettle = { from, to -> drag.value(from, to) },
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { index, line, isDragging ->
            val reorderScope = this
            key(line.key) {
                ReorderableItem {
                    // Drag draws with graphicsLayer translation, which does not place the item again.
                    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    if (isDragging) {
                        val edgePx = with(LocalDensity.current) { 48.dp.toPx() }
                        LaunchedEffect(scrollState) {
                            while (isActive) {
                                withFrameNanos { }
                                val pane = paneEdge(scrollState)
                                val coords = itemCoords
                                if (pane == null || pane.top.isNaN() || coords == null || !coords.isAttached) continue
                                val item = coords.boundsInRoot()
                                val step = when {
                                    item.top <= pane.top + edgePx && scrollState.value > 0 ->
                                        -minOf(24f, scrollState.value.toFloat())
                                    item.bottom >= pane.bottom - edgePx && scrollState.value < scrollState.maxValue ->
                                        minOf(24f, (scrollState.maxValue - scrollState.value).toFloat())
                                    else -> 0f
                                }
                                if (step == 0f) continue
                                var consumed = 0f
                                scrollState.scroll { consumed = scrollBy(step) }
                                // itemOffsets is only the finger delta. Add the scroll or the row leaves the finger.
                                if (consumed != 0f) addDragOffset(reorderScope, index, consumed)
                            }
                        }
                    }
                    Column(
                        Modifier.onGloballyPositioned { itemCoords = it },
                    ) {
                        when (line) {
                            is EditorLine.Header -> Text(
                                text = sectionTitle(line.section),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            is EditorLine.Action -> ToolbarEditorRow(
                                labelRes = labelRes(line.action),
                                section = line.section,
                                index = line.index,
                                count = line.count,
                                face = faceOf(line.action),
                                onFace = { face -> onFace(line.action, face) },
                                onMoveBy = { delta -> onMoveBy(line.action, delta) },
                                onMoveTo = { target -> onMoveTo(line.action, target) },
                            )
                        }
                    }
                }
            }
        }
        TextButton(onClick = onReset) {
            Text(S("Reset to default"))
        }
        val toolbarCount = rowsIn(BarSection.Toolbar).size
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(S("Toolbar rows"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(toolbarRows.toString())
                TextButton(
                    onClick = { onToolbarRows(toolbarRows - 1) },
                    enabled = toolbarRows > 1,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text(S("−"))
                }
                TextButton(
                    onClick = { onToolbarRows(toolbarRows + 1) },
                    enabled = toolbarRows < 4,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text(S("+"))
                }
            }
            // Editor budget is 3 slots. Each bar measures its own width.
            if (packToolbar(toolbarCount, 3, toolbarRows).overflowsCap) {
                Text(S("These actions need more than %1\$d rows. The last row scrolls.", toolbarRows))
            }
        }
    }
}

@Composable
private fun ReorderableListItemScope.ToolbarEditorRow(
    labelRes: Phrase,
    section: BarSection,
    index: Int,
    count: Int,
    face: ButtonFace,
    onFace: (ButtonFace) -> Unit,
    onMoveBy: (Int) -> Unit,
    onMoveTo: (BarSection) -> Unit,
) {
    val moveUp = S("Move up")
    val moveDown = S("Move down", name = "toolbar_move_down")
    val moveTo = BarSection.entries.filter { it != section }.map { target ->
        target to S("Move to %1\$s", sectionTitle(target))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                customActions = buildList {
                    if (index > 0) {
                        add(
                            CustomAccessibilityAction(moveUp) {
                                onMoveBy(-1)
                                true
                            },
                        )
                    }
                    if (index < count - 1) {
                        add(
                            CustomAccessibilityAction(moveDown) {
                                onMoveBy(1)
                                true
                            },
                        )
                    }
                    for ((target, label) in moveTo) {
                        add(
                            CustomAccessibilityAction(label) {
                                onMoveTo(target)
                                true
                            },
                        )
                    }
                }
            },
    ) {
        Text(S(labelRes))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {},
                modifier = Modifier.draggableHandle().clearAndSetSemantics {},
            ) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = S("Drag to reorder"),
                )
            }
            if (index > 0) {
                TextButton(
                    onClick = { onMoveBy(-1) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text(moveUp)
                }
            }
            if (index < count - 1) {
                TextButton(
                    onClick = { onMoveBy(1) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text(moveDown)
                }
            }
            for ((target, label) in moveTo) {
                TextButton(
                    onClick = { onMoveTo(target) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Text(label)
                }
            }
        }
        OutlinedTextField(
            value = face.text,
            onValueChange = { onFace(face.copy(text = it)) },
            label = { Text(S("Button text")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        var iconMenu by androidx.compose.runtime.mutableStateOf(false)
        val iconLabel = when {
            face.icon == TEXT_ONLY_ICON -> S("Text only")
            toolbarIcon(face.icon) == null -> S("Default")
            else -> toolbarIconTitle(face.icon)
        }
        Box {
            TextButton(onClick = { iconMenu = true }) { Text(iconLabel) }
            DropdownMenu(expanded = iconMenu, onDismissRequest = { iconMenu = false }) {
                DropdownMenuItem(
                    text = { Text(S("Default")) },
                    onClick = {
                        iconMenu = false
                        onFace(face.copy(icon = ""))
                    },
                )
                DropdownMenuItem(
                    text = { Text(S("Text only")) },
                    onClick = {
                        iconMenu = false
                        onFace(face.copy(icon = TEXT_ONLY_ICON))
                    },
                )
                for (token in toolbarIconOrder) {
                    DropdownMenuItem(
                        text = { Text(toolbarIconTitle(token)) },
                        onClick = {
                            iconMenu = false
                            onFace(face.copy(icon = token))
                        },
                    )
                }
            }
        }
    }
}

private fun sectionTitleRes(section: BarSection): String = when (section) {
    BarSection.Toolbar -> org.dlang.liveimap.i18n.literal.S("Toolbar")
    BarSection.Overflow -> org.dlang.liveimap.i18n.literal.S("Overflow")
    BarSection.Hidden -> org.dlang.liveimap.i18n.literal.S("Hidden")
}

@Composable
private fun sectionTitle(section: BarSection): String = S(sectionTitleRes(section))

private fun <A> movedBySentence(
    context: Context,
    action: A,
    delta: Int,
    labelOf: (A) -> Phrase,
): String? {
    val label = S(context, labelOf(action))
    return when (delta) {
        -1 -> S(context, "Moved %1\$s up", label)
        1 -> S(context, "Moved %1\$s down", label)
        else -> null
    }
}

private fun <A> movedToSentence(
    context: Context,
    action: A,
    section: BarSection,
    labelOf: (A) -> Phrase,
): String = S(context, "Moved %1\$s to %2\$s",
    S(context, labelOf(action)),
    S(context, sectionTitleRes(section)),
)

@Composable
private fun toolbarIconTitle(token: String): String = when (token) {
    "refresh" -> S("Refresh")
    "search" -> S("Search")
    "filter" -> S("Filter")
    "email" -> S("Mail")
    "drafts" -> S("Read")
    "flag" -> S("Flag")
    "drive_file_move" -> S("Move")
    "delete" -> S("Delete")
    "unfold_less" -> S("Collapse")
    "save" -> S("Save")
    "restart_alt" -> S("Reset")
    "reply" -> S("Reply")
    "reply_all" -> S("Reply all")
    "forward" -> S("Forward")
    "move" -> S("Move")
    "spam" -> S("Spam")
    "redo" -> S("Bounce")
    "code" -> S("Headers")
    "send" -> S("Send")
    "sort" -> S("Sort")
    "image" -> S("Image")
    "arrow_back" -> S("Back")
    "more" -> S("More")
    else -> S("Default")
}

private fun indexBarActionRes(action: IndexBarAction): Phrase = when (action) {
    IndexBarAction.Newest -> phrase("Newest")
    IndexBarAction.Oldest -> phrase("Oldest")
    IndexBarAction.Arrival -> phrase("Arrival")
    IndexBarAction.Date -> phrase("Date")
    IndexBarAction.From -> phrase("From")
    IndexBarAction.Subject -> phrase("Subject")
    IndexBarAction.To -> phrase("To")
    IndexBarAction.Cc -> phrase("Cc")
    IndexBarAction.Size -> phrase("Size")
    IndexBarAction.Thread -> phrase("Thread")
    IndexBarAction.OrderedSubject -> phrase("Ordered subject")
    IndexBarAction.OpenAt -> phrase("Open this folder at…", name = "label_open_at")
    IndexBarAction.Expunge -> phrase("Expunge…")
    IndexBarAction.SelectAll -> phrase("Select all")
    IndexBarAction.FolderInfo -> phrase("Folder info")
    IndexBarAction.Jump -> phrase("Jump to number…")
    IndexBarAction.NextUnread -> phrase("Next unread")
    IndexBarAction.MarkAllRead -> phrase("Mark all read")
    IndexBarAction.Refresh -> phrase("Refresh")
    IndexBarAction.Search -> phrase("Search")
    IndexBarAction.Filter -> phrase("Filter")
}

private fun selectionBarActionRes(action: SelectionBarAction): Phrase = when (action) {
    SelectionBarAction.SelectAll -> phrase("Select all")
    SelectionBarAction.MarkDeleted -> phrase("Mark as deleted")
    SelectionBarAction.MoveToTrash -> phrase("Move to Trash")
    SelectionBarAction.DeletePermanently -> phrase("Delete permanently")
    SelectionBarAction.MarkAnswered -> phrase("Mark answered")
    SelectionBarAction.MarkUnanswered -> phrase("Mark unanswered")
    SelectionBarAction.Undelete -> phrase("Undelete")
    SelectionBarAction.Bounce -> phrase("Bounce")
    SelectionBarAction.ForwardStyle -> phrase("Forward style")
    SelectionBarAction.ClearSelection -> phrase("Clear selection")
    SelectionBarAction.Seen -> phrase("Mark read", name = "toolbar_mark_read")
    SelectionBarAction.Flag -> phrase("Flag")
    SelectionBarAction.Move -> phrase("Move", name = "index_move")
    SelectionBarAction.Delete -> phrase("Delete")
}

private fun folderBarActionRes(action: FolderBarAction): Phrase = when (action) {
    FolderBarAction.Refresh -> phrase("Refresh")
    FolderBarAction.CollapseAll -> phrase("Collapse all")
    FolderBarAction.SaveDefault -> phrase("Save as default view")
    FolderBarAction.ResetDefault -> phrase("Reset to default view")
    FolderBarAction.Unsent -> phrase("Unsent")
}

private fun readerToolbarActionRes(action: ReaderToolbarAction): Phrase = when (action) {
    ReaderToolbarAction.MarkDeleted -> phrase("Mark as deleted")
    ReaderToolbarAction.MoveToTrash -> phrase("Move to Trash")
    ReaderToolbarAction.DeletePermanently -> phrase("Delete permanently")
    ReaderToolbarAction.Refresh -> phrase("Refresh")
    ReaderToolbarAction.Reply -> phrase("Reply")
    ReaderToolbarAction.ReplyAll -> phrase("Reply all")
    ReaderToolbarAction.Forward -> phrase("Forward")
    ReaderToolbarAction.Delete -> phrase("Delete")
    ReaderToolbarAction.Move -> phrase("Move")
    ReaderToolbarAction.Spam -> phrase("Spam")
    ReaderToolbarAction.Bounce -> phrase("Bounce")
    ReaderToolbarAction.Headers -> phrase("All headers")
    ReaderToolbarAction.Save -> phrase("Save")
    ReaderToolbarAction.TakeAddress -> phrase("Take address")
    ReaderToolbarAction.FilterLike -> phrase("Filter messages like this…")
    ReaderToolbarAction.OriginalColors -> phrase("Original colors")
    ReaderToolbarAction.SenderImages -> phrase("Sender images")
    ReaderToolbarAction.ListImages -> phrase("List images")
    ReaderToolbarAction.ForwardStyle -> phrase("Forward style")
    ReaderToolbarAction.BodyHeaders -> phrase("Headers")
    ReaderToolbarAction.Raw -> phrase("Raw source")
}

private fun composeBarActionRes(action: ComposeBarAction): Phrase = when (action) {
    ComposeBarAction.Postpone -> phrase("Postpone")
}

private fun IndexBarLayout.actionsIn(section: BarSection): List<IndexBarAction> = when (section) {
    BarSection.Toolbar -> toolbar
    BarSection.Overflow -> overflow
    BarSection.Hidden -> hidden
}

private fun SelectionBarLayout.actionsIn(section: BarSection): List<SelectionBarAction> = when (section) {
    BarSection.Toolbar -> toolbar
    BarSection.Overflow -> overflow
    BarSection.Hidden -> hidden
}

private fun FolderBarLayout.actionsIn(section: BarSection): List<FolderBarAction> = when (section) {
    BarSection.Toolbar -> toolbar
    BarSection.Overflow -> overflow
    BarSection.Hidden -> hidden
}

private fun ReaderToolbarLayout.actionsIn(section: BarSection): List<ReaderToolbarAction> = when (section) {
    BarSection.Toolbar -> toolbar
    BarSection.Overflow -> overflow
    BarSection.Hidden -> hidden
}

private fun ComposeBarLayout.actionsIn(section: BarSection): List<ComposeBarAction> = when (section) {
    BarSection.Toolbar -> toolbar
    BarSection.Overflow -> overflow
    BarSection.Hidden -> hidden
}

private class PaneEdge {
    var top = Float.NaN
    var bottom = Float.NaN
}

private val paneEdges = WeakHashMap<ScrollState, PaneEdge>()

internal fun notePaneScroll(scroll: ScrollState, top: Float, bottom: Float) {
    val edge = paneEdges.getOrPut(scroll) { PaneEdge() }
    edge.top = top
    edge.bottom = bottom
}

private fun paneEdge(scroll: ScrollState): PaneEdge? = paneEdges[scroll]

// Reorderable 3.1.0 keeps the drag offset internal. The same scroll must be added there or positionInParent stays put.
private suspend fun addDragOffset(scope: ReorderableListScope, index: Int, delta: Float) {
    val state = ReorderAccess.state(scope)
    val anim = ReorderAccess.offset(state, index) ?: return
    val drag = ReorderAccess.drag(state, index) ?: return
    anim.snapTo(anim.targetValue + delta)
    drag.dispatchRawDelta(0f)
}

private object ReorderAccess {
    private val suffix = if (BuildConfig.DEBUG) "reorderable_debug" else "reorderable_release"
    private val stateOf by lazy {
        member(ReorderableListScope::class.java, "access\$getState\$p", ReorderableListScope::class.java)
    }
    private val offsetsOf by lazy { member(ReorderableListState::class.java, "getItemOffsets\$$suffix") }
    private val dragsOf by lazy { member(ReorderableListState::class.java, "getDraggableStates\$$suffix") }

    private fun member(type: Class<*>, name: String, vararg params: Class<*>): java.lang.reflect.Method =
        try {
            type.getMethod(name, *params)
        } catch (_: NoSuchMethodException) {
            throw IllegalStateException("reorderable drag offset member missing: $name")
        }

    fun state(scope: ReorderableListScope): ReorderableListState =
        stateOf.invoke(null, scope) as ReorderableListState

    @Suppress("UNCHECKED_CAST")
    fun offset(state: ReorderableListState, index: Int): Animatable<Float, AnimationVector1D>? {
        val offsets = offsetsOf.invoke(state) as List<Animatable<Float, AnimationVector1D>>
        return offsets.getOrNull(index)
    }

    @Suppress("UNCHECKED_CAST")
    fun drag(state: ReorderableListState, index: Int): DraggableState? {
        val drags = dragsOf.invoke(state) as List<DraggableState>
        return drags.getOrNull(index)
    }
}
