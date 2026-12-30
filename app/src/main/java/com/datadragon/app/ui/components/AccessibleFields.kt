package com.datadragon.app.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField as MaterialOutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.TextStyle
import com.datadragon.app.ui.theme.AppTheme

/** External field labels remain outside the outline; their names travel to the editable node. */
val LocalAccessibleFieldLabel = staticCompositionLocalOf<String?> { null }

/** Shared control corners and accessibility metadata for every outlined text field. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AccessibleOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    minLines: Int = 1,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    accessibleLabel: String? = LocalAccessibleFieldLabel.current,
    accessibleError: String? = null,
) {
    val numeric = keyboardOptions.keyboardType == KeyboardType.Number ||
        keyboardOptions.keyboardType == KeyboardType.Decimal ||
        keyboardOptions.keyboardType == KeyboardType.NumberSigned ||
        keyboardOptions.keyboardType == KeyboardType.DecimalSigned ||
        keyboardOptions.keyboardType == KeyboardType.NumberPassword
    if (singleLine && numeric) {
        val interactionSource = remember { MutableInteractionSource() }
        val colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            errorBorderColor = MaterialTheme.colorScheme.error,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            cursorColor = MaterialTheme.colorScheme.primary,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.minimumInteractiveComponentSize().semantics {
                if (label == null && value.isEmpty() && !accessibleLabel.isNullOrBlank()) contentDescription = accessibleLabel
                if (isError && accessibleError != null) error(accessibleError)
            },
            readOnly = readOnly,
            singleLine = true,
            textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interactionSource,
            decorationBox = { inner ->
                OutlinedTextFieldDefaults.DecorationBox(
                    value = value,
                    innerTextField = inner,
                    enabled = true,
                    singleLine = true,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = interactionSource,
                    isError = isError,
                    label = label,
                    placeholder = placeholder,
                    trailingIcon = trailingIcon,
                    colors = colors,
                    contentPadding = PaddingValues(
                        horizontal = AppTheme.sizes.fieldContentInset,
                        vertical = AppTheme.sizes.numberFieldVerticalInset,
                    ),
                    container = {
                        OutlinedTextFieldDefaults.Container(
                            enabled = true,
                            isError = isError,
                            interactionSource = interactionSource,
                            colors = colors,
                            shape = AppTheme.shapes.textField,
                        )
                    },
                )
            },
        )
        return
    }
    MaterialOutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics {
            // Floating Material labels already label their own field. A content
            // description replaces the field's text for TalkBack (including
            // character-by-character review), so it names the field only while
            // empty; once filled, TalkBack reads the typed text and the external
            // label is the item just before it.
            if (label == null && value.isEmpty() && !accessibleLabel.isNullOrBlank()) contentDescription = accessibleLabel
            if (isError && accessibleError != null) error(accessibleError)
        },
        readOnly = readOnly,
        label = label,
        placeholder = placeholder,
        trailingIcon = trailingIcon,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        minLines = minLines,
        textStyle = textStyle,
        shape = AppTheme.shapes.textField,
    )
}
