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
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalFocusManager

import com.datadragon.app.export.SaveExportDocument
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.datadragon.app.ui.components.AccessibleOutlinedTextField as OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.datadragon.app.R
import com.datadragon.app.data.ClickerCard
import com.datadragon.app.data.ClickerField
import com.datadragon.app.data.ClickerLog
import com.datadragon.app.data.ClickerFieldType
import com.datadragon.app.data.ClickerValues
import com.datadragon.app.data.editOnlyFromCardMenu
import com.datadragon.app.export.ClickerExport
import com.datadragon.app.export.ExportContent
import com.datadragon.app.ui.AUTOMATIC_TIMESTAMP_LABEL
import com.datadragon.app.ui.ClickerLogViewModel
import com.datadragon.app.ui.components.SortFilterBar
import com.datadragon.app.ui.components.AppButton
import com.datadragon.app.ui.components.AppDialog
import com.datadragon.app.ui.components.DialogDestructiveButton
import com.datadragon.app.ui.components.DialogDismissButton
import com.datadragon.app.ui.components.ExportFormatDialog
import com.datadragon.app.ui.components.ExportFormatOption
import com.datadragon.app.data.Weekday
import com.datadragon.app.ui.theme.AppTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private val STAMP_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
private val STAMP_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
private const val WRITE_IN_DEFAULT_DIGITS = 6

/** The stamp line at the top of a card, or null when the log stamps neither part. */
private fun stampText(date: String?, time: String?): String? {
    val d = date?.let { runCatching { LocalDate.parse(it).format(STAMP_DATE_FORMAT) }.getOrNull() }
    val t = time?.let { runCatching { LocalTime.parse(it).format(STAMP_TIME_FORMAT) }.getOrNull() }
    return when {
        d != null && t != null -> "$d at $t"
        d != null -> d
        t != null -> t
        else -> null
    }
}

/** Format a display-only field's stored value for the card face, per its type. */
private fun displayFieldValue(type: ClickerFieldType, raw: String): String = when (type) {
    ClickerFieldType.DATE ->
        runCatching { LocalDate.parse(raw).format(STAMP_DATE_FORMAT) }.getOrDefault(raw)
    ClickerFieldType.TIME ->
        runCatching { LocalTime.parse(raw).format(STAMP_TIME_FORMAT) }.getOrDefault(raw)
    ClickerFieldType.DATE_TIME -> {
        val parts = raw.split(" ")
        val d = parts.getOrNull(0)?.let { runCatching { LocalDate.parse(it).format(STAMP_DATE_FORMAT) }.getOrNull() }
        val t = parts.getOrNull(1)?.let { runCatching { LocalTime.parse(it).format(STAMP_TIME_FORMAT) }.getOrNull() }
        if (d != null && t != null) "$d at $t" else raw
    }
    else -> raw
}

/** Keep an optional leading minus and digits, capped at [maxDigits]. */
private fun numberInput(input: String, maxDigits: Int): String {
    val negative = input.startsWith("-")
    val digits = input.filter { it.isDigit() }.take(maxDigits)
    return (if (negative) "-" else "") + digits
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClickerLogScreen(
    logId: Long,
    onBack: () -> Unit,
    onEditLog: (Long) -> Unit,
    onEditCard: (Long) -> Unit,
    onOpenStatistics: (Long) -> Unit,
    onNewCard: (Long) -> Unit,
    viewModel: ClickerLogViewModel = viewModel(),
) {
    LaunchedEffect(logId) { viewModel.start(logId) }
    val log by viewModel.log.collectAsStateWithLifecycle()
    val fields by viewModel.fields.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val newestFirst by viewModel.newestFirst.collectAsStateWithLifecycle()
    val followUpShown by viewModel.followUpShown.collectAsStateWithLifecycle()

    var cogMenuOpen by remember { mutableStateOf(false) }
    var confirmDeleteLog by remember { mutableStateOf(false) }
    val copyText = rememberCopyText()

    // Multiple Selection: whether it is on, and the picked cards by row id.
    // While it is on a tap selects a card instead of reaching its live controls.
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var selectCountNewest by remember { mutableStateOf<Boolean?>(null) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    // Whether the export dialog is exporting the selection rather than every card.
    var exportSelection by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    // Only cards that still exist count: one deleted elsewhere drops out.
    val selectedIdSet = remember(selectedIds, cards) { cards.map { it.id }.filter { it in selectedIds }.toSet() }
    fun exitSelection() {
        selecting = false
        selectedIds = emptySet()
    }
    // Back leaves Multiple Selection before it leaves the screen.
    BackHandler(enabled = selecting) { exitSelection() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // One notice at a time: a repeat while it is still showing is ignored.
    fun showNotice(message: String) {
        if (snackbarHostState.currentSnackbarData?.visuals?.message == message) return
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    // Export, the same flow as Forms: the shared format dialog, then the system
    // "Save to…" sheet. The checkbox chooses whether Follow-Up Notes go along.
    var range by remember { mutableStateOf(ExportRange()) }
    var showFormatChooser by remember { mutableStateOf(false) }
    var includeFollowUps by remember { mutableStateOf(true) }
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

    // A card added with the top-bar "+" may land out of sight (above a tall card
    // when newest first, at the bottom when oldest first), so each add scrolls
    // until the new card's top is at the top of the screen.
    val listState = rememberLazyListState()
    // Counts taps whose card hasn't appeared yet, so several quick taps each scroll.
    var pendingAddScrolls by remember { mutableStateOf(0) }
    val newestCardId = cards.maxOfOrNull { it.id }
    LaunchedEffect(newestCardId) {
        if (pendingAddScrolls > 0 && newestCardId != null) {
            pendingAddScrolls -= 1
            // The sort bar is the list's first item, so a card sits one below its index.
            val index = cards.indexOfFirst { it.id == newestCardId }
            if (index >= 0) listState.animateScrollToItem(index + 1)
        }
    }
    // Changing the direction re-sorts the cards and puts the user back at the top.
    LaunchedEffect(newestFirst) { listState.scrollToItem(0) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          Column {
            TopAppBar(
                title = { Text(log?.title ?: "Clicker Data") },
                navigationIcon = {
                    Row {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Filled.KeyboardDoubleArrowLeft, contentDescription = "Back")
                        }
                        Box {
                            IconButton(onClick = { cogMenuOpen = true }) {
                                Icon(
                                    Icons.Filled.SettingsApplications,
                                    contentDescription = "Clicker Data Options",
                                    modifier = Modifier.size(AppTheme.sizes.settingsCog),
                                )
                            }
                            DropdownMenu(expanded = cogMenuOpen, onDismissRequest = { cogMenuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    onClick = { cogMenuOpen = false; onEditLog(logId) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Export") },
                                    onClick = { cogMenuOpen = false; exportSelection = false; range = ExportRange(); showFormatChooser = true },
                                )
                                DropdownMenuItem(
                                    text = { Text("Multiple Selection") },
                                    onClick = {
                                        cogMenuOpen = false
                                        focusManager.clearFocus()
                                        selectedIds = emptySet()
                                        selecting = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = { cogMenuOpen = false; confirmDeleteLog = true },
                                )
                            }
                        }
                    }
                },
                actions = {
                    // Opens the Statistics page. Directly left of the Follow-Up
                    // Notes button when that shows, otherwise directly left of "+".
                    IconButton(onClick = { onOpenStatistics(logId) }) {
                        Icon(Icons.Filled.BarChart, contentDescription = "Statistics")
                    }
                    // Directly left of the "+": shows (Edit Note) or hides (Article
                    // Shortcut) the Follow-Up Notes box on every card. Hiding never
                    // touches the notes' saved text.
                    if (log?.allowFollowUp == true) {
                        IconButton(onClick = { viewModel.toggleFollowUpShown() }) {
                            Icon(
                                painterResource(if (followUpShown) R.drawable.ic_article_shortcut else R.drawable.ic_edit_note),
                                contentDescription = if (followUpShown) "Hide Follow-Up Notes" else "Show Follow-Up Notes",
                            )
                        }
                    }
                    IconButton(onClick = { pendingAddScrolls += 1; viewModel.addCard(onNeedsInput = onNewCard) }) {
                        Icon(Icons.Filled.Add, contentDescription = "New card")
                    }
                },
            )
            if (selecting) {
                SelectionBar(
                    count = selectedIdSet.size,
                    onCopy = {
                        // From a fresh read, so text just typed on a card is included.
                        scope.launch {
                            val (current, fresh) = viewModel.exportSnapshot() ?: return@launch
                            copyText(CardSelection.clickerCopyText(current, fields, fresh.filter { it.id in selectedIdSet }))
                        }
                    },
                    onDelete = { confirmDeleteSelected = true },
                    onExport = { exportSelection = true; range = ExportRange(); showFormatChooser = true },
                    onSelectAll = { selectedIds = selectedIdSet + cards.map { it.id } },
                    onDeselectAll = { selectedIds = emptySet() },
                    onSelectNewest = { selectCountNewest = true },
                    onSelectOldest = { selectCountNewest = false },
                    onExit = { exitSelection() },
                )
            }
          }
        },
    ) { padding ->
        // The sorting controls are always present, cards or not, as in Forms.
        if (cards.isEmpty()) {
            // With nothing to scroll there is no list to sit at the top of.
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                SortFilterBar(
                    categoryLabels = listOf(AUTOMATIC_TIMESTAMP_LABEL),
                    selectedLabel = AUTOMATIC_TIMESTAMP_LABEL,
                    newestFirst = newestFirst,
                    onSelectCategory = {},
                    onSelectNewestFirst = viewModel::selectNewestFirst,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.rowInset),
                )
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.related),
                    ) {
                        Text("No cards yet.", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Click the plus in the top right to begin.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = AppTheme.spacing.rowInset, end = AppTheme.spacing.rowInset, bottom = AppTheme.spacing.rowInset),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowInset),
            ) {
                // The controls are the first thing in the list, not a fixed header,
                // so they scroll away with the cards.
                item(key = CLICKER_SORT_BAR_KEY) {
                    SortFilterBar(
                        categoryLabels = listOf(AUTOMATIC_TIMESTAMP_LABEL),
                        selectedLabel = AUTOMATIC_TIMESTAMP_LABEL,
                        newestFirst = newestFirst,
                        onSelectCategory = {},
                        onSelectNewestFirst = viewModel::selectNewestFirst,
                    )
                }
                items(cards, key = { it.id }) { card ->
                  SelectableCard(
                    selecting = selecting,
                    selected = card.id in selectedIdSet,
                    onToggle = { selectedIds = CardSelection.toggle(selectedIdSet, card.id) },
                  ) {
                    ClickerCardView(
                        card = card,
                        fields = fields,
                        displayOnlyClickerDateTime = log?.displayOnlyClickerDateTime ?: false,
                        showFollowUp = followUpShown,
                        onSetFollowUp = { raw -> viewModel.setValue(card, ClickerValues.FOLLOW_UP_KEY, raw) },
                        onStep = { field -> viewModel.step(card, field) },
                        onSetValue = { field, raw -> viewModel.setValue(card, field.id, raw) },
                        comparison = ClickerComparisonActions(
                            allowAdditions = log?.allowAdditionsFromForm ?: false,
                            onRowsChange = { field, rows -> viewModel.setComparison(card, field, rows) },
                            onAddOptions = viewModel::addComparisonOptions,
                            onRestoreOption = viewModel::restoreComparisonOption,
                            onNotice = { showNotice(it) },
                        ),
                        onEditCard = { onEditCard(card.id) },
                        onCopyCard = { scope.launch { viewModel.copySnapshot(card.id)?.let(copyText) } },
                        onDeleteCard = { viewModel.deleteCard(card) },
                    )
                  }
                }
            }
        }
    }

    if (showFormatChooser) {
        val pool = if (exportSelection) cards.filter { it.id in selectedIdSet } else cards
        val exportCards = when (range.choice) {
            RangeChoice.Between -> pool.filter { range.includes(com.datadragon.app.data.ClickerCardOrder.sortTime(it).toLocalDate()) }
            RangeChoice.Newest, RangeChoice.Oldest -> {
                val ids = CardSelection.clickerPick(pool, range.count, range.choice == RangeChoice.Newest)
                pool.filter { it.id in ids }
            }
            else -> pool
        }
        val exportIds = exportCards.map { it.id }.toSet()
        val hasFollowUps = exportCards.any {
            !ClickerValues.decode(it.valuesJson)[ClickerValues.FOLLOW_UP_KEY].isNullOrBlank()
        }
        // Every format waits for queued card writes and builds from a fresh read,
        // so text typed on a card just before exporting is in the file. Follow-Up
        // Notes go along when the box is checked and some card has them.
        val exportWith: (
            (ClickerLog, List<ClickerCard>, Boolean) -> ExportContent
        ) -> Unit = { build ->
            scope.launch {
                val (current, stored) = viewModel.exportSnapshot() ?: return@launch
                // Exporting the selection carries only the selected cards.
                val freshCards = stored.filter { it.id in exportIds }
                val freshHasFollowUps = freshCards.any {
                    !ClickerValues.decode(it.valuesJson)[ClickerValues.FOLLOW_UP_KEY].isNullOrBlank()
                }
                startSave(build(current, freshCards, freshHasFollowUps && includeFollowUps))
            }
        }
        ExportFormatDialog(
            partial = exportCards.size < cards.size,
            thing = "Data",
            onDismiss = { showFormatChooser = false },
            enabled = range.valid && (range.choice == RangeChoice.All || exportCards.isNotEmpty()),
            header = {
                ExportRangeRow(range, "Cards", exportCards.size) { range = it }
                // Only meaningful when a card actually has Follow-Up Notes.
                if (hasFollowUps) {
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
                    exportWith { l, c, n -> ClickerExport.text(l, fields, c, n) }
                },
                ExportFormatOption(
                    "Markdown (.md)",
                    "Formatted text document.",
                ) {
                    exportWith { l, c, n -> ClickerExport.markdown(l, fields, c, n) }
                },
                ExportFormatOption(
                    "PDF Document (.pdf)",
                    "Printable document format.",
                ) {
                    exportWith { l, c, n -> ClickerExport.pdf(l, fields, c, n) }
                },
                ExportFormatOption(
                    "Spreadsheet (.csv)",
                    "Table of entries for a spreadsheet app.",
                ) {
                    exportWith { l, c, n -> ClickerExport.csv(l, fields, c, n) }
                },
                ExportFormatOption(
                    "Application Data (.json)",
                    "Use this file to import or restore this data later.",
                ) {
                    exportWith { l, c, n -> ClickerExport.json(l, c, n) }
                },
                ExportFormatOption(
                    "Human Readable JSON (.json)",
                    "Clean data json with no app specific information.",
                ) {
                    exportWith { l, c, n -> ClickerExport.cleanJson(l, fields, c, n) }
                },
            ),
        )
    }

    selectCountNewest?.let { newest ->
        SelectCountDialog(
            newest = newest,
            cardCount = cards.size,
            onDismiss = { selectCountNewest = null },
            onConfirm = { count ->
                selectCountNewest = null
                // Replaces the selection.
                selectedIds = CardSelection.clickerPick(cards, count, newest)
            },
        )
    }

    if (confirmDeleteSelected) {
        val count = selectedIdSet.size
        AppDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = if (count == 1) "Delete 1 card?" else "Delete $count cards?",
            body = if (count == 1) {
                "This permanently deletes this card. This can't be undone."
            } else {
                "This permanently deletes these $count cards. This can't be undone."
            },
            dismissButton = { DialogDismissButton("Cancel") { confirmDeleteSelected = false } },
            confirmButton = {
                DialogDestructiveButton(if (count == 1) "Delete Card" else "Delete Cards") {
                    confirmDeleteSelected = false
                    viewModel.deleteCards(selectedIdSet)
                    selectedIds = emptySet()
                }
            },
        )
    }

    if (confirmDeleteLog) {
        AppDialog(
            onDismissRequest = { confirmDeleteLog = false },
            title = "Delete this clicker data?",
            body = "This permanently deletes this clicker data and all of its cards. This can't be undone.",
            dismissButton = { DialogDismissButton("Cancel") { confirmDeleteLog = false } },
            confirmButton = {
                DialogDestructiveButton("Delete") {
                    confirmDeleteLog = false
                    viewModel.deleteLog(onDeleted = onBack)
                }
            },
        )
    }
}

/** One card's face: its stamp, then each field rendered for its type. */
@Composable
private fun ClickerCardView(
    card: ClickerCard,
    fields: List<ClickerField>,
    displayOnlyClickerDateTime: Boolean,
    showFollowUp: Boolean,
    onSetFollowUp: (String) -> Unit,
    onStep: (ClickerField) -> Unit,
    onSetValue: (ClickerField, String) -> Unit,
    comparison: ClickerComparisonActions,
    onEditCard: () -> Unit,
    onCopyCard: () -> Unit,
    onDeleteCard: () -> Unit,
) {
    val values = remember(card.valuesJson) { ClickerValues.decode(card.valuesJson) }
    var menuOpen by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(AppTheme.spacing.rowInset), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.related)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stampText(card.displayDate, card.displayTime) ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Card options")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = { menuOpen = false; onEditCard() },
                        )
                        DropdownMenuItem(
                            text = { Text("Copy") },
                            onClick = { menuOpen = false; onCopyCard() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = { menuOpen = false; onDeleteCard() },
                        )
                    }
                }
            }

            fields.forEach { field ->
                val hiddenOnFace = displayOnlyClickerDateTime &&
                    (field.type == ClickerFieldType.TEXT || field.type == ClickerFieldType.MULTITEXT)
                if (!hiddenOnFace) {
                    ClickerFieldFace(
                        field = field,
                        values = values,
                        onStep = { onStep(field) },
                        onSetValue = { raw -> onSetValue(field, raw) },
                        comparison = comparison,
                    )
                }
            }

            // Follow-Up Notes at the bottom of the card, only while the top-bar
            // button has them showing. Saved as typed, like the text fields.
            if (showFollowUp) {
                var followUp by remember { mutableStateOf(ClickerValues.text(values, ClickerValues.FOLLOW_UP_KEY)) }
                Labeled("Follow-Up Notes") {
                    OutlinedTextField(
                        value = followUp,
                        onValueChange = { followUp = it; onSetFollowUp(it) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = AppTheme.sizes.notesMinHeight),
                    )
                }
            }
        }
    }
}

/** One field on a card face; number trackers and text fields are editable, date/time read-only. */
@Composable
private fun ClickerFieldFace(
    field: ClickerField,
    values: Map<String, String>,
    onStep: () -> Unit,
    onSetValue: (String) -> Unit,
    comparison: ClickerComparisonActions,
) {
    when (field.type) {
        // Edited right on the card face and saved as it changes, like the trackers.
        ClickerFieldType.DAY_OF_WEEK -> {
            val selected = Weekday.fromClicker(values[field.id]).toSet()
            WeekdayEntryControl(
                label = if (field.required) "${field.label} *" else field.label,
                choices = field.choices, settings = field.weekday, selected = selected,
                onSelectedChange = { updated ->
                    if (!field.required || updated.isNotEmpty()) onSetValue(if (updated.isEmpty()) "" else Weekday.clickerValue(updated))
                },
            )
        }
        ClickerFieldType.COMPARISON -> ClickerComparisonEditor(
            field = field,
            stored = values,
            actions = comparison,
            onRowsChange = { rows -> comparison.onRowsChange(field, rows) },
        )
        ClickerFieldType.CLICK_TRACKER -> {
            val value = ClickerValues.number(values, field.id) ?: field.startingNumber
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${field.label}: $value", modifier = Modifier.weight(1f))
                AppButton(onClick = onStep) {
                    Text(field.buttonLabel.ifBlank { "Add" })
                }
            }
        }
        ClickerFieldType.WRITE_IN_NUMBER -> {
            val maxDigits = field.maxDigits ?: WRITE_IN_DEFAULT_DIGITS
            var text by remember(field.id) { mutableStateOf(ClickerValues.text(values, field.id)) }
            // The label sits above the box, never beside or inside it (docs/STYLE.md §1 rule 7).
            Labeled(field.label) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = numberInput(it, maxDigits); onSetValue(text) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(AppTheme.sizes.clickerNumberWidth),
                    )
                    if (field.autoIncrement) {
                        Spacer(Modifier.width(AppTheme.spacing.related))
                        AppButton(onClick = {
                            val current = text.toIntOrNull() ?: 0
                            val delta = if (field.incrementDirection == com.datadragon.app.data.ClickerIncrementDirection.ADD) {
                                field.incrementAmount
                            } else {
                                -field.incrementAmount
                            }
                            text = (current + delta).toString()
                            onSetValue(text)
                        }) {
                            Text(field.buttonLabel.ifBlank { "Okay" })
                        }
                    }
                }
            }
        }
        ClickerFieldType.TEXT, ClickerFieldType.MULTITEXT -> {
            // Edited right on the card face and saved as typed; the label sits
            // above the box, never inside it (docs/STYLE.md §1 rule 7). A
            // Multi-Line Text box grows to show its whole text.
            val multiLine = field.type == ClickerFieldType.MULTITEXT
            var text by remember(field.id) { mutableStateOf(ClickerValues.text(values, field.id)) }
            Labeled(field.label) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; onSetValue(it) },
                    singleLine = !multiLine,
                    modifier = if (multiLine) {
                        Modifier.fillMaxWidth().heightIn(min = AppTheme.sizes.notesMinHeight)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                )
            }
        }
        else -> {
            // Display-only types: show the stored value formatted, read-only on the face.
            val shown = displayFieldValue(field.type, ClickerValues.text(values, field.id))
            if (field.type.editOnlyFromCardMenu) {
                Text(
                    text = if (shown.isNotBlank()) "${field.label}: $shown" else field.label,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** List key for the sort bar, which sits above the cards as the first list item. */
private const val CLICKER_SORT_BAR_KEY = "sortFilterBar"
