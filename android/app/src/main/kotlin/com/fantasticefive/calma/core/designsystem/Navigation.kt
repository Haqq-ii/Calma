package com.fantasticefive.calma.core.designsystem

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import com.fantasticefive.calma.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import android.os.Build

@Composable
fun CalmaTopBar(
    modifier: Modifier = Modifier,
    onNotifications: (() -> Unit)? = null,
    onProfile: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CalmaLogo()
        Spacer(Modifier.width(Space.xs))
        Box(Modifier.weight(1f)) {
            Image(
                painterResource(R.drawable.calma_wordmark), stringResource(R.string.app_name),
                Modifier.size(Space.wordmark, Space.wordmarkHeight),
            )
        }
        if (onNotifications != null) {
            CalmaIconButton(stringResource(R.string.ds_notify), onNotifications) {
                Image(painterResource(R.drawable.icon_bell), null, Modifier.size(Space.headerIcon))
            }
        }
        if (onNotifications != null && onProfile != null) Spacer(Modifier.width(Space.xs))
        if (onProfile != null) {
            CalmaIconButton(stringResource(R.string.ds_profile), onProfile, soft = true) {
                Image(painterResource(R.drawable.icon_profile), null, Modifier.size(Space.headerIcon))
            }
        }
        trailing()
    }
}

enum class CapsuleItem(val title: Int, val image: Int) {
    Home(R.string.ds_home, R.drawable.nav_home),
    Mind(R.string.ds_mind, R.drawable.nav_mind),
    Explore(R.string.ds_explore, R.drawable.nav_explore),
    SpaceTab(R.string.ds_space, R.drawable.nav_space),
    Dashboard(R.string.ds_dashboard, R.drawable.nav_dashboard),
    Patients(R.string.ds_patients, R.drawable.nav_patients),
    Schedule(R.string.ds_schedule, R.drawable.nav_schedule),
    AdminHome(R.string.ds_dashboard, R.drawable.nav_admin_home),
    Users(R.string.ds_users, R.drawable.nav_users),
    Manage(R.string.ds_manage, R.drawable.nav_manage),
}

val CalmaRole.tabs: List<CapsuleItem>
    get() = when (this) {
        CalmaRole.Student -> listOf(CapsuleItem.Home, CapsuleItem.Mind, CapsuleItem.Explore, CapsuleItem.SpaceTab)
        CalmaRole.Psychologist -> listOf(CapsuleItem.Dashboard, CapsuleItem.Patients, CapsuleItem.Schedule)
        CalmaRole.Admin -> listOf(CapsuleItem.AdminHome, CapsuleItem.Users, CapsuleItem.Manage)
    }

/** Record only the content underneath the capsule. Never blur labels or controls. */
@Composable
fun CalmaCapsuleLayout(
    role: CalmaRole, selected: CapsuleItem, onSelect: (CapsuleItem) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (bottomPadding: androidx.compose.ui.unit.Dp) -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val frosted = role != CalmaRole.Admin && selected != CapsuleItem.Explore && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var origin by remember { mutableStateOf(Offset.Zero) }
    var bottom by remember { mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(modifier.fillMaxSize()) {
        val record = if (!frosted) Modifier else Modifier
            .onGloballyPositioned { origin = it.positionInRoot() }
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            }
        Box(Modifier.matchParentSize().then(record)) {
            content(with(density) { bottom.toDp() } + Space.md)
        }
        Box(
            Modifier.align(Alignment.BottomCenter)
                .onGloballyPositioned { bottom = it.size.height }
                .navigationBarsPadding().imePadding().padding(Space.gutter, Space.md),
        ) {
            CalmaCapsule(role, selected, onSelect) {
                if (frosted) Frost(layer, origin)
            }
        }
    }
}

@Composable
private fun BoxScope.Frost(layer: GraphicsLayer, origin: Offset) {
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.matchParentSize().onGloballyPositioned { offset = origin - it.positionInRoot() }
            .blur(Space.frostedBlur).drawBehind { translate(offset.x, offset.y) { drawLayer(layer) } },
    )
}

@Composable
fun CalmaCapsule(
    role: CalmaRole, selected: CapsuleItem, onSelect: (CapsuleItem) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: @Composable BoxScope.() -> Unit = {},
) {
    val items = role.tabs
    require(selected in items)
    val admin = role == CalmaRole.Admin
    val student = role == CalmaRole.Student
    val border = if (admin) Ocean.cardBorder else Ocean.surface.copy(alpha = .95f)
    val fill = when {
        admin -> Ocean.cardPrimary
        selected == CapsuleItem.Explore -> Ocean.surface
        else -> Ocean.surface.copy(alpha = .88f)
    }
    val shadow = Shadow(
        radius = if (admin) Space.cardBlur else Space.capsuleBlur,
        offset = DpOffset(0.dp, if (admin) Space.xxs else Space.navInset),
        color = if (admin) Ocean.primary.copy(alpha = .12f) else Ocean.ink.copy(alpha = .13f),
    )
    Box(modifier.widthIn(max = Space.navMax).fillMaxWidth()
        .dropShadow(Corners.pill, shadow).clip(Corners.pill)) {
        backdrop()
        Row(
            Modifier.fillMaxWidth().background(fill).border(Space.hairline, border, Corners.pill)
                .padding(horizontal = if (student) Space.navHorizontal else Space.navInset, vertical = Space.navInset)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (admin) Space.micro else Space.xxs),
        ) {
            items.forEach { item ->
                val active = selected == item
                val tint = when {
                    student -> Ocean.primary
                    !admin -> Ocean.ink
                    active -> Ocean.surface
                    else -> Ocean.adminText
                }
                val background by animateColorAsState(
                    when {
                        !active -> Color.Transparent
                        admin -> Ocean.primary
                        else -> Ocean.selected
                    },
                    tween(if (LocalReducedMotion.current) 0 else CalmMotion.feedback), label = "capsule",
                )
                Column(
                    Modifier.weight(1f).clip(if (student) Corners.studentTab else Corners.pill).background(background)
                        .selectable(active, role = Role.Tab, onClick = { onSelect(item) })
                        .heightIn(min = if (admin) Space.button else Space.navCell)
                        .padding(Space.xxs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (student) Space.navGap else Space.micro, Alignment.CenterVertically),
                ) {
                    Icon(painterResource(item.image), null, Modifier.size(if (admin) Space.icon else Space.navIcon), tint)
                    Text(stringResource(item.title), color = if (student) Ocean.ink else tint,
                        style = if (student) OceanType.studentTab else OceanType.staffTab,
                        textAlign = TextAlign.Center)
                }
            }
        }
    }
}
