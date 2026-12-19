package com.datadragon.app.ui.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.datadragon.app.ui.theme.AppTheme

/**
 * The one editable list-item row, shared by every list-style editor (ordinary
 * Lists and Daily Tasks) so they behave and look identical and change in one
 * place. A drag handle, a completion toggle, the editable text, and — only while
 * the row is being edited — a "+" that adds a sub-item and an "×" that deletes
 * the row.
 *
 * [rowKey] resets the local text buffer when the underlying row identity changes.
 * [completedIcon] is the icon shown when [completed] is true (the caller picks it,
 * e.g. a check or a filled box); an unchecked row always shows the blank box.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListEditorItemRow(
    rowKey: Any,
    text: String,
    completed: Boolean,
    indent: Int,
    completedIcon: ImageVector,
    crossOut: Boolean,
    dragHandleModifier: Modifier,
    isEditing: Boolean,
    requestFocus: Boolean,
    onFocused: () -> Unit,
    onFocusHandled: () -> Unit,
    onBlur: () -> Unit,
    onTextChange: (String) -> Unit,
    onToggleComplete: () -> Unit,
    onAddSubItem: () -> Unit,
    onDelete: () -> Unit,
    showCompletion: Boolean = true,
    allowSubItems: Boolean = true,
) {
    var buffer by remember(rowKey) { mutableStateOf(text) }
    // Keep the buffer in step if the stored text changes underneath (e.g. a
    // carried-in row arriving after first compose).
    LaunchedEffect(text) { if (text != buffer && text.isNotBlank()) buffer = text }
    val focusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var wasFocused by remember(rowKey) { mutableStateOf(false) }
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            focusRequester.requestFocus()
            withFrameNanos { }
            bringIntoViewRequester.bringIntoView()
            onFocusHandled()
        }
    }

    // Align every control to the first line, even when the font scales or the text wraps.
    val body = MaterialTheme.typography.bodyLarge
    val firstLineHeight = with(LocalDensity.current) { body.lineHeight.roundToPx() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(
                start = if (indent == 1) AppTheme.spacing.listIndent else 0.dp,
                end = AppTheme.spacing.related,
            ),
    ) {
        val control = Modifier.alignBy { it.measuredHeight / 2 }
        Icon(
            imageVector = Icons.Filled.DragIndicator,
            contentDescription = "Reorder",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = dragHandleModifier.then(control).padding(horizontal = AppTheme.spacing.related, vertical = AppTheme.spacing.rowInset),
        )
        if (showCompletion) IconButton(onClick = onToggleComplete, modifier = control) {
            Icon(
                imageVector = if (completed) completedIcon else Icons.Outlined.CheckBoxOutlineBlank,
                contentDescription = if (completed) "Mark not done" else "Mark done",
                tint = if (completed) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        val struck = completed && crossOut
        BasicTextField(
            value = buffer,
            onValueChange = { buffer = it; onTextChange(it) },
            textStyle = body.copy(
                color = if (completed) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (struck) TextDecoration.LineThrough else TextDecoration.None,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            singleLine = false,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier
                .weight(1f)
                .alignBy { firstLineHeight / 2 }
                .padding(bottom = AppTheme.spacing.rowInset)
                // Named only while empty; a description would replace typed text for TalkBack.
                .semantics { if (buffer.isEmpty()) contentDescription = "List Item" }
                .focusRequester(focusRequester)
                .onFocusChanged {
                    if (it.isFocused) { onFocused(); wasFocused = true }
                    else if (wasFocused) { wasFocused = false; onBlur() }
                },
        )
        if (isEditing) {
            if (allowSubItems) IconButton(onClick = onAddSubItem, modifier = control) {
                Icon(Icons.Filled.Add, contentDescription = "Add sub-item")
            }
            IconButton(onClick = onDelete, modifier = control) {
                Icon(Icons.Filled.Close, contentDescription = "Delete item")
            }
        }
    }
}

/**
 * The "add a new item" row that sits at the bottom of a list-style editor, shared
 * by Lists and Daily Tasks. Its content is right-aligned; change it here and both
 * editors change together.
 */
@Composable
fun AddItemRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.screenInset, vertical = AppTheme.spacing.rowInset),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "List Item",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(AppTheme.spacing.screenInset))
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
