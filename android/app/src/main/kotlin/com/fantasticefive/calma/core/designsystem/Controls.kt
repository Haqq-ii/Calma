package com.fantasticefive.calma.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import com.fantasticefive.calma.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

enum class ButtonStyle { Primary, Secondary, Outlined }

@Composable
fun CalmaButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        if (pressed && !reduced) .97f else 1f,
        tween(if (reduced) 0 else CalmMotion.feedback), label = "press",
    )
    val busy = stringResource(R.string.ds_loading)
    val primary = style == ButtonStyle.Primary
    val bg = when (style) {
        ButtonStyle.Primary -> Ocean.primary
        ButtonStyle.Secondary -> Ocean.soft
        ButtonStyle.Outlined -> Ocean.surface
    }
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = Space.button)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .semantics { if (loading) stateDescription = busy },
        interactionSource = interactions,
        colors = ButtonDefaults.buttonColors(
            containerColor = bg, contentColor = if (primary) Ocean.surface else Ocean.primary,
            disabledContainerColor = Ocean.infoSurface, disabledContentColor = Ocean.muted,
        ),
        border = if (style == ButtonStyle.Outlined) BorderStroke(Space.hairline, if (enabled) Ocean.primary else Ocean.border) else null,
        shape = Corners.panel,
        contentPadding = PaddingValues(horizontal = Space.gutter, vertical = Space.sm),
    ) {
        if (loading) {
            CalmaProgress(modifier = Modifier.size(Space.md))
            Spacer(Modifier.width(Space.xs))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun CalmaIconButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    soft: Boolean = false,
    icon: @Composable () -> Unit,
) {
    IconButton(
        onClick, modifier.sizeIn(minWidth = Space.touch, minHeight = Space.touch)
            .semantics { contentDescription = description },
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (soft) Ocean.infoSurface else Ocean.surface, contentColor = Ocean.primary,
        ),
        content = icon,
    )
}

@Composable
fun CalmaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorMessage: String? = null,
    helper: String? = null,
    transformation: VisualTransformation = VisualTransformation.None,
    options: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
    accessField: Boolean = false,
    trailing: @Composable (() -> Unit)? = null,
) {
    val hint = errorMessage ?: helper
    if (accessField) Text(label, Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelMedium)
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().semantics {
            if (accessField) contentDescription = label
            if (errorMessage != null) error(errorMessage)
        },
        label = if (accessField) null else { { Text(label) } },
        textStyle = MaterialTheme.typography.bodyMedium,
        singleLine = true, enabled = enabled, shape = if (accessField) Corners.small else Corners.field,
        isError = errorMessage != null, visualTransformation = transformation,
        keyboardOptions = options, keyboardActions = actions, trailingIcon = trailing,
        supportingText = if (hint == null) null else { { Text(hint) } },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Ocean.surface, unfocusedContainerColor = Ocean.surface,
            errorContainerColor = Ocean.surface, unfocusedBorderColor = Ocean.border,
        ),
    )
}

@Composable
fun CalmaSearchField(
    value: String, onValueChange: (String) -> Unit, onSearch: () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true,
) {
    CalmaTextField(
        value, onValueChange, stringResource(R.string.ds_search), modifier, enabled,
        options = KeyboardOptions(imeAction = ImeAction.Search),
        actions = KeyboardActions(onSearch = { onSearch() }),
        trailing = {
            if (value.isNotEmpty()) {
                CalmaIconButton(stringResource(R.string.ds_clear), { onValueChange("") }, enabled = enabled) {
                    Text("×", style = MaterialTheme.typography.headlineMedium)
                }
            }
        },
    )
}

@Composable
fun CalmaPasswordField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, errorMessage: String? = null, accessField: Boolean = false,
) {
    var visible by remember { mutableStateOf(false) }
    CalmaTextField(
        value, onValueChange, stringResource(R.string.ds_password), modifier, enabled, errorMessage,
        accessField = accessField,
        transformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        options = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailing = {
            TextButton(onClick = { visible = !visible }, enabled = enabled) {
                Text(stringResource(if (visible) R.string.ds_hide else R.string.ds_show))
            }
        },
    )
}

@Composable
fun CalmaCheckbox(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(
        modifier.toggleable(checked, enabled, Role.Checkbox, onValueChange = onChange).heightIn(min = Space.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(label, Modifier.padding(start = Space.xs), color = if (enabled) Ocean.ink else Ocean.muted)
    }
}

@Composable
fun CalmaRadioButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(
        modifier.selectable(selected, enabled, Role.RadioButton, onClick = onClick).heightIn(min = Space.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick = null, enabled = enabled)
        Text(label, Modifier.padding(start = Space.xs), color = if (enabled) Ocean.ink else Ocean.muted)
    }
}

@Composable
fun CalmaChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilterChip(
        selected, onClick, label = { Text(label) },
        modifier = modifier.heightIn(min = Space.touch), enabled = enabled, shape = Corners.pill,
        leadingIcon = if (selected) { { Text("✓", Modifier.clearAndSetSemantics {}) } } else null,
    )
}

@Composable
fun CalmaSlider(
    label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier,
    range: IntRange = 1..5, enabled: Boolean = true,
) {
    require(range.first < range.last && value in range)
    Column(modifier) {
        Text(stringResource(R.string.ds_slider, label, value, range.last))
        Slider(
            value.toFloat(), { onChange(kotlin.math.round(it).toInt()) },
            modifier = Modifier.semantics { contentDescription = label },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = range.last - range.first - 1, enabled = enabled,
        )
    }
}
