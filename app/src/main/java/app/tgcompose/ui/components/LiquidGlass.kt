package app.tgcompose.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.tgcompose.ui.theme.LocalGlassTransparency
import app.tgcompose.ui.theme.TGComposeTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Responsive width classes (Material 3 window size class breakpoints):
 * compact = phones portrait (incl. small 320-360dp), medium = large phones
 * landscape / foldable unfolded / small tablet, expanded = tablet.
 */
enum class WindowWidthClass { COMPACT, MEDIUM, EXPANDED }

fun windowWidthClassFor(width: Dp): WindowWidthClass = when {
    width < 600.dp -> WindowWidthClass.COMPACT
    width < 840.dp -> WindowWidthClass.MEDIUM
    else -> WindowWidthClass.EXPANDED
}

/** Height of the floating glass tab bar itself (without margins). */
val GlassBarHeight = 64.dp

/** Bottom content padding so list items can scroll clear of the floating bar. */
val GlassBarContentPadding = 112.dp

/**
 * Apple "Liquid Glass" style material: real backdrop blur via Haze
 * (Android 12+; translucent scrim fallback below), tinted with the
 * dynamic-color surface so it follows the system wallpaper palette.
 */
@Composable
fun liquidGlassStyle(): HazeStyle {
    val surface = MaterialTheme.colorScheme.surface
    val dark = surface.luminance() < 0.5f
    return HazeStyle(
        backgroundColor = surface,
        tints = listOf(
            HazeTint(surface.copy(alpha = if (dark) 0.42f else 0.38f)),
            // Slight primary wash so the glass picks up the dynamic accent.
            HazeTint(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)),
        ),
        blurRadius = 28.dp,
        noiseFactor = 0.08f,
        fallbackTint = HazeTint(surface.copy(alpha = 0.88f)),
    )
}

/**
 * Shared material for every floating bar (bottom nav, chat input bar,
 * reply/edit bar, emoji/sticker/GIF panel) so they always match.
 *
 * Glass transparency ON: soft shadow, real backdrop blur via Haze,
 * specular sheen from the top edge and a bright 1dp rim border.
 * The caller must mark the content behind it with `Modifier.haze(state)`.
 *
 * Glass transparency OFF (the default): same floating shape, shadow and
 * layout, but fully opaque solid surface (dynamic-color aware), no blur
 * or translucency, only a subtle rim border.
 */
@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState,
    shape: Shape = RoundedCornerShape(32.dp),
    elevation: Dp = 18.dp,
): Modifier {
    val surface = MaterialTheme.colorScheme.surface
    val dark = surface.luminance() < 0.5f
    if (!LocalGlassTransparency.current) {
        // Opaque mode: identical geometry, solid dynamic-color surface.
        return this
            .shadow(elevation, shape, clip = false)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape,
            )
    }
    val rim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (dark) 0.45f else 0.85f),
            Color.White.copy(alpha = if (dark) 0.10f else 0.25f),
            Color.Black.copy(alpha = if (dark) 0.35f else 0.08f),
        )
    )
    val sheen = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (dark) 0.14f else 0.32f),
            Color.White.copy(alpha = 0f),
            Color.Black.copy(alpha = if (dark) 0.10f else 0.03f),
        )
    )
    return this
        .shadow(elevation, shape, clip = false)
        .clip(shape)
        .hazeChild(hazeState, liquidGlassStyle())
        .background(sheen, shape)
        .border(1.dp, rim, shape)
}

data class GlassTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val badge: Int = 0,
)

/**
 * Floating pill-shaped liquid-glass tab bar (iOS 26 style), replacing the
 * Material NavigationBar. Content scrolls underneath the frosted glass.
 * The selected tab gets its own smaller glass pill that slides between tabs.
 */
@Composable
fun LiquidGlassBottomBar(
    tabs: List<GlassTab>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(32.dp)
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassBarHeight)
            .liquidGlass(hazeState, shape),
    ) {
        val itemWidth = (maxWidth - 12.dp) / tabs.size
        val pillOffset by animateDpAsState(
            targetValue = 6.dp + itemWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
            label = "glassPillOffset",
        )
        // Sliding selected-tab glass pill.
        val surface = MaterialTheme.colorScheme.surface
        val dark = surface.luminance() < 0.5f
        Box(
            Modifier
                .offset(x = pillOffset, y = 6.dp)
                .width(itemWidth)
                .height(GlassBarHeight - 12.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.34f else 0.20f),
                            MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.18f else 0.10f),
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (dark) 0.40f else 0.75f),
                            Color.White.copy(alpha = 0.05f),
                        )
                    ),
                    RoundedCornerShape(26.dp),
                )
        )
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = tab.route == selectedRoute
                val tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Box {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(24.dp),
                        )
                        if (tab.badge > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 10.dp, y = (-4).dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (tab.badge > 99) "99+" else tab.badge.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onError,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = tint,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private val PreviewTabs = listOf(
    GlassTab("chats", "聊天", Icons.AutoMirrored.Filled.Chat, badge = 5),
    GlassTab("contacts", "联系人", Icons.Filled.Person),
    GlassTab("calls", "通话", Icons.Filled.Call),
    GlassTab("settings", "设置", Icons.Filled.Settings),
)

@Preview(name = "Glass bar 360dp", widthDp = 360, heightDp = 120)
@Preview(name = "Glass bar 412dp", widthDp = 412, heightDp = 120)
@Preview(name = "Glass bar 800dp", widthDp = 800, heightDp = 120)
@Composable
private fun LiquidGlassBottomBarPreview() {
    TGComposeTheme {
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomCenter) {
            LiquidGlassBottomBar(
                tabs = PreviewTabs,
                selectedRoute = "chats",
                onSelect = {},
                hazeState = remember { HazeState() },
            )
        }
    }
}
