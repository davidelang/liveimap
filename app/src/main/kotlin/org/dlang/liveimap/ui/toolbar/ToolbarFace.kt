package org.dlang.liveimap.ui.toolbar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.ReplyAll
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import org.dlang.liveimap.ui.TextButton
import org.dlang.liveimap.ui.help.HelpIconButton
import org.dlang.liveimap.ui.index.filterImage
import org.dlang.liveimap.ui.reader.moveImage
import org.dlang.liveimap.ui.reader.spamImage

fun toolbarIcon(token: String): ImageVector? = when (token) {
    "refresh" -> Icons.Filled.Refresh
    "search" -> Icons.Filled.Search
    "filter" -> filterImage
    "email" -> Icons.Filled.Email
    "drafts" -> Icons.Filled.Drafts
    "flag" -> Icons.Filled.Flag
    "drive_file_move" -> Icons.Filled.DriveFileMove
    "delete" -> Icons.Filled.Delete
    "unfold_less" -> Icons.Filled.UnfoldLess
    "save" -> Icons.Filled.Save
    "restart_alt" -> Icons.Filled.RestartAlt
    "reply" -> Icons.AutoMirrored.Filled.Reply
    "reply_all" -> Icons.AutoMirrored.Filled.ReplyAll
    "forward" -> Icons.AutoMirrored.Filled.Forward
    "move" -> moveImage
    "spam" -> spamImage
    "redo" -> Icons.AutoMirrored.Filled.Redo
    "code" -> Icons.Filled.Code
    "send" -> Icons.Filled.Send
    "sort" -> Icons.Filled.Sort
    "image" -> Icons.Filled.Image
    "arrow_back" -> Icons.AutoMirrored.Filled.ArrowBack
    "more" -> Icons.Filled.MoreVert
    else -> null
}

fun toolbarIconLabel(token: String): String = when (token) {
    "refresh" -> "Refresh"
    "search" -> "Search"
    "filter" -> "Filter"
    "email" -> "Mail"
    "drafts" -> "Read"
    "flag" -> "Flag"
    "drive_file_move" -> "Move"
    "delete" -> "Delete"
    "unfold_less" -> "Collapse"
    "save" -> "Save"
    "restart_alt" -> "Reset"
    "reply" -> "Reply"
    "reply_all" -> "Reply all"
    "forward" -> "Forward"
    "move" -> "Move"
    "spam" -> "Spam"
    "redo" -> "Bounce"
    "code" -> "Headers"
    "send" -> "Send"
    "sort" -> "Sort"
    "image" -> "Image"
    "arrow_back" -> "Back"
    "more" -> "More"
    else -> token
}

data class ResolvedFace(val icon: ImageVector?, val label: String, val description: String)

fun resolveToolbarFace(title: String, face: ButtonFace, defaultIcon: ImageVector?): ResolvedFace {
    val kept = face.canonical()
    val description = kept.text.ifEmpty { title }
    if (kept.icon == TEXT_ONLY_ICON) return ResolvedFace(null, description, description)
    val catalog = if (kept.icon.isEmpty()) null else toolbarIcon(kept.icon)
    if (catalog != null) return ResolvedFace(catalog, description, description)
    if (kept.text.isNotEmpty()) return ResolvedFace(null, kept.text, kept.text)
    if (defaultIcon != null) return ResolvedFace(defaultIcon, title, title)
    return ResolvedFace(null, title, title)
}

@Composable
fun ToolbarFaceContent(title: String, face: ButtonFace, defaultIcon: ImageVector?) {
    val resolved = resolveToolbarFace(title, face, defaultIcon)
    val icon = resolved.icon
    if (icon != null) {
        Icon(imageVector = icon, contentDescription = resolved.description)
    } else {
        Text(resolved.label)
    }
}

@Composable
fun BarActionControl(
    title: String,
    face: ButtonFace,
    defaultIcon: ImageVector?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    help: String? = null,
    page: String? = null,
) {
    val resolved = resolveToolbarFace(title, face, defaultIcon)
    val icon = resolved.icon
    if (icon != null && help != null && page != null) {
        HelpIconButton(
            label = resolved.description,
            help = help,
            page = page,
            onClick = onClick,
            enabled = enabled,
        ) {
            Icon(imageVector = icon, contentDescription = resolved.description)
        }
    } else if (icon != null) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(imageVector = icon, contentDescription = resolved.description)
        }
    } else {
        TextButton(onClick = onClick, enabled = enabled) {
            Text(resolved.label)
        }
    }
}

fun indexDefaultIcon(action: IndexBarAction): ImageVector? = when (action) {
    IndexBarAction.Refresh -> Icons.Filled.Refresh
    IndexBarAction.Search -> Icons.Filled.Search
    IndexBarAction.Filter -> filterImage
    else -> null
}

fun selectionDefaultIcon(action: SelectionBarAction): ImageVector? = when (action) {
    SelectionBarAction.Flag -> Icons.Filled.Flag
    SelectionBarAction.Move -> Icons.Filled.DriveFileMove
    SelectionBarAction.Delete -> Icons.Filled.Delete
    else -> null
}

fun folderDefaultIcon(action: FolderBarAction): ImageVector? = when (action) {
    FolderBarAction.Refresh -> Icons.Filled.Refresh
    FolderBarAction.CollapseAll -> Icons.Filled.UnfoldLess
    FolderBarAction.SaveDefault -> Icons.Filled.Save
    FolderBarAction.ResetDefault -> Icons.Filled.RestartAlt
    FolderBarAction.Unsent -> null
}

fun readerDefaultIcon(action: ReaderToolbarAction): ImageVector? = when (action) {
    ReaderToolbarAction.Refresh -> Icons.Filled.Refresh
    ReaderToolbarAction.Reply -> Icons.AutoMirrored.Filled.Reply
    ReaderToolbarAction.ReplyAll -> Icons.AutoMirrored.Filled.ReplyAll
    ReaderToolbarAction.Forward -> Icons.AutoMirrored.Filled.Forward
    ReaderToolbarAction.Delete -> Icons.Filled.Delete
    ReaderToolbarAction.Move -> moveImage
    ReaderToolbarAction.Spam -> spamImage
    ReaderToolbarAction.Bounce -> Icons.AutoMirrored.Filled.Redo
    ReaderToolbarAction.Headers -> Icons.Filled.Code
    else -> null
}

fun composeDefaultIcon(action: ComposeBarAction): ImageVector? = when (action) {
    ComposeBarAction.Postpone -> Icons.Filled.Save
}
