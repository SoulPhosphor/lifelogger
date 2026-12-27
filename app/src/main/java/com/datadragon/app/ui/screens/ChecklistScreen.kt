package com.datadragon.app.ui.screens

import com.datadragon.app.ui.components.ExportRange
import com.datadragon.app.ui.components.ExportRangeRow
import com.datadragon.app.ui.components.RangeChoice
import com.datadragon.app.data.CardCopyText
import com.datadragon.app.ui.components.NothingSavedDialog
import com.datadragon.app.ui.components.rememberCopyText

import com.datadragon.app.export.SaveExportDocument
import com.datadragon.app.ui.components.reorderedItems
import com.datadragon.app.ui.components.accessibleReorder
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.datadragon.app.data.ChecklistItem
import com.datadragon.app.data.CompleteIcon
import com.datadragon.app.export.ChecklistExportFormat
import com.datadragon.app.export.ExportContent
import com.datadragon.app.ui.ChecklistViewModel
import com.datadragon.app.ui.LuckyListViewModel
import com.datadragon.app.data.LuckySelectionSession
import com.datadragon.app.data.OptionDuplicates
import com.datadragon.app.ui.components.DuplicateItemDialog
import com.datadragon.app.ui.components.AppButton
import com.datadragon.app.ui.components.DialogActionButton
import com.datadragon.app.ui.theme.AppTheme
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.datadragon.app.ui.components.AddItemRow
import com.datadragon.app.ui.components.AppDialog
import com.datadragon.app.ui.components.ListEditorItemRow
import com.datadragon.app.ui.components.DialogDestructiveButton
import com.datadragon.app.ui.components.DialogDismissButton
import com.datadragon.app.ui.components.ExportFormatDialog
import com.datadragon.app.ui.components.ExportFormatOption
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(
    checklistId: String?,
    onBack: () -> Unit,
    lucky: Boolean = false,
    viewModel: ChecklistViewModel = if (lucky) viewModel<LuckyListViewModel>() else viewModel(),
) {
    val idLong = checklistId?.toLongOrNull()
    LaunchedEffect(checklistId) { viewModel.load(idLong) }

    val copyText = rememberCopyText()
    val context = LocalContext.current
    val exportScope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    var range by remember { mutableStateOf(ExportRange()) }
    var showFormatChooser by remember { mutableStateOf(false) }
    var showLuckySettings by rememberSaveable { mutableStateOf(false) }
    val exclusion by viewModel.exclusion.collectAsStateWithLifecycle()
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    val session = remember { LuckySelectionSession() }
    var winner by remember { mutableStateOf<ChecklistItem?>(null) }
    var showExhausted by remember { mutableStateOf(false) }
    fun closeWinner() { winner = null; showExhausted = false; session.reset() }
    fun spin() {
        val next = session.select(viewModel.items.value, exclusion)
        if (next == null) showExhausted = true else winner = next
    }
    var showDeleteList by remember { mutableStateOf(false) }

    // The file being saved: the user picks the destination and name via the
    // system "Save to…" sheet; we write the bytes to whatever it returns.
    var pendingExport by remember { mutableStateOf<ExportContent?>(null) }
    val saveDocument = rememberLauncherForActivityResult(
        SaveExportDocument(),
    ) { uri ->
        val export = pendingExport
        pendingExport = null
        if (uri != null && export != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(export.bytes) }
                    ?: error("No output stream")
            }.isSuccess
            Toast.makeText(
                context,
                if (ok) "Saved ${export.suggestedName}" else "Couldn't save file",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val startSave: (ChecklistExportFormat) -> Unit = { format ->
        val requestedRange = range
        showFormatChooser = false
        exportScope.launch {
            val content = viewModel.buildExport(format, requestedRange)
            if (content != null) {
                pendingExport = content
                saveDocument.launch(content.suggestedName)
            }
        }
    }

    val title by viewModel.title.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val completeIcon by viewModel.completeIcon.collectAsStateWithLifecycle()
    val crossOut by viewModel.crossOut.collectAsStateWithLifecycle()
    // A draft (new or recovered) is logically unsaved: it shows Save, and backing
    // out with content asks to Discard. An established saved list does neither.
    val isDraft by viewModel.isDraft.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()

    // Established lists auto-save; on leaving, flush pending text then drop rows
    // left blank (cleanup runs after the flush, so a row whose latest text hasn't
    // reached the database yet is never deleted).
    val leaving by rememberUpdatedState(viewModel::onLeave)
    DisposableEffect(Unit) { onDispose { leaving() } }

    // Best-effort flush when the app is backgrounded (not a guarantee against the
    // process being killed outright).
    val backgroundFlush by rememberUpdatedState(viewModel::flushOnBackground)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) backgroundFlush()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back on a draft with any content asks to Discard — even if the draft has
    // already been written to the database as crash protection. Back on an
    // established list (or an untouched empty draft) just leaves, flushing any
    // pending text first and waiting for it before navigating.
    var showNothingSaved by rememberSaveable { mutableStateOf(false) }
    if (showNothingSaved) NothingSavedDialog { showNothingSaved = false }
    val hasText = items.any { it.text.isNotBlank() }
    val hasContent = title.isNotBlank() || hasText
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    fun leaveFlushing() { scope.launch { viewModel.flushPending(); onBack() } }
    fun attemptBack() { if (isDraft && hasContent) showDiscard = true else leaveFlushing() }

    // Which row is being edited (shows its +/× controls), and which newly-added
    // row should grab focus next.
    var focusedItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingFocusId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Lucky List items may not repeat one another (ignoring capitalization). The
    // row being edited and its text when editing began, restored on refusal.
    var editStartId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editStartText by rememberSaveable { mutableStateOf("") }
    var showDuplicate by rememberSaveable { mutableStateOf(false) }
    /** True when [text] is a new repeat of another Lucky List item. */
    fun isNewDuplicate(itemId: Long, text: String): Boolean {
        if (!lucky || text.isBlank()) return false
        val start = if (editStartId == itemId) editStartText else ""
        // An unchanged item keeps a duplicate that was already saved.
        if (OptionDuplicates.key(text) == OptionDuplicates.key(start)) return false
        val others = viewModel.items.value.filter { it.id != itemId && it.text.isNotBlank() }.map { it.text }
        return OptionDuplicates.contains(others, text)
    }
    fun refuseDuplicate(itemId: Long): Boolean {
        val text = viewModel.items.value.firstOrNull { it.id == itemId }?.text.orEmpty()
        if (!isNewDuplicate(itemId, text)) return false
        val start = if (editStartId == itemId) editStartText else ""
        viewModel.updateText(itemId, start)
        showDuplicate = true
        return true
    }
    /** Checks the row still being edited before Save, Select or Back acts. */
    fun refuseEditingDuplicate(): Boolean = editStartId?.let { refuseDuplicate(it) } ?: false
    fun guardedBack() { if (!refuseEditingDuplicate()) attemptBack() }
    BackHandler { if (showLuckySettings) showLuckySettings = false else guardedBack() }
    LaunchedEffect(checklistId, lucky) {
        if (lucky && idLong == null && viewModel.items.value.isEmpty()) {
            viewModel.addItem { pendingFocusId = it }
        }
    }

    val lazyListState = rememberLazyListState()
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    // When the keyboard is open, leave one viewport of trailing scroll room so
    // even the final item can be moved to the top and edited without fighting
    // the automatic bring-into-view behavior.
    val keyboardScrollSpace = with(density) {
        if (imeVisible) lazyListState.layoutInfo.viewportSize.height.toDp() else 0.dp
    }
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val ids = viewModel.items.value.map { it.id }.toMutableList()
        if (from.index in ids.indices && to.index in ids.indices) {
            ids.add(to.index, ids.removeAt(from.index))
            viewModel.reorder(ids)
        }
    }

    if (showLuckySettings) {
        LuckyListSettingsScreen(
            checked = exclusion,
            enabled = ready,
            onCheckedChange = viewModel::setExclusion,
            onBack = { showLuckySettings = false },
        )
    } else Scaffold(
        topBar = {
            TopAppBar(
                // The list's name sits in the top bar, immediately right of the
                // double-chevron Back button, and stays editable there.
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    if (lucky) IconButton(onClick = { showLuckySettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Lucky List Settings", modifier = Modifier.size(AppTheme.sizes.settingsCog))
                    }
                    EditableTitleField(
                        value = title,
                        onValueChange = viewModel::setTitle,
                        onFocusLost = viewModel::onTitleFocusLost,
                        modifier = Modifier.weight(1f),
                    )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { guardedBack() }) {
                        Icon(Icons.Filled.KeyboardDoubleArrowLeft, contentDescription = "Back")
                    }
                },
                actions = {
                    // Save finalizes a draft (new or recovered) into a normal saved
                    // list. An established list auto-saves and shows no button — it
                    // gets a ⋮ menu holding Export and Delete List instead.
                    if (isDraft) {
                        TextButton(
                            onClick = {
                                if (!hasText) showNothingSaved = true
                                else if (!refuseEditingDuplicate()) viewModel.save(onBack)
                            },
                        ) { Text("Save") }
                    } else {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "List options")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Copy") },
                                    onClick = { menuOpen = false; copyText(CardCopyText.list(title, items.map { CardCopyText.Item(it.text, it.completed, it.indent) }, lucky)) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Export") },
                                    onClick = {
                                        menuOpen = false
                                        range = ExportRange(); showFormatChooser = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete List") },
                                    onClick = {
                                        menuOpen = false
                                        showDeleteList = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).imePadding()) {
            androidx.compose.foundation.lazy.LazyColumn(
                state = lazyListState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = keyboardScrollSpace),
            ) {
                itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                    ReorderableItem(reorderState, key = item.id) { _ ->
                        val handleModifier = Modifier.draggableHandle().accessibleReorder(index, items.size) { offset ->
                                val moved = reorderedItems(viewModel.items.value.map { it.id }, item.id, offset)
                                if (moved != null) viewModel.reorder(moved)
                                moved != null
                            }
                        ListEditorItemRow(
                            rowKey = item.id,
                            text = item.text,
                            completed = item.completed,
                            indent = item.indent,
                            completedIcon = if (completeIcon == CompleteIcon.CHECKED_BOX) {
                                Icons.Filled.CheckBox
                            } else {
                                Icons.Filled.Check
                            },
                            crossOut = crossOut,
                            dragHandleModifier = handleModifier,
                            isEditing = focusedItemId == item.id,
                            requestFocus = pendingFocusId == item.id,
                            onFocused = {
                                focusedItemId = item.id
                                if (editStartId != item.id) {
                                    editStartId = item.id
                                    editStartText = item.text
                                }
                            },
                            onFocusHandled = { if (pendingFocusId == item.id) pendingFocusId = null },
                            onBlur = {
                                refuseDuplicate(item.id)
                                if (editStartId == item.id) editStartId = null
                                viewModel.onItemFocusLost(item.id)
                            },
                            // A Lucky List duplicate is shown while typed but never
                            // autosaved; finishing the edit refuses it.
                            onTextChange = {
                                viewModel.updateText(item.id, it, persist = !isNewDuplicate(item.id, it))
                            },
                            onToggleComplete = { viewModel.setCompleted(item.id, !item.completed) },
                            onAddSubItem = {
                                viewModel.addSubItem(item.id) { newId -> pendingFocusId = newId }
                            },
                            showCompletion = !lucky,
                            allowSubItems = !lucky,
                            onDelete = {
                                if (focusedItemId == item.id) focusedItemId = null
                                viewModel.deleteItem(item.id)
                            },
                        )
                    }
                }
                if (lucky) item(key = "addLuckyItem") {
                    AddItemRow(
                        onClick = { viewModel.addItem { newId -> pendingFocusId = newId } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (lucky) Row(
                modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.screenInset),
                horizontalArrangement = Arrangement.Center,
            ) {
                AppButton(
                    onClick = { if (!refuseEditingDuplicate()) { session.reset(); spin() } },
                    enabled = hasText && ready,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        // Reserve both captions so changing eligibility never resizes the button.
                        Text("Select Lucky Item", modifier = Modifier.alpha(0f).clearAndSetSemantics { })
                        Text("No Items to Select", modifier = Modifier.alpha(0f).clearAndSetSemantics { })
                        Text(if (hasText) "Select Lucky Item" else "No Items to Select", textAlign = TextAlign.Center)
                    }
                }
            }
            if (!lucky) AddItemRow(
                onClick = { viewModel.addItem { newId -> pendingFocusId = newId } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDuplicate) {
        DuplicateItemDialog(onDismiss = { showDuplicate = false })
    }

    if (lucky && winner != null && !showExhausted) {
        AppDialog(
            title = "We have a winner!",
            onDismissRequest = ::closeWinner,
            bodyContent = { Text(winner!!.text, style = AppTheme.textStyles.luckyWinner, color = MaterialTheme.colorScheme.onSurface) },
            dismissButton = { DialogActionButton("Spin Again") { spin() } },
            confirmButton = { DialogDismissButton("Okay") { closeWinner() } },
        )
    }
    if (showExhausted) {
        AppDialog(
            title = "All items have been selected.",
            body = "Start fresh so all options are available again?",
            onDismissRequest = { showExhausted = false },
            dismissButton = { DialogDismissButton("Cancel") { showExhausted = false } },
            confirmButton = { DialogActionButton("Start Fresh") { session.reset(); showExhausted = false; spin() } },
        )
    }

    if (showDiscard) {
        DiscardChangesDialog(
            // Discard deletes the persisted draft and its items, then leaves.
            onConfirm = { showDiscard = false; viewModel.discardDraft(onBack) },
            onDismiss = { showDiscard = false },
        )
    }

    if (showFormatChooser) {
        val matches = range.listRows(items, { it.text }, { it.indent }) { it.copy(indent = 0) }.size
        ExportFormatDialog(
            partial = matches < items.count { it.text.isNotBlank() },
            enabled = range.valid && (range.choice == RangeChoice.All || matches > 0),
            header = { ExportRangeRow(range, "Items", matches) { range = it } },
            thing = if (lucky) "Lucky List" else "List",
            onDismiss = { showFormatChooser = false },
            options = listOf(
                ExportFormatOption(
                    "Text Document (.txt)",
                    "Simple plain text file.",
                ) { startSave(ChecklistExportFormat.TEXT) },
                ExportFormatOption(
                    "Markdown (.md)",
                    "Formatted text document.",
                ) { startSave(ChecklistExportFormat.MARKDOWN) },
                ExportFormatOption(
                    "PDF Document (.pdf)",
                    "Printable document format.",
                ) { startSave(ChecklistExportFormat.PDF) },
                ExportFormatOption(
                    "Application Data (.json)",
                    if (lucky) "Use this file to import or restore this lucky list later." else "Use this file to import or restore this list later.",
                ) { startSave(ChecklistExportFormat.JSON) },
                ExportFormatOption(
                    "Human Readable JSON (.json)",
                    "Clean data json with no app specific information.",
                ) { startSave(ChecklistExportFormat.CLEAN_JSON) },
            ),
        )
    }

    if (showDeleteList) {
        AppDialog(
            onDismissRequest = { showDeleteList = false },
            title = "Delete list?",
            dismissButton = { DialogDismissButton("Cancel") { showDeleteList = false } },
            confirmButton = {
                DialogDestructiveButton("Okay") {
                    showDeleteList = false
                    viewModel.deleteList(onBack)
                }
            },
        )
    }
}

@Composable
internal fun EditableTitleField(
    value: String,
    onValueChange: (String) -> Unit,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(value) }
    // Keep local text in sync if the stored value loads in after first compose.
    LaunchedEffect(value) { if (value != text) text = value }
    // Persist the title immediately when the field loses focus.
    var wasFocused by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        if (text.isEmpty()) {
            Text(
                text = "Title",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BasicTextField(
            value = text,
            onValueChange = { text = it; onValueChange(it) },
            textStyle = MaterialTheme.typography.titleLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged {
                    if (it.isFocused) wasFocused = true
                    else if (wasFocused) { wasFocused = false; onFocusLost() }
                },
        )
    }
}

