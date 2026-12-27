package com.datadragon.app.ui.screens

import com.datadragon.app.ui.components.ExportRange
import com.datadragon.app.ui.components.ExportRangeRow
import com.datadragon.app.ui.components.RangeChoice
import com.datadragon.app.data.CardCopyText
import com.datadragon.app.ui.components.rememberCopyText
import com.datadragon.app.ui.CardSelection
import com.datadragon.app.ui.components.SelectCountDialog
import com.datadragon.app.ui.components.SelectableCard
import com.datadragon.app.ui.components.SelectionBar
import androidx.compose.ui.platform.LocalFocusManager

import com.datadragon.app.export.SaveExportDocument
import com.datadragon.app.data.AdvancedSearch
import com.datadragon.app.ui.components.AdvancedView
import com.datadragon.app.ui.components.AdvancedViewState
import com.datadragon.app.ui.components.AdvancedSorting
import androidx.compose.foundation.layout.imePadding
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.datadragon.app.ui.components.ExportFormatDialog
import com.datadragon.app.ui.components.AppDialog
import com.datadragon.app.ui.components.DialogDestructiveButton
import com.datadragon.app.ui.components.DialogDismissButton
import com.datadragon.app.ui.components.SortFilterBar
import com.datadragon.app.ui.components.WebpageOpenButton
import com.datadragon.app.ui.components.ExportFormatOption
import com.datadragon.app.data.ComparisonValues
import com.datadragon.app.data.EntryNote
import com.datadragon.app.data.EntryValues
import com.datadragon.app.data.FieldDef
import com.datadragon.app.data.FieldType
import com.datadragon.app.data.LogEntry
import com.datadragon.app.data.hasItemRows
import com.datadragon.app.export.ExportContent
import com.datadragon.app.export.LogExport
import com.datadragon.app.ui.LogViewModel
import com.datadragon.app.ui.theme.AppTheme
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(
    logId: String?,
    onBack: () -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (Long) -> Unit,
    onEditForm: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenFollowUp: (entryId: Long, noteId: Long?) -> Unit,
    viewModel: LogViewModel = viewModel(),
) {
    val id = logId?.toLongOrNull()
    LaunchedEffect(id) { id?.let { viewModel.load(it) } }
    val template by viewModel.template.collectAsStateWithLifecycle()
    val fields by viewModel.fields.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val notesByEntry by viewModel.notesByEntry.collectAsStateWithLifecycle()
    val sortCategories by viewModel.sortCategories.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val newestFirst by viewModel.newestFirst.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val locked = template?.locked ?: true
    val allowAppendedNotes = template?.allowAppendedNotes ?: false
    val automaticTimestamping = template?.automaticTimestamping ?: false

    var confirmDeleteLog by remember { mutableStateOf(false) }
    var range by remember { mutableStateOf(ExportRange()) }
    var showFormatChooser by remember { mutableStateOf(false) }
    var entryToDelete by remember { mutableStateOf<LogEntry?>(null) }
    var gearMenuOpen by remember { mutableStateOf(false) }
    // Multiple Selection: whether it is on, and the picked entries by row id.
    // Screen-only state — it never touches an entry, its mark, or the filters.
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var selectCountNewest by remember { mutableStateOf<Boolean?>(null) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    // Whether the export dialog is exporting the selection rather than the whole form.
    var exportSelection by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val copySelection = rememberCopyText()
    // Export dialog: whether to include follow-up notes.
    var includeFollowUps by remember { mutableStateOf(true) }

    // "Show marked only" filter. Off by default and ephemeral — it resets to off
    // whenever the screen is reopened. Its toggle only appears when at least one
    // entry is marked; with nothing marked there is no star and every entry shows.
    var showMarkedOnly by remember { mutableStateOf(false) }
    val anyMarked = entries.any { it.marked }
    val advancedEnabled = template?.advancedSearchEnabled == true
    val advanced = remember(id, advancedEnabled) { AdvancedViewState() }
    val markedEntries = if (showMarkedOnly && anyMarked) entries.filter { it.marked } else entries
    val visibleEntries = remember(markedEntries, fields, advanced.applied) {
        AdvancedSearch.forms(markedEntries, fields, advanced.applied)
    }
    // Only entries that still exist count: one deleted elsewhere drops out. An
    // entry hidden by a filter stays selected.
    val selectedEntries = remember(selectedIds, entries) { entries.filter { it.id in selectedIds } }
    val selectedIdSet = remember(selectedEntries) { selectedEntries.map { it.id }.toSet() }
    fun exitSelection() {
        selecting = false
        selectedIds = emptySet()
    }
    val sorting: @Composable () -> Unit = {
        if (advancedEnabled) {
            AdvancedSorting(
                categoryLabels = sortCategories.map { it.label },
                selectedLabel = selectedCategory?.label,
                newestFirst = newestFirst,
                onSelectCategory = viewModel::selectSortCategoryLabel,
                onSelectNewestFirst = viewModel::selectNewestFirst,
            )
        } else {
            SortFilterBar(
                categoryLabels = sortCategories.map { it.label },
                selectedLabel = selectedCategory?.label,
                newestFirst = newestFirst,
                onSelectCategory = viewModel::selectSortCategoryLabel,
                onSelectNewestFirst = viewModel::selectNewestFirst,
            )
        }
    }
    val viewControls: @Composable () -> Unit = {
        if (advancedEnabled) AdvancedView(advanced, visibleEntries.size, fields = fields, sorting = sorting)
        else sorting()
    }

    // The file the user is saving. They choose the destination and name via the
    // system "Save to…" sheet; we write the bytes to whatever location it returns.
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
    val startSave: (ExportContent) -> Unit = { content ->
        pendingExport = content
        showFormatChooser = false
        saveDocument.launch(content.suggestedName)
    }

    fun attemptBack() { viewModel.leaveAfterTitleFlush(onBack) }
    BackHandler { attemptBack() }
    // Back leaves Multiple Selection before it leaves the screen.
    BackHandler(enabled = selecting) { exitSelection() }

    Scaffold(
        topBar = {
          Column {
            TopAppBar(
                title = {
                    EditableTitleField(
                        value = template?.name.orEmpty(),
                        onValueChange = viewModel::setTitle,
                        onFocusLost = viewModel::onTitleFocusLost,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                navigationIcon = {
                    // Left cluster: back, then a gear menu holding the log-level
                    // actions (edit form, export, follow-up notes, delete).
                    Row {
                        IconButton(onClick = { attemptBack() }) {
                            Icon(Icons.Filled.KeyboardDoubleArrowLeft, contentDescription = "Back")
                        }
                        Box {
                            IconButton(onClick = { gearMenuOpen = true }) {
                                Icon(
                                    Icons.Filled.SettingsApplications,
                                    contentDescription = "Log Options",
                                    modifier = Modifier.size(AppTheme.sizes.settingsCog),
                                )
                            }
                            DropdownMenu(
                                expanded = gearMenuOpen,
                                onDismissRequest = { gearMenuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit Form") },
                                    onClick = {
                                        gearMenuOpen = false
                                        viewModel.leaveAfterTitleFlush(onEditForm)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Export") },
                                    onClick = {
                                        gearMenuOpen = false
                                        exportSelection = false
                                        range = ExportRange(); showFormatChooser = true
                                    },
                                )
                                // Toggle follow-up notes on/off (a check marks "on").
                                DropdownMenuItem(
                                    text = { Text("Follow-Up Notes") },
                                    trailingIcon = {
                                        if (allowAppendedNotes) {
                                            Icon(Icons.Filled.Check, contentDescription = "On")
                                        }
                                    },
                                    onClick = {
                                        gearMenuOpen = false
                                        viewModel.setAllowAppendedNotes(!allowAppendedNotes)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Multiple Selection") },
                                    onClick = {
                                        gearMenuOpen = false
                                        focusManager.clearFocus()
                                        selectedIds = emptySet()
                                        selecting = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Log") },
                                    onClick = {
                                        gearMenuOpen = false
                                        confirmDeleteLog = true
                                    },
                                )
                            }
                        }
                    }
                },
                actions = {
                    // Calendar view, to the left of the star. Only shown when this
                    // form integrates a calendar.
                    if (template?.integrateCalendar == true) {
                        IconButton(onClick = onOpenCalendar) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = "View calendar")
                        }
                    }
                    // Filter star, just left of the plus. Only shown when some entry
                    // is marked; a filled star means the list is limited to marked
                    // entries, an outlined star means every entry shows.
                    if (anyMarked) {
                        IconButton(onClick = { showMarkedOnly = !showMarkedOnly }) {
                            Icon(
                                imageVector = if (showMarkedOnly) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = if (showMarkedOnly) {
                                    "Showing marked entries only — tap to show all"
                                } else {
                                    "Show marked entries only"
                                },
                            )
                        }
                    }
                    IconButton(onClick = onAddEntry) {
                        Icon(Icons.Filled.Add, contentDescription = "Add entry")
                    }
                },
            )
            if (selecting) {
                SelectionBar(
                    count = selectedIdSet.size,
                    onCopy = {
                        template?.let { copySelection(CardSelection.formCopyText(it, fields, selectedEntries, notesByEntry)) }
                    },
                    onDelete = { confirmDeleteSelected = true },
                    onExport = { exportSelection = true; range = ExportRange(); showFormatChooser = true },
                    onSelectAll = { selectedIds = selectedIdSet + visibleEntries.map { it.id } },
                    onDeselectAll = { selectedIds = emptySet() },
                    onSelectNewest = { selectCountNewest = true },
                    onSelectOldest = { selectCountNewest = false },
                    onExit = { exitSelection() },
                )
            }
          }
        },
    ) { padding ->
        // Deliberately not saved: the list opens at the top every time rather than
        // coming back to wherever it was left.
        val listState = remember { LazyListState() }
        // Changing the field or the direction re-sorts the entries and puts the
        // user back at the top of the freshly ordered list.
        LaunchedEffect(selectedCategory?.label, newestFirst) { listState.scrollToItem(0) }

        // The sorting controls are always present, entries or not.
        if (entries.isEmpty() && !advancedEnabled) {
            // With nothing to scroll there is no list to sit at the top of.
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.padding(horizontal = AppTheme.spacing.rowInset)) { viewControls() }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("No entries yet. Tap + to add one.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
                contentPadding = PaddingValues(start = AppTheme.spacing.rowInset, end = AppTheme.spacing.rowInset, bottom = AppTheme.spacing.rowInset),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowInset),
            ) {
                // The controls are the first thing in the list, not a fixed header,
                // so they scroll away with the entries.
                item(key = SORT_FILTER_BAR_KEY) {
                    viewControls()
                }
                if (entries.isEmpty() || (advanced.applied.active && visibleEntries.isEmpty())) {
                    item(key = "no-search-results") { Text(if (entries.isEmpty()) "No entries yet. Tap + to add one." else "No search results.", style = MaterialTheme.typography.bodyMedium) }
                }
                items(visibleEntries, key = { it.id }) { entry ->
                  SelectableCard(
                    selecting = selecting,
                    selected = entry.id in selectedIdSet,
                    onToggle = { selectedIds = CardSelection.toggle(selectedIdSet, entry.id) },
                  ) {
                    EntryRow(
                        entry = entry,
                        fields = fields,
                        appendedNotes = notesByEntry[entry.id].orEmpty(),
                        showAutomaticTimestamp = automaticTimestamping,
                        editable = !locked,
                        appendable = allowAppendedNotes,
                        onDelete = { entryToDelete = entry },
                        onEdit = { onEditEntry(entry.id) },
                        onToggleMark = { viewModel.toggleMark(entry) },
                        onAddNote = { onOpenFollowUp(entry.id, null) },
                        onEditNote = { noteId -> onOpenFollowUp(entry.id, noteId) },
                    )
                  }
                }
            }
        }
    }

    if (showFormatChooser) {
        val current = template
        // Exporting the selection carries only the selected entries and their own
        // Follow-Up Notes; otherwise the whole form, as before.
        val pool = if (exportSelection) selectedEntries else entries
        val exportEntries = when (range.choice) {
            RangeChoice.Between -> {
                val field = com.datadragon.app.ui.defaultSortField(fields, current)
                pool.filter { range.includes(com.datadragon.app.ui.entrySortTime(it, field)?.toLocalDate()) }
            }
            RangeChoice.Newest, RangeChoice.Oldest -> {
                val ids = CardSelection.formPick(pool, fields, current, range.count, range.choice == RangeChoice.Newest)
                pool.filter { it.id in ids }
            }
            else -> pool
        }
        val exportIds = exportEntries.map { it.id }.toSet()
        val exportNotes = CardSelection.notesFor(notesByEntry, exportIds)
        ExportFormatDialog(
            partial = exportEntries.size < entries.size,
            thing = "Form",
            onDismiss = { showFormatChooser = false },
            enabled = range.valid && (range.choice == RangeChoice.All || exportEntries.isNotEmpty()),
            header = {
                ExportRangeRow(range, "Entries", exportEntries.size) { range = it }
                // Only meaningful when this log actually has follow-up notes.
                if (exportNotes.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = includeFollowUps,
                            onCheckedChange = { includeFollowUps = it },
                        )
                        Text("Include Follow-Up Notes")
                    }
                }
            },
            options = listOf(
                ExportFormatOption(
                    "Text Document (.txt)",
                    "Simple plain text file.",
                ) {
                    if (current != null) {
                        startSave(LogExport.text(current, fields, exportEntries, exportNotes, includeFollowUps))
                    }
                },
                ExportFormatOption(
                    "Markdown (.md)",
                    "Formatted text document.",
                ) {
                    if (current != null) {
                        startSave(LogExport.markdown(current, fields, exportEntries, exportNotes, includeFollowUps))
                    }
                },
                ExportFormatOption(
                    "PDF Document (.pdf)",
                    "Printable document format.",
                ) {
                    if (current != null) {
                        startSave(LogExport.pdf(current, fields, exportEntries, exportNotes, includeFollowUps))
                    }
                },
                ExportFormatOption(
                    "Spreadsheet (.csv)",
                    "Table of entries for a spreadsheet app.",
                ) {
                    if (current != null) startSave(LogExport.csv(current, fields, exportEntries))
                },
                ExportFormatOption(
                    "Application Data (.json)",
                    "Use this file to import or restore this form later.",
                ) {
                    if (current != null) {
                        startSave(LogExport.json(current, exportEntries, exportNotes, includeFollowUps))
                    }
                },
                ExportFormatOption(
                    "Human Readable JSON (.json)",
                    "Clean data json with no app specific information.",
                ) {
                    if (current != null) {
                        startSave(LogExport.cleanJson(current, fields, exportEntries, exportNotes, includeFollowUps))
                    }
                },
            ),
        )
    }

    if (confirmDeleteLog) {
        AppDialog(
            onDismissRequest = { confirmDeleteLog = false },
            title = "Delete \"${template?.name ?: "this log"}\"?",
            body = "This permanently deletes this log and all of its entries. This can't be undone.",
            dismissButton = { DialogDismissButton("Cancel") { confirmDeleteLog = false } },
            confirmButton = {
                DialogDestructiveButton("Delete Log") {
                    confirmDeleteLog = false
                    viewModel.deleteLog(onDeleted = onBack)
                }
            },
        )
    }

    selectCountNewest?.let { newest ->
        SelectCountDialog(
            newest = newest,
            cardCount = entries.size,
            onDismiss = { selectCountNewest = null },
            onConfirm = { count ->
                selectCountNewest = null
                // Replaces the selection, picking from the entries now shown.
                selectedIds = CardSelection.formPick(visibleEntries, fields, template, count, newest)
            },
        )
    }

    if (confirmDeleteSelected) {
        val count = selectedIdSet.size
        AppDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = if (count == 1) "Delete 1 entry?" else "Delete $count entries?",
            body = if (count == 1) {
                "This permanently deletes this entry. This can't be undone."
            } else {
                "This permanently deletes these $count entries. This can't be undone."
            },
            dismissButton = { DialogDismissButton("Cancel") { confirmDeleteSelected = false } },
            confirmButton = {
                DialogDestructiveButton(if (count == 1) "Delete Entry" else "Delete Entries") {
                    confirmDeleteSelected = false
                    viewModel.deleteEntries(selectedIdSet)
                    selectedIds = emptySet()
                }
            },
        )
    }

    entryToDelete?.let { entry ->
        AppDialog(
            onDismissRequest = { entryToDelete = null },
            title = "Delete this entry?",
            body = "This permanently deletes this entry. This can't be undone.",
            dismissButton = { DialogDismissButton("Cancel") { entryToDelete = null } },
            confirmButton = {
                DialogDestructiveButton("Delete Entry") {
                    entryToDelete = null
                    viewModel.deleteEntry(entry)
                }
            },
        )
    }

}

/** Identifies the sorting controls' slot at the top of the entry list. */
private const val SORT_FILTER_BAR_KEY = "sortFilterBar"

/**
 * One entry card (docs/UI_SPEC.md §3). The top line shows the entry's automatic
 * timestamp with a `⋮` menu across from it — Edit (when unlocked), Mark/Unmark, Add
 * follow-up note (when the log allows them), and Delete. When the entry is
 * marked, a filled star sits just before the `⋮`; tapping the star unmarks it.
 * With the automatic timestamp switched off the top line is not left blank: the
 * entry's first filled-in field moves up into it and wraps beside the `⋮` rather
 * than running under it, keeping the normal field-to-field spacing below it.
 * Every remaining field with a value is listed below as
 * `label: value`, then any append-only follow-up notes with their timestamps.
 */
@Composable
private fun EntryRow(
    entry: LogEntry,
    fields: List<FieldDef>,
    appendedNotes: List<EntryNote>,
    showAutomaticTimestamp: Boolean,
    editable: Boolean,
    appendable: Boolean,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onToggleMark: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (Long) -> Unit,
) {
    val copyText = rememberCopyText()
    val onCopy = { copyText(CardCopyText.form(entry, fields, appendedNotes, showAutomaticTimestamp)) }
    val values = remember(entry.valuesJson) { EntryValues.decode(entry.valuesJson) }
    val notes = remember(values) { EntryValues.notes(values) }
    var menuOpen by remember { mutableStateOf(false) }

    // Every field that actually has a value, in form order.
    val filled = remember(fields, values) {
        fields.mapNotNull { field ->
            EntryValues.displayValue(field, values)?.let { field to it }
        }
    }
    // With no timestamp on the top line, the first field takes that space instead
    // of leaving it empty, so it is not repeated in the list below.
    val hoisted = if (showAutomaticTimestamp) null else filled.firstOrNull()
    val remaining = if (hoisted == null) filled else filled.drop(1)

    // Width of the star/⋮ cluster, measured so a hoisted first field can keep
    // clear of it horizontally instead of being pushed down by its height.
    val density = LocalDensity.current
    var actionsWidth by remember { mutableStateOf(0.dp) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = editable, onClickLabel = "Edit", onClick = onEdit),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = AppTheme.spacing.screenInset, top = AppTheme.spacing.related, end = AppTheme.spacing.compact, bottom = AppTheme.spacing.screenInset),
            ) {
                if (hoisted != null) {
                    // The first field takes the top line beside the ⋮ menu, wrapping
                    // clear of it rather than running under it. It sits in the normal
                    // field flow, so the gap to the next field is the normal one and
                    // not the height of the menu's touch target.
                    FieldReadout(
                        field = hoisted.first,
                        value = hoisted.second,
                        values = values,
                        modifier = Modifier.fillMaxWidth().padding(end = actionsWidth),
                    )
                } else {
                    // Top line: optional timestamp on the left; a ⋮ menu on the right.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showAutomaticTimestamp) {
                            Text(
                                text = EntryValues.displayEntryTimestamp(entry.createdAt),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        EntryActions(
                            marked = entry.marked,
                            editable = editable,
                            appendable = appendable,
                            menuOpen = menuOpen,
                            onMenuOpenChange = { menuOpen = it },
                            onToggleMark = onToggleMark,
                            onEdit = onEdit,
                            onCopy = onCopy,
                            onAddNote = onAddNote,
                            onDelete = onDelete,
                        )
                    }
                }

                // Follow-Up Notes sit at the top, under their own heading, so they're
                // visible without scrolling past the rest of the entry's data.
                if (appendedNotes.isNotEmpty()) {
                    Text(
                        "Follow-Up Notes",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = AppTheme.spacing.related),
                    )
                    appendedNotes.forEach { note ->
                        FollowUpNote(note, onClick = { onEditNote(note.id) })
                    }
                }

                // One label-over-value block per remaining field that has a value.
                remaining.forEach { (field, value) ->
                    FieldReadout(field = field, value = value, values = values)
                }
                notes?.let { NotesReadout(it) }
            }

            if (hoisted != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = AppTheme.spacing.related, end = AppTheme.spacing.compact)
                        .onSizeChanged { size ->
                            actionsWidth = with(density) { size.width.toDp() }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EntryActions(
                        marked = entry.marked,
                        editable = editable,
                        appendable = appendable,
                        menuOpen = menuOpen,
                        onMenuOpenChange = { menuOpen = it },
                        onToggleMark = onToggleMark,
                        onEdit = onEdit,
                            onCopy = onCopy,
                        onAddNote = onAddNote,
                        onDelete = onDelete,
                    )
                }
            }
        }
    }
}

/**
 * The trailing controls on an entry card's top line: the star (only while the
 * entry is marked; tapping it unmarks) and the `⋮` menu.
 */
@Composable
private fun EntryActions(
    marked: Boolean,
    editable: Boolean,
    appendable: Boolean,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onToggleMark: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onAddNote: () -> Unit,
    onDelete: () -> Unit,
) {
    // The star only appears when the entry is marked; tapping it unmarks.
    if (marked) {
        IconButton(onClick = onToggleMark) {
            Icon(Icons.Filled.Star, contentDescription = "Marked — tap to unmark")
        }
    }
    Box {
        IconButton(onClick = { onMenuOpenChange(true) }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Entry options")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuOpenChange(false) }) {
            if (editable) {
                DropdownMenuItem(
                    text = { Text("Edit") },
                    onClick = { onMenuOpenChange(false); onEdit() },
                )
            }
            DropdownMenuItem(
                text = { Text("Copy") },
                onClick = { onMenuOpenChange(false); onCopy() },
            )
            DropdownMenuItem(
                text = { Text(if (marked) "Unmark" else "Mark") },
                onClick = { onMenuOpenChange(false); onToggleMark() },
            )
            if (appendable) {
                DropdownMenuItem(
                    text = { Text("Add Follow-Up Note") },
                    onClick = { onMenuOpenChange(false); onAddNote() },
                )
            }
            DropdownMenuItem(
                text = { Text("Delete") },
                onClick = { onMenuOpenChange(false); onDelete() },
            )
        }
    }
}

/**
 * One Follow-Up Note: its own timestamp (muted) followed by the note text.
 * Tapping it opens the follow-up note screen to edit it.
 */
@Composable
private fun FollowUpNote(note: EntryNote, onClick: () -> Unit) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelWeight = AppTheme.textStyles.readoutLabelWeight
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = labelColor, fontWeight = labelWeight)) {
                append("${EntryValues.displayEntryTimestamp(note.createdAt)}: ")
            }
            append(note.text)
        },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = AppTheme.spacing.compact),
    )
}

/**
 * A single field shown inline as `label: value` on one line. The label is muted,
 * the value normal weight, and long values (like notes) wrap onto further lines.
 *
 * A `webpage` field gets a small open-in-browser button beside its address. Only
 * that button navigates — tapping the card itself never leaves for the browser.
 * A `comparison` or `list_item_quantities` field is shown as its table
 * instead, read from [values].
 */
@Composable
private fun FieldReadout(
    field: FieldDef,
    value: String,
    values: JsonObject,
    modifier: Modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.related),
) {
    if (field.type.hasItemRows) {
        ComparisonReadout(field = field, rows = ComparisonValues.answers(ComparisonValues.rows(values, field)), modifier = modifier)
    } else if (field.type == FieldType.WEBPAGE) {
        Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
            LabelledValue(
                label = field.label,
                value = value,
                modifier = Modifier.weight(1f),
            )
            WebpageOpenButton(value)
        }
    } else {
        LabelledValue(label = field.label, value = value, modifier = modifier)
    }
}

/** The free-text Notes box, shown under its own label like any other field. */
@Composable
private fun NotesReadout(value: String) {
    LabelledValue(
        label = "Notes",
        value = value,
        modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.related),
    )
}

@Composable
private fun LabelledValue(label: String, value: String, modifier: Modifier = Modifier) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelWeight = AppTheme.textStyles.readoutLabelWeight
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = labelColor, fontWeight = labelWeight)) {
                append("$label: ")
            }
            append(value)
        },
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier,
    )
}
