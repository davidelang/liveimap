package org.dlang.liveimap.ui.toolbar

import org.dlang.liveimap.settings.Settings
import org.dlang.liveimap.settings.encodeJson
import org.dlang.liveimap.settings.indexBarJson
import org.dlang.liveimap.settings.readIndexBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IndexBarLayoutTest {
    @Test
    fun defaultLayoutAndTail() {
        val layout = defaultIndexBar()
        assertEquals(listOf(IndexBarAction.Search), layout.toolbar)
        assertEquals(
            listOf(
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
            layout.overflow,
        )
        assertEquals(emptyList<IndexBarAction>(), layout.hidden)
        assertEquals(indexTail(layout), indexMenuTail(layout))
        assertEquals(layout, resetIndexBar())
    }

    @Test
    fun moveToOverflowAndHidden() {
        val overflow = moveIndexAction(defaultIndexBar(), IndexBarAction.Search, BarSection.Overflow)
        assertEquals(emptyList<IndexBarAction>(), overflow.toolbar)
        assertEquals(defaultIndexBar().overflow + IndexBarAction.Search, overflow.overflow)
        assertEquals(emptyList<IndexBarAction>(), overflow.hidden)
        assertEquals(indexTail(overflow), indexMenuTail(overflow))
        val hidden = moveIndexAction(defaultIndexBar(), IndexBarAction.Search, BarSection.Hidden)
        assertFalse(hidden.toolbar.contains(IndexBarAction.Search))
        assertFalse(hidden.overflow.contains(IndexBarAction.Search))
        assertEquals(listOf(IndexBarAction.Search), hidden.hidden)
        assertEquals(indexTail(hidden), indexMenuTail(hidden))
        assertEquals(
            defaultIndexBar(),
            moveIndexAction(defaultIndexBar(), IndexBarAction.Search, BarSection.Toolbar),
        )
    }

    @Test
    fun moveByOneLeavesTheEnds() {
        val swapped = moveIndexActionBy(defaultIndexBar(), IndexBarAction.Filter, -1)
        assertEquals(listOf(IndexBarAction.Search), swapped.toolbar)
        val expect = defaultIndexBar().overflow.toMutableList()
        val at = expect.indexOf(IndexBarAction.Filter)
        assertEquals(IndexBarAction.Refresh, expect[at - 1])
        val neighbor = expect[at - 1]
        expect[at - 1] = expect[at]
        expect[at] = neighbor
        assertEquals(expect, swapped.overflow)
        assertEquals(emptyList<IndexBarAction>(), swapped.hidden)
        val stayed = moveIndexActionBy(defaultIndexBar(), IndexBarAction.Search, 1)
        assertEquals(defaultIndexBar(), stayed)
    }

    @Test
    fun defaultSelectionLayoutAndTail() {
        val layout = defaultSelectionBar()
        assertEquals(listOf(SelectionBarAction.Delete), layout.toolbar)
        assertEquals(
            listOf(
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
            layout.overflow,
        )
        assertEquals(emptyList<SelectionBarAction>(), layout.hidden)
        assertEquals(selectionTail(layout), selectionMenuTail(layout))
        assertEquals(layout, resetSelectionBar())
    }

    @Test
    fun moveSelectionToOverflowAndHidden() {
        val overflow = moveSelectionAction(defaultSelectionBar(), SelectionBarAction.Delete, BarSection.Overflow)
        assertEquals(emptyList<SelectionBarAction>(), overflow.toolbar)
        assertEquals(defaultSelectionBar().overflow + SelectionBarAction.Delete, overflow.overflow)
        assertEquals(emptyList<SelectionBarAction>(), overflow.hidden)
        assertEquals(selectionTail(overflow), selectionMenuTail(overflow))
        val hidden = moveSelectionAction(defaultSelectionBar(), SelectionBarAction.Move, BarSection.Hidden)
        assertFalse(hidden.toolbar.contains(SelectionBarAction.Move))
        assertFalse(hidden.overflow.contains(SelectionBarAction.Move))
        assertEquals(listOf(SelectionBarAction.Move), hidden.hidden)
    }

    @Test
    fun moveSelectionByOneLeavesTheStart() {
        val swapped = moveSelectionActionBy(defaultSelectionBar(), SelectionBarAction.Flag, 1)
        assertEquals(listOf(SelectionBarAction.Delete), swapped.toolbar)
        val selectionExpect = defaultSelectionBar().overflow.toMutableList()
        val flagAt = selectionExpect.indexOf(SelectionBarAction.Flag)
        assertEquals(SelectionBarAction.Move, selectionExpect[flagAt + 1])
        val selectionNeighbor = selectionExpect[flagAt + 1]
        selectionExpect[flagAt + 1] = selectionExpect[flagAt]
        selectionExpect[flagAt] = selectionNeighbor
        assertEquals(selectionExpect, swapped.overflow)
        assertEquals(emptyList<SelectionBarAction>(), swapped.hidden)
        assertEquals(
            defaultSelectionBar(),
            moveSelectionActionBy(defaultSelectionBar(), SelectionBarAction.SelectAll, -1),
        )
    }

    @Test
    fun defaultFolderLayoutAndMenu() {
        val layout = defaultFolderBar()
        val all = layout.toolbar + layout.overflow + layout.hidden
        assertEquals(listOf(FolderBarAction.Refresh), layout.toolbar)
        assertEquals(
            listOf(
                FolderBarAction.CollapseAll,
                FolderBarAction.SaveDefault,
                FolderBarAction.ResetDefault,
                FolderBarAction.Unsent,
            ),
            layout.overflow,
        )
        assertEquals(emptyList<FolderBarAction>(), layout.hidden)
        assertEquals(FolderBarAction.entries.toSet(), all.toSet())
        assertEquals(all.size, all.toSet().size)
        assertEquals(
            listOf(
                FolderMenuEntry.Action(FolderBarAction.CollapseAll),
                FolderMenuEntry.Action(FolderBarAction.SaveDefault),
                FolderMenuEntry.Action(FolderBarAction.ResetDefault),
                FolderMenuEntry.Divider,
                FolderMenuEntry.Customize,
            ),
            folderMenu(layout, showUnsent = false),
        )
        assertEquals(
            listOf(
                FolderMenuEntry.Action(FolderBarAction.CollapseAll),
                FolderMenuEntry.Action(FolderBarAction.SaveDefault),
                FolderMenuEntry.Action(FolderBarAction.ResetDefault),
                FolderMenuEntry.Action(FolderBarAction.Unsent),
                FolderMenuEntry.Divider,
                FolderMenuEntry.Customize,
            ),
            folderMenu(layout, showUnsent = true),
        )
        assertEquals(layout, resetFolderBar())
        assertEquals(listOf(IndexBarAction.Search), defaultIndexBar().toolbar)
        assertEquals(listOf(SelectionBarAction.Delete), defaultSelectionBar().toolbar)
    }

    @Test
    fun moveFolderRefreshAndSaveDefault() {
        val overflow = moveFolderAction(defaultFolderBar(), FolderBarAction.Refresh, BarSection.Overflow)
        assertEquals(emptyList<FolderBarAction>(), overflow.toolbar)
        assertEquals(
            listOf(
                FolderBarAction.CollapseAll,
                FolderBarAction.SaveDefault,
                FolderBarAction.ResetDefault,
                FolderBarAction.Unsent,
                FolderBarAction.Refresh,
            ),
            overflow.overflow,
        )
        val hidden = moveFolderAction(defaultFolderBar(), FolderBarAction.Refresh, BarSection.Hidden)
        assertFalse(hidden.toolbar.contains(FolderBarAction.Refresh))
        assertFalse(hidden.overflow.contains(FolderBarAction.Refresh))
        assertEquals(listOf(FolderBarAction.Refresh), hidden.hidden)
        assertFalse(folderMenu(hidden, showUnsent = false).contains(FolderMenuEntry.Action(FolderBarAction.Refresh)))
        val swapped = moveFolderActionBy(defaultFolderBar(), FolderBarAction.SaveDefault, -1)
        assertEquals(
            listOf(
                FolderBarAction.SaveDefault,
                FolderBarAction.CollapseAll,
                FolderBarAction.ResetDefault,
                FolderBarAction.Unsent,
            ),
            swapped.overflow,
        )
        assertEquals(listOf(FolderBarAction.Refresh), swapped.toolbar)
        assertEquals(
            defaultFolderBar(),
            moveFolderActionBy(defaultFolderBar(), FolderBarAction.Unsent, 1),
        )
    }

    @Test
    fun readerToolbarMovesWithoutTheOldBar() {
        val layout = ReaderToolbarLayout(
            toolbar = listOf(
                ReaderToolbarAction.Refresh,
                ReaderToolbarAction.Reply,
                ReaderToolbarAction.ReplyAll,
                ReaderToolbarAction.Forward,
                ReaderToolbarAction.Delete,
            ),
            overflow = listOf(
                ReaderToolbarAction.Move,
                ReaderToolbarAction.Spam,
                ReaderToolbarAction.Bounce,
                ReaderToolbarAction.Headers,
            ),
            hidden = emptyList(),
        )
        assertEquals(
            listOf(
                ReaderToolbarAction.Refresh,
                ReaderToolbarAction.Reply,
                ReaderToolbarAction.ReplyAll,
                ReaderToolbarAction.Forward,
                ReaderToolbarAction.Delete,
            ),
            layout.toolbar,
        )
        assertEquals(
            listOf(
                ReaderToolbarAction.Move,
                ReaderToolbarAction.Spam,
                ReaderToolbarAction.Bounce,
                ReaderToolbarAction.Headers,
            ),
            layout.overflow,
        )
        assertEquals(emptyList<ReaderToolbarAction>(), layout.hidden)
        val replyOnly = ReaderToolbarLayout(
            toolbar = listOf(ReaderToolbarAction.Refresh, ReaderToolbarAction.Reply),
            overflow = listOf(
                ReaderToolbarAction.ReplyAll,
                ReaderToolbarAction.Forward,
                ReaderToolbarAction.Delete,
                ReaderToolbarAction.Move,
                ReaderToolbarAction.Spam,
                ReaderToolbarAction.Bounce,
                ReaderToolbarAction.Headers,
            ),
            hidden = emptyList(),
        )
        assertEquals(
            listOf(ReaderToolbarAction.Refresh, ReaderToolbarAction.Reply),
            replyOnly.toolbar,
        )
        assertEquals(
            listOf(
                ReaderToolbarAction.ReplyAll,
                ReaderToolbarAction.Forward,
                ReaderToolbarAction.Delete,
                ReaderToolbarAction.Move,
                ReaderToolbarAction.Spam,
                ReaderToolbarAction.Bounce,
                ReaderToolbarAction.Headers,
            ),
            replyOnly.overflow,
        )
        assertEquals(
            listOf(
                ReaderToolbarAction.ReplyAll,
                ReaderToolbarAction.Forward,
                ReaderToolbarAction.Delete,
                ReaderToolbarAction.Move,
                ReaderToolbarAction.Bounce,
                ReaderToolbarAction.Headers,
            ),
            visibleReaderActions(replyOnly.overflow, ""),
        )
        assertEquals(replyOnly.overflow, visibleReaderActions(replyOnly.overflow, "Junk"))
        val appended = moveReaderAction(layout, ReaderToolbarAction.Bounce, BarSection.Toolbar)
        assertEquals(layout.toolbar + ReaderToolbarAction.Bounce, appended.toolbar)
        assertFalse(appended.overflow.contains(ReaderToolbarAction.Bounce))
        assertEquals(emptyList<ReaderToolbarAction>(), appended.hidden)
        val fresh = defaultReaderToolbar()
        val freshActions = fresh.toolbar + fresh.overflow + fresh.hidden
        assertEquals(
            listOf(ReaderToolbarAction.Reply, ReaderToolbarAction.Delete),
            fresh.toolbar,
        )
        assertEquals(
            listOf(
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
            fresh.overflow,
        )
        assertEquals(emptyList<ReaderToolbarAction>(), fresh.hidden)
        assertEquals(ReaderToolbarAction.entries.toSet(), freshActions.toSet())
        assertEquals(freshActions.size, freshActions.toSet().size)
        assertEquals(fresh, resetReaderToolbar())
        val swapped = moveReaderActionBy(layout, ReaderToolbarAction.ReplyAll, -1)
        assertEquals(
            listOf(
                ReaderToolbarAction.Refresh,
                ReaderToolbarAction.ReplyAll,
                ReaderToolbarAction.Reply,
                ReaderToolbarAction.Forward,
                ReaderToolbarAction.Delete,
            ),
            swapped.toolbar,
        )
        assertEquals(layout, moveReaderActionBy(layout, ReaderToolbarAction.Refresh, -1))
        val previous = ToolbarStore.record
        try {
            ToolbarStore.replace(ToolbarRecord())
            assertEquals(defaultReaderToolbar(), effectiveReaderToolbar(Settings()))
            ToolbarStore.replace(ToolbarRecord(readerToolbar = layout))
            assertEquals(layout, effectiveReaderToolbar(Settings()))
            ToolbarStore.replace(ToolbarRecord(readerToolbar = replyOnly))
            assertEquals(replyOnly, effectiveReaderToolbar(Settings()))
        } finally {
            ToolbarStore.replace(previous)
        }
    }

    @Test
    fun composePostponeMovesAndMenu() {
        val layout = defaultComposeBar()
        assertEquals(emptyList<ComposeBarAction>(), layout.toolbar)
        assertEquals(listOf(ComposeBarAction.Postpone), layout.overflow)
        assertEquals(emptyList<ComposeBarAction>(), layout.hidden)
        assertEquals(
            listOf(
                ComposeMenuEntry.Action(ComposeBarAction.Postpone),
                ComposeMenuEntry.Divider,
                ComposeMenuEntry.Customize,
            ),
            composeMenu(layout),
        )
        assertEquals(layout, resetComposeBar())
        val onBar = moveComposeAction(layout, ComposeBarAction.Postpone, BarSection.Toolbar)
        assertEquals(listOf(ComposeBarAction.Postpone), onBar.toolbar)
        assertEquals(emptyList<ComposeBarAction>(), onBar.overflow)
        assertEquals(emptyList<ComposeBarAction>(), onBar.hidden)
        assertEquals(
            listOf(ComposeMenuEntry.Divider, ComposeMenuEntry.Customize),
            composeMenu(onBar),
        )
        val hidden = moveComposeAction(layout, ComposeBarAction.Postpone, BarSection.Hidden)
        assertFalse(hidden.toolbar.contains(ComposeBarAction.Postpone))
        assertFalse(hidden.overflow.contains(ComposeBarAction.Postpone))
        assertEquals(listOf(ComposeBarAction.Postpone), hidden.hidden)
        assertEquals(
            listOf(ComposeMenuEntry.Divider, ComposeMenuEntry.Customize),
            composeMenu(hidden),
        )
        assertEquals(layout, moveComposeActionBy(layout, ComposeBarAction.Postpone, 1))
        assertEquals(layout, moveComposeActionBy(layout, ComposeBarAction.Postpone, -1))
    }

    @Test
    fun dragIndexWithinAndAcrossSections() {
        val layout = IndexBarLayout(
            toolbar = listOf(IndexBarAction.Refresh, IndexBarAction.Search, IndexBarAction.Filter),
            overflow = emptyList(),
            hidden = emptyList(),
        )
        val swapped = dragIndexLayout(layout, 2, 3)
        assertEquals(
            listOf(IndexBarAction.Refresh, IndexBarAction.Filter, IndexBarAction.Search),
            swapped.toolbar,
        )
        assertEquals(emptyList<IndexBarAction>(), swapped.overflow)
        assertEquals(emptyList<IndexBarAction>(), swapped.hidden)
        val hidden = dragIndexLayout(layout, 3, 5)
        assertEquals(listOf(IndexBarAction.Refresh, IndexBarAction.Search), hidden.toolbar)
        assertEquals(emptyList<IndexBarAction>(), hidden.overflow)
        assertEquals(listOf(IndexBarAction.Filter), hidden.hidden)
        assertEquals(layout, dragIndexLayout(layout, 0, 3))
        assertEquals(layout, dragIndexLayout(layout, 1, 6))
    }

    @Test
    fun dragLandingOfTheIndexDefault() {
        val layout = IndexBarLayout(
            toolbar = listOf(IndexBarAction.Refresh, IndexBarAction.Search, IndexBarAction.Filter),
            overflow = emptyList(),
            hidden = emptyList(),
        )
        assertEquals(
            IndexBarAction.Search to BarSection.Toolbar,
            dragLanding(layout.toolbar, layout.overflow, layout.hidden, 2, 3),
        )
        assertEquals(
            IndexBarAction.Filter to BarSection.Hidden,
            dragLanding(layout.toolbar, layout.overflow, layout.hidden, 3, 5),
        )
        assertEquals(
            null,
            dragLanding(layout.toolbar, layout.overflow, layout.hidden, 0, 3),
        )
    }

    @Test
    fun dragComposeOntoTheToolbar() {
        val dragged = dragComposeLayout(defaultComposeBar(), 2, 0)
        assertEquals(listOf(ComposeBarAction.Postpone), dragged.toolbar)
        assertEquals(emptyList<ComposeBarAction>(), dragged.overflow)
        assertEquals(emptyList<ComposeBarAction>(), dragged.hidden)
    }

    @Test
    fun packToolbarRows() {
        val six = packToolbar(6, 4, 2)
        assertEquals(listOf(4, 2), six.rowSizes)
        assertFalse(six.overflowsCap)
        val eight = packToolbar(8, 3, 2)
        assertEquals(listOf(3, 5), eight.rowSizes)
        assertTrue(eight.overflowsCap)
        val three = packToolbar(3, 3, 2)
        assertEquals(listOf(3), three.rowSizes)
        assertFalse(three.overflowsCap)
        val none = packToolbar(0, 3, 2)
        assertEquals(emptyList<Int>(), none.rowSizes)
        assertFalse(none.overflowsCap)
    }

    @Test
    fun newCommandMovesOntoTheToolbarAndFaceSurvivesJson() {
        val moved = moveIndexAction(defaultIndexBar(), IndexBarAction.Expunge, BarSection.Toolbar)
        assertEquals(listOf(IndexBarAction.Search, IndexBarAction.Expunge), moved.toolbar)
        assertFalse(moved.overflow.contains(IndexBarAction.Expunge))
        assertEquals(defaultIndexBar(), parseIndexBar("T:|O:|H:"))
        assertEquals(defaultSelectionBar(), parseSelectionBar("T:|O:|H:"))
        assertEquals(defaultFolderBar(), parseFolderBar("T:|O:|H:"))
        assertEquals(defaultReaderToolbar(), parseReaderToolbar("T:|O:|H:"))
        assertEquals(defaultComposeBar(), parseComposeBar("T:|O:|H:"))
        val faced = indexFace(defaultIndexBar(), IndexBarAction.Search, ButtonFace(text = "Find", icon = "search"))
        val read = readIndexBar(indexBarJson(faced))
        assertEquals(ButtonFace("Find", "search"), read.faces[IndexBarAction.Search])
        assertEquals(listOf(IndexBarAction.Search), read.toolbar)
        val cleared = indexFace(faced, IndexBarAction.Search, ButtonFace())
        assertFalse(encodeJson(indexBarJson(cleared)).contains("\"faces\""))
        assertEquals(emptyMap<IndexBarAction, ButtonFace>(), readIndexBar(indexBarJson(cleared)).faces)
        val unknown = indexFace(defaultIndexBar(), IndexBarAction.Newest, ButtonFace(icon = "not-an-icon"))
        assertEquals(emptyMap<IndexBarAction, ButtonFace>(), readIndexBar(indexBarJson(unknown)).faces)
    }
}

private fun indexTail(layout: IndexBarLayout): List<IndexMenuEntry> =
    layout.overflow.map { IndexMenuEntry.Action(it) } + listOf(IndexMenuEntry.Divider, IndexMenuEntry.Customize)

private fun selectionTail(layout: SelectionBarLayout): List<SelectionMenuEntry> =
    layout.overflow.map { SelectionMenuEntry.Action(it) } + listOf(SelectionMenuEntry.Divider, SelectionMenuEntry.Customize)
