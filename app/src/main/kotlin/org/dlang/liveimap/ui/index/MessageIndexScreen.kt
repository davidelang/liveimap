package org.dlang.liveimap.ui.index
import org.dlang.liveimap.i18n.S
import org.dlang.liveimap.i18n.P
import org.dlang.liveimap.i18n.Phrase
import org.dlang.liveimap.i18n.phrase
import org.dlang.liveimap.settings.SettingsTreeGenerated

import org.dlang.liveimap.session.folderInfo
import org.dlang.liveimap.session.FolderAt
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.ReplyAll
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.Flag as OutlinedFlag
import org.dlang.liveimap.ui.AlertDialog
import org.dlang.liveimap.ui.ObscuredTouchFilter
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import org.dlang.liveimap.ui.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import org.dlang.liveimap.ui.help.HelpDropdownMenuItem
import org.dlang.liveimap.ui.help.HelpIconButton
import org.dlang.liveimap.ui.LocalScreenAccounts
import org.dlang.liveimap.session.Capabilities
import org.dlang.liveimap.session.ComposeKind
import org.dlang.liveimap.session.ComposeSeed
import org.dlang.liveimap.ui.compose.oppositeForwardLabel
import org.dlang.liveimap.session.IndexRow
import org.dlang.liveimap.session.MailFailure
import org.dlang.liveimap.session.sameMailbox
import org.dlang.liveimap.session.usableTrashName
import org.dlang.liveimap.session.MailSession
import org.dlang.liveimap.session.MessageRef
import org.dlang.liveimap.session.MailboxChange
import org.dlang.liveimap.session.Namespace
import org.dlang.liveimap.session.NamespaceKind
import org.dlang.liveimap.session.OpenResult
import org.dlang.liveimap.session.SelectResult
import org.dlang.liveimap.engine.TrafficLog
import org.dlang.liveimap.session.mailSession
import org.dlang.liveimap.ui.ConnectionStatusStrip
import org.dlang.liveimap.ui.DebugStatusIcon
import org.dlang.liveimap.settings.Settings
import org.dlang.liveimap.settings.SettingsHub
import org.dlang.liveimap.session.idleDroppedByServer
import org.dlang.liveimap.session.idleFallbackSeconds
import org.dlang.liveimap.settings.DeletePolicy
import org.dlang.liveimap.settings.overAskThreshold
import org.dlang.liveimap.settings.pollIntervalSeconds
import org.dlang.liveimap.settings.slowerClientSort
import org.dlang.liveimap.settings.slowerClientThread
import org.dlang.liveimap.settings.slowerPoll
import org.dlang.liveimap.settings.SettingsStore
import org.dlang.liveimap.settings.DataStoreSettingsStore
import org.dlang.liveimap.settings.DateFormat
import org.dlang.liveimap.settings.FolderView
import org.dlang.liveimap.settings.SortKey
import org.dlang.liveimap.settings.StartRule
import org.dlang.liveimap.settings.ThreadIndexStyle
import org.dlang.liveimap.settings.SwipeAction
import org.dlang.liveimap.settings.startRuleChoices
import org.dlang.liveimap.settings.startRuleFor
import org.dlang.liveimap.settings.startRuleIsRecent
import org.dlang.liveimap.settings.SwipeBinding
import org.dlang.liveimap.ui.folder.FolderListModel
import org.dlang.liveimap.ui.folder.nextUnseenFolder
import org.dlang.liveimap.ui.mailBarInsets
import org.dlang.liveimap.ui.mailScreenInsets
import org.dlang.liveimap.ui.toolbar.BarActionControl
import org.dlang.liveimap.ui.toolbar.ButtonFace
import org.dlang.liveimap.ui.toolbar.IndexBarAction
import org.dlang.liveimap.ui.toolbar.IndexMenuEntry
import org.dlang.liveimap.ui.toolbar.SelectionBarAction
import org.dlang.liveimap.ui.toolbar.SelectionMenuEntry
import org.dlang.liveimap.ui.toolbar.ToolbarIconRows
import org.dlang.liveimap.ui.toolbar.indexDefaultIcon
import org.dlang.liveimap.ui.toolbar.indexMenuTail
import org.dlang.liveimap.ui.toolbar.selectionDefaultIcon
import org.dlang.liveimap.ui.toolbar.selectionMenuTail
import org.dlang.liveimap.ui.toolbar.toolbarExpandedHeight
import java.time.DateTimeException
import java.time.Instant
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.TemporalAccessor
import java.time.temporal.TemporalField
import java.time.temporal.UnsupportedTemporalTypeException

private val indexFlags = listOf("\\Seen", "\\Answered", "\\Flagged", "\\Deleted")

private enum class FilterRole {
    Criterion,
    All,
    Narrow,
    Widen,
}

private data class FilterChoice(
    val labelRes: Phrase,
    val kind: String = "",
    val needsValue: Boolean = false,
    val role: FilterRole = FilterRole.Criterion,
)

private data class PendingDelete(
    val uids: List<Long>,
    val allMailbox: Boolean,
    val fromSwipe: Boolean,
    /** F105: folder of a cross-folder search hit ("" = this index's folder). */
    val rowMailbox: String = "",
    /** F105: selected hits from other folders, (folder, UID). */
    val hits: List<Pair<String, Long>> = emptyList(),
    /** Home-folder policy at the moment the prompt opened. */
    val policy: DeletePolicy = DeletePolicy.DeletePermanently,
    /** Confirm of a Trash hit: permanent only for Trash, [policy] for the home folder. */
    val permanentOnlyInTrash: Boolean = false,
    /** Set when the saved policy cannot run on this server. */
    val warn: String = "",
)

private val filterChoices = listOf(
    FilterChoice(phrase("All"), role = FilterRole.All),
    FilterChoice(phrase("New"), "New"),
    FilterChoice(phrase("Not new"), "NotNew"),
    FilterChoice(phrase("Deleted"), "Deleted"),
    FilterChoice(phrase("Not deleted"), "NotDeleted"),
    FilterChoice(phrase("Answered"), "Answered"),
    FilterChoice(phrase("Not answered"), "NotAnswered"),
    FilterChoice(phrase("Important"), "Important"),
    FilterChoice(phrase("Not important"), "NotImportant"),
    FilterChoice(phrase("Forwarded"), "Forwarded"),
    FilterChoice(phrase("Not forwarded"), "NotForwarded"),
    FilterChoice(phrase("to me"), ToMeFilter),
    FilterChoice(phrase("From"), "From", needsValue = true),
    FilterChoice(phrase("To"), "To", needsValue = true),
    FilterChoice(phrase("Cc"), "Cc", needsValue = true),
    FilterChoice(phrase("Subject"), "Subject", needsValue = true),
    FilterChoice(phrase("All text"), "Text", needsValue = true),
    FilterChoice(phrase("Recipient"), "Recipient", needsValue = true),
    FilterChoice(phrase("Participant"), "Participant", needsValue = true),
    FilterChoice(phrase("Since"), "Since", needsValue = true),
    FilterChoice(phrase("Before"), "Before", needsValue = true),
    FilterChoice(phrase("On", name = "index_filter_on"), "On", needsValue = true),
    FilterChoice(phrase("Age"), "Age", needsValue = true),
    FilterChoice(phrase("Larger"), "Larger", needsValue = true),
    FilterChoice(phrase("Smaller"), "Smaller", needsValue = true),
    FilterChoice(phrase("Keyword"), "Keyword", needsValue = true),
    FilterChoice(phrase("Not keyword"), "NotKeyword", needsValue = true),
    FilterChoice(phrase("Narrow"), role = FilterRole.Narrow),
    FilterChoice(phrase("Widen"), role = FilterRole.Widen),
)

@Composable
private fun IndexFilterMenu(
    expanded: Boolean,
    filterActive: Boolean,
    canWiden: Boolean,
    onDismiss: () -> Unit,
    onShowAll: () -> Unit,
    onNarrow: () -> Unit,
    onWiden: () -> Unit,
    onNeedsValue: (FilterChoice) -> Unit,
    onCriterion: (String, String) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        ObscuredTouchFilter()
        for (choice in filterChoices) {
            val label = S(choice.labelRes)
            val enabled = when (choice.role) {
                FilterRole.Narrow -> filterActive
                FilterRole.Widen -> canWiden
                else -> true
            }
            HelpDropdownMenuItem(
                label = label,
                help = S("Limits the list to this criterion."),
                page = "messages.html",
                text = { Text(label) },
                enabled = enabled,
                onClick = {
                    onDismiss()
                    when (choice.role) {
                        FilterRole.All -> onShowAll()
                        FilterRole.Narrow -> if (filterActive) onNarrow()
                        FilterRole.Widen -> if (canWiden) onWiden()
                        FilterRole.Criterion -> {
                            if (choice.needsValue) onNeedsValue(choice)
                            else onCriterion(choice.kind, label)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun indexActionTitle(action: IndexBarAction): String = when (action) {
    IndexBarAction.Newest -> S("Newest")
    IndexBarAction.Oldest -> S("Oldest")
    IndexBarAction.Arrival -> S("Arrival")
    IndexBarAction.Date -> S("Date")
    IndexBarAction.From -> S("From")
    IndexBarAction.Subject -> S("Subject")
    IndexBarAction.To -> S("To")
    IndexBarAction.Cc -> S("Cc")
    IndexBarAction.Size -> S("Size")
    IndexBarAction.Thread -> S("Thread")
    IndexBarAction.OrderedSubject -> S("Ordered subject")
    IndexBarAction.OpenAt -> S("Open this folder at…", name = "label_open_at")
    IndexBarAction.Expunge -> S("Expunge…")
    IndexBarAction.SelectAll -> S("Select all")
    IndexBarAction.FolderInfo -> S("Folder info")
    IndexBarAction.Jump -> S("Jump to number…")
    IndexBarAction.NextUnread -> S("Next unread")
    IndexBarAction.MarkAllRead -> S("Mark all read")
    IndexBarAction.Refresh -> S("Refresh")
    IndexBarAction.Search -> S("Search")
    IndexBarAction.Filter -> S("Filter")
}

@Composable
private fun indexActionHelp(action: IndexBarAction): String = when (action) {
    IndexBarAction.Newest, IndexBarAction.Oldest -> S("Sorts in this direction.")
    IndexBarAction.Arrival, IndexBarAction.Date, IndexBarAction.From, IndexBarAction.Subject,
    IndexBarAction.To, IndexBarAction.Cc, IndexBarAction.Size, IndexBarAction.Thread,
    IndexBarAction.OrderedSubject,
    -> S("Sorts by this field.")
    IndexBarAction.OpenAt -> S("Chooses where the index opens.")
    IndexBarAction.Expunge -> S("Removes messages marked deleted.")
    IndexBarAction.SelectAll -> S("Selects every message in the list.")
    IndexBarAction.FolderInfo -> S("Shows this folder's counts.")
    IndexBarAction.Jump -> S("Jumps to a message number.")
    IndexBarAction.NextUnread -> S("Opens the next unread message.")
    IndexBarAction.MarkAllRead -> S("Marks the messages in this folder read.")
    IndexBarAction.Refresh -> S("Reloads this folder.")
    IndexBarAction.Search -> S("Opens search.")
    IndexBarAction.Filter -> S("Opens the filter choices.")
}

data class IndexAppearance(
    val alpha: Float,
    val strikethrough: Boolean,
)

private val localIndexDate = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
private val sameDayIndexDate = DateTimeFormatter.ofPattern("HH:mm")
private val sameYearIndexDate = DateTimeFormatter.ofPattern("MMM d")
private val otherYearIndexDate = DateTimeFormatter.ofPattern("MMM yyyy")

private const val relativeNowSeconds = 45L
private const val minuteSeconds = 60L
private const val hourSeconds = 3600L
private const val daySeconds = 86400L
private const val relativeDayLimit = 7L

fun formatIndexDate(
    epochSeconds: Long,
    format: DateFormat,
    pattern: String,
    nowEpoch: Long,
    zone: ZoneId,
    nowWord: String,
    minWord: String,
    hourWord: String,
    hoursWord: String,
    dayWord: String,
    daysWord: String,
    agoPhrase: String,
    aheadPhrase: String,
    badPattern: String,
): String {
    if (epochSeconds == 0L) return ""
    val whenZoned = Instant.ofEpochSecond(epochSeconds).atZone(zone)
    val nowZoned = Instant.ofEpochSecond(nowEpoch).atZone(zone)
    return when (format) {
        DateFormat.Local -> localIndexDate.format(whenZoned)
        DateFormat.Short -> shortIndexDate(whenZoned, nowZoned)
        DateFormat.Relative -> relativeIndexDate(
            epochSeconds,
            whenZoned,
            nowEpoch,
            nowZoned,
            nowWord,
            minWord,
            hourWord,
            hoursWord,
            dayWord,
            daysWord,
            agoPhrase,
            aheadPhrase,
        )
        DateFormat.Custom -> customIndexDate(whenZoned, pattern, badPattern)
    }
}

private fun shortIndexDate(whenZoned: ZonedDateTime, nowZoned: ZonedDateTime): String {
    val formatter = when {
        whenZoned.toLocalDate() == nowZoned.toLocalDate() -> sameDayIndexDate
        whenZoned.year == nowZoned.year -> sameYearIndexDate
        else -> otherYearIndexDate
    }
    return formatter.format(whenZoned)
}

private fun relativeIndexDate(
    epochSeconds: Long,
    whenZoned: ZonedDateTime,
    nowEpoch: Long,
    nowZoned: ZonedDateTime,
    nowWord: String,
    minWord: String,
    hourWord: String,
    hoursWord: String,
    dayWord: String,
    daysWord: String,
    agoPhrase: String,
    aheadPhrase: String,
): String {
    val delta = epochSeconds - nowEpoch
    val magnitude = if (delta < 0L) -delta else delta
    if (magnitude < relativeNowSeconds) return nowWord
    if (magnitude >= relativeDayLimit * daySeconds) return shortIndexDate(whenZoned, nowZoned)
    val days = magnitude / daySeconds
    if (days >= 1L) return relativeUnit(delta < 0L, days, dayWord, daysWord, agoPhrase, aheadPhrase)
    val hours = magnitude / hourSeconds
    if (hours >= 1L) return relativeUnit(delta < 0L, hours, hourWord, hoursWord, agoPhrase, aheadPhrase)
    val minutes = (magnitude / minuteSeconds).coerceAtLeast(1L)
    return relativeUnit(delta < 0L, minutes, minWord, minWord, agoPhrase, aheadPhrase)
}

private fun relativeUnit(
    past: Boolean,
    count: Long,
    one: String,
    many: String,
    agoPhrase: String,
    aheadPhrase: String,
): String {
    val unit = if (count == 1L) one else many
    val phrase = if (past) agoPhrase else aheadPhrase
    return phrase.format(count, unit)
}

private class CustomFormatterSlot(val pattern: String, val formatter: DateTimeFormatter)

private val customFormatterSlot = java.util.concurrent.atomic.AtomicReference<CustomFormatterSlot?>(null)

internal fun cachedCustomFormatter(pattern: String): DateTimeFormatter? {
    if (pattern.isEmpty()) return null
    val current = customFormatterSlot.get()
    if (current != null && current.pattern == pattern) return current.formatter
    val created = try {
        DateTimeFormatter.ofPattern(pattern)
    } catch (error: IllegalArgumentException) {
        return null
    }
    customFormatterSlot.set(CustomFormatterSlot(pattern, created))
    return created
}

/** One slot: a new pattern replaces the previous formatter. */
internal fun cachedCustomFormatterCount(): Int = if (customFormatterSlot.get() == null) 0 else 1

@Composable
private fun rememberIndexFormatter(pattern: String): DateTimeFormatter? =
    remember(pattern) { cachedCustomFormatter(pattern) }

private fun customIndexDate(whenZoned: ZonedDateTime, pattern: String, badPattern: String): String {
    if (pattern.isEmpty()) return badPattern
    val formatter = cachedCustomFormatter(pattern) ?: return badPattern
    return try {
        val formatted = formatter.format(whenZoned)
        if (formatted.isEmpty()) badPattern else formatted
    } catch (error: DateTimeException) {
        badPattern
    }
}

fun indexAppearance(flags: Set<String>): IndexAppearance {
    val seen = "\\Seen" in flags
    val deleted = "\\Deleted" in flags
    return IndexAppearance(
        alpha = if (seen) 0.55f else 1f,
        strikethrough = deleted,
    )
}

fun indexStatusDescription(
    flags: Set<String>,
    toMe: Boolean,
    hasAttachment: Boolean,
    statusForward: String,
    statusAnswer: String,
    statusFlag: String,
    statusMine: String,
    statusFile: String,
): String {
    val parts = ArrayList<String>(4)
    if ("\$Forwarded" in flags) {
        parts.add(statusForward)
    } else if ("\\Answered" in flags) {
        parts.add(statusAnswer)
    }
    if ("\\Flagged" in flags) parts.add(statusFlag)
    if (toMe) parts.add(statusMine)
    if (hasAttachment) parts.add(statusFile)
    return parts.joinToString(", ")
}

/**
 * A row's number, Pine style: its 1-based position in the current sort/thread/filter order, not its IMAP sequence
 * number. The held window starts at anchorPage * indexPage() in that order; thread members are not numbered.
 */
fun rowPosition(anchorPage: Int, indexInWindow: Int): Int = anchorPage * indexPage() + indexInWindow + 1

fun existsColumnChars(exists: Int): Int = if (exists <= 0) 1 else exists.toString().length

internal fun indexMatchCountText(shown: Int, folderExists: Int, searchActive: Boolean, scope: SearchScope): String {
    if (searchActive && (scope == SearchScope.Subtree || scope == SearchScope.Subscribed || scope == SearchScope.All)) {
        return shown.toString()
    }
    val total = if (folderExists > 0) folderExists else shown
    return "$shown of $total"
}

data class DateColumnWords(
    val now: String,
    val min: String,
    val hours: String,
    val days: String,
    val ago: String,
    val badPattern: String,
)

private val dateSampleZone: ZoneId = ZoneId.of("UTC")
private val dateSampleInstant: Instant = Instant.parse("2024-12-30T23:59:00Z")
private const val dateSampleYear = 2024

fun dateColumnSamples(format: DateFormat, pattern: String, words: DateColumnWords): List<String> {
    return when (format) {
        DateFormat.Local -> listOf(localDateSample())
        DateFormat.Short -> shortDateSamples()
        DateFormat.Relative -> relativeDateSamples(words)
        DateFormat.Custom -> customDateSamples(pattern, words.badPattern)
    }
}

private fun customDateSamples(pattern: String, badPattern: String): List<String> {
    val out = ArrayList<String>()
    for (month in Month.entries) addCustomDateSample(out, pattern, badPattern, month.value, 28, 23, 59)
    for (day in 23..29) addCustomDateSample(out, pattern, badPattern, 12, day, 23, 59)
    addCustomDateSample(out, pattern, badPattern, 12, 30, 9, 0)
    addCustomDateSample(out, pattern, badPattern, 12, 30, 23, 59)
    return if (out.isEmpty()) listOf(badPattern) else out
}

private fun addCustomDateSample(
    out: MutableList<String>,
    pattern: String,
    badPattern: String,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
) {
    val whenZoned = ZonedDateTime.of(dateSampleYear, month, day, hour, minute, 0, 0, dateSampleZone)
    val text = customIndexDate(whenZoned, pattern, badPattern)
    if (text != badPattern && text !in out) out.add(text)
}

private fun localDateSample(): String = localIndexDate.format(dateSampleInstant.atZone(dateSampleZone))

private fun shortDateSamples(): List<String> {
    val out = ArrayList<String>(25)
    out.add(sameDayIndexDate.format(dateSampleInstant.atZone(dateSampleZone)))
    for (month in Month.entries) out.add(monthFieldSample(sameYearIndexDate, month))
    for (month in Month.entries) out.add(monthFieldSample(otherYearIndexDate, month))
    return out
}

private fun relativeDateSamples(words: DateColumnWords): List<String> {
    val out = ArrayList<String>(29)
    out.add(words.now)
    out.add(words.ago.format(59L, words.min))
    out.add(words.ago.format(23L, words.hours))
    out.add(words.ago.format(6L, words.days))
    out.addAll(shortDateSamples())
    return out
}

private fun monthFieldSample(formatter: DateTimeFormatter, month: Month): String {
    return formatter.format(MonthDayYear(month.value, 30, dateSampleYear))
}

private class MonthDayYear(
    private val month: Int,
    private val day: Int,
    private val year: Int,
) : TemporalAccessor {
    override fun isSupported(field: TemporalField): Boolean = when (field) {
        ChronoField.MONTH_OF_YEAR,
        ChronoField.DAY_OF_MONTH,
        ChronoField.YEAR,
        ChronoField.YEAR_OF_ERA,
        ChronoField.ERA,
        -> true
        else -> false
    }

    override fun getLong(field: TemporalField): Long = when (field) {
        ChronoField.MONTH_OF_YEAR -> month.toLong()
        ChronoField.DAY_OF_MONTH -> day.toLong()
        ChronoField.YEAR, ChronoField.YEAR_OF_ERA -> year.toLong()
        ChronoField.ERA -> 1L
        else -> throw UnsupportedTemporalTypeException(field.toString())
    }
}

@Composable
private fun IndexStatusColumn(
    row: IndexRow,
    description: String,
    modifier: Modifier = Modifier,
) {
    val forwarded = "\$Forwarded" in row.flags
    val answered = "\\Answered" in row.flags
    val flagged = "\\Flagged" in row.flags
    val flaggedColor = MaterialTheme.colorScheme.error
    val toMeColor = MaterialTheme.colorScheme.primary
    val columnModifier = if (description.isEmpty()) {
        modifier
    } else {
        modifier.semantics { contentDescription = description }
    }
    Row(columnModifier, verticalAlignment = Alignment.Top) {
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            val icon = when {
                forwarded -> Icons.AutoMirrored.Filled.Forward
                answered -> Icons.AutoMirrored.Filled.Reply
                else -> null
            }
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Box(Modifier.size(10.dp), contentAlignment = Alignment.Center) {
            when {
                flagged && row.toMe -> {
                    Box(Modifier.size(10.dp).background(toMeColor, CircleShape))
                    Box(Modifier.size(6.dp).background(flaggedColor, CircleShape))
                }
                flagged -> Box(Modifier.size(10.dp).background(flaggedColor, CircleShape))
                row.toMe -> Box(Modifier.size(10.dp).background(toMeColor, CircleShape))
            }
        }
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            if (row.hasAttachment) {
                Icon(
                    imageVector = Icons.Filled.AttachFile,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private class SnapshotSync {
    var block: () -> Unit = {}
}

fun emptyIndexText(
    query: String,
    mailbox: String,
    emptySentence: String,
    queryFormat: String,
): String {
    if (query.isBlank()) return emptySentence
    return queryFormat.format(query, mailbox)
}

internal class IndexScreenHeld : ViewModel() {
    var searchField by mutableStateOf(SimpleSearchField.Subject)
    var model: IndexModel? = null
    var boundMailbox: String? = null
    var boundSession: MailSession? = null
    val rowsState = mutableStateOf<List<IndexRow>>(emptyList())
    val selectedState = mutableStateOf<List<MessageRef>>(emptyList())
    /** F105: multi-selected hits from other folders. A bare UID would name this folder's mail. */
    val selectedHitsState = mutableStateOf<Set<MessageRef>>(emptySet())
    val allMailboxState = mutableStateOf(false)
    var anchorUid: MessageRef? = null
    var anchorOffset: Int = 0
    var windowReady: Boolean = false
    var recordAnchor: Boolean = true
    /** The open message. Not a checked row, and not the scroll anchor. */
    var cursorUid by mutableStateOf<Long?>(null)
    var revealUid by mutableStateOf<Long?>(null)
    var viewToken: Int = -1
    var seenMark: Int = 0
    var headingLeaf: String = ""
    var headingParent: String = ""
    val expandedThreadsState = mutableStateOf<Set<MessageRef>>(emptySet())

    fun bind(session: MailSession, store: SettingsStore, mailbox: String, accountId: String): IndexModel {
        val current = model
        if (current != null && boundMailbox == mailbox && boundSession === session) return current
        val created = IndexModel(session, store, mailbox)
        created.longSearchLinks = { account, box ->
            org.dlang.liveimap.engine.LibetpanLongSearchLink(account, accountId, FolderAt(box, created.listedEpoch(box)))
        }
        model = created
        boundSession = session
        boundMailbox = mailbox
        rowsState.value = emptyList()
        selectedState.value = emptyList()
        selectedHitsState.value = emptySet()
        allMailboxState.value = false
        anchorUid = null
        anchorOffset = 0
        windowReady = false
        recordAnchor = true
        cursorUid = null
        revealUid = null
        seenMark = 0
        headingLeaf = ""
        headingParent = ""
        expandedThreadsState.value = emptySet()
        return created
    }

    override fun onCleared() {
        dropLoaded()
    }

    fun dropLoaded() {
        model = null
        boundSession = null
        boundMailbox = null
        rowsState.value = emptyList()
        selectedState.value = emptyList()
        selectedHitsState.value = emptySet()
        allMailboxState.value = false
        anchorUid = null
        anchorOffset = 0
        windowReady = false
        recordAnchor = true
        cursorUid = null
        revealUid = null
        seenMark = 0
        headingLeaf = ""
        headingParent = ""
        expandedThreadsState.value = emptySet()
    }
}

@Composable
private fun simpleSearchLabel(field: SimpleSearchField): String = when (field) {
    SimpleSearchField.Subject -> S("Subject")
    SimpleSearchField.From -> S("From")
    SimpleSearchField.To -> S("To")
    SimpleSearchField.Cc -> S("Cc")
    SimpleSearchField.Participant -> S("Participating")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageIndexScreen(
    mailbox: String,
    onOpen: (MessageRef, Int) -> Unit,
    onCompose: (ComposeSeed) -> Unit,
    onBack: (String?) -> Unit,
    onCustomize: () -> Unit = {},
    onCustomizeSelection: () -> Unit = {},
    watchMailbox: Boolean = true,
    onAdvanced: () -> Unit = {},
    advancedQuery: String? = null,
    advancedScope: SearchScope = SearchScope.Current,
    onAdvancedConsumed: () -> Unit = {},
    onOpenFolder: (String) -> Unit = {},
    markKey: String = "",
    onCloseMessage: () -> Unit = {},
    reloadToken: Int = 0,
    messageOpen: Boolean = false,
) {
    val appContext = LocalContext.current.applicationContext
    val store = remember { DataStoreSettingsStore(appContext) }
    // F121: the account is fixed per screen (saved with its back-stack entry); a drawer switch never rebinds it
    var accountId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (accountId == null) accountId = store.chosenAccountId()
    }
    val id = accountId
    if (id.isNullOrEmpty()) return
    MessageIndexLoaded(
        accountId = id,
        store = remember(id) { store.forAccount(id) },
        mailbox = mailbox,
        onOpen = onOpen,
        onCompose = { seed -> onCompose(seed.copy(accountId = id)) }, // F121: compose in this account
        onBack = onBack,
        onCustomize = onCustomize,
        onCustomizeSelection = onCustomizeSelection,
        watchMailbox = watchMailbox,
        onAdvanced = onAdvanced,
        advancedQuery = advancedQuery,
        advancedScope = advancedScope,
        onAdvancedConsumed = onAdvancedConsumed,
        onOpenFolder = onOpenFolder,
        markKey = markKey,
        onCloseMessage = onCloseMessage,
        reloadToken = reloadToken,
        messageOpen = messageOpen,
    )
}

/** Unkeyed index state. One remember, so the screen method stays inside the code-unit budget. */
private class IndexScreenMemory(
    reuseWindow: Boolean,
    model: IndexModel,
    held: IndexScreenHeld,
) {
    val cancelSearch = mutableStateOf(false)
    val searchProgress = mutableStateOf<String?>(null)
    val loading = mutableStateOf(!reuseWindow)
    val longProgress = mutableStateOf<org.dlang.liveimap.session.SearchProgress?>(null)
    val banner = mutableStateOf<String?>(null)
    val fetchNotice = mutableStateOf(if (reuseWindow) model.notice else null)
    val loadToken = mutableIntStateOf(0)
    val snackEvent = mutableIntStateOf(0)
    val snackMessage = mutableStateOf("")
    val pendingNew = mutableIntStateOf(if (reuseWindow) model.pendingNew else 0)
    val newMailUnnumbered = mutableStateOf(reuseWindow && model.newMailUnnumbered)
    val userMovedSincePill = mutableStateOf(false)
    val lastReported = mutableStateOf<String?>(null)
    val view = mutableStateOf(if (reuseWindow) model.view else FolderView(SortKey.Arrival, true))
    val account = mutableStateOf(if (reuseWindow) model.account else Settings())
    val menuKeys = mutableStateOf(model.menuKeys)
    val anchorPage = mutableStateOf(if (reuseWindow) model.anchorPage else 0)
    val connected = mutableStateOf(reuseWindow)
    val menuOpen = mutableStateOf(false)
    val iconRows = mutableIntStateOf(1)
    val openAt = mutableStateOf(false)
    val searchFieldOpen = mutableStateOf(false)
    val saveNameOpen = mutableStateOf(false)
    val saveName = mutableStateOf("")
    val savedOpen = mutableStateOf(false)
    val savedItems = mutableStateOf<List<SavedSearch>>(emptyList())
    val filterOpen = mutableStateOf(false)
    val filterActive = mutableStateOf(reuseWindow && model.filterActive)
    val canWiden = mutableStateOf(reuseWindow && model.canWiden)
    val narrowArmed = mutableStateOf(false)
    val prompt = mutableStateOf<FilterChoice?>(null)
    val promptText = mutableStateOf("")
    val filters = mutableStateOf(if (reuseWindow) model.filters else emptyList())
    val summaries = mutableStateOf(if (reuseWindow) model.summaries else emptyMap())
    val threadMembers = mutableStateOf(if (reuseWindow) model.threadMembers else emptyMap())
    val threadHidden = mutableStateOf(if (reuseWindow) model.threadHidden else emptyMap())
    val threadDepth = mutableStateOf(if (reuseWindow) model.threadDepth else emptyMap())
    val refreshing = mutableStateOf(false)
    val threadAsk = mutableStateOf<FolderView?>(null)
    val threadAskFromConnect = mutableStateOf(false)
    val threadExists = mutableIntStateOf(0)
    val fallbackAsk = mutableStateOf<FolderView?>(null)
    val fallbackAskFromConnect = mutableStateOf(false)
    val fallbackExists = mutableIntStateOf(0)
    val sortAsk = mutableStateOf<FolderView?>(null)
    val sortAskFromConnect = mutableStateOf(false)
    val sortExists = mutableIntStateOf(0)
    val searchAsk = mutableStateOf<String?>(null)
    val searchExists = mutableIntStateOf(0)
    val savingSkip = mutableStateOf(false)
    val multiSelect = mutableStateOf(
        reuseWindow && (held.selectedState.value.isNotEmpty() || held.allMailboxState.value),
    )
    val mailboxExists = mutableIntStateOf(0)
    val selectionMore = mutableStateOf(false)
    val confirmExpunge = mutableStateOf(false)
    val confirmMarkAllRead = mutableStateOf(false)
    val pendingExpungeUids = mutableStateOf<List<MessageRef>?>(null)
    val pendingPermanent = mutableStateOf<PendingDelete?>(null)
    val folderInfo = mutableStateOf<SelectResult?>(null)
    val jumpOpen = mutableStateOf(false)
    val jumpText = mutableStateOf("")
    val nextFolderTarget = mutableStateOf<String?>(null)
    val leavingIndex = mutableStateOf(false)
    val undoOffer = mutableStateOf<MailUndo?>(null)
    val undoToken = mutableIntStateOf(0)
    val snackMode = mutableStateOf("retry")
    val flagUid = mutableStateOf<MessageRef?>(null)
    val allowNewer = mutableStateOf(true)
}

@Composable
private fun rememberIndexMemory(
    reuseWindow: Boolean,
    model: IndexModel,
    held: IndexScreenHeld,
): IndexScreenMemory = remember { IndexScreenMemory(reuseWindow, model, held) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageIndexLoaded(
    accountId: String,
    store: SettingsStore,
    mailbox: String,
    onOpen: (MessageRef, Int) -> Unit,
    onCompose: (ComposeSeed) -> Unit,
    onBack: (String?) -> Unit,
    onCustomize: () -> Unit = {},
    onCustomizeSelection: () -> Unit = {},
    watchMailbox: Boolean = true,
    onAdvanced: () -> Unit = {},
    advancedQuery: String? = null,
    advancedScope: SearchScope = SearchScope.Current,
    onAdvancedConsumed: () -> Unit = {},
    onOpenFolder: (String) -> Unit = {},
    markKey: String = "",
    onCloseMessage: () -> Unit = {},
    reloadToken: Int = 0,
    messageOpen: Boolean = false,
) {
    LocalScreenAccounts.current.Register(accountId)
    val appContext = LocalContext.current.applicationContext
    val emptyIndexSentence = S("No messages")
    val emptyIndexQueryFormat = S(LocalContext.current, "No messages match “%1\$s” in %2\$s")
    val indexNow = S("now")
    val indexMin = S("min")
    val indexHour = S("hour")
    val indexHours = S("hours")
    val indexDay = S("day")
    val indexDays = S("days")
    val indexAgo = S("%1\$d %2\$s ago")
    val indexAhead = S("in %1\$d %2\$s")
    val notConnected = S("not connected")
    val indexBadPattern = S("bad date pattern")
    val session = remember(accountId) { mailSession(accountId) }
    val folderList = remember { FolderListModel(session, store) }
    val connectionState by session.connectionState.collectAsState()
    val debugStatus by TrafficLog.debugStatus.collectAsState()
    val held = viewModel<IndexScreenHeld>()
    // A higher layer covers this one without popping it. Drop only for a real reload or when the entry is cleared.
    if (reloadToken != held.viewToken) {
        if (held.viewToken >= 0) held.dropLoaded()
        held.viewToken = reloadToken
    }
    val model = held.bind(session, store, mailbox, accountId)
    val reuseWindow = held.windowReady && held.boundMailbox == mailbox
    val markNote = if (markKey.isEmpty()) null else IndexMarks.notes[markKey]
    SideEffect {
        val note = markNote ?: return@SideEffect
        if (note.token == held.seenMark) return@SideEffect
        held.seenMark = note.token
        held.cursorUid = note.uid
        if (note.reveal) held.revealUid = note.uid
    }
    remember {
        if (reuseWindow && held.anchorUid != null) held.recordAnchor = false
        true
    }
    val scope = rememberCoroutineScope()
    // Screen-scope turn for long search. A later search joins the earlier job; this is not the model queue.
    val longSearchTail = remember { LongSearchTail() }
    val modelOps = remember { Channel<suspend () -> Unit>(Channel.UNLIMITED) }
    remember {
        scope.launch {
            for (op in modelOps) {
                op()
            }
        }
        true
    }
    fun enqueueModel(block: suspend () -> Unit) {
        modelOps.trySend(block)
    }
    suspend fun onModelQueue(block: suspend () -> Unit) {
        suspendCancellableCoroutine { cont ->
            modelOps.trySend {
                try {
                    block()
                    if (cont.isActive) cont.resume(Unit)
                } catch (error: Throwable) {
                    if (cont.isActive) cont.resumeWithException(error)
                }
            }
        }
    }
    val mem = rememberIndexMemory(reuseWindow, model, held)
    val cancelSearch = mem.cancelSearch
    var searchProgress by mem.searchProgress
    val watchRecovery = remember { WatchBackoff() }
    val indexWatch = remember { arrayOfNulls<Job>(1) }
    val sync = remember { SnapshotSync() }
    val anchorAt = if (reuseWindow && held.anchorUid != null) {
        anchorIndex(
            buildIndexEntries(
                held.rowsState.value,
                held.expandedThreadsState.value,
                model.threadMembers,
                model.threadHidden,
                model.threadDepth,
                model.anchorPage,
            ),
            held.anchorUid!!.uid,
        )
    } else {
        -1
    }
    val listState = rememberLazyListState(
        if (anchorAt >= 0) anchorAt else 0,
        if (anchorAt >= 0) held.anchorOffset else 0,
    )
    var rows by held.rowsState
    var loading by mem.loading
    var longProgress by mem.longProgress
    DisposableEffect(model) {
        model.onSearchProgress = { longProgress = it }
        onDispose { model.onSearchProgress = null }
    }
    var banner by mem.banner
    var fetchNotice by mem.fetchNotice
    var loadToken by mem.loadToken
    var snackEvent by mem.snackEvent
    var snackMessage by mem.snackMessage
    var pendingNew by mem.pendingNew
    var newMailUnnumbered by mem.newMailUnnumbered
    val userMovedSincePill = mem.userMovedSincePill
    var lastReported by mem.lastReported
    val snackbarHostState = remember { SnackbarHostState() }
    var view by mem.view
    var account by mem.account
    var menuKeys by mem.menuKeys
    var anchorPage by mem.anchorPage
    var connected by mem.connected
    var menuOpen by mem.menuOpen
    var iconRows by mem.iconRows
    var openAt by mem.openAt
    var heading by remember(mailbox) {
        mutableStateOf(
            if (reuseWindow) MailboxTitle(held.headingLeaf, held.headingParent) else MailboxTitle(mailbox, ""),
        )
    }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchFieldOpen by mem.searchFieldOpen
    var query by rememberSaveable { mutableStateOf("") }
    var saveNameOpen by mem.saveNameOpen
    var saveName by mem.saveName
    var savedOpen by mem.savedOpen
    var savedItems by mem.savedItems
    var filterOpen by mem.filterOpen
    var filterActive by mem.filterActive
    var canWiden by mem.canWiden
    var narrowArmed by mem.narrowArmed
    var prompt by mem.prompt
    var promptText by mem.promptText
    var filters by mem.filters
    var summaries by mem.summaries
    var threadMembers by mem.threadMembers
    var threadHidden by mem.threadHidden
    var threadDepth by mem.threadDepth
    var refreshing by mem.refreshing
    var threadAsk by mem.threadAsk
    var threadAskFromConnect by mem.threadAskFromConnect
    var threadExists by mem.threadExists
    var threadConfirmed by rememberSaveable(mailbox) { mutableStateOf(false) }
    var fallbackAsk by mem.fallbackAsk
    var fallbackAskFromConnect by mem.fallbackAskFromConnect
    var fallbackExists by mem.fallbackExists
    var sortAsk by mem.sortAsk
    var sortAskFromConnect by mem.sortAskFromConnect
    var sortExists by mem.sortExists
    var sortConfirmed by rememberSaveable(mailbox) { mutableStateOf(false) }
    var searchAsk by mem.searchAsk
    var searchExists by mem.searchExists
    var searchConfirmed by rememberSaveable(mailbox) { mutableStateOf(false) }
    var savingSkip by mem.savingSkip
    var expandedThreads by held.expandedThreadsState
    model.noteExpanded(expandedThreads.map { it.uid }.toSet())
    val threadChoice = remember(mailbox) { Channel<AskAnswer>(Channel.CONFLATED) }
    val fallbackChoice = remember(mailbox) { Channel<AskAnswer>(Channel.CONFLATED) }
    val sortChoice = remember(mailbox) { Channel<AskAnswer>(Channel.CONFLATED) }
    val searchChoice = remember(mailbox) { Channel<AskAnswer>(Channel.CONFLATED) }
    val sequenceMeasurer = rememberTextMeasurer()
    var multiSelect by mem.multiSelect
    var selected by held.selectedState
    var selectedHits by held.selectedHitsState
    fun foreignRow(row: IndexRow) = row.mailbox.isNotEmpty() && row.mailbox != mailbox
    var allMailbox by held.allMailboxState
    var mailboxExists by mem.mailboxExists
    var folderExists by remember(mailbox) { mutableIntStateOf(0) }
    var selectionMore by mem.selectionMore
    var confirmExpunge by mem.confirmExpunge
    var confirmMarkAllRead by mem.confirmMarkAllRead
    var pendingExpungeUids by mem.pendingExpungeUids
    var pendingPermanent by mem.pendingPermanent
    var knownTrashName by remember(mailbox) { mutableStateOf(account.trashMailbox) }
    var folderInfo by mem.folderInfo
    var jumpOpen by mem.jumpOpen
    var jumpText by mem.jumpText
    var nextFolderTarget by mem.nextFolderTarget
    var leavingIndex by mem.leavingIndex
    var undoOffer by mem.undoOffer
    var undoToken by mem.undoToken
    var snackMode by mem.snackMode
    var flagUid by mem.flagUid
    val leftToRight = LocalLayoutDirection.current == LayoutDirection.Ltr
    val anchorState = rememberUpdatedState(anchorPage)
    val watchMailboxNow = rememberUpdatedState(watchMailbox)
    val allowNewer = mem.allowNewer

    val overlayBack = confirmMarkAllRead || prompt != null || filterOpen || menuOpen || openAt || jumpOpen ||
        nextFolderTarget != null || flagUid != null || searchVisible || multiSelect || saveNameOpen
    BackHandler(enabled = overlayBack) {
        when {
            confirmMarkAllRead -> confirmMarkAllRead = false
            prompt != null -> prompt = null
            filterOpen -> filterOpen = false
            openAt -> openAt = false
            jumpOpen -> jumpOpen = false
            nextFolderTarget != null -> nextFolderTarget = null
            menuOpen -> menuOpen = false
            flagUid != null -> flagUid = null
            saveNameOpen -> saveNameOpen = false
            searchVisible -> {
                searchFieldOpen = false
                savedOpen = false
                searchVisible = false
            }
            multiSelect -> {
                multiSelect = false
                selected = emptyList()
        selectedHits = emptySet()
                selectedHits = emptySet()
                allMailbox = false
                selectionMore = false
            }
        }
    }

    fun postSnack(text: String) {
        lastReported = text
        snackMessage = text
        snackMode = "retry"
        snackEvent += 1
    }

    fun leaveIndex() {
        if (messageOpen) {
            onCloseMessage()
            return
        }
        if (leavingIndex) return
        leavingIndex = true
        scope.launch {
            try {
                session.expungeOnLeave(mailbox)
                onBack(null)
            } catch (error: CancellationException) {
                leavingIndex = false
                throw error
            } catch (error: MailFailure) {
                leavingIndex = false
                onBack(error.text)
            }
        }
    }

    BackHandler(enabled = !overlayBack) { leaveIndex() }

    LaunchedEffect(mailbox, account.trashMailbox, connected) {
        if (!connected) return@LaunchedEffect
        knownTrashName = try {
            session.knownTrash()
        } catch (error: CancellationException) {
            throw error
        } catch (_: MailFailure) {
            ""
        }
    }

    fun clearSelection() {
        multiSelect = false
        selected = emptyList()
        selectedHits = emptySet()
        allMailbox = false
        selectionMore = false
    }

    fun publishUndo(undo: MailUndo) {
        undoOffer = undo
        snackMode = "undo"
        undoToken += 1
    }

    fun homeRef(uid: Long) = MessageRef(accountId, mailbox, model.listedEpoch(mailbox), uid)

    fun hitRef(box: String, uid: Long) = MessageRef(accountId, box.ifEmpty { mailbox }, model.listedEpoch(box.ifEmpty { mailbox }), uid)

    fun rowRef(row: IndexRow): MessageRef {
        val box = row.mailbox.ifEmpty { mailbox }
        val epoch = if (row.ref.uidValidity != 0L) row.ref.uidValidity else model.listedEpoch(box)
        return MessageRef(row.ref.accountId.ifEmpty { accountId }, box, epoch, row.uid)
    }

    fun applySelectionFlags(add: Set<String>, remove: Set<String>) {
        val uids = selected.map { it.uid }
        val hits = selectedHits.map { it.mailbox to it.uid }
        val entire = allMailbox
        selectionMore = false
        enqueueModel {

            model.acrossFolders(uids, hits, entire) { u, e, folder ->
                model.changeFlags(u, add, remove, e, folder)
            }
            sync.block()
        
        }
    }

    var noteVisibleTop: () -> Unit = {}

    suspend fun scrollToIndex(rowIndex: Int) {
        if (model.rows.isEmpty()) return
        val target = rowIndex.coerceIn(0, model.rows.lastIndex)
        var lazyIndex = 0
        var seen = 0
        for (row in model.rows) {
            if (seen == target) break
            lazyIndex += 1
            if (expandedThreads.any { it.uid == row.uid }) {
                for (uid in model.threadHidden[row.uid].orEmpty()) {
                    if (model.threadMembers.containsKey(uid)) lazyIndex += 1
                }
            }
            seen += 1
        }
        listState.scrollToItem(lazyIndex)
    }

    suspend fun scrollToStart() {
        scrollToIndex(model.startIndex)
    }

    suspend fun scrollToNewestEnd() {
        scrollToIndex(model.newestHeldIndex)
    }

    fun userAtNewestEnd(): Boolean {
        if (model.view.newestFirst) return listState.firstVisibleItemIndex == 0
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo
        if (visible.isEmpty()) return model.rows.isEmpty()
        val total = info.totalItemsCount
        if (total <= 0) return true
        return visible.last().index >= total - 1
    }

    fun runUndo(offer: MailUndo?) {
        val current = offer ?: return
        undoOffer = null
        enqueueModel {

            model.undo(current)
            sync.block()
        
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    fun finishUndoExpunge(ok: Boolean) {
        if (!ok) return
        undoOffer = null
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    fun runExpunge(offer: MailUndo) {
        if (offer.source.isEmpty()) return
        if (account.askBeforeExpunge) {
            pendingExpungeUids = offer.source
            confirmExpunge = true
            return
        }
        enqueueModel {
            var ok = false

            model.expungeUids(offer.source)
            sync.block()
            ok = model.notice == null
        
            finishUndoExpunge(ok)
        }
    }

    sync.block = {
        if (model.consumeRefuseExpunge()) {
            confirmExpunge = false
            pendingExpungeUids = null
            expandedThreads = emptySet()
        }
        rows = model.rows
        fetchNotice = model.notice
        if (connected) {
            val reported = model.notice
            if (reported == null) {
                lastReported = null
            } else if (reported != lastReported) {
                postSnack(reported)
            }
        }
        view = model.view
        account = model.account
        menuKeys = model.menuKeys
        anchorPage = model.anchorPage
        filterActive = model.filterActive
        canWiden = model.canWiden
        filters = model.filters
        summaries = model.summaries
        threadMembers = model.threadMembers
        threadHidden = model.threadHidden
        threadDepth = model.threadDepth
        pendingNew = model.pendingNew
        newMailUnnumbered = model.newMailUnnumbered
    }

    fun pull() { sync.block() }

    fun showLongSearchHits(text: String, hits: List<Long>) {
        enqueueModel {
            noteVisibleTop()
            model.applyAdvancedHits(text, hits)
            pull()
            if (model.rows.isNotEmpty()) scrollToStart()
        }
    }

    fun selectAllMessages() {
        when (
            val plan = selectAllSplit(
                mailbox,
                model.selectionOrder(),
                model.orderMailboxes,
                filterActive || model.searchActive,
                model.order is WindowedOrder,
            )
        ) {
            is SelectAllPlan.Folders -> {
                allMailbox = false
                selected = plan.homeUids.asList().map { homeRef(it) }
                selectedHits = plan.foreign.map { (box, uid) -> hitRef(box, uid) }.toSet()
                multiSelect = true
            }
            is SelectAllPlan.Uids -> {
                allMailbox = false
                selected = plan.uids.asList().map { homeRef(it) }
                multiSelect = true
            }
            SelectAllPlan.EntireMailbox -> {
                enqueueModel {
                    // F107: freeze "entire folder" at UIDNEXT now; mail arriving before the confirm is not included.
                    try {
                        model.freezeAllMailbox()
                    } catch (failure: MailFailure) {
                        model.reportNotice(failure.text)
                        return@enqueueModel
                    }
                    val exists = model.shownExists() // F123
                    allMailbox = true
                    mailboxExists = exists
                    folderExists = exists
                    selected = emptyList()
                    selectedHits = emptySet()
                    multiSelect = true
                }
            }
        }
    }

    suspend fun readKnownTrash(): String {
        val trash = try {
            session.knownTrash()
        } catch (error: CancellationException) {
            throw error
        } catch (_: MailFailure) {
            ""
        }
        knownTrashName = trash
        return trash
    }

    suspend fun moveCursorForDelete(uids: Collection<Long>, entire: Boolean) {
        val decision = markedDelete(
            held.cursorUid,
            uids.toSet(),
            entire,
            account.deleteMovesToNext,
            held.cursorUid?.let {
                try {
                    OpenMessageOrder.followingAfterDeleteLoading(it)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: MailFailure) {
                    null
                }
            },
        )
        if (!decision.moved) return
        held.cursorUid = decision.nextUid
        if (decision.nextUid != null) held.revealUid = decision.nextUid
        val next = decision.nextUid
        val sequence = if (next == null) {
            null
        } else {
            try {
                OpenMessageOrder.sequence(next)
            } catch (_: MailFailure) {
                null
            }
        }
        if (decision.showNext && next != null && sequence != null) {
            onOpen(homeRef(next), sequence)
        } else if (decision.closeMessage) {
            onCloseMessage()
        }
    }

    suspend fun applyDeletePolicy(
        policy: DeletePolicy,
        uids: List<Long>,
        entire: Boolean,
        trash: String,
        hits: List<Pair<String, Long>> = emptyList(),
        permanentOnlyInTrash: Boolean = false,
    ) {
        var undo: MailUndo? = null
        val namedTrash = usableTrashName(account.trashMailbox).isNotEmpty()

        model.clearMailUndo()
        model.acrossFolders(uids, hits, entire) { u, e, folder ->
            val here = policyForListedDelete(
                policy,
                folder,
                mailbox,
                trash,
                session.featureCaps.uidPlus,
                namedTrash,
                permanentOnlyInTrash,
            )
            when (here) {
                DeletePolicy.MarkDeleted -> model.deleteMessages(u, e, folder)
                DeletePolicy.MoveToTrash -> model.moveMessages(u, trash, e, folder)
                DeletePolicy.DeletePermanently -> model.deletePermanently(u, e, folder)
            }
        }
        pull()
        undo = model.mailUndo
    
        val pending = undo
        if (pending != null) publishUndo(pending)
        moveCursorForDelete(uids + hits.map { it.second }, entire)
    }

    suspend fun finishSwipe(
        uid: Long,
        binding: SwipeBinding,
        rowMailbox: String = "",
        also: List<Long> = emptyList(),
    ) {
        var undo: MailUndo? = null

        model.clearMailUndo()
        when (val command = model.performSwipe(uid, binding, rowMailbox, also)) {
            is IndexCommand.Compose -> onCompose(command.seed)
            is IndexCommand.ShowFlags -> flagUid = homeRef(command.uid)
            IndexCommand.None -> Unit
        }
        pull()
        undo = model.mailUndo
    
        val pending = undo
        if (pending != null) publishUndo(pending)
        if (binding.action == SwipeAction.Delete) moveCursorForDelete(listOf(uid) + also, false)
    }

    fun onNewMailPill() {
        enqueueModel {

            val plainArrival = model.view.key == SortKey.Arrival &&
                !model.filterActive &&
                !model.searchActive
            if (model.threaded) {
                model.refreshListed(emptyList(), folderExists, toNewest = true)
            } else {
                model.acknowledgeNewMail()
                if (plainArrival) model.jumpToNewest()
            }
            pull()
        
            if (model.rows.isNotEmpty()) scrollToNewestEnd()
        }
    }

    fun seedExpandedFromStyle() {
        val next: Set<MessageRef> = if (model.account.threadIndexStyle == ThreadIndexStyle.Collapsed) {
            emptySet()
        } else {
            LinkedHashSet(model.order.map { homeRef(it) })
        }
        expandedThreads = next
        model.noteExpanded(next.map { it.uid }.toSet())
        model.publishMessageOrder()
    }

    fun toggleThread(root: MessageRef) {
        enqueueModel {

            val current = expandedThreads
            val opening = root !in current
            if (opening && !model.cacheThreadMembers(root.uid)) {
                pull()
                return@enqueueModel
            }
            val next = LinkedHashSet(current)
            if (opening) next.add(root) else next.remove(root)
            expandedThreads = next
            model.noteExpanded(next.map { it.uid }.toSet())
            model.publishMessageOrder()
            pull()
        
        }
    }

    fun runCriterion(kind: String, argument: String, label: String) {
        val narrow = narrowArmed
        enqueueModel {

            noteVisibleTop()
            model.applyCriterion(kind, argument, narrow, label)
            pull()
        
            if (model.notice == null) {
                narrowArmed = false
                query = ""
                searchFieldOpen = false
                searchVisible = false
            }
            if (model.rows.isNotEmpty()) scrollToStart()
        }
    }

    fun runShowAll() {
        enqueueModel {

            noteVisibleTop()
            model.showAll()
            pull()
        
            if (model.notice == null) {
                narrowArmed = false
                query = ""
                searchFieldOpen = false
                searchVisible = false
            }
            if (model.rows.isNotEmpty()) scrollToStart()
        }
    }

    fun runWiden() {
        enqueueModel {

            noteVisibleTop()
            model.widenFilter()
            pull()
        
            if (model.notice == null) narrowArmed = false
            if (model.rows.isNotEmpty()) scrollToStart()
        }
    }

    suspend fun saveAskSkip(edit: (Settings) -> Settings): Boolean {
        val loaded = try {
            store.load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            postSnack(error.message ?: notConnected)
            return false
        }
        try {
            store.update(edit) // F55: edit the current settings, not the snapshot
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            postSnack(error.message ?: notConnected)
            return false
        }
        val fresh = try {
            store.load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            postSnack(error.message ?: notConnected)
            return false
        }
        model.adoptAccount(fresh)
        account = fresh
        return true
    }

    fun finishThreadAsk(pending: FolderView, fromConnect: Boolean, answer: AskAnswer) {
        threadAsk = null
        threadAskFromConnect = false
        val continueThread = answer != AskAnswer.Cancel
        if (continueThread) threadConfirmed = true
        if (fromConnect) {
            threadChoice.trySend(answer)
            return
        }
        query = ""
        narrowArmed = false
        prompt = null
        enqueueModel {

            noteVisibleTop()
            val next = if (continueThread) pending else FolderView(SortKey.Arrival, newestFirst = true)
            model.applyView(next)
            seedExpandedFromStyle()
            pull()
        
            if (model.rows.isNotEmpty()) scrollToStart()
        }
    }

    fun resolveThreadAsk(answer: AskAnswer) {
        val pending = threadAsk ?: return
        val fromConnect = threadAskFromConnect
        if (savingSkip) return
        if (answer == AskAnswer.Always) {
            savingSkip = true
            enqueueModel {
                val saved = saveAskSkip { current ->
                    current.copy(threadAskSkip = current.threadAskSkip + mailbox)
                }
                savingSkip = false
                if (!saved) return@enqueueModel
                finishThreadAsk(pending, fromConnect, AskAnswer.Always)
            }
            return
        }
        finishThreadAsk(pending, fromConnect, answer)
    }

    fun finishFallbackAsk(pending: FolderView, fromConnect: Boolean, answer: AskAnswer) {
        fallbackAsk = null
        fallbackAskFromConnect = false
        val continueFallback = answer != AskAnswer.Cancel
        if (fromConnect) {
            enqueueModel { model.allowLargeClientFallback = continueFallback }
            fallbackChoice.trySend(answer)
            return
        }
        query = ""
        narrowArmed = false
        prompt = null
        enqueueModel {

            noteVisibleTop()
            model.allowLargeClientFallback = continueFallback
            val next = if (continueFallback) pending else FolderView(SortKey.Arrival, newestFirst = true)
            model.applyView(next)
            seedExpandedFromStyle()
            pull()
        
            if (model.rows.isNotEmpty()) scrollToStart()
        }
    }

    fun resolveFallbackAsk(answer: AskAnswer) {
        val pending = fallbackAsk ?: return
        val fromConnect = fallbackAskFromConnect
        if (savingSkip) return
        if (answer == AskAnswer.Always) {
            savingSkip = true
            enqueueModel {
                val saved = saveAskSkip { current ->
                    current.copy(fallbackAskSkip = current.fallbackAskSkip + mailbox)
                }
                savingSkip = false
                if (!saved) return@enqueueModel
                finishFallbackAsk(pending, fromConnect, AskAnswer.Always)
            }
            return
        }
        finishFallbackAsk(pending, fromConnect, answer)
    }

    fun finishSortAsk(pending: FolderView, fromConnect: Boolean, answer: AskAnswer) {
        sortAsk = null
        sortAskFromConnect = false
        val continueSort = answer != AskAnswer.Cancel
        if (continueSort) sortConfirmed = true
        if (fromConnect) {
            sortChoice.trySend(answer)
            return
        }
        query = ""
        narrowArmed = false
        prompt = null
        enqueueModel {

            noteVisibleTop()
            val next = if (continueSort) pending else FolderView(SortKey.Arrival, newestFirst = true)
            model.applyView(next)
            seedExpandedFromStyle()
            pull()
        
            if (model.rows.isNotEmpty()) scrollToStart()
        }
    }

    fun resolveSortAsk(answer: AskAnswer) {
        val pending = sortAsk ?: return
        val fromConnect = sortAskFromConnect
        if (savingSkip) return
        if (answer == AskAnswer.Always) {
            savingSkip = true
            enqueueModel {
                val saved = saveAskSkip { current ->
                    current.copy(sortAskSkip = current.sortAskSkip + mailbox)
                }
                savingSkip = false
                if (!saved) return@enqueueModel
                finishSortAsk(pending, fromConnect, AskAnswer.Always)
            }
            return
        }
        finishSortAsk(pending, fromConnect, answer)
    }

    fun resolveSearchAsk(answer: AskAnswer) {
        if (searchAsk == null || savingSkip) return
        if (answer == AskAnswer.Always) {
            savingSkip = true
            enqueueModel {
                val saved = saveAskSkip { current ->
                    current.copy(searchAskSkip = current.searchAskSkip + mailbox)
                }
                savingSkip = false
                if (!saved) return@enqueueModel
                searchAsk = null
                searchChoice.trySend(AskAnswer.Always)
            }
            return
        }
        searchAsk = null
        searchChoice.trySend(answer)
    }

    suspend fun folderExistsNow(): Int? {
        return try {
            session.folderInfo(FolderAt(mailbox)).exists
        } catch (error: CancellationException) {
            throw error
        } catch (error: MailFailure) {
            postSnack(error.text)
            null
        }
    }

    suspend fun needsLargeClientAsk(next: FolderView): Boolean {
        if (model.allowLargeClientFallback || mailbox in account.fallbackAskSkip) return false
        if (!usesClientFallback(
                session.featureCaps,
                next.key,
                slowerClientSort(account),
                slowerClientThread(account),
            )
        ) {
            return false
        }
        val exists = folderExistsNow() ?: return true
        folderExists = exists
        if (overAskThreshold(exists, account.askFallback)) {
            fallbackExists = exists
            fallbackAskFromConnect = false
            fallbackAsk = next
            return true
        }
        return false
    }

    suspend fun needsServerThreadAsk(next: FolderView): Boolean {
        val threading = next.key == SortKey.ThreadReferences || next.key == SortKey.ThreadOrderedSubject
        if (!threading || threadConfirmed || mailbox in account.threadAskSkip) return false
        if (usesClientFallback(
                session.featureCaps,
                next.key,
                slowerClientSort(account),
                slowerClientThread(account),
            )
        ) {
            return false
        }
        val exists = folderExistsNow() ?: return true
        folderExists = exists
        if (overAskThreshold(exists, account.askThread)) {
            threadExists = exists
            threadAskFromConnect = false
            threadAsk = next
            return true
        }
        return false
    }

    suspend fun needsServerSortAsk(next: FolderView): Boolean {
        if (sortConfirmed || next.key == SortKey.Arrival) return false
        if (next.key == SortKey.ThreadReferences || next.key == SortKey.ThreadOrderedSubject) return false
        if (mailbox in account.sortAskSkip) return false
        if (usesClientFallback(
                session.featureCaps,
                next.key,
                slowerClientSort(account),
                slowerClientThread(account),
            )
        ) {
            return false
        }
        val exists = folderExistsNow() ?: return true
        folderExists = exists
        if (overAskThreshold(exists, account.askSort)) {
            sortExists = exists
            sortAskFromConnect = false
            sortAsk = next
            return true
        }
        return false
    }

    LaunchedEffect(snackEvent) {
        if (snackEvent == 0) return@LaunchedEffect
        snackMode = "retry"
        snackbarHostState.showSnackbar(message = snackMessage)
    }

    LaunchedEffect(undoToken) {
        val token = undoToken
        if (token == 0) return@LaunchedEffect
        val offer = undoOffer ?: return@LaunchedEffect
        snackMode = "undo"
        snackbarHostState.showSnackbar(
            message = mailUndoText(offer),
            duration = SnackbarDuration.Indefinite,
        )
        if (undoToken == token) {
            undoOffer = null
            snackMode = "retry"
        }
    }

    LaunchedEffect(session, mailbox, loadToken) {
        val loadHost = IndexLoadHost()
        loadHost.appContext = appContext
        loadHost.held = held
        loadHost.listState = listState
        loadHost.longSearchTail = longSearchTail
        loadHost.model = model
        loadHost.scope = scope
        loadHost.session = session
        loadHost.snackbarHostState = snackbarHostState
        loadHost.store = store
        loadHost.cancelSearch = cancelSearch
        loadHost.indexWatch = indexWatch
        loadHost.userMovedSincePill = userMovedSincePill
        loadHost.watchMailboxNow = watchMailboxNow
        loadHost.watchRecovery = watchRecovery
        loadHost.fallbackChoice = fallbackChoice
        loadHost.searchChoice = searchChoice
        loadHost.sortChoice = sortChoice
        loadHost.threadChoice = threadChoice
        loadHost.mailbox = mailbox
        loadHost.loadToken = loadToken
        loadHost.notConnected = notConnected
        loadHost.advancedQuery = advancedQuery
        loadHost.advancedScope = advancedScope
        loadHost.expandedThreadsFn = { expandedThreads }
        loadHost.readBanner = { banner }
        loadHost.writeBanner = { value: String? -> banner = value }
        loadHost.readConnected = { connected }
        loadHost.writeConnected = { value: Boolean -> connected = value }
        loadHost.readFallbackAsk = { fallbackAsk }
        loadHost.writeFallbackAsk = { value: FolderView? -> fallbackAsk = value }
        loadHost.readFallbackAskFromConnect = { fallbackAskFromConnect }
        loadHost.writeFallbackAskFromConnect = { value: Boolean -> fallbackAskFromConnect = value }
        loadHost.readFallbackExists = { fallbackExists }
        loadHost.writeFallbackExists = { value: Int -> fallbackExists = value }
        loadHost.readFolderExists = { folderExists }
        loadHost.writeFolderExists = { value: Int -> folderExists = value }
        loadHost.readHeading = { heading }
        loadHost.writeHeading = { value: MailboxTitle -> heading = value }
        loadHost.readLoading = { loading }
        loadHost.writeLoading = { value: Boolean -> loading = value }
        loadHost.readSearchAsk = { searchAsk }
        loadHost.writeSearchAsk = { value: String? -> searchAsk = value }
        loadHost.readSearchConfirmed = { searchConfirmed }
        loadHost.writeSearchConfirmed = { value: Boolean -> searchConfirmed = value }
        loadHost.readSearchExists = { searchExists }
        loadHost.writeSearchExists = { value: Int -> searchExists = value }
        loadHost.readSearchProgress = { searchProgress }
        loadHost.writeSearchProgress = { value: String? -> searchProgress = value }
        loadHost.readSortAsk = { sortAsk }
        loadHost.writeSortAsk = { value: FolderView? -> sortAsk = value }
        loadHost.readSortAskFromConnect = { sortAskFromConnect }
        loadHost.writeSortAskFromConnect = { value: Boolean -> sortAskFromConnect = value }
        loadHost.readSortConfirmed = { sortConfirmed }
        loadHost.writeSortConfirmed = { value: Boolean -> sortConfirmed = value }
        loadHost.readSortExists = { sortExists }
        loadHost.writeSortExists = { value: Int -> sortExists = value }
        loadHost.readThreadAsk = { threadAsk }
        loadHost.writeThreadAsk = { value: FolderView? -> threadAsk = value }
        loadHost.readThreadAskFromConnect = { threadAskFromConnect }
        loadHost.writeThreadAskFromConnect = { value: Boolean -> threadAskFromConnect = value }
        loadHost.readThreadConfirmed = { threadConfirmed }
        loadHost.writeThreadConfirmed = { value: Boolean -> threadConfirmed = value }
        loadHost.readThreadExists = { threadExists }
        loadHost.writeThreadExists = { value: Int -> threadExists = value }
        loadHost.pullFn = { pull() }
        loadHost.postSnackFn = { text -> postSnack(text) }
        loadHost.noteVisibleTopFn = { noteVisibleTop() }
        loadHost.onAdvancedConsumedFn = { onAdvancedConsumed() }
        loadHost.scrollToStartFn = { scrollToStart() }
        loadHost.seedExpandedFromStyleFn = { seedExpandedFromStyle() }
        loadHost.showLongSearchHitsFn = { text, hits -> showLongSearchHits(text, hits) }
        loadHost.enqueueModelFn = { block -> enqueueModel(block) }
        loadHost.onModelQueueFn = { block -> onModelQueue(block) }
        model.openIndexLoad(this, loadHost)
    }

    val indexEntries = buildIndexEntries(
        rows,
        expandedThreads,
        threadMembers,
        threadHidden,
        threadDepth,
        anchorPage,
    )
    val indexEntryState = rememberUpdatedState(indexEntries)
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (!held.recordAnchor) return@collect
            val entry = indexEntryState.value.getOrNull(index) ?: return@collect
            if (entry !is IndexEntry.Message) return@collect
            held.anchorUid = rowRef(entry.row)
            held.anchorOffset = offset
        }
    }
    LaunchedEffect(held.revealUid) {
        val uid = held.revealUid ?: return@LaunchedEffect
        held.revealUid = null
        revealCursor(
            uid = uid,
            hidden = model.threadHidden,
            expanded = expandedThreads.map { it.uid }.toSet(),
            loaded = model.rows.map { it.uid }.toSet(),
            members = model.threadMembers.keys,
            expand = { root ->
                onModelQueue {
                    if (!model.cacheThreadMembers(root)) return@onModelQueue
                    val next = LinkedHashSet(expandedThreads)
                    next.add(homeRef(root))
                    expandedThreads = next
                    model.noteExpanded(next.map { it.uid }.toSet())
                    model.publishMessageOrder()
                    pull()
                }
            },
            load = { target ->
                onModelQueue {
                    model.loadWindowContaining(target)
                    pull()
                }
            },
            rowIndex = {
                anchorIndex(
                    buildIndexEntries(
                        held.rowsState.value,
                        held.expandedThreadsState.value,
                        model.threadMembers,
                        model.threadHidden,
                        model.threadDepth,
                        model.anchorPage,
                    ),
                    uid,
                )
            },
            listState = listState,
        )
    }
    noteVisibleTop = {
        if (model.rows.isEmpty()) {
            model.noteTopUid(null)
        } else {
            val root = rootRowIndex(indexEntryState.value, listState.firstVisibleItemIndex)
            model.noteTopUid(model.rows.getOrNull(root)?.uid)
        }
    }

    fun visibleMessageUids(): List<Long> {
        val entries = indexEntryState.value
        val info = listState.layoutInfo.visibleItemsInfo
        if (info.isEmpty()) return rows.map { it.uid }
        val uids = ArrayList<Long>()
        for (item in info) {
            val entry = entries.getOrNull(item.index) ?: continue
            if (entry is IndexEntry.Message) uids.add(entry.row.uid)
        }
        return if (uids.isEmpty()) rows.map { it.uid } else uids
    }

    fun refreshIndex() {
        if (loading || refreshing) return
        val shown = visibleMessageUids()
        val exists = folderExists
        refreshing = true
        enqueueModel {
            try {

                model.refreshListed(shown, exists)
                val failed = model.notice
                if (failed != null) {
                    lastReported = failed
                    banner = failed
                } else if (connected) {
                    banner = null
                }
                pull()
            
            } finally {
                refreshing = false
            }
        }
    }
    watchRecovery.onRefresh = { refreshIndex() }

    fun retryConnection() {
        watchRecovery.cancel()
        scope.launch {
            try {
                session.resume()
                watchRecovery.attempt = 0
            } catch (error: CancellationException) {
                throw error
            } catch (_: MailFailure) {
            }
            if (connected) refreshIndex() else loadToken += 1
        }
    }

    LifecycleStartEffect(Unit) {
        if (watchRecovery.skipFirstStart) {
            watchRecovery.skipFirstStart = false
        } else {
            watchRecovery.cancel()
            scope.launch {
                try {
                    session.resume()
                    watchRecovery.attempt = 0
                } catch (error: CancellationException) {
                    throw error
                } catch (_: MailFailure) {
                }
                refreshIndex()
            }
        }
        onStopOrDispose {
            indexWatch[0]?.cancel()
            watchRecovery.cancel()
        }
    }
    LaunchedEffect(listState, connected) {
        if (!connected) return@LaunchedEffect
        snapshotFlow {
            rootRowIndex(indexEntryState.value, listState.firstVisibleItemIndex)
        }.collect { index ->
            onModelQueue {
                val before = model.anchorPage
                val holdNewest = !model.view.newestFirst && model.showsNewestEnd && userAtNewestEnd()
                if (!holdNewest) {
                    model.onFirstVisible(index)
                    pull()
                }
                if (model.anchorPage != before && model.rows.isNotEmpty()) {
                    listState.scrollToItem(0)
                }
            }
        }
    }

    LaunchedEffect(listState, connected) {
        if (!connected) return@LaunchedEffect
        snapshotFlow { userAtNewestEnd() }.collect { atEnd ->
            if (!atEnd || !userMovedSincePill.value) return@collect
            if (model.pendingNew <= 0 && !model.newMailUnnumbered) return@collect
            if (!model.showsNewestEnd) return@collect
            userMovedSincePill.value = false
            onModelQueue {
                model.acknowledgeNewMail()
                pull()
            }
        }
    }

    val newerConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.SideEffect) userMovedSincePill.value = true
                if (available.y < 0f) allowNewer.value = true
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && allowNewer.value && anchorState.value > 0 && !listState.canScrollBackward) {
                    allowNewer.value = false
                    enqueueModel {
                        val before = model.anchorPage

                        model.revealNewer()
                        sync.block()
                    
                        if (model.anchorPage < before && model.rows.isNotEmpty()) {
                            val target = (indexPage() - 1).coerceAtMost(model.rows.lastIndex)
                            if (target >= 0) listState.scrollToItem(target)
                        }
                    }
                }
                return Offset.Zero
            }
        }
    }


    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    fun IndexSearchBar() {
                // Focus the query field when search opens, so typing (keyboard, voice, handwriting) goes into it
                // instead of the list's Pine key commands.
                val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
                LaunchedEffect(Unit) { searchFocus.requestFocus() }
                fun runSearch() {
                    narrowArmed = false
                    prompt = null
                    enqueueModel {

                        noteVisibleTop()
                        model.applySearch(query, held.searchField)
                        pull()
                    
                        if (model.rows.isNotEmpty()) scrollToStart()
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { next ->
                            val cleared = next.isEmpty() && query.isNotEmpty()
                            query = next
                            if (cleared) {
                                searchFieldOpen = false
                                searchVisible = false
                                narrowArmed = false
                                prompt = null
                                enqueueModel {

                                    noteVisibleTop()
                                    model.applySearch("")
                                    pull()
                                
                                    if (model.rows.isNotEmpty()) scrollToStart()
                                }
                            }
                        },
                        label = { Text(S("Search")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocus)
                            .testTag("index-search-field"),
                    )
                }
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box {
                        TextButton(onClick = { searchFieldOpen = true }) {
                            Text(simpleSearchLabel(held.searchField))
                        }
                        DropdownMenu(
                            expanded = searchFieldOpen,
                            onDismissRequest = { searchFieldOpen = false },
                        ) {
                            ObscuredTouchFilter()
                            for (field in SimpleSearchField.entries) {
                                val fieldLabel = simpleSearchLabel(field)
                                HelpDropdownMenuItem(
                                    label = fieldLabel,
                                    help = S("Searches this header."),
                                    page = "messages.html",
                                    text = { Text(fieldLabel) },
                                    onClick = {
                                        searchFieldOpen = false
                                        held.searchField = field
                                    },
                                )
                            }
                        }
                    }
                    TextButton(onClick = { runSearch() }) {
                        Text(S("Search"))
                    }
                    TextButton(onClick = onAdvanced) {
                        Text(S("Advanced", name = "index_search_advanced"))
                    }
                    TextButton(onClick = {
                        if (query.isEmpty()) return@TextButton
                        saveName = ""
                        saveNameOpen = true
                    }) {
                        Text(S("Save", name = "index_search_save"))
                    }
                    Box {
                        TextButton(onClick = {
                            scope.launch {
                                val stored = try {
                                    store.load()
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    return@launch
                                }
                                savedItems = stored.savedSearches
                                if (searchVisible) savedOpen = true
                            }
                        }) {
                            Text(S("Saved"))
                        }
                        DropdownMenu(
                            expanded = savedOpen,
                            onDismissRequest = { savedOpen = false },
                        ) {
                            ObscuredTouchFilter()
                            if (savedItems.isEmpty()) {
                                val none = S("None", name = "index_search_none")
                                HelpDropdownMenuItem(
                                    label = none,
                                    help = S("Clears the saved search."),
                                    page = "messages.html",
                                    text = { Text(none) },
                                    onClick = {},
                                    enabled = false,
                                )
                            } else {
                                savedItems.forEach { item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        HelpDropdownMenuItem(
                                            label = item.name,
                                            help = S("Runs this saved search."),
                                            page = "messages.html",
                                            text = { Text(item.name) },
                                            onClick = {
                                                savedOpen = false
                                                query = item.query
                                                held.searchField = item.field
                                                narrowArmed = false
                                                prompt = null
                                                enqueueModel {

                                                    noteVisibleTop()
                                                    model.applySearch(item.query, item.field)
                                                    pull()
                                                
                                                    if (model.rows.isNotEmpty()) scrollToStart()
                                                }
                                            },
                                        )
                                        TextButton(onClick = {
                                            scope.launch {
                                                val updated = try {
                                                    store.update { settings ->
                                                        settings.copy(savedSearches = deleteSavedSearch(settings.savedSearches, item.name))
                                                    }
                                                } catch (error: CancellationException) {
                                                    throw error
                                                } catch (_: Exception) {
                                                    return@launch
                                                }
                                                savedItems = updated.savedSearches
                                            }
                                        }) {
                                            Text(S("Remove"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
    }

    @Composable
    fun ColumnScope.IndexMessageList() {
            val density = LocalDensity.current
            val sequenceChars = existsColumnChars(folderExists)
            val sequenceStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
            val sequenceText = "0".repeat(sequenceChars)
            val sequenceWidth = remember(sequenceText, sequenceStyle, density) {
                with(density) {
                    sequenceMeasurer.measure(
                        text = sequenceText,
                        style = sequenceStyle,
                    ).size.width.toDp()
                }
            }
            val nowEpoch = Instant.now().epochSecond
            val dateZone = ZoneId.systemDefault()
            val dateStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
            val dateSamples = dateColumnSamples(
                account.dateFormat,
                account.datePattern,
                DateColumnWords(
                    now = indexNow,
                    min = indexMin,
                    hours = indexHours,
                    days = indexDays,
                    ago = indexAgo,
                    badPattern = indexBadPattern,
                ),
            )
            val dateWidth = remember(dateSamples, dateStyle, density) {
                var dateWidthPx = 0
                for (sample in dateSamples) {
                    val measured = sequenceMeasurer.measure(text = sample, style = dateStyle).size.width
                    if (measured > dateWidthPx) dateWidthPx = measured
                }
                with(density) { dateWidthPx.toDp() }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
            PullToRefreshBox(
                isRefreshing = loading || refreshing,
                onRefresh = { refreshIndex() },
                modifier = Modifier.fillMaxSize(),
            ) {
            if (!loading && banner == null && rows.isEmpty() && threadAsk == null && fallbackAsk == null &&
                sortAsk == null && searchAsk == null
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Inbox,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = fetchNotice ?: emptyIndexText(
                            query,
                            mailbox,
                            emptyIndexSentence,
                            emptyIndexQueryFormat,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(newerConnection),
            ) {
                items(indexEntries, key = { it.key }) { entry ->
                    when (entry) {
                        is IndexEntry.Message -> {
                            val row = entry.row
                            val summary = if (entry.member) null else summaries[row.uid]
                            val threadCount = if (summary == null || summary.hidden <= 0) {
                                null
                            } else {
                                val unread = summary.unread + if ("\\Seen" !in row.flags) 1 else 0
                                threadCountMark(summary.hidden + 1, unread)
                            }
                            IndexMessageRow(
                                row = row,
                                mailbox = mailbox,
                                account = account,
                                depth = entry.depth,
                                position = entry.position,
                                selected = if (foreignRow(row)) rowRef(row) in selectedHits
                                    else allMailbox || rowRef(row) in selected,
                                multiSelect = multiSelect,
                                leftToRight = leftToRight,
                                sequenceWidth = sequenceWidth,
                                sequenceStyle = sequenceStyle,
                                dateWidth = dateWidth,
                                dateStyle = dateStyle,
                                nowEpoch = nowEpoch,
                                zone = dateZone,
                                nowWord = indexNow,
                                minWord = indexMin,
                                hourWord = indexHour,
                                hoursWord = indexHours,
                                dayWord = indexDay,
                                daysWord = indexDays,
                                agoPhrase = indexAgo,
                                aheadPhrase = indexAhead,
                                badPattern = indexBadPattern,
                                threadCount = threadCount,
                                threadExpanded = expandedThreads.any { it.uid == row.uid },
                                marked = rowMarked(held.cursorUid, row.uid, shown = true),
                                onToggleThread = { toggleThread(rowRef(row)) },
                                onClick = {
                                    val ref = rowRef(row)
                                    if (multiSelect && foreignRow(row)) {
                                        selectedHits = if (ref in selectedHits) selectedHits - ref else selectedHits + ref
                                    } else if (multiSelect) {
                                        if (allMailbox) {
                                            allMailbox = false
                                            selected = rows.map { rowRef(it) }.filter { it.uid != row.uid }
                                        } else {
                                            selected = if (ref in selected) selected - ref else selected + ref
                                        }
                                    } else {
                                        val seed = model.openSeed(row.uid, row.mailbox, row.flags)
                                        if (seed != null) {
                                            onCompose(seed)
                                        } else {
                                            held.cursorUid = openedCursor(held.cursorUid, row.uid)
                                            onOpen(ref, row.sequence)
                                        }
                                    }
                                },
                                onLongPress = {
                                    // F105: hits from other folders are selected by folder, UIDVALIDITY, and UID.
                                    val ref = rowRef(row)
                                    multiSelect = true
                                    if (foreignRow(row)) {
                                        selectedHits = selectedHits + ref
                                    } else if (!allMailbox && ref !in selected) {
                                        selected = selected + ref
                                    }
                                },
                                onSwipe = { binding ->
                                    val also = if (!foreignRow(row) && !entry.member) {
                                        threadSwipeAlso(
                                            false,
                                            expandedThreads.any { it.uid == row.uid },
                                            threadHidden[row.uid].orEmpty(),
                                            binding.action,
                                        )
                                    } else {
                                        emptyList()
                                    }
                                    var askedPermanent = false
                                    if (binding.action == SwipeAction.Delete) {
                                        val trash = readKnownTrash()
                                        val policy = effectiveDeletePolicy(
                                            account.deletePolicy,
                                            trash.isNotEmpty() && sameMailbox(row.mailbox.ifEmpty { mailbox }, trash),
                                            session.featureCaps.uidPlus,
                                            trash.isNotEmpty(),
                                            trashNamedByUser = usableTrashName(account.trashMailbox).isNotEmpty(),
                                        )
                                        val warn = deleteCapabilityWarn(
                                            account.deletePolicy,
                                            session.featureCaps.uidPlus,
                                            trash.isNotEmpty(),
                                        )
                                        if (warn.isNotEmpty() || (policy == DeletePolicy.DeletePermanently && account.askBeforeExpunge)) {
                                            pendingPermanent = PendingDelete(
                                                listOf(row.uid) + also,
                                                allMailbox = false,
                                                fromSwipe = true,
                                                rowMailbox = row.mailbox,
                                                policy = when (warn) {
                                                    org.dlang.liveimap.i18n.literal.S("This server has no trash mailbox. The alternate is to mark deleted.") -> DeletePolicy.MarkDeleted
                                                    org.dlang.liveimap.i18n.literal.S("This server cannot delete permanently. The alternate is to mark deleted. Continuing expunges every deleted message in this folder.") -> DeletePolicy.DeletePermanently
                                                    else -> policy
                                                },
                                                permanentOnlyInTrash = warn.isEmpty(),
                                                warn = warn,
                                            )
                                            askedPermanent = true
                                        }
                                    }
                                    if (!askedPermanent) finishSwipe(row.uid, binding, row.mailbox, also)
                                },
                            )
                        }
                    }
                }
            }
            }
            }
            val progress = searchProgress
            if (progress != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = progress,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = { cancelSearch.value = true }) {
                            Text(S("Cancel", name = "index_search_cancel"))
                        }
                    }
                }
            }
            if (newMailUnnumbered || pendingNew > 0) {
                NewMailPill(
                    count = pendingNew,
                    unnumbered = newMailUnnumbered,
                    newestFirst = view.newestFirst,
                    onClick = { onNewMailPill() },
                )
            }
    }
    }

    @Composable
    fun BoxScope.IndexUndoSnackbar() {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { data ->
            val offer = undoOffer
            val uidPlus = session.featureCaps.uidPlus
            val showExpunge = snackMode == "undo" && offer != null && offer.delete &&
                offer.uids.isNotEmpty() && uidPlus
            if (snackMode == "undo" && offer != null) {
                Snackbar(
                    action = {
                        TextButton(onClick = { runUndo(offer) }) { Text(S("Undo")) }
                        if (showExpunge) {
                            TextButton(onClick = { runExpunge(offer) }) { Text(S("Expunge")) }
                        }
                    },
                ) { Text(data.visuals.message) }
            } else {
                Snackbar(data)
            }
        }
    }

    @Composable
    fun IndexDialogs() {
    val askedPermanent = pendingPermanent
    if (askedPermanent != null) {
        AlertDialog(
            onDismissRequest = { pendingPermanent = null },
            text = {
                Text(
                    if (askedPermanent.warn.isNotEmpty()) S(askedPermanent.warn) else S("The messages will be removed permanently."),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val request = askedPermanent
                    pendingPermanent = null
                    enqueueModel {
                        if (request.fromSwipe && request.warn.isNotEmpty()) {
                            val foreign = request.rowMailbox.isNotEmpty() && request.rowMailbox != mailbox
                            if (foreign) {
                                applyDeletePolicy(
                                    request.policy,
                                    emptyList(),
                                    false,
                                    knownTrashName,
                                    request.uids.map { request.rowMailbox to it },
                                    false,
                                )
                            } else {
                                applyDeletePolicy(
                                    request.policy,
                                    request.uids,
                                    false,
                                    knownTrashName,
                                    emptyList(),
                                    false,
                                )
                            }
                        } else if (request.fromSwipe) {
                            val head = request.uids.first()
                            finishSwipe(
                                head,
                                SwipeBinding(SwipeAction.Delete),
                                request.rowMailbox,
                                request.uids.drop(1),
                            )
                        } else {
                            applyDeletePolicy(
                                request.policy,
                                request.uids,
                                request.allMailbox,
                                knownTrashName,
                                request.hits,
                                request.permanentOnlyInTrash,
                            )
                        }
                    }
                }) {
                    Text(
                        stringResource(SettingsTreeGenerated.resource("settings_delete_permanently")),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPermanent = null }) {
                    Text(S("Cancel", name = "index_cancel"))
                }
            },
        )
    }
    val shownFolder = folderInfo
    if (shownFolder != null) {
        AlertDialog(
            onDismissRequest = { folderInfo = null },
            title = { Text(S("Folder info")) },
            text = {
                Text(
                    S("%1\$s\n%2\$d messages\nUID validity %3\$d",
                        mailbox,
                        shownFolder.exists,
                        shownFolder.uidValidity,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { folderInfo = null }) {
                    Text(S("Close"))
                }
            },
        )
    }
    if (jumpOpen) {
        AlertDialog(
            onDismissRequest = { jumpOpen = false },
            text = {
                OutlinedTextField(
                    value = jumpText,
                    onValueChange = { jumpText = it },
                    label = { Text(S("Jump to number…")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val sequence = jumpText.trim().toIntOrNull() ?: return@TextButton
                    jumpOpen = false
                    enqueueModel {
                        val landed = model.jumpToPosition(sequence)
                        pull()
                        val found = landed
                        if (found) scrollToStart()
                        else postSnack(S(appContext, "No message %1\$d", sequence))
                    }
                }) { Text(S("Jump")) }
            },
            dismissButton = {
                TextButton(onClick = { jumpOpen = false }) {
                    Text(S("Cancel", name = "index_cancel"))
                }
            },
        )
    }
    if (saveNameOpen) {
        AlertDialog(
            onDismissRequest = { saveNameOpen = false },
            text = {
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it },
                    label = { Text(S("Name")) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = saveName
                    saveNameOpen = false
                    scope.launch {
                        try {
                            store.update { settings ->
                                settings.copy(savedSearches = saveSearch(settings.savedSearches, name, query, held.searchField))
                            }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            return@launch
                        }
                    }
                }) { Text(S("OK")) }
            },
            dismissButton = {
                TextButton(onClick = { saveNameOpen = false }) {
                    Text(S("Cancel", name = "index_search_cancel"))
                }
            },
        )
    }
    val askedFolder = nextFolderTarget
    if (askedFolder != null) {
        AlertDialog(
            onDismissRequest = { nextFolderTarget = null },
            text = { Text(S("Go to %1\$s? It has unread mail.", askedFolder)) },
            confirmButton = {
                TextButton(onClick = {
                    onOpenFolder(askedFolder)
                    nextFolderTarget = null
                }) { Text(S("Go")) }
            },
            dismissButton = {
                TextButton(onClick = { nextFolderTarget = null }) {
                    Text(S("Cancel", name = "index_cancel"))
                }
            },
        )
    }
    if (confirmMarkAllRead) {
        AlertDialog(
            onDismissRequest = { confirmMarkAllRead = false },
            text = { Text(S("Mark every message in this folder read?")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmMarkAllRead = false
                    enqueueModel {

                        model.changeFlags(emptyList(), setOf("\\Seen"), emptySet(), allMailbox = true)
                        pull()
                    
                    }
                }) { Text(S("Mark")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmMarkAllRead = false }) {
                    Text(S("Cancel", name = "index_cancel"))
                }
            },
        )
    }
    val pendingPrompt = prompt
    if (pendingPrompt != null) {
        val promptLabel = S(pendingPrompt.labelRes)
        AlertDialog(
            onDismissRequest = { prompt = null },
            text = {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text(promptLabel) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val kind = pendingPrompt.kind
                    val value = promptText
                    prompt = null
                    runCriterion(kind, value, promptLabel)
                }) { Text(S("OK")) }
            },
            dismissButton = {
                TextButton(onClick = { prompt = null }) { Text(S("Dismiss", name = "index_dismiss")) }
            },
        )
    }
    if (openAt) {
        val selected = account.folderStarts[mailbox] ?: startRuleFor(mailbox, account)
        val choices = startRuleChoices(account.showRecentRules, selected)
        AlertDialog(
            onDismissRequest = { openAt = false },
            title = { Text(S("Open this folder at…", name = "label_open_at")) },
            text = {
                Column {
                    choices.forEach { rule ->
                        TextButton(onClick = {
                            openAt = false
                            enqueueModel {

                                model.setFolderStart(rule)
                                pull()
                            
                            }
                        }) {
                            Column {
                                Text(startRuleName(rule))
                                if (startRuleIsRecent(rule)) Text(S("\\Recent belongs to whichever app opens the folder first"))
                            }
                        }
                    }
                    TextButton(onClick = {
                        openAt = false
                        enqueueModel {

                            model.setFolderStart(null)
                            pull()
                        
                        }
                    }) { Text(S("Default")) }
                }
            },
            confirmButton = {
                TextButton(onClick = { openAt = false }) { Text(S("Close")) }
            },
        )
    }
    val asking = threadAsk
    if (asking != null) {
        LargeFolderAskDialog(
            title = S("Thread this folder?"),
            body = P(threadExists, threadExists, one = "This folder has %d message. Threading reads the whole folder.", other = "This folder has %d messages. Threading reads the whole folder."),
            onOnce = { resolveThreadAsk(AskAnswer.Once) },
            onAlways = { resolveThreadAsk(AskAnswer.Always) },
            onCancel = { resolveThreadAsk(AskAnswer.Cancel) },
        )
    }
    val askingFallback = fallbackAsk
    if (askingFallback != null) {
        LargeFolderAskDialog(
            title = S("Download for every message?"),
            body = P(fallbackExists, fallbackExists, one = "This folder has %d message. A large folder asks before LiveIMAP downloads a sort field or threading headers for every message.", other = "This folder has %d messages. A large folder asks before LiveIMAP downloads a sort field or threading headers for every message."),
            onOnce = { resolveFallbackAsk(AskAnswer.Once) },
            onAlways = { resolveFallbackAsk(AskAnswer.Always) },
            onCancel = { resolveFallbackAsk(AskAnswer.Cancel) },
        )
    }
    val askingSort = sortAsk
    if (askingSort != null) {
        LargeFolderAskDialog(
            title = S("Sort this folder?"),
            body = P(sortExists, sortExists, one = "This folder has %d message. Sorting reads the whole folder.", other = "This folder has %d messages. Sorting reads the whole folder."),
            onOnce = { resolveSortAsk(AskAnswer.Once) },
            onAlways = { resolveSortAsk(AskAnswer.Always) },
            onCancel = { resolveSortAsk(AskAnswer.Cancel) },
        )
    }
    if (searchAsk != null) {
        LargeFolderAskDialog(
            title = S("Search message text?"),
            body = P(searchExists, searchExists, one = "This folder has %d message. A body or full-text search reads every message.", other = "This folder has %d messages. A body or full-text search reads every message."),
            onOnce = { resolveSearchAsk(AskAnswer.Once) },
            onAlways = { resolveSearchAsk(AskAnswer.Always) },
            onCancel = { resolveSearchAsk(AskAnswer.Cancel) },
        )
    }
    }

    @Composable
    fun IndexTopBar() {
            val selectionOrder = if (multiSelect) {
                model.selectionOrder().uids.asList().map { homeRef(it) }
            } else {
                emptyList()
            }
            val selectionCount = if (multiSelect) selected.size + selectedHits.size else 0
            val filterComplete = multiSelect && !allMailbox && filterActive && selectionOrder.isNotEmpty() &&
                selectionCount == selectionOrder.size && selected.toSet() == selectionOrder.toSet()
            val titleExists = when {
                !multiSelect -> 0
                allMailbox -> mailboxExists
                filterComplete -> selectionOrder.size
                else -> 0
            }
            val selectionLabel = if (multiSelect) {
                selectionTitle(allMailbox, if (allMailbox) 0 else selectionCount, titleExists)
            } else {
                ""
            }
            val loadedSelected = when {
                !multiSelect -> emptyList()
                allMailbox -> rows
                else -> rows.filter { rowRef(it) in selected }
            }
            val markUnread = multiSelect && !allMailbox && loadedSelected.isNotEmpty() &&
                loadedSelected.all { "\\Seen" in it.flags }
            val clearFlag = multiSelect && !allMailbox && loadedSelected.isNotEmpty() &&
                loadedSelected.all { "\\Flagged" in it.flags }
            val showUndelete = multiSelect && (
                allMailbox || rows.any { rowRef(it) in selected && "\\Deleted" in it.flags }
            )

                    val trashKnown = knownTrashName.isNotEmpty()
                    val uidPlusNow = session.featureCaps.uidPlus
                    val effectivePolicy = effectiveDeletePolicy(
                        account.deletePolicy,
                        trashKnown && sameMailbox(mailbox, knownTrashName),
                        uidPlusNow,
                        trashKnown,
                        trashNamedByUser = usableTrashName(account.trashMailbox).isNotEmpty(),
                    )

    @Composable
    fun RowScope.IndexBulkBar() {
                        DebugStatusIcon(debugStatus)
                        val selectionLayout = org.dlang.liveimap.ui.toolbar.ToolbarStore.selectionBar()
                        val seenText = if (markUnread) S("Mark unread") else S("Mark read", name = "toolbar_mark_read")
                        val flagText = if (clearFlag) S("Unflag") else S("Flag")
                        val moveText = S("Move", name = "index_move")
                        val toggleSeen = {
                            if (allMailbox || !markUnread) applySelectionFlags(setOf("\\Seen"), emptySet())
                            else applySelectionFlags(emptySet(), setOf("\\Seen"))
                        }
                        val toggleFlag = {
                            if (allMailbox || !clearFlag) applySelectionFlags(setOf("\\Flagged"), emptySet())
                            else applySelectionFlags(emptySet(), setOf("\\Flagged"))
                        }
                        val moveSelected = {
                            val uids = selected.map { it.uid }
                            val hits = selectedHits.map { it.mailbox to it.uid }
                            val entire = allMailbox
                            enqueueModel {
                                var undo: MailUndo? = null

                                model.clearMailUndo()
                                model.acrossFolders(uids, hits, entire) { u, e, folder ->
                                    model.moveMessages(u, barMoveMailbox(account), e, folder)
                                }
                                pull()
                                undo = model.mailUndo
                            
                                val pending = undo
                                if (pending != null) publishUndo(pending)
                            }
                            Unit
                        }
                        val deleteSelected = {
                            val uids = selected.map { it.uid }
                            val hits = selectedHits.map { it.mailbox to it.uid }
                            val entire = allMailbox
                            enqueueModel {
                                val trash = readKnownTrash()
                                val namedTrash = usableTrashName(account.trashMailbox).isNotEmpty()
                                val policy = effectiveDeletePolicy(
                                    account.deletePolicy,
                                    trash.isNotEmpty() && sameMailbox(mailbox, trash),
                                    session.featureCaps.uidPlus,
                                    trash.isNotEmpty(),
                                    trashNamedByUser = namedTrash,
                                )
                                val hitInTrash = namedTrash && trash.isNotEmpty() &&
                                    hits.any { sameMailbox(it.first, trash) } &&
                                    session.featureCaps.uidPlus
                                val warn = deleteCapabilityWarn(account.deletePolicy, session.featureCaps.uidPlus, trash.isNotEmpty())
                                if (warn.isNotEmpty() || ((policy == DeletePolicy.DeletePermanently || hitInTrash) && account.askBeforeExpunge)) {
                                    pendingPermanent = PendingDelete(
                                        uids,
                                        entire,
                                        fromSwipe = false,
                                        hits = hits,
                                        policy = when (warn) {
                                            org.dlang.liveimap.i18n.literal.S("This server has no trash mailbox. The alternate is to mark deleted.") -> DeletePolicy.MarkDeleted
                                            org.dlang.liveimap.i18n.literal.S("This server cannot delete permanently. The alternate is to mark deleted. Continuing expunges every deleted message in this folder.") -> DeletePolicy.DeletePermanently
                                            else -> policy
                                        },
                                        permanentOnlyInTrash = warn.isEmpty(),
                                        warn = warn,
                                    )
                                } else {
                                    applyDeletePolicy(policy, uids, entire, trash, hits)
                                }
                            }
                            Unit
                        }
    @Composable
    fun IndexSelectionMenu() {
                                ObscuredTouchFilter()
                                val alternates = alternateDeletePolicies(effectivePolicy, uidPlusNow, trashKnown)
                                val oneMessage = !allMailbox && selected.size == 1 && selectedHits.isEmpty()
                                fun shown(action: SelectionBarAction): Boolean = when (action) {
                                    SelectionBarAction.MarkDeleted -> DeletePolicy.MarkDeleted in alternates
                                    SelectionBarAction.MoveToTrash -> DeletePolicy.MoveToTrash in alternates
                                    SelectionBarAction.DeletePermanently -> DeletePolicy.DeletePermanently in alternates
                                    SelectionBarAction.Undelete -> showUndelete
                                    SelectionBarAction.ForwardStyle -> oneMessage
                                    else -> true
                                }
                                fun run(action: SelectionBarAction) {
                                    when (action) {
                                        SelectionBarAction.SelectAll -> {
                                            selectionMore = false
                                            selectAllMessages()
                                        }
                                        SelectionBarAction.MarkDeleted,
                                        SelectionBarAction.MoveToTrash,
                                        SelectionBarAction.DeletePermanently,
                                        -> {
                                            selectionMore = false
                                            val policy = when (action) {
                                                SelectionBarAction.MarkDeleted -> DeletePolicy.MarkDeleted
                                                SelectionBarAction.MoveToTrash -> DeletePolicy.MoveToTrash
                                                else -> DeletePolicy.DeletePermanently
                                            }
                                            val uids = selected.map { it.uid }
                                            val hits = selectedHits.map { it.mailbox to it.uid }
                                            val entire = allMailbox
                                            enqueueModel {
                                                val trash = readKnownTrash()
                                                if (policy == DeletePolicy.DeletePermanently && account.askBeforeExpunge) {
                                                    pendingPermanent = PendingDelete(
                                                        uids,
                                                        entire,
                                                        fromSwipe = false,
                                                        hits = hits,
                                                        policy = policy,
                                                    )
                                                } else {
                                                    applyDeletePolicy(policy, uids, entire, trash, hits)
                                                }
                                            }
                                        }
                                        SelectionBarAction.MarkAnswered -> applySelectionFlags(setOf("\\Answered"), emptySet())
                                        SelectionBarAction.MarkUnanswered -> applySelectionFlags(emptySet(), setOf("\\Answered"))
                                        SelectionBarAction.Undelete -> applySelectionFlags(emptySet(), setOf("\\Deleted"))
                                        SelectionBarAction.Bounce -> {
                                            selectionMore = false
                                            onCompose(model.bounceSeed(selected.map { it.uid }))
                                        }
                                        SelectionBarAction.ForwardStyle -> {
                                            selectionMore = false
                                            val oneUid = selected.single().uid
                                            onCompose(
                                                ComposeSeed(
                                                    ComposeKind.Forward,
                                                    mailbox,
                                                    listOf(oneUid),
                                                    model.listedEpoch(mailbox),
                                                    forwardAsAttachment = !account.forwardAsAttachment,
                                                ),
                                            )
                                        }
                                        SelectionBarAction.ClearSelection -> clearSelection()
                                        SelectionBarAction.Seen -> {
                                            selectionMore = false
                                            toggleSeen()
                                        }
                                        SelectionBarAction.Flag -> {
                                            selectionMore = false
                                            toggleFlag()
                                        }
                                        SelectionBarAction.Move -> {
                                            selectionMore = false
                                            moveSelected()
                                        }
                                        SelectionBarAction.Delete -> {
                                            selectionMore = false
                                            deleteSelected()
                                        }
                                    }
                                }
                                for (entry in selectionMenuTail(selectionLayout)) {
                                    when (entry) {
                                        SelectionMenuEntry.Divider -> HorizontalDivider()
                                        is SelectionMenuEntry.Action -> {
                                            val action = entry.action
                                            if (!shown(action)) continue
                                            val label = when (action) {
                                                SelectionBarAction.Seen -> seenText
                                                SelectionBarAction.Flag -> flagText
                                                SelectionBarAction.Move -> moveText
                                                SelectionBarAction.Delete -> deletePolicyLabel(effectivePolicy)
                                                SelectionBarAction.MarkDeleted -> deletePolicyLabel(DeletePolicy.MarkDeleted)
                                                SelectionBarAction.MoveToTrash -> deletePolicyLabel(DeletePolicy.MoveToTrash)
                                                SelectionBarAction.DeletePermanently -> deletePolicyLabel(DeletePolicy.DeletePermanently)
                                                SelectionBarAction.ForwardStyle -> forwardStyleName(account.forwardAsAttachment)
                                                SelectionBarAction.SelectAll -> S("Select all")
                                                SelectionBarAction.MarkAnswered -> S("Mark answered")
                                                SelectionBarAction.MarkUnanswered -> S("Mark unanswered")
                                                SelectionBarAction.Undelete -> S("Undelete")
                                                SelectionBarAction.Bounce -> S("Bounce")
                                                SelectionBarAction.ClearSelection -> S("Clear selection")
                                            }
                                            val help = when (action) {
                                                SelectionBarAction.Seen -> S("Marks the selection seen or unseen.")
                                                SelectionBarAction.Flag -> S("Flags or unflags the selection.")
                                                SelectionBarAction.Move -> S("Moves the selection.")
                                                SelectionBarAction.Delete,
                                                SelectionBarAction.MarkDeleted,
                                                SelectionBarAction.MoveToTrash,
                                                SelectionBarAction.DeletePermanently,
                                                -> S("Deletes with this policy.")
                                                SelectionBarAction.SelectAll -> S("Selects every message in the list.")
                                                SelectionBarAction.MarkAnswered -> S("Marks the selection answered.")
                                                SelectionBarAction.MarkUnanswered -> S("Clears answered on the selection.")
                                                SelectionBarAction.Undelete -> S("Clears deleted on the selection.")
                                                SelectionBarAction.Bounce -> S("Bounces the selected message.")
                                                SelectionBarAction.ForwardStyle -> S("Forwards in this style.")
                                                SelectionBarAction.ClearSelection -> S("Clears the selection.")
                                            }
                                            HelpDropdownMenuItem(
                                                label = label,
                                                help = help,
                                                page = "messages.html",
                                                text = { Text(label) },
                                                enabled = action != SelectionBarAction.Bounce || (!allMailbox && selectedHits.isEmpty()),
                                                onClick = { run(action) },
                                            )
                                        }
                                        SelectionMenuEntry.Customize -> {
                                            val title = S("Customize toolbar…")
                                            HelpDropdownMenuItem(
                                                label = title,
                                                help = S("Chooses which actions stay on the bar."),
                                                page = "messages.html",
                                                text = { Text(title) },
                                                onClick = {
                                                    selectionMore = false
                                                    onCustomizeSelection()
                                                },
                                            )
                                        }
                                    }
                                }
    }

                        val selectionIcons = ArrayList<@Composable () -> Unit>(selectionLayout.toolbar.size)
                        val selectionAlternates = alternateDeletePolicies(effectivePolicy, uidPlusNow, trashKnown)
                        for (action in selectionLayout.toolbar) {
                            val show = when (action) {
                                SelectionBarAction.MarkDeleted -> DeletePolicy.MarkDeleted in selectionAlternates
                                SelectionBarAction.MoveToTrash -> DeletePolicy.MoveToTrash in selectionAlternates
                                SelectionBarAction.DeletePermanently -> DeletePolicy.DeletePermanently in selectionAlternates
                                SelectionBarAction.Undelete -> showUndelete
                                SelectionBarAction.ForwardStyle -> !allMailbox && selected.size == 1 && selectedHits.isEmpty()
                                else -> true
                            }
                            if (!show) continue
                            val face = selectionLayout.faces[action] ?: ButtonFace()
                            val enabled = action != SelectionBarAction.Bounce || (!allMailbox && selectedHits.isEmpty())
                            selectionIcons.add {
                                val label = when (action) {
                                    SelectionBarAction.Seen -> seenText
                                    SelectionBarAction.Flag -> flagText
                                    SelectionBarAction.Move -> moveText
                                    SelectionBarAction.Delete -> deletePolicyLabel(effectivePolicy)
                                    SelectionBarAction.MarkDeleted -> deletePolicyLabel(DeletePolicy.MarkDeleted)
                                    SelectionBarAction.MoveToTrash -> deletePolicyLabel(DeletePolicy.MoveToTrash)
                                    SelectionBarAction.DeletePermanently -> deletePolicyLabel(DeletePolicy.DeletePermanently)
                                    SelectionBarAction.ForwardStyle -> forwardStyleName(account.forwardAsAttachment)
                                    SelectionBarAction.SelectAll -> S("Select all")
                                    SelectionBarAction.MarkAnswered -> S("Mark answered")
                                    SelectionBarAction.MarkUnanswered -> S("Mark unanswered")
                                    SelectionBarAction.Undelete -> S("Undelete")
                                    SelectionBarAction.Bounce -> S("Bounce")
                                    SelectionBarAction.ClearSelection -> S("Clear selection")
                                }
                                val icon = if (action == SelectionBarAction.Seen) {
                                    if (markUnread) Icons.Filled.Email else Icons.Filled.Drafts
                                } else {
                                    selectionDefaultIcon(action)
                                }
                                BarActionControl(
                                    title = label,
                                    face = face,
                                    defaultIcon = icon,
                                    onClick = {
                                        when (action) {
                                            SelectionBarAction.SelectAll -> selectAllMessages()
                                            SelectionBarAction.MarkDeleted -> {
                                                val uids = selected.map { it.uid }
                                                val hits = selectedHits.map { it.mailbox to it.uid }
                                                val entire = allMailbox
                                                enqueueModel {
                                                    val trash = readKnownTrash()
                                                    applyDeletePolicy(DeletePolicy.MarkDeleted, uids, entire, trash, hits)
                                                }
                                            }
                                            SelectionBarAction.MoveToTrash -> {
                                                val uids = selected.map { it.uid }
                                                val hits = selectedHits.map { it.mailbox to it.uid }
                                                val entire = allMailbox
                                                enqueueModel {
                                                    val trash = readKnownTrash()
                                                    applyDeletePolicy(DeletePolicy.MoveToTrash, uids, entire, trash, hits)
                                                }
                                            }
                                            SelectionBarAction.DeletePermanently -> {
                                                val uids = selected.map { it.uid }
                                                val hits = selectedHits.map { it.mailbox to it.uid }
                                                val entire = allMailbox
                                                enqueueModel {
                                                    val trash = readKnownTrash()
                                                    if (account.askBeforeExpunge) {
                                                        pendingPermanent = PendingDelete(
                                                            uids,
                                                            entire,
                                                            fromSwipe = false,
                                                            hits = hits,
                                                            policy = DeletePolicy.DeletePermanently,
                                                        )
                                                    } else {
                                                        applyDeletePolicy(DeletePolicy.DeletePermanently, uids, entire, trash, hits)
                                                    }
                                                }
                                            }
                                            SelectionBarAction.MarkAnswered -> applySelectionFlags(setOf("\\Answered"), emptySet())
                                            SelectionBarAction.MarkUnanswered -> applySelectionFlags(emptySet(), setOf("\\Answered"))
                                            SelectionBarAction.Undelete -> applySelectionFlags(emptySet(), setOf("\\Deleted"))
                                            SelectionBarAction.Bounce -> onCompose(model.bounceSeed(selected.map { it.uid }))
                                            SelectionBarAction.ForwardStyle -> {
                                                val oneUid = selected.single().uid
                                                onCompose(
                                                    ComposeSeed(
                                                        ComposeKind.Forward,
                                                        mailbox,
                                                        listOf(oneUid),
                                                        model.listedEpoch(mailbox),
                                                        forwardAsAttachment = !account.forwardAsAttachment,
                                                    ),
                                                )
                                            }
                                            SelectionBarAction.ClearSelection -> clearSelection()
                                            SelectionBarAction.Seen -> toggleSeen()
                                            SelectionBarAction.Flag -> toggleFlag()
                                            SelectionBarAction.Move -> moveSelected()
                                            SelectionBarAction.Delete -> deleteSelected()
                                        }
                                    },
                                    enabled = enabled,
                                )
                            }
                        }
                        ToolbarIconRows(
                            maxRows = org.dlang.liveimap.ui.toolbar.ToolbarStore.selectionRows(),
                            onRows = { count -> iconRows = count },
                            icons = selectionIcons,
                        )
                        Box {
                            HelpIconButton(
                                label = S("More"),
                                help = S("The rest of the index actions."),
                                page = "messages.html#more",
                                onClick = { selectionMore = true },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = S("More"),
                                )
                            }
                            DropdownMenu(
                                expanded = selectionMore,
                                onDismissRequest = { selectionMore = false },
                            ) {
                                IndexSelectionMenu()
                            }
                        }
    }

    @Composable
    fun RowScope.IndexFolderBar() {
                        DebugStatusIcon(debugStatus)
                        val barLayout = org.dlang.liveimap.ui.toolbar.ToolbarStore.indexBar()

                        val chooseSort: (SortKey) -> Unit = { key ->
                            menuOpen = false
                            enqueueModel {
                                val next = FolderView(key, view.newestFirst)
                                if (needsLargeClientAsk(next)) return@enqueueModel
                                if (needsServerThreadAsk(next)) return@enqueueModel
                                if (needsServerSortAsk(next)) return@enqueueModel
                                query = ""
                                narrowArmed = false
                                prompt = null

                                noteVisibleTop()
                                model.applyView(next)
                                seedExpandedFromStyle()
                                pull()

                                if (model.rows.isNotEmpty()) scrollToStart()
                            }
                        }
                        val chooseDirection: (Boolean) -> Unit = { newestFirst ->
                            menuOpen = false
                            val next = view.copy(newestFirst = newestFirst)
                            enqueueModel {
                                if (needsLargeClientAsk(next)) return@enqueueModel
                                if (needsServerSortAsk(next)) return@enqueueModel
                                query = ""
                                narrowArmed = false
                                prompt = null

                                noteVisibleTop()
                                model.applyView(next)
                                seedExpandedFromStyle()
                                pull()

                                if (model.rows.isNotEmpty()) scrollToStart()
                            }
                        }
                        fun sortKey(action: IndexBarAction): SortKey? = when (action) {
                            IndexBarAction.Arrival -> SortKey.Arrival
                            IndexBarAction.Date -> SortKey.Date
                            IndexBarAction.From -> SortKey.From
                            IndexBarAction.Subject -> SortKey.Subject
                            IndexBarAction.To -> SortKey.To
                            IndexBarAction.Cc -> SortKey.Cc
                            IndexBarAction.Size -> SortKey.Size
                            IndexBarAction.Thread -> SortKey.ThreadReferences
                            IndexBarAction.OrderedSubject -> SortKey.ThreadOrderedSubject
                            else -> null
                        }
                        fun indexShown(action: IndexBarAction): Boolean = when (action) {
                            IndexBarAction.OpenAt -> account.openAtInIndexMenu
                            else -> true
                        }
                        fun indexEnabled(action: IndexBarAction): Boolean {
                            val key = sortKey(action)
                            if (key != null) {
                                return sortKeyAdvertised(
                                    session.featureCaps,
                                    key,
                                    slowerClientSort(account),
                                    slowerClientThread(account),
                                )
                            }
                            return when (action) {
                                IndexBarAction.Expunge -> uidPlusNow
                                else -> true
                            }
                        }
                        fun runIndex(action: IndexBarAction) {
                            val key = sortKey(action)
                            when {
                                action == IndexBarAction.Newest -> chooseDirection(true)
                                action == IndexBarAction.Oldest -> chooseDirection(false)
                                key != null -> chooseSort(key)
                                action == IndexBarAction.OpenAt -> {
                                    menuOpen = false
                                    openAt = true
                                }
                                action == IndexBarAction.Expunge -> {
                                    if (!uidPlusNow) return
                                    menuOpen = false
                                    if (account.askBeforeExpunge) {
                                        pendingExpungeUids = null
                                        confirmExpunge = true
                                    } else {
                                        enqueueModel {
                                            model.expunge()
                                            pull()
                                        }
                                    }
                                }
                                action == IndexBarAction.SelectAll -> {
                                    menuOpen = false
                                    selectAllMessages()
                                }
                                action == IndexBarAction.FolderInfo -> {
                                    menuOpen = false
                                    enqueueModel {
                                        val info = try {
                                            model.shownInfo() // F123
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: MailFailure) {
                                            postSnack(error.text)
                                            return@enqueueModel
                                        }
                                        folderInfo = info
                                    }
                                }
                                action == IndexBarAction.Jump -> {
                                    menuOpen = false
                                    jumpText = ""
                                    jumpOpen = true
                                }
                                action == IndexBarAction.NextUnread -> {
                                    menuOpen = false
                                    enqueueModel {
                                        var moved = false
                                        var snackNone = false
                                        var askName: String? = null
                                        try {
                                            val landed = model.nextUnread()
                                            pull()
                                            if (landed) {
                                                moved = true
                                            } else if (model.notice == null) {
                                                val name = nextUnseenFolder(
                                                    mailbox,
                                                    folderList.unseenFolderOrder(),
                                                )
                                                if (name == null) snackNone = true else askName = name
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: MailFailure) {
                                            postSnack(error.text)
                                            return@enqueueModel
                                        }
                                        if (moved) scrollToStart()
                                        else if (snackNone) {
                                            postSnack(S(appContext, "No unread messages"))
                                        } else if (askName != null) {
                                            nextFolderTarget = askName
                                        }
                                    }
                                }
                                action == IndexBarAction.MarkAllRead -> {
                                    menuOpen = false
                                    confirmMarkAllRead = true
                                }
                                action == IndexBarAction.Refresh -> {
                                    menuOpen = false
                                    refreshIndex()
                                }
                                action == IndexBarAction.Search -> {
                                    menuOpen = false
                                    searchFieldOpen = false
                                    searchVisible = true
                                }
                                action == IndexBarAction.Filter -> {
                                    menuOpen = false
                                    filterOpen = true
                                }
                            }
                        }
    @Composable
    fun IndexSortMenu() {
                        ObscuredTouchFilter()
                        for (entry in indexMenuTail(barLayout)) {
                            when (entry) {
                                IndexMenuEntry.Divider -> HorizontalDivider()
                                is IndexMenuEntry.Action -> {
                                    val action = entry.action
                                    if (!indexShown(action)) continue
                                    val key = sortKey(action)
                                    when {
                                        action == IndexBarAction.Newest -> DirectionMenuChoice(
                                            label = S("Newest"),
                                            selected = view.newestFirst,
                                            onClick = { chooseDirection(true) },
                                        )
                                        action == IndexBarAction.Oldest -> DirectionMenuChoice(
                                            label = S("Oldest"),
                                            selected = !view.newestFirst,
                                            onClick = { chooseDirection(false) },
                                        )
                                        key != null -> SortMenuChoice(
                                            key = key,
                                            selected = key == view.key,
                                            enabled = indexEnabled(action),
                                            onClick = { chooseSort(key) },
                                            label = if (action == IndexBarAction.OrderedSubject) S("Ordered subject") else null,
                                        )
                                        action == IndexBarAction.OpenAt -> {
                                            val openAtLabel = S("Open this folder at…", name = "label_open_at")
                                            HelpDropdownMenuItem(
                                                label = openAtLabel,
                                                help = S("Chooses where the index opens."),
                                                page = "messages.html",
                                                text = { Text(openAtLabel) },
                                                onClick = { runIndex(action) },
                                            )
                                        }
                                        action == IndexBarAction.Expunge -> {
                                            val expungeLabel = S("Expunge…")
                                            HelpDropdownMenuItem(
                                                label = expungeLabel,
                                                help = S("Removes messages marked deleted."),
                                                page = "messages.html",
                                                text = {
                                                    Column {
                                                        Text(expungeLabel)
                                                        if (!uidPlusNow) {
                                                            Text(
                                                                text = S("UIDPLUS is not advertised."),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    }
                                                },
                                                enabled = uidPlusNow,
                                                onClick = { runIndex(action) },
                                            )
                                        }
                                        else -> {
                                            val title = indexActionTitle(action)
                                            HelpDropdownMenuItem(
                                                label = title,
                                                help = indexActionHelp(action),
                                                page = "messages.html",
                                                text = { Text(title) },
                                                enabled = indexEnabled(action),
                                                onClick = { runIndex(action) },
                                            )
                                        }
                                    }
                                }
                                IndexMenuEntry.Customize -> {
                                    val title = S("Customize toolbar…")
                                    HelpDropdownMenuItem(
                                        label = title,
                                        help = S("Chooses which actions stay on the bar."),
                                        page = "messages.html",
                                        text = { Text(title) },
                                        onClick = {
                                            menuOpen = false
                                            onCustomize()
                                        },
                                    )
                                }
                            }
                        }
    }

                        if (!connected) {
                            if (IndexBarAction.Refresh in barLayout.toolbar) {
                                val face = barLayout.faces[IndexBarAction.Refresh] ?: ButtonFace()
                                BarActionControl(
                                    title = S("Refresh"),
                                    face = face,
                                    defaultIcon = indexDefaultIcon(IndexBarAction.Refresh),
                                    onClick = { refreshIndex() },
                                    help = S("Loads this folder again."),
                                    page = "messages.html#refresh",
                                )
                            }
                            SideEffect { iconRows = 1 }
                        }
                        if (connected) {
                        val indexIcons = ArrayList<@Composable () -> Unit>(barLayout.toolbar.size)
                        for (action in barLayout.toolbar) {
                            if (!indexShown(action)) continue
                            val face = barLayout.faces[action] ?: ButtonFace()
                            if (action == IndexBarAction.Filter) {
                                indexIcons.add {
                                    Box {
                                        BarActionControl(
                                            title = S("Filter"),
                                            face = face,
                                            defaultIcon = indexDefaultIcon(action),
                                            onClick = { filterOpen = true },
                                            help = S("Shows one kind of message."),
                                            page = "messages.html#filter",
                                        )
                                        IndexFilterMenu(
                                            expanded = filterOpen,
                                            filterActive = filterActive,
                                            canWiden = canWiden,
                                            onDismiss = { filterOpen = false },
                                            onShowAll = { runShowAll() },
                                            onNarrow = { narrowArmed = true },
                                            onWiden = { runWiden() },
                                            onNeedsValue = { choice ->
                                                prompt = choice
                                                promptText = ""
                                            },
                                            onCriterion = { kind, label -> runCriterion(kind, "", label) },
                                        )
                                    }
                                }
                            } else {
                                indexIcons.add {
                                    val title = indexActionTitle(action)
                                    val help = when (action) {
                                        IndexBarAction.Refresh -> S("Loads this folder again.")
                                        IndexBarAction.Search -> S("Searches this folder. Subject is the usual field.")
                                        else -> null
                                    }
                                    val page = when (action) {
                                        IndexBarAction.Refresh -> "messages.html#refresh"
                                        IndexBarAction.Search -> "messages.html#search"
                                        else -> null
                                    }
                                    BarActionControl(
                                        title = title,
                                        face = face,
                                        defaultIcon = indexDefaultIcon(action),
                                        onClick = { runIndex(action) },
                                        enabled = indexEnabled(action),
                                        help = help,
                                        page = page,
                                    )
                                }
                            }
                        }
                        ToolbarIconRows(
                            maxRows = org.dlang.liveimap.ui.toolbar.ToolbarStore.indexRows(),
                            onRows = { count -> iconRows = count },
                            icons = indexIcons,
                        )
                Box {
                    HelpIconButton(
                        label = S("Sort"),
                        help = S("Changes the order of this folder."),
                        page = "messages.html#sort",
                        onClick = { menuOpen = true },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sort,
                            contentDescription = S("Sort"),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        IndexSortMenu()
                    }
                    if (IndexBarAction.Filter !in barLayout.toolbar) {
                        IndexFilterMenu(
                            expanded = filterOpen,
                            filterActive = filterActive,
                            canWiden = canWiden,
                            onDismiss = { filterOpen = false },
                            onShowAll = { runShowAll() },
                            onNarrow = { narrowArmed = true },
                            onWiden = { runWiden() },
                            onNeedsValue = { choice ->
                                prompt = choice
                                promptText = ""
                            },
                            onCriterion = { kind, label -> runCriterion(kind, "", label) },
                        )
                    }
                }
                    }
    }

            TopAppBar(
                title = {
                    if (multiSelect) {
                        Text(
                            text = selectionLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Column {
                            MailboxTitleLines(heading.leaf, heading.parent)
                            val sortLine = S(
                                "%1\$s, %2\$s",
                                sortShortLabel(view.key),
                                if (view.newestFirst) S("Newest") else S("Oldest"),
                                name = "settings_sort_line",
                            )
                            val criteria = if (filterActive) {
                                filters.joinToString(", ") { filterChipText(it) }
                            } else {
                                ""
                            }
                            Text(
                                text = if (filterActive && criteria.isNotEmpty()) "$sortLine · $criteria" else sortLine,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (multiSelect) {
                        IconButton(onClick = { clearSelection() }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = S("Close"),
                            )
                        }
                    } else androidx.compose.foundation.layout.Row {
                        org.dlang.liveimap.ui.DrawerToggleButton()
                        HelpIconButton(
                            label = S("Back"),
                            help = S("Returns to the folder list."),
                            page = "messages.html#back",
                            onClick = { leaveIndex() },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = S("Back"),
                            )
                        }
                    }
                },
                actions = {
                    if (multiSelect) {
                        IndexBulkBar()
                    } else {
                        IndexFolderBar()
                    }
                },
                expandedHeight = toolbarExpandedHeight(iconRows),
                windowInsets = mailBarInsets(),
            )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            IndexTopBar()
        },
        contentWindowInsets = mailScreenInsets(),
    ) { padding ->
    Box(Modifier.fillMaxSize().padding(padding)) {
    Column(Modifier.fillMaxSize()) {
        ConnectionStatusStrip(connectionState, onRetry = { retryConnection() })
        val progress = longProgress
        if (progress != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val fraction = progress.fraction
                if (fraction != null) {
                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.weight(1f).height(4.dp))
                    Text(
                        S("%1\$d of %2\$d", progress.done, progress.total),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.weight(1f).height(4.dp))
                }
                TextButton(onClick = { model.cancelSearch() }) { Text(S("Cancel", name = "index_search_cancel")) }
            }
        } else if (loading && banner == null) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            )
        }
        val shownBanner = banner
        if (shownBanner != null) {
            FailureBanner(message = shownBanner) {
                banner = null
                loading = true
                loadToken += 1
            }
        }
        if (connected) {
                if (confirmExpunge) {
                    val uidPlus = session.featureCaps.uidPlus
                    val trashLine = S("This folder is your Trash (%1\$s).", knownTrashName)
                    val bodyLine = S("Permanently removes messages marked deleted in this folder. This cannot be undone.")
                    val othersLine = S("This includes messages marked deleted by other clients.")
                    val body = buildString {
                        // F90: say plainly when this folder is the (detected or configured) Trash.
                        if (knownTrashName.isNotEmpty() && sameMailbox(mailbox, knownTrashName)) {
                            append(trashLine)
                            append(" ")
                        }
                        append(bodyLine)
                        if (!uidPlus) {
                            append(" ")
                            append(othersLine)
                        }
                    }
                    AlertDialog(
                        onDismissRequest = {
                            confirmExpunge = false
                            pendingExpungeUids = null
                        },
                        title = { Text(S("Expunge?")) },
                        text = { Text(body) },
                        confirmButton = {
                            TextButton(onClick = {
                                val specific = pendingExpungeUids
                                pendingExpungeUids = null
                                confirmExpunge = false
                                enqueueModel {
                                    var ok = false

                                    if (specific != null) model.expungeUids(specific) else model.expunge()
                                    pull()
                                    ok = model.notice == null
                                
                                    if (specific != null) finishUndoExpunge(ok)
                                }
                            }) { Text(S("Expunge"), color = MaterialTheme.colorScheme.error) }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                confirmExpunge = false
                                pendingExpungeUids = null
                            }) { Text(S("Cancel", name = "index_cancel")) }
                        },
                    )
                }
            if (filterActive || model.searchActive) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        filters.forEachIndexed { index, filter ->
                            val chipText = filterChipText(filter)
                            FilterChip(
                                selected = true,
                                onClick = {
                                    enqueueModel {

                                        noteVisibleTop()
                                        model.dropFiltersFrom(index)
                                        pull()
                                    
                                        if (model.notice == null) narrowArmed = false
                                        if (model.rows.isNotEmpty()) scrollToStart()
                                    }
                                },
                                label = { Text(chipText) },
                            )
                        }
                    }
                    Text(
                        text = indexMatchCountText(model.order.size, folderExists, model.searchActive, model.searchScope),
                        modifier = Modifier.padding(start = 8.dp),
                        maxLines = 1,
                    )
                }
            }
            if (searchVisible) {
                IndexSearchBar()
            }
            val flagsFor = flagUid
            if (flagsFor != null) {
                Text(S("Flags"), modifier = Modifier.padding(horizontal = 8.dp))
                indexFlags.forEach { flag ->
                    Row {
                        TextButton(
                            onClick = {
                                enqueueModel {

                                    model.changeFlags(listOf(flagsFor.uid), setOf(flag), emptySet())
                                    pull()
                                
                                }
                            },
                        ) { Text(S("Set %1\$s", flag)) }
                        TextButton(
                            onClick = {
                                enqueueModel {

                                    model.changeFlags(listOf(flagsFor.uid), emptySet(), setOf(flag))
                                    pull()
                                
                                }
                            },
                        ) { Text(S("Clear %1\$s", flag)) }
                    }
                }
                TextButton(onClick = { flagUid = null }) { Text(S("Close")) }
            }
            IndexMessageList()
        }
        }
        IndexUndoSnackbar()
    }
    }
    IndexDialogs()
}

@Composable
private fun LargeFolderAskDialog(
    title: String,
    body: String,
    onOnce: () -> Unit,
    onAlways: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onOnce) { Text(S("Just this once")) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onAlways) { Text(S("Always for this folder")) }
                TextButton(onClick = onCancel) { Text(S("Cancel", name = "index_cancel")) }
            }
        },
    )
}

internal enum class AskAnswer {
    Once,
    Always,
    Cancel,
}

private fun indexPartyName(mailbox: String, sentMailbox: String, recipients: String, from: String): String {
    if (sentMailbox.isNotEmpty() && mailbox == sentMailbox && recipients.isNotBlank()) return recipients
    return from
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IndexMessageRow(
    row: IndexRow,
    mailbox: String,
    account: Settings,
    depth: Int = 0,
    position: Int = 0,
    selected: Boolean,
    multiSelect: Boolean,
    leftToRight: Boolean,
    sequenceWidth: Dp,
    sequenceStyle: TextStyle,
    dateWidth: Dp,
    dateStyle: TextStyle,
    nowEpoch: Long,
    zone: ZoneId,
    nowWord: String,
    minWord: String,
    hourWord: String,
    hoursWord: String,
    dayWord: String,
    daysWord: String,
    agoPhrase: String,
    aheadPhrase: String,
    badPattern: String,
    threadCount: String? = null,
    threadExpanded: Boolean = false,
    onToggleThread: () -> Unit = {},
    marked: Boolean = false,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onSwipe: suspend (SwipeBinding) -> Unit,
) {
    var width by remember { mutableIntStateOf(0) }
    val holder = remember { SwipeBoxHolder() }
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { distance -> distance * swipeWidthPercent() / 100f },
        confirmValueChange = { target ->
            if (target == SwipeToDismissBoxValue.Settled) {
                true
            } else if (multiSelect) {
                false
            } else {
                val box = holder.state ?: return@rememberSwipeToDismissBoxState false
                val offset = runCatching { box.requireOffset() }.getOrDefault(0f)
                swipeReached(offset, width.toFloat())
            }
        },
    )
    holder.state = dismissState
    val haptic = LocalHapticFeedback.current
    var crossed by remember { mutableStateOf(false) }
    val dragOffset = runCatching { dismissState.requireOffset() }.getOrDefault(0f)
    val dragBinding = swipeBindingForOffset(dragOffset, leftToRight, account.swipeTrailing, account.swipeLeading)
    val crossedNow = dragBinding != null && dragBinding.action != SwipeAction.None && swipeReached(dragOffset, width.toFloat())
    SideEffect {
        if (crossedNow) {
            if (!crossed) {
                crossed = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } else if (crossed) {
            crossed = false
        }
    }
    LaunchedEffect(dismissState.currentValue) {
        val value = dismissState.currentValue
        if (value == SwipeToDismissBoxValue.Settled || multiSelect) return@LaunchedEffect
        val binding = indexSwipeBinding(
            offsetPx = dismissOffset(value, width.toFloat(), leftToRight),
            widthPx = width.toFloat().coerceAtLeast(1f),
            leftToRight = leftToRight,
            multiSelect = false,
            trailing = account.swipeTrailing,
            leading = account.swipeLeading,
        )
        if (binding != null) onSwipe(binding)
        dismissState.reset()
    }
    Box(
        Modifier
            .padding(start = (depth.coerceAtMost(6) * 16).dp)
            .onSizeChanged { width = it.width }
            .fillMaxWidth(),
    ) {
        val startSide = if (leftToRight) account.swipeLeading else account.swipeTrailing
        val endSide = if (leftToRight) account.swipeTrailing else account.swipeLeading
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = swipeSideEnabled(startSide, multiSelect),
            enableDismissFromEndToStart = swipeSideEnabled(endSide, multiSelect),
            gesturesEnabled = swipeSideEnabled(startSide, multiSelect) || swipeSideEnabled(endSide, multiSelect),
            backgroundContent = {
                val offset = runCatching { dismissState.requireOffset() }.getOrDefault(0f)
                val binding = swipeBindingForOffset(
                    offsetPx = offset,
                    leftToRight = leftToRight,
                    trailing = account.swipeTrailing,
                    leading = account.swipeLeading,
                )
                if (binding != null && binding.action != SwipeAction.None) {
                    val visual = swipeVisual(binding.action)
                    val tint = if (binding.action == SwipeAction.Delete) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    val atStart = if (leftToRight) offset > 0f else offset < 0f
                    val reached = swipeReached(offset, width.toFloat())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                swipeContainerColor(visual.container).copy(
                                    alpha = if (reached) 1f else 0.45f,
                                ),
                            )
                            .padding(
                                start = if (atStart) 24.dp else 0.dp,
                                end = if (atStart) 0.dp else 24.dp,
                            ),
                        contentAlignment = if (atStart) Alignment.CenterStart else Alignment.CenterEnd,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (atStart) {
                                SwipeActionIcon(visual.icon, tint)
                                Text(
                                    text = swipeActionName(binding.action),
                                    color = tint,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            } else {
                                Text(
                                    text = swipeActionName(binding.action),
                                    color = tint,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                SwipeActionIcon(visual.icon, tint)
                            }
                        }
                    }
                }
            },
        ) {
            val statusDescription = indexStatusDescription(
                row.flags,
                row.toMe,
                row.hasAttachment,
                S("forwarded"),
                S("replied"),
                S("flagged"),
                S("to me"),
                S("has attachment"),
            )
            val rowSelected = selected
            val markColor = MaterialTheme.colorScheme.primary
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (marked) Modifier.testTag("index-cursor") else Modifier)
                    .drawBehind {
                        if (marked) drawRect(markColor, size = Size(4.dp.toPx(), size.height))
                    }
                    .background(
                        if (rowSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    )
                    .combinedClickable(onLongClick = onLongPress, onClick = onClick)
                    .semantics {
                        this.selected = rowSelected
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                val appearance = indexAppearance(row.flags)
                val textColor = MaterialTheme.colorScheme.onSurface.copy(alpha = appearance.alpha)
                val decoration = if (appearance.strikethrough) TextDecoration.LineThrough else TextDecoration.None
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.width(sequenceWidth)) {
                        if (position != 0) {
                            Text(
                                text = position.toString(),
                                modifier = Modifier.fillMaxWidth(),
                                style = sequenceStyle,
                                color = textColor,
                                textDecoration = decoration,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                    IndexStatusColumn(
                        row,
                        statusDescription,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        if (row.mailbox.isNotEmpty()) {
                            Text(
                                text = org.dlang.liveimap.ui.nonAscii(row.mailbox),
                                color = textColor,
                                textDecoration = decoration,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (depth > 6) {
                                Text(
                                    text = depth.toString(),
                                    modifier = Modifier.padding(end = 4.dp),
                                    color = textColor,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            Text(
                                text = org.dlang.liveimap.ui.nonAscii(indexPartyName(mailbox, account.sentMailbox, row.recipients, row.from)),
                                modifier = Modifier.weight(1f),
                                color = textColor,
                                textDecoration = decoration,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            rememberIndexFormatter(
                                if (account.dateFormat == DateFormat.Custom) account.datePattern else "",
                            )
                            Text(
                                text = formatIndexDate(
                                    epochSeconds = row.internalDateEpoch,
                                    format = account.dateFormat,
                                    pattern = account.datePattern,
                                    nowEpoch = nowEpoch,
                                    zone = zone,
                                    nowWord = nowWord,
                                    minWord = minWord,
                                    hourWord = hourWord,
                                    hoursWord = hoursWord,
                                    dayWord = dayWord,
                                    daysWord = daysWord,
                                    agoPhrase = agoPhrase,
                                    aheadPhrase = aheadPhrase,
                                    badPattern = badPattern,
                                ),
                                modifier = Modifier.width(dateWidth),
                                style = dateStyle,
                                color = textColor,
                                textDecoration = decoration,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.End,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val mark = threadCount
                            if (mark != null) {
                                Icon(
                                    imageVector = if (threadExpanded) Icons.Filled.ExpandMore else Icons.Filled.ChevronRight,
                                    contentDescription = if (threadExpanded) {
                                            S("Thread expanded")
                                        } else {
                                            S("Thread collapsed")
                                        },
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clickable(role = Role.Button, onClick = onToggleThread),
                                    tint = textColor,
                                )
                                Text(
                                    text = mark,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .clickable(role = Role.Button, onClick = onToggleThread),
                                    color = textColor,
                                    textDecoration = decoration,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = indexSubjectText(
                                    org.dlang.liveimap.ui.nonAscii(row.subject),
                                    row.headerNote,
                                    row.previewFailed,
                                ),
                                modifier = Modifier.weight(1f),
                                color = textColor,
                                textDecoration = decoration,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                val config = androidx.compose.ui.platform.LocalConfiguration.current
                val lines = previewLines(
                    account,
                    org.dlang.liveimap.settings.planLayout(
                        config.screenWidthDp, config.screenHeightDp, androidx.compose.ui.platform.LocalDensity.current.fontScale,
                    ).preview,
                )
                val preview = if (row.previewFailed) null else row.preview
                if (lines > 0 && preview != null) {
                    Text(
                        text = preview,
                        color = textColor,
                        textDecoration = decoration,
                        maxLines = lines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

internal fun indexSubjectText(subject: AnnotatedString, headerNote: String, previewFailed: Boolean): AnnotatedString {
    val extra = buildString {
        if (headerNote.isNotEmpty()) append(headerNote)
        if (previewFailed) {
            if (isNotEmpty()) append(' ')
            append("preview failed")
        }
    }
    if (extra.isEmpty()) return subject
    return buildAnnotatedString {
        append(subject)
        append(' ')
        append(extra)
    }
}

@Composable
private fun FailureBanner(message: String, onRetry: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.errorContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = null,
            )
            Text(
                text = message,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            TextButton(onClick = onRetry) { Text(S("Retry", name = "index_retry")) }
        }
    }
}

@Composable
private fun deletePolicyLabel(policy: DeletePolicy): String = stringResource(
    when (policy) {
        DeletePolicy.MarkDeleted -> SettingsTreeGenerated.resource("settings_mark_deleted")
        DeletePolicy.MoveToTrash -> SettingsTreeGenerated.resource("settings_move_to_trash")
        DeletePolicy.DeletePermanently -> SettingsTreeGenerated.resource("settings_delete_permanently")
    },
)

@Composable
private fun startRuleName(rule: StartRule): String = stringResource(
    when (rule) {
        StartRule.FirstUnseen -> SettingsTreeGenerated.resource("label_first_unread")
        StartRule.FirstRecent -> SettingsTreeGenerated.resource("label_first_recent")
        StartRule.FirstImportant -> SettingsTreeGenerated.resource("label_first_important")
        StartRule.FirstImportantOrUnseen -> SettingsTreeGenerated.resource("label_first_important_unread")
        StartRule.FirstImportantOrRecent -> SettingsTreeGenerated.resource("label_first_important_recent")
        StartRule.First -> SettingsTreeGenerated.resource("label_top")
        StartRule.Last -> SettingsTreeGenerated.resource("label_bottom")
        StartRule.Newest -> SettingsTreeGenerated.resource("label_newest_message")
    },
)

@Composable
private fun swipeActionName(action: SwipeAction): String = when (action) {
        SwipeAction.None -> S("No action")
        SwipeAction.Delete -> S("Delete")
        SwipeAction.Move -> S("Move")
        SwipeAction.Reply -> S("Reply")
        SwipeAction.ReplyAll -> S("Reply all")
        SwipeAction.SetFlag -> S("Set flag")
        SwipeAction.ClearFlag -> S("Clear flag")
        SwipeAction.FlagScreen -> S("Flag screen")
        SwipeAction.Next -> S("Next")
        SwipeAction.Previous -> S("Previous")
    }

@Composable
private fun forwardStyleName(asAttachment: Boolean): String = oppositeForwardLabel(
    S("Forward inline"),
    S("Forward as attachment", name = "label_forward_attachment"),
    asAttachment,
)

@Composable
private fun sortShortLabel(key: SortKey): String = when (key) {
        SortKey.Arrival -> S("Arrival")
        SortKey.Date -> S("Date")
        SortKey.From -> S("From")
        SortKey.Subject -> S("Subject")
        SortKey.To -> S("To")
        SortKey.Cc -> S("Cc")
        SortKey.Size -> S("Size")
        SortKey.ThreadReferences -> S("Thread")
        SortKey.ThreadOrderedSubject -> S("Ordered")
    }

internal fun sortKeyAdvertised(
    capabilities: Capabilities,
    key: SortKey,
    clientSort: Boolean = false,
    clientThread: Boolean = false,
): Boolean {
    return when (key) {
        SortKey.Arrival -> true
        SortKey.Date, SortKey.From, SortKey.Subject, SortKey.To, SortKey.Cc, SortKey.Size ->
            capabilities.sort || clientSort
        SortKey.ThreadReferences -> capabilities.threadReferences || clientThread
        SortKey.ThreadOrderedSubject -> capabilities.threadOrderedSubject || clientThread
    }
}

internal fun usesClientFallback(
    capabilities: Capabilities,
    key: SortKey,
    clientSort: Boolean,
    clientThread: Boolean,
): Boolean {
    return when (key) {
        SortKey.Date, SortKey.From, SortKey.Subject, SortKey.To, SortKey.Cc, SortKey.Size ->
            !capabilities.sort && clientSort
        SortKey.ThreadReferences -> !capabilities.threadReferences && clientThread
        SortKey.ThreadOrderedSubject -> !capabilities.threadOrderedSubject && clientThread
        else -> false
    }
}

@Composable
private fun DirectionMenuChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    HelpDropdownMenuItem(
        label = label,
        help = S("Sorts in this direction."),
        page = "messages.html",
        text = { Text(label) },
        onClick = onClick,
        leadingIcon = if (selected) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
        } else {
            null
        },
    )
}

@Composable
private fun SortMenuChoice(
    key: SortKey,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    label: String? = null,
) {
    val labelText = label ?: sortShortLabel(key)
    val disabledLabel = S("%1\$s Not advertised", labelText)
    val shown = if (enabled) labelText else disabledLabel
    HelpDropdownMenuItem(
        label = shown,
        help = S("Sorts by this field."),
        page = "messages.html",
        text = { Text(shown) },
        onClick = onClick,
        leadingIcon = if (selected) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
        } else {
            null
        },
        enabled = enabled,
    )
}

private class SwipeBoxHolder {
    var state: SwipeToDismissBoxState? = null
}

internal class WatchBackoff {
    var onRefresh: () -> Unit = {}
    var job: Job? = null
    var attempt: Int = 0
    var skipFirstStart: Boolean = true

    fun onWatchLost(scope: CoroutineScope, session: MailSession) {
        if (job?.isActive == true) return
        attempt = 0
        val seconds = SettingsHub.uiNow().reconnectDelaysSec
        val delays = if (seconds.isEmpty()) {
            longArrayOf(2_000L, 10_000L, 60_000L)
        } else {
            LongArray(seconds.size) { index -> seconds[index].toLong() * 1_000L }
        }
        job = scope.launch {
            while (true) {
                val delayMs = delays[attempt.coerceAtMost(delays.size - 1)]
                delay(delayMs)
                try {
                    session.resume()
                    attempt = 0
                    onRefresh()
                    return@launch
                } catch (error: CancellationException) {
                    throw error
                } catch (_: MailFailure) {
                    attempt += 1
                }
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
    }
}

@Composable
private fun swipeContainerColor(name: String): Color = when (name) {
    "errorContainer" -> MaterialTheme.colorScheme.errorContainer
    "tertiaryContainer" -> MaterialTheme.colorScheme.tertiaryContainer
    "primaryContainer" -> MaterialTheme.colorScheme.primaryContainer
    else -> MaterialTheme.colorScheme.secondaryContainer
}

@Composable
private fun SwipeActionIcon(name: String, tint: Color) {
    Icon(
        imageVector = when (name) {
            "delete" -> Icons.Filled.Delete
            "drive_file_move" -> Icons.Filled.DriveFileMove
            "reply" -> Icons.AutoMirrored.Filled.Reply
            "reply_all" -> Icons.AutoMirrored.Filled.ReplyAll
            "flag" -> Icons.Filled.Flag
            else -> Icons.Outlined.OutlinedFlag
        },
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = tint,
    )
}

private fun dismissOffset(value: SwipeToDismissBoxValue, widthPx: Float, leftToRight: Boolean): Float {
    val span = if (widthPx > 0f) widthPx else 1f
    return when (value) {
        SwipeToDismissBoxValue.EndToStart -> if (leftToRight) -span else span
        SwipeToDismissBoxValue.StartToEnd -> if (leftToRight) span else -span
        SwipeToDismissBoxValue.Settled -> 0f
    }
}

@Composable
private fun BoxScope.NewMailPill(
    count: Int,
    unnumbered: Boolean,
    newestFirst: Boolean,
    onClick: () -> Unit,
) {
    val plain = S("New messages")
    val counted = P(count, count, one = "%d new message", other = "%d new messages")
    val base = if (unnumbered) plain else counted
    val up = S("%1\$s ↑", base)
    val down = S("%1\$s ↓", base)
    val spoken = S("%1\$s, jump to newest", base)
    val label = if (newestFirst) up else down
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shadowElevation = 3.dp,
        modifier = Modifier
            .align(if (newestFirst) Alignment.TopCenter else Alignment.BottomCenter)
            .padding(
                top = 8.dp,
                bottom = if (newestFirst) 8.dp else 72.dp,
            )
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        Text(
            text = label,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clearAndSetSemantics { },
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

internal sealed class IndexEntry {
    abstract val key: String

    /** position: the row's 1-based number in the current sort/thread/filter order (0 = not numbered). */
    data class Message(val row: IndexRow, val member: Boolean = false, val depth: Int = 0, val position: Int = 0) :
        IndexEntry() {
        override val key: String = row.ref.key
    }

}

internal fun buildIndexEntries(
    rows: List<IndexRow>,
    expanded: Set<MessageRef>,
    threadMembers: Map<Long, IndexRow>,
    threadHidden: Map<Long, List<Long>>,
    threadDepth: Map<Long, Int>,
    anchorPage: Int = 0,
): List<IndexEntry> {
    val entries = ArrayList<IndexEntry>(rows.size)
    val expandedUids = HashSet<Long>(expanded.size)
    for (ref in expanded) expandedUids.add(ref.uid)
    for ((index, row) in rows.withIndex()) {
        entries.add(IndexEntry.Message(row, position = rowPosition(anchorPage, index)))
        if (row.uid !in expandedUids) continue
        for (uid in threadHidden[row.uid].orEmpty()) {
            val member = threadMembers[uid] ?: continue
            entries.add(IndexEntry.Message(member, member = true, depth = threadDepth[uid] ?: 1))
        }
    }
    return entries
}

private fun rootRowIndex(entries: List<IndexEntry>, lazyIndex: Int): Int {
    if (entries.isEmpty() || lazyIndex <= 0) return 0
    var roots = 0
    val last = minOf(lazyIndex, entries.lastIndex)
    for (index in 0..last) {
        val entry = entries[index]
        if (entry is IndexEntry.Message && !entry.member) {
            if (index == lazyIndex) return roots
            roots += 1
        } else if (index == lazyIndex) {
            return (roots - 1).coerceAtLeast(0)
        }
    }
    return roots
}

internal data class MailboxTitle(val leaf: String, val parent: String)

internal fun mailboxTitle(mailbox: String, delimiter: Char): MailboxTitle {
    val cut = mailbox.lastIndexOf(delimiter)
    if (cut < 0) return MailboxTitle(mailbox, "")
    return MailboxTitle(
        leaf = mailbox.substring(cut + 1),
        parent = mailbox.substring(0, cut),
    )
}

internal fun personalDelimiter(mailbox: String, namespaces: List<Namespace>): Char? {
    val personal = namespaces.filter { it.kind == NamespaceKind.Personal }
    val matched = personal.filter { mailbox.startsWith(it.prefix) }
    val chosen = if (matched.isNotEmpty()) {
        matched.maxBy { it.prefix.length }
    } else {
        personal.firstOrNull()
    }
    return chosen?.delimiter
}

internal suspend fun mailboxTitleFor(session: MailSession, mailbox: String): MailboxTitle {
    val delimiter = try {
        personalDelimiter(mailbox, session.namespaces())
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    } ?: return MailboxTitle(mailbox, "")
    return mailboxTitle(mailbox, delimiter)
}

@Composable
internal fun MailboxTitleLines(leaf: String, parent: String) {
    Column {
        Text(
            text = leaf,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (parent.isNotEmpty()) {
            Text(
                text = parent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
