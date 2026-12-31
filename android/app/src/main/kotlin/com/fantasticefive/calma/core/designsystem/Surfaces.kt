package com.fantasticefive.calma.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import com.fantasticefive.calma.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset

enum class CardStyle { Primary, Secondary, Workspace, Hero, Welcome }

@Composable
fun CalmaCard(
    modifier: Modifier = Modifier,
    style: CardStyle = CardStyle.Primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = when (style) {
        CardStyle.Hero -> Corners.chart
        CardStyle.Welcome -> Corners.hero
        CardStyle.Workspace -> Corners.panel
        else -> Corners.small
    }
    val fill = when (style) {
        CardStyle.Secondary -> Ocean.cardSecondary
        CardStyle.Workspace -> Ocean.surface
        else -> Ocean.cardPrimary
    }
    val elevated = style == CardStyle.Primary || style == CardStyle.Hero || style == CardStyle.Welcome
    val shadow = if (elevated) Modifier.dropShadow(
        shape, Shadow(radius = Space.cardBlur, color = Ocean.shadow, offset = DpOffset(x = androidx.compose.ui.unit.Dp.Hairline, y = Space.xxs)),
    ) else Modifier
    Surface(
        modifier.fillMaxWidth().then(shadow), shape, color = fill,
        border = BorderStroke(Space.hairline, Ocean.cardBorder),
    ) {
        Column(Modifier.padding(horizontal = Space.md, vertical = if (style == CardStyle.Hero) Space.sm else Space.md), verticalArrangement = Arrangement.spacedBy(Space.xs), content = content)
    }
}

enum class FeedbackTone(val label: Int, val text: Color, val fill: Color) {
    Information(R.string.ds_info, Ocean.primary, Ocean.infoSurface),
    Success(R.string.ds_success, Ocean.green, Ocean.successSurface),
    Warning(R.string.ds_warning, Ocean.warning, Ocean.warningSurface),
    Error(R.string.ds_error, Ocean.danger, Ocean.errorSurface),
}

@Composable
fun CalmaFeedback(message: String, tone: FeedbackTone, modifier: Modifier = Modifier) {
    Surface(
        modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = Corners.panel, color = tone.fill, contentColor = tone.text,
    ) {
        Column(Modifier.padding(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
            Text(stringResource(tone.label), style = MaterialTheme.typography.labelLarge)
            Text(message)
        }
    }
}

/** Workflow status supplied by the caller. No score or diagnosis is inferred. */
enum class ReviewStatus(val label: Int, val tone: FeedbackTone) {
    Pending(R.string.ds_review, FeedbackTone.Warning),
    Reviewed(R.string.ds_reviewed, FeedbackTone.Success),
}

@Composable
fun ClinicalInfoCard(title: String, detail: String, status: ReviewStatus, modifier: Modifier = Modifier) {
    CalmaCard(modifier, CardStyle.Workspace) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            Text(title, Modifier.padding(end = Space.xs), style = MaterialTheme.typography.titleMedium)
            Surface(shape = Corners.pill, color = status.tone.fill, contentColor = status.tone.text) {
                Text(stringResource(status.label), Modifier.padding(Space.sm, Space.xxs), style = MaterialTheme.typography.labelSmall)
            }
        }
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = Ocean.muted)
    }
}

@Composable
fun CalmaProgress(modifier: Modifier = Modifier, fraction: Float? = null) {
    if (fraction != null) {
        LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = modifier)
    } else if (LocalReducedMotion.current) {
        CircularProgressIndicator(
            progress = { .75f }, strokeWidth = Space.micro,
            modifier = modifier.clearAndSetSemantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
        )
    } else {
        CircularProgressIndicator(modifier = modifier, strokeWidth = Space.micro)
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier, label: String = stringResource(R.string.ds_loading)) {
    Row(
        modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        CalmaProgress(Modifier.size(Space.icon))
        Text(label)
    }
}

@Composable
fun EmptyState(title: String, detail: String, modifier: Modifier = Modifier) {
    CalmaCard(modifier, CardStyle.Secondary) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(detail, color = Ocean.muted)
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        CalmaFeedback(message, FeedbackTone.Error, Modifier.fillMaxWidth())
        CalmaButton(stringResource(R.string.ds_retry), onRetry, style = ButtonStyle.Outlined)
    }
}

@Composable
fun CalmaSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        Snackbar(snackbarData = data, shape = Corners.field, containerColor = Ocean.ink, contentColor = Ocean.surface)
    }
}

@Composable
fun CalmaDialog(
    title: String, message: String, confirm: String,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Ocean.surface, shape = Corners.hero,
        title = { Text(title) }, text = { Text(message) },
        confirmButton = { CalmaButton(confirm, onConfirm) },
        dismissButton = { CalmaButton(stringResource(R.string.ds_cancel), onDismiss, style = ButtonStyle.Outlined) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmaBottomSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Ocean.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            content()
            CalmaButton(stringResource(R.string.ds_close), onDismiss, style = ButtonStyle.Secondary)
        }
    }
}
