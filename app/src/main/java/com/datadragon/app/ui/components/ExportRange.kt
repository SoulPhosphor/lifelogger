package com.datadragon.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import com.datadragon.app.ui.CardSelection
import com.datadragon.app.ui.theme.AppTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class RangeChoice { All, Newest, Oldest, Between, First, Last }

data class ExportRange(
    val choice: RangeChoice = RangeChoice.All,
    val input: String = "",
    val from: LocalDate? = null,
    val to: LocalDate? = null,
) {
    val count get() = CardSelection.parseCount(input) ?: 0
    val valid get() = when (choice) {
        RangeChoice.All -> true
        RangeChoice.Between -> from != null && to != null && from <= to
        else -> count > 0
    }

    fun includes(day: LocalDate?) = day != null && from != null && to != null && day >= from && day <= to

    // Split on original boundaries before dropping blanks. Promote the first
    // surviving child of a cleared parent so the group remains restorable.
    fun <T> listRows(rows: List<T>, text: (T) -> String, indent: (T) -> Int, promote: (T) -> T): List<T> {
        val normalized = mutableListOf<T>()
        var needsParent = true
        for (row in rows) {
            if (indent(row) == 0) needsParent = true
            if (text(row).isBlank()) continue
            normalized += if (needsParent && indent(row) != 0) promote(row) else row
            needsParent = false
        }
        return items(normalized, indent)
    }

    // A parent and its indented children are one selectable unit.
    fun <T> items(rows: List<T>, indent: (T) -> Int): List<T> {
        if (choice == RangeChoice.All) return rows
        val starts = rows.indices.filter { it == 0 || indent(rows[it]) == 0 }
        if (count >= starts.size) return rows
        if (count == 0) return emptyList()
        return if (choice == RangeChoice.First) rows.take(starts[count])
        else rows.drop(starts[starts.size - count])
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportRangeRow(range: ExportRange, unit: String, invalidAttempt: Int, onChange: (ExportRange) -> Unit) {
    val countFocus = remember { FocusRequester() }
    var requestedDate by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(invalidAttempt) {
        if (invalidAttempt > 0) {
            if (range.choice == RangeChoice.Between) {
                requestedDate = if (range.from == null) "From" else "To"
            } else if (range.choice != RangeChoice.All) {
                countFocus.requestFocus()
            }
        }
    }
    val options = if (unit == "Items") listOf(RangeChoice.All, RangeChoice.First, RangeChoice.Last)
        else listOf(RangeChoice.All, RangeChoice.Newest, RangeChoice.Oldest, RangeChoice.Between)
    val gap = AppTheme.spacing.related
    FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap)) {
            Text("Export", style = AppTheme.textStyles.controlLabel)
            AppDropdown(options, range.choice, { onChange(ExportRange(it)) }, { it.name }, accessibleLabel = "Export")
        }
        if (range.choice != RangeChoice.All && range.choice != RangeChoice.Between) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
                val measurer = rememberTextMeasurer()
                val style = MaterialTheme.typography.bodyLarge
                val width = with(LocalDensity.current) {
                    measurer.measure("000", style = style).size.width.toDp()
                } + AppTheme.sizes.fieldContentInset * 2
                AccessibleOutlinedTextField(range.input, { onChange(range.copy(input = it.filter(Char::isDigit))) },
                    modifier = Modifier.width(width).focusRequester(countFocus), singleLine = true, accessibleLabel = "Number of $unit",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Text(unit, style = AppTheme.textStyles.controlLabel)
            }
        }
    }
    if (range.choice == RangeChoice.Between) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
            RangeDate("From", range.from, requestedDate == "From", { requestedDate = null }) { onChange(range.copy(from = it)) }
            RangeDate("To", range.to, requestedDate == "To", { requestedDate = null }) { onChange(range.copy(to = it)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeDate(label: String, date: LocalDate?, requested: Boolean, clearRequest: () -> Unit, pick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(requested) {
        if (requested) { open = true; clearRequest() }
    }
    Column {
        Text(label, style = AppTheme.textStyles.controlLabel)
        AppButton(onClick = { open = true }) {
            Text(date?.format(DateTimeFormatter.ofPattern("MMM d, yyyy")) ?: "Select Date")
        }
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date?.toEpochDay()?.times(86_400_000L))
        DatePickerDialog(onDismissRequest = { open = false }, confirmButton = {
            PopupButton(onClick = {
                state.selectedDateMillis?.let { pick(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) }
                open = false
            }) { Text("Okay") }
        }, dismissButton = { PopupButton(onClick = { open = false }) { Text("Cancel") } }) {
            DatePicker(state = state)
        }
    }
}
