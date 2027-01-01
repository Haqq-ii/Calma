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
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay

enum class LumiExpression(val image: Int, val label: Int) {
    Netral(R.drawable.lumi_netral, R.string.ds_lumi_netral),
    Mendengarkan(R.drawable.lumi_mendengarkan, R.string.ds_lumi_mendengarkan),
    Menyapa(R.drawable.lumi_menyapa, R.string.ds_lumi_menyapa),
    Berkedip(R.drawable.lumi_berkedip, R.string.ds_lumi_berkedip),
    Menemani(R.drawable.lumi_menemani, R.string.ds_lumi_menemani),
    Mengantuk(R.drawable.lumi_mengantuk, R.string.ds_lumi_mengantuk),
    Merenung(R.drawable.lumi_merenung, R.string.ds_lumi_merenung),
    Terkejut(R.drawable.lumi_terkejut, R.string.ds_lumi_terkejut),
    Merayakan(R.drawable.lumi_merayakan, R.string.ds_lumi_merayakan),
    Disentuh(R.drawable.lumi_disentuh, R.string.ds_lumi_disentuh),
    Optimis(R.drawable.lumi_optimis, R.string.ds_lumi_optimis),
    Beristirahat(R.drawable.lumi_beristirahat, R.string.ds_lumi_beristirahat),
}

enum class Mood(val image: Int, val label: Int, val level: Int) {
    VeryHeavy(R.drawable.mood_sangat_berat, R.string.ds_mood1, 1),
    Low(R.drawable.mood_kurang_baik, R.string.ds_mood2, 2),
    Neutral(R.drawable.mood_biasa_saja, R.string.ds_mood3, 3),
    Good(R.drawable.mood_baik, R.string.ds_mood4, 4),
    VeryGood(R.drawable.mood_sangat_baik, R.string.ds_mood5, 5),
}

@Composable
fun CalmaLogo(modifier: Modifier = Modifier, description: String? = null) {
    Image(painterResource(R.drawable.logo_calma_flow), description, modifier.size(Space.logo))
}

@Composable
fun Lumi(
    expression: LumiExpression,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
) {
    var tapped by remember(expression) { mutableStateOf(false) }
    val reduced = LocalReducedMotion.current
    val shown = if (tapped && !reduced) LumiExpression.Disentuh else expression
    val scale by animateFloatAsState(
        if (tapped && !reduced) .94f else 1f,
        tween(if (reduced) 0 else CalmMotion.gentle), label = "LUMI",
    )
    LaunchedEffect(tapped) {
        if (tapped) {
            delay(CalmMotion.gentle.toLong())
            tapped = false
        }
    }
    val tap = if (onTap == null) Modifier else Modifier
        .sizeIn(minWidth = Space.touch, minHeight = Space.touch)
        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.ds_hello)) {
            tapped = !reduced
            onTap()
        }
    Image(
        painterResource(shown.image), stringResource(R.string.ds_lumi, stringResource(expression.label)),
        modifier.then(tap).size(Space.mascot).graphicsLayer { scaleX = scale; scaleY = scale },
    )
}

// Match the Kit SVG viewBox. The PNG already contains the body and both eyes.
private const val MoodWidth = 98.6134f
private const val MoodHeight = 86.1941f

@Composable
internal fun MoodIcon(mood: Mood, modifier: Modifier = Modifier) {
    // The first two rotations belong to the Figma instances, outside the exported SVG.
    val tilt = when (mood) {
        Mood.VeryHeavy -> -7f
        Mood.Low -> 8f
        else -> 0f
    }
    Image(
        painter = painterResource(mood.image),
        contentDescription = null, // The selectable parent announces the mood label.
        modifier = modifier.width(Space.mood).aspectRatio(MoodWidth / MoodHeight)
            .rotate(tilt)
            .drawWithCache {
                val details = when (mood) {
                    Mood.VeryHeavy -> "M53 29 Q59 29 63 24 M69 24 Q73 29 79 29 M58 48 Q65 38 72 47"
                    Mood.Low -> "M54 28 L63 27 M69 27 L77 28 M60 45 L70 44"
                    Mood.Neutral -> null
                    Mood.Good -> "M60 42 Q66 49 72 42"
                    Mood.VeryGood -> "M55 40 Q65 42 76 40 C73 52 59 54 55 40 Z"
                }?.let { PathParser().parsePathString(it).toPath() }
                val style = if (mood == Mood.VeryGood) Fill else Stroke(width = 3.2f, cap = StrokeCap.Round)
                onDrawWithContent {
                    drawContent()
                    if (details != null) {
                        scale(size.width / MoodWidth, size.height / MoodHeight, pivot = Offset.Zero) {
                            drawPath(details, Ocean.ink, style = style)
                        }
                    }
                }
            },
    )
}

@Composable
fun MoodSelector(
    selected: Mood?, onSelect: (Mood) -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true,
    labelInset: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Hairline,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth().selectableGroup()) {
        val count = when {
            maxWidth >= (Space.touch + Space.sm) * (5 * fontScale) -> 5
            maxWidth >= Space.chipMin * (3 * fontScale) -> 3
            maxWidth >= Space.chipMin * (2 * fontScale) -> 2
            else -> 1
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
            Mood.entries.chunked(count).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.xxs)) {
                    row.forEach { mood ->
                        val active = mood == selected
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxHeight()
                                .selectable(active, enabled, Role.RadioButton) { onSelect(mood) },
                            shape = Corners.small, color = if (active) Ocean.soft else Ocean.surface,
                            border = if (active) BorderStroke(Space.micro, Ocean.primary) else null,
                        ) {
                            Column(
                                Modifier.heightIn(min = Space.moodHeight).padding(horizontal = Space.micro, vertical = Space.xxs),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                MoodIcon(mood)
                                Text(
                                    stringResource(mood.label), modifier = Modifier.padding(horizontal = labelInset), textAlign = TextAlign.Center,
                                    style = if (active) MaterialTheme.typography.labelSmall else OceanType.mood,
                                    color = if (active && enabled) Ocean.ink else Ocean.muted,
                                )
                            }
                        }
                    }
                    repeat(count - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
