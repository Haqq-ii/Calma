package com.fantasticefive.calma.core.designsystem

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fantasticefive.calma.R

object Ocean {
    val primary = Color(0xFF326C83)
    val ink = Color(0xFF243F4B)
    val mist = Color(0xFFA4CCE8)
    val surface = Color(0xFFFFFFFF)
    val soft = Color(0xFFE6F2FA)
    val breeze = Color(0xFFA9C8D4)
    val cream = Color(0xFFFFFCF6)
    val border = Color(0xFFD0E1E7)
    val danger = Color(0xFFA23C3B)
    val green = Color(0xFF276753)
    val cardPrimary = Color(0xFFF8FCFF)
    val cardSecondary = Color(0xFFF3F9FC)
    val cardBorder = Color(0xFFD9E8F1)
    val mood1 = Color(0xFFF08085)
    val mood2 = Color(0xFFF5A15C)
    val mood3 = Color(0xFFE9BE48)
    val mood4 = Color(0xFF66C5A1)
    val mood5 = Color(0xFF69A5F1)
    val muted = Color(0xFF536F7B)
    val selected = Color(0xFFD9EBF6)
    val infoSurface = Color(0xFFDCEBF0)
    val warning = Color(0xFF88611D)
    val warningSurface = Color(0xFFFFF0D2)
    val workspace = Color(0xFFF4F8FA)
    val adminMist = Color(0xFFDBEAF4)
    val adminText = Color(0xFF516C79)
    val successSurface = Color(0xFFE3F4ED)
    val errorSurface = Color(0xFFFFEEEE)
    val pale = Color(0xFFF2F9FC)
    val shadow = ink.copy(alpha = .08f)
}

object Space {
    val hairline = 1.dp
    val micro = 2.dp
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val gutter = 20.dp
    val lg = 24.dp
    val xl = 32.dp
    val touch = 48.dp
    val button = 52.dp
    val navIcon = 22.dp
    val icon = 24.dp
    val headerIcon = 21.dp
    val welcomeHeight = 152.dp
    val mood = 32.dp
    val moodHeight = 70.dp
    val navHorizontal = 6.dp
    val navGap = 3.dp
    val splashBlock = 580.dp
    val splashLumi = 145.dp
    val splashLogo = 82.dp
    val splashWordmark = 153.dp
    val heroLumi = 115.dp
    val logo = 44.dp
    val wordmark = 86.dp
    val wordmarkHeight = 38.dp
    val frostedBlur = 9.dp
    val mascot = 112.dp
    val contentMax = 720.dp
    val navMax = 480.dp
    val navInset = 5.dp
    val navCell = 55.dp
    val adminFade = 170.dp
    val cardBlur = 14.dp
    val capsuleBlur = 18.dp
    val chartHeight = 100.dp
    val chipMin = 72.dp
    val swatch = 40.dp
}

object Corners {
    val small = RoundedCornerShape(12.dp)
    val field = RoundedCornerShape(14.dp)
    val panel = RoundedCornerShape(16.dp)
    val chart = RoundedCornerShape(20.dp)
    val hero = RoundedCornerShape(22.dp)
    val brand = RoundedCornerShape(35.dp)
    val studentTab = RoundedCornerShape(24.dp)
    val pill = RoundedCornerShape(50)
}

enum class CalmaRole { Student, Psychologist, Admin }

object CalmMotion {
    const val feedback = 160
    const val gentle = 260
}

val LocalReducedMotion = staticCompositionLocalOf { false }

private val jakarta = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map {
        Font(
            resId = R.font.plus_jakarta_sans,
            weight = it,
            variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)),
        )
    }
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = jakarta, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

object OceanType {
    val heroTitle = style(19, 25, FontWeight.Bold)
    val welcomeTitle = style(19, 28, FontWeight.Bold)
    val welcomeBody = style(13, 19)
    val heroBody = style(13, 17)
    val mood = style(11, 13, FontWeight.Medium)
    val studentTab = style(11, 20)
    val staffTab = style(11, 15, FontWeight.SemiBold)
    val splash = style(16, 23, FontWeight.Medium)
}

private val type = Typography(
    displayLarge = style(40, 52, FontWeight.Bold),
    displayMedium = style(34, 44, FontWeight.Bold),
    displaySmall = style(30, 40, FontWeight.Bold),
    headlineLarge = style(27, 39, FontWeight.Bold),
    headlineMedium = style(24, 32, FontWeight.Bold),
    headlineSmall = style(20, 29, FontWeight.Bold),
    titleLarge = style(18, 24, FontWeight.Bold),
    titleMedium = style(16, 22, FontWeight.SemiBold),
    titleSmall = style(15, 21, FontWeight.SemiBold),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 18),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 19, FontWeight.SemiBold),
    labelSmall = style(12, 16, FontWeight.SemiBold),
)

private val colors = with(Ocean) {
    lightColorScheme(
        primary = primary, onPrimary = surface, primaryContainer = selected, onPrimaryContainer = ink,
        secondary = muted, onSecondary = surface, secondaryContainer = infoSurface, onSecondaryContainer = ink,
        tertiary = green, onTertiary = surface, tertiaryContainer = successSurface, onTertiaryContainer = green,
        background = surface, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = soft, onSurfaceVariant = muted, surfaceTint = primary,
        surfaceContainerLowest = surface, surfaceContainerLow = cardPrimary,
        surfaceContainer = cardSecondary, surfaceContainerHigh = soft, surfaceContainerHighest = infoSurface,
        inverseSurface = ink, inverseOnSurface = surface, inversePrimary = mist,
        outline = muted, outlineVariant = border, error = danger, onError = surface,
        errorContainer = errorSurface, onErrorContainer = danger, scrim = ink,
    )
}
private val shapes = Shapes(Corners.small, Corners.field, Corners.panel, Corners.chart, Corners.hero)

@Composable
fun CalmaTheme(reducedMotion: Boolean = false, content: @Composable () -> Unit) {
    var systemReduced by remember { mutableStateOf(!android.animation.ValueAnimator.areAnimatorsEnabled()) }
    LifecycleResumeEffect(Unit) {
        systemReduced = !android.animation.ValueAnimator.areAnimatorsEnabled()
        onPauseOrDispose { }
    }
    CompositionLocalProvider(LocalReducedMotion provides (systemReduced || reducedMotion), LocalContentColor provides Ocean.ink) {
        MaterialTheme(colorScheme = colors, typography = type, shapes = shapes, content = content)
    }
}

enum class Backdrop {
    Access, Home, Mind, Explore, SpacePage, Conversation, Professional, Admin;

    companion object {
        fun forTab(role: CalmaRole, selected: CapsuleItem? = null) = when (role) {
            CalmaRole.Admin -> Admin
            CalmaRole.Psychologist -> Professional
            CalmaRole.Student -> when (selected) {
                CapsuleItem.Mind -> Mind
                CapsuleItem.Explore -> Explore
                CapsuleItem.SpaceTab -> SpacePage
                else -> Home
            }
        }
    }
}

private fun Backdrop.brush(size: Size, adminHeight: Float): Brush = when (this) {
    Backdrop.Home -> Brush.verticalGradient(
        0f to Ocean.mist, .25f to Ocean.soft, .72f to Ocean.surface, 1f to Ocean.surface,
    )
    Backdrop.Access -> Brush.verticalGradient(
        0f to Ocean.soft, .30f to Ocean.surface, 1f to Ocean.surface,
    )
    Backdrop.Mind -> Brush.verticalGradient(
        0f to Ocean.pale, .26f to Ocean.surface, 1f to Ocean.surface,
    )
    Backdrop.Conversation -> Brush.verticalGradient(listOf(Ocean.pale, Ocean.surface))
    Backdrop.Professional -> Brush.verticalGradient(
        0f to Ocean.soft, .26f to Ocean.soft, .67f to Ocean.surface, 1f to Ocean.surface,
    )
    Backdrop.Admin -> Brush.verticalGradient(listOf(Ocean.adminMist, Ocean.workspace), endY = adminHeight)
    Backdrop.Explore, Backdrop.SpacePage -> {
        // Figma's normalized gradient transform has first row [0.707, 0.707, -0.12].
        val normal = Offset(.707f / size.width.coerceAtLeast(1f), .707f / size.height.coerceAtLeast(1f))
        val axis = normal / normal.getDistanceSquared()
        val stops = if (this == Backdrop.Explore) {
            arrayOf(0f to Ocean.soft, .32f to Ocean.surface, .78f to Ocean.surface, 1f to Ocean.soft)
        } else arrayOf(0f to Ocean.soft, .42f to Ocean.surface, 1f to Ocean.pale)
        Brush.linearGradient(*stops, start = axis * .12f, end = axis * 1.12f)
    }
}

@Composable
fun OceanBackground(
    modifier: Modifier = Modifier,
    role: CalmaRole = CalmaRole.Student,
    backdrop: Backdrop = Backdrop.forTab(role),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().drawWithCache {
        val fill = backdrop.brush(size, Space.adminFade.toPx())
        onDrawBehind { drawRect(fill) }
    }, content = content)
}
