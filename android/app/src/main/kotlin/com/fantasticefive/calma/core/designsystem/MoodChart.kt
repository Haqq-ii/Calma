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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign

/** Supply one slot per day in chronological order. A null mood is a gap. */
data class MoodDay(val label: String, val mood: Mood?)

internal fun List<MoodDay>.connectedDays() = indices.drop(1).filterTo(mutableSetOf()) { index ->
    this[index - 1].mood != null && this[index].mood != null
}

@Composable
fun MoodChart(title: String, days: List<MoodDay>, modifier: Modifier = Modifier) {
    if (days.none { it.mood != null }) {
        EmptyState(title, stringResource(R.string.ds_empty), modifier)
        return
    }
    val missing = stringResource(R.string.ds_gap)
    val scale = LocalDensity.current.fontScale
    val summary = days.joinToString(". ") { "${it.label} · ${it.mood?.level ?: missing}" }
    Surface(modifier.fillMaxWidth(), Corners.chart, Ocean.surface, border = BorderStroke(Space.hairline, Ocean.border)) {
        Column(Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = summary }) {
                val axis = Space.lg * scale
                val step = maxOf((maxWidth - axis) / days.size, Space.xl * scale)
                val height = Space.chartHeight * scale
                val inset = Space.sm * scale
                val links = days.connectedDays()
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    Column(Modifier.size(axis, height + inset * 2), verticalArrangement = Arrangement.SpaceBetween) {
                        (5 downTo 1).forEach { Text(it.toString(), style = MaterialTheme.typography.bodySmall, color = Ocean.muted) }
                    }
                    Column {
                        Canvas(Modifier.size(step * days.size, height + inset * 2).padding(vertical = inset)) {
                            val dx = size.width / days.size
                            fun point(i: Int, level: Int) = Offset(dx * (i + .5f), size.height * (5 - level) / 4f)
                            for (level in 1..5) {
                                val y = point(0, level).y
                                drawLine(Ocean.border, Offset(0f, y), Offset(size.width, y), Space.hairline.toPx())
                            }
                            days.forEachIndexed { i, day ->
                                val value = day.mood ?: return@forEachIndexed
                                val center = point(i, value.level)
                                if (i in links) {
                                    val prior = requireNotNull(days[i - 1].mood)
                                    drawLine(Ocean.primary, point(i - 1, prior.level), center, Space.micro.toPx())
                                }
                            }
                            days.forEachIndexed { i, day ->
                                day.mood?.let {
                                    val center = point(i, it.level)
                                    drawCircle(Ocean.surface, Space.xxs.toPx(), center)
                                    drawCircle(Ocean.primary, (Space.xxs - Space.hairline).toPx(), center)
                                }
                            }
                        }
                        Row {
                            days.forEach { day ->
                                Text(day.label, Modifier.width(step), color = Ocean.muted,
                                    style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            Text(stringResource(R.string.ds_chart), color = Ocean.muted, style = MaterialTheme.typography.bodySmall)
            if (days.any { it.mood == null }) {
                Text(stringResource(R.string.ds_legend), color = Ocean.muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
