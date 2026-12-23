package com.example.jarvis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * JARVIS / JAR — sci-fi HUD navigation.
 *
 * There is deliberately no bottom tab bar and no card grid. Navigation is:
 *  1. A slim vertical rail on the left edge (one glyph per page).
 *  2. A radial menu that expands out from a small round "core" button at the bottom edge of Home.
 *
 * The pages themselves are rendered through [JarPageHost]; this file owns the shell, the rail,
 * the radial menu and the core button so every page can just focus on its content.
 */

enum class JarPage(
    val label: String,
    val code: String,
    val icon: ImageVector,
    val blurb: String,
) {
    HOME("Home", "H-00", Icons.Outlined.Home, "Hologram and one-shot command line."),
    ABILITIES("Abilities", "A-01", Icons.Outlined.Bolt, "Everything Jar can do, with a phrase to try."),
    BUILDER("Builder", "B-02", Icons.Outlined.Build, "Build an app by voice, push, watch the APK."),
    NOTES("Notes", "N-03", Icons.Outlined.StickyNote2, "Voice notes, encrypted and local."),
    HISTORY("History", "H-04", Icons.Outlined.History, "Conversations and commands you ran."),
    DIAGNOSTICS("Diagnostics", "D-05", Icons.Outlined.MonitorHeart, "Logs, latency, unlock and ad-skip traces."),
    SETTINGS("Settings", "S-06", Icons.Outlined.Settings, "Voice, AI keys, hologram, lock, phone control."),
}

/** Pages that live in the radial menu (Home is the anchor, so it is not repeated there). */
private val RADIAL_PAGES: List<JarPage> = listOf(
    JarPage.ABILITIES,
    JarPage.BUILDER,
    JarPage.NOTES,
    JarPage.HISTORY,
    JarPage.DIAGNOSTICS,
    JarPage.SETTINGS,
)

@Composable
fun JarNavigation(
    theme: JarThemeColor,
    onThemeChange: (JarThemeColor) -> Unit,
    content: @Composable (JarPage) -> Unit,
) {
    val hud = LocalJarHud.current

    var page by remember { mutableStateOf(JarPage.HOME) }
    var menuOpen by remember { mutableStateOf(false) }

    val homeVisible = page == JarPage.HOME

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(hud.bg)
            .clipToBounds(),
    ) {
        HudBackdrop(hud)

        // The active page fills the shell. Home is rendered full-bleed; the rest leave room
        // for the left rail so the rail never sits on top of their content.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = if (homeVisible) 0.dp else RAIL_WIDTH + 8.dp),
        ) {
            content(page)
        }

        // Slim vertical rail (hidden on Home when the radial menu is closed, so Home stays one page).
        AnimatedVisibility(
            visible = !homeVisible || menuOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
        ) {
            HudSideRail(
                current = page,
                onSelect = {
                    page = it
                    menuOpen = false
                },
            )
        }

        // Radial menu anchored to the core button at the bottom edge.
        AnimatedVisibility(
            visible = menuOpen,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(120)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { menuOpen = false },
            )
        }

        if (homeVisible) {
            RadialCoreButton(
                open = menuOpen,
                current = page,
                onToggle = { menuOpen = !menuOpen },
                onSelect = {
                    page = it
                    menuOpen = false
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = CORE_BOTTOM_PADDING),
            )
        }

        // Persistent corner marking: a rotating HUD glyph, so every page keeps the same frame.
        HudCornerMark(
            hud = hud,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 10.dp, end = 14.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Shell chrome
// ---------------------------------------------------------------------------------------------

private val RAIL_WIDTH = 46.dp
private val CORE_BOTTOM_PADDING = 104.dp
private val RAIL_ITEM_HEIGHT = 52.dp

@Composable
private fun HudSideRail(
    current: JarPage,
    onSelect: (JarPage) -> Unit,
) {
    val hud = LocalJarHud.current
    Column(
        modifier = Modifier
            .width(RAIL_WIDTH)
            .fillMaxSize()
            .background(Color(0xFF04080C))
            .padding(top = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top notch: brand mark.
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .height(34.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "JAR",
                color = hud.accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.5.sp,
            )
        }
        // Neon hairline separating the rail from the page.
        Box(
            modifier = Modifier
                .fillMaxHeightSafe()
                .width(1.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            hud.accent.copy(alpha = 0.45f),
                            hud.accent.copy(alpha = 0.10f),
                            Color.Transparent,
                        ),
                    ),
                )
                .align(Alignment.End),
        )
        Spacer(Modifier.height(6.dp))
        JarPage.entries.forEach { p ->
            RailGlyph(
                page = p,
                selected = p == current,
                onClick = { onSelect(p) },
            )
        }
    }
}

@Composable
private fun Modifier.fillMaxHeightSafe(): Modifier = this.then(Modifier.fillMaxSize())

@Composable
private fun RailGlyph(
    page: JarPage,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val hud = LocalJarHud.current
    val tint = if (selected) hud.accent else hud.textDim
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(RAIL_ITEM_HEIGHT)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cut = 7.dp.toPx()
            val inset = 5.dp.toPx()
            val topRight = 0.dp.toPx()
            val bottomLeft = 34.dp.toPx()
            val w = size.width - inset
            val h = RAIL_ITEM_HEIGHT.toPx() - 10.dp.toPx()
            val path = Path().apply {
                moveTo(inset + cut, topRight)
                lineTo(inset + w, topRight)
                lineTo(inset + w, topRight + h - cut)
                lineTo(inset + w - cut, topRight + h)
                lineTo(inset, topRight + h)
                lineTo(inset, topRight + cut)
                close()
            }
            drawPath(path, color = Color(0xFF06121A))
            drawPath(
                path = path,
                color = if (selected) hud.accent.copy(alpha = 0.85f) else hud.stroke.copy(alpha = 0.45f),
                style = Stroke(width = if (selected) 1.2.dp.toPx() else 0.7.dp.toPx()),
            )
            if (selected) {
                // Glowing left tick for the active page.
                drawLine(
                    color = hud.accent,
                    start = Offset(1.dp.toPx(), 14.dp.toPx()),
                    end = Offset(1.dp.toPx(), h - 8.dp.toPx()),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = hud.accent.copy(alpha = 0.22f),
                    radius = 14.dp.toPx(),
                    center = Offset(size.width / 2f, size.height / 2f),
                )
            }
            drawLine(
                color = hud.accent.copy(alpha = if (selected) 0.9f else 0.18f),
                start = Offset(inset + 4.dp.toPx(), topRight + 4.dp.toPx()),
                end = Offset(inset + 15.dp.toPx(), topRight + 4.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
        }
        Icon(
            imageVector = page.icon,
            contentDescription = page.label,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * The small round "core" at the bottom edge of Home. A ring of radial buttons unfurls from it.
 */
@Composable
private fun RadialCoreButton(
    open: Boolean,
    current: JarPage,
    onToggle: () -> Unit,
    onSelect: (JarPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hud = LocalJarHud.current

    val transition = rememberInfiniteTransition(label = "core-pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spin",
    )

    // Radius of the radial ring, measured from the core button centre.
    val ringRadius = 146.dp
    val ringRadiusPx = with(LocalDensity.current) { ringRadius.toPx() }
    val openAnim = remember { Animatable(0f) }

    LaunchedEffect(open) {
        openAnim.animateTo(
            targetValue = if (open) 1f else 0f,
            animationSpec = tween(durationMillis = if (open) 260 else 170, easing = FastOutSlowInEasing),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Grounding bracket: a thin glowing line along the bottom edge.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height
            drawLine(
                color = hud.accent.copy(alpha = 0.20f + 0.12f * pulse),
                start = Offset(size.width / 2f - 74.dp.toPx(), midY),
                end = Offset(size.width / 2f - 34.dp.toPx(), midY),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = hud.accent.copy(alpha = 0.20f + 0.12f * pulse),
                start = Offset(size.width / 2f + 34.dp.toPx(), midY),
                end = Offset(size.width / 2f + 74.dp.toPx(), midY),
                strokeWidth = 1.dp.toPx(),
            )
        }

        // Radial ring of pages, each button flies out to the arc while it opens.
        RADIAL_PAGES.forEachIndexed { index, target ->
            val count = RADIAL_PAGES.size
            // Spread from left (180°) to right (0°), sweeping over the top.
            val t = if (count == 1) 0.5f else index / (count - 1f)
            val angleDeg = 180f - t * 180f
            val angle = angleDeg * PI / 180.0
            val x = (cos(angle) * ringRadiusPx * openAnim.value).toFloat()
            val y = -(sin(angle) * ringRadiusPx * openAnim.value).toFloat()
            val selected = target == current

            Box(
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt() - 8.dp.roundToPx()) }
                    .size(52.dp)
                    .alpha(openAnim.value.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelect(target) },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cut = 9.dp.toPx()
                    val s = size.width
                    val p = Path().apply {
                        moveTo(cut, 0f)
                        lineTo(s, 0f)
                        lineTo(s, s - cut)
                        lineTo(s - cut, s)
                        lineTo(0f, s)
                        lineTo(0f, cut)
                        close()
                    }
                    drawPath(p, color = if (selected) hud.accent.copy(alpha = 0.16f) else Color(0xFF06121A))
                    drawPath(
                        path = p,
                        color = if (selected) hud.accent else hud.accent.copy(alpha = 0.55f),
                        style = Stroke(width = 1.1.dp.toPx()),
                    )
                    drawLine(
                        color = hud.accent.copy(alpha = 0.8f),
                        start = Offset(10.dp.toPx(), 5.dp.toPx()),
                        end = Offset(s - 10.dp.toPx(), 5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = target.icon,
                        contentDescription = target.label,
                        tint = if (selected) hud.accent else hud.text,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = target.code,
                        color = if (selected) hud.accent else hud.textDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.sp,
                        letterSpacing = 0.5.sp,
                    )
                }
            }
        }

        // The core itself.
        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = hud.accent.copy(alpha = 0.16f + 0.10f * pulse),
                    radius = 20.dp.toPx(),
                )
                drawCircle(
                    color = hud.accent.copy(alpha = 0.20f),
                    radius = 15.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawArc(
                    color = hud.accent,
                    startAngle = spin,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(c.x - 15.dp.toPx(), c.y - 15.dp.toPx()),
                    size = Size(30.dp.toPx(), 30.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = hud.accentSecondary,
                    startAngle = spin + 180f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(c.x - 15.dp.toPx(), c.y - 15.dp.toPx()),
                    size = Size(30.dp.toPx(), 30.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = if (open) hud.accent else Color(0xFF0A1A22),
                    radius = 6.dp.toPx(),
                )
                drawCircle(
                    color = hud.accent,
                    radius = 6.dp.toPx(),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                // Diagonal notch ticks.
                drawLine(
                    color = hud.accent.copy(alpha = 0.7f),
                    start = Offset(c.x - 22.dp.toPx(), c.y + 10.dp.toPx()),
                    end = Offset(c.x - 18.dp.toPx(), c.y + 14.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = hud.accent.copy(alpha = 0.7f),
                    start = Offset(c.x + 22.dp.toPx(), c.y + 10.dp.toPx()),
                    end = Offset(c.x + 18.dp.toPx(), c.y + 14.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            Text(
                text = if (open) "×" else "◉",
                color = hud.accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = if (open) 16.sp else 11.sp,
            )
        }
    }
}

@Composable
private fun HudCornerMark(
    hud: JarHud,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "corner")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 90f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "spin",
    )
    Canvas(
        modifier = modifier
            .size(22.dp)
            .rotate(spin),
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        drawLine(hud.accent.copy(alpha = 0.7f), Offset(c.x - 8.dp.toPx(), c.y), Offset(c.x + 8.dp.toPx(), c.y), 1.dp.toPx())
        drawLine(hud.accent.copy(alpha = 0.7f), Offset(c.x, c.y - 8.dp.toPx()), Offset(c.x, c.y + 8.dp.toPx()), 1.dp.toPx())
        drawCircle(hud.accent.copy(alpha = 0.55f), radius = 7.dp.toPx(), center = c, style = Stroke(1.dp.toPx()))
        drawCircle(hud.accent, radius = 1.6.dp.toPx(), center = c)
    }
}

/**
 * Shared HUD background: near-black field, faint grid and slow moving scan-lines.
 * Pages draw their own content on top of it.
 */
@Composable
fun HudBackdrop(hud: JarHud) {
    val transition = rememberInfiniteTransition(label = "backdrop")
    val scan by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "scan",
    )
    val scan2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9100, easing = LinearEasing)),
        label = "scan2",
    )
    val flicker by transition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(110, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "flicker",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Base radial glow from the bottom (where the projection beam lands).
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    hud.bg,
                    Color(0xFF020507),
                    hud.bg,
                ),
            ),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    hud.accent.copy(alpha = 0.07f * flicker),
                    Color.Transparent,
                ),
                center = Offset(size.width / 2f, size.height * 0.86f),
                radius = size.width * 0.85f,
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width / 2f, size.height * 0.86f),
        )

        // Faint grid.
        val step = 26.dp.toPx()
        val gridColor = hud.accent.copy(alpha = 0.045f)
        var x = 0f
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 0.6f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 0.6f)
            y += step
        }

        // Two moving scan-lines with soft trailing bands.
        val lineY = size.height * scan
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    hud.accent.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
                startY = lineY - 120.dp.toPx(),
                endY = lineY + 12.dp.toPx(),
            ),
            topLeft = Offset(0f, lineY - 120.dp.toPx()),
            size = Size(size.width, 132.dp.toPx()),
        )
        drawLine(
            color = hud.accent.copy(alpha = 0.16f * flicker),
            start = Offset(0f, lineY),
            end = Offset(size.width, lineY),
            strokeWidth = 1.2f,
        )

        val lineY2 = size.height * scan2
        drawLine(
            color = hud.accentSecondary.copy(alpha = 0.09f * flicker),
            start = Offset(0f, lineY2),
            end = Offset(size.width, lineY2),
            strokeWidth = 1f,
        )

        // Fine horizontal interlace (cheap, but sells the hologram).
        val interlace = 3.dp.toPx()
        var iy = 0f
        while (iy < size.height) {
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = Offset(0f, iy),
                end = Offset(size.width, iy),
                strokeWidth = 0.7f,
            )
            iy += interlace
        }

        // Corner brackets.
        val b = 26.dp.toPx()
        val bColor = hud.accent.copy(alpha = 0.35f)
        drawLine(bColor, Offset(0f, 0f), Offset(b, 0f), 1.2f)
        drawLine(bColor, Offset(0f, 0f), Offset(0f, b), 1.2f)
        drawLine(bColor, Offset(size.width, 0f), Offset(size.width - b, 0f), 1.2f)
        drawLine(bColor, Offset(size.width, 0f), Offset(size.width, b), 1.2f)
    }
}

// ---------------------------------------------------------------------------------------------
// Small shared helpers used by pages (kept here so JarNavigation stays self-contained)
// ---------------------------------------------------------------------------------------------

/**
 * Angular cut-corner panel used by every page of the HUD. Draws the fill and the neon hairline.
 */
@Composable
fun HudPanel(
    hud: JarHud,
    modifier: Modifier = Modifier,
    cut: Dp = 12.dp,
    glow: Float = 0f,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val c = cut.toPx()
            val w = size.width
            val h = size.height
            val p = Path().apply {
                moveTo(c, 0f)
                lineTo(w, 0f)
                lineTo(w, h - c)
                lineTo(w - c, h)
                lineTo(0f, h)
                lineTo(0f, c)
                close()
            }
            drawPath(p, color = Color(0xFF050B10).copy(alpha = 0.92f))
            drawPath(
                path = p,
                color = hud.accent.copy(alpha = 0.42f + 0.3f * glow),
                style = Stroke(width = 1.1.dp.toPx()),
            )
            // Corner glint.
            drawLine(
                color = hud.accent.copy(alpha = 0.85f),
                start = Offset(0f, c),
                end = Offset(c, 0f),
                strokeWidth = 1.4.dp.toPx(),
            )
            drawLine(
                color = hud.accentSecondary.copy(alpha = 0.7f),
                start = Offset(w, h - c),
                end = Offset(w - c, h),
                strokeWidth = 1.4.dp.toPx(),
            )
        }
        content()
    }
}

/** Monospace label in the HUD's uppercase voice. */
@Composable
fun HudLabel(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Int = 10,
    weight: FontWeight = FontWeight.Medium,
) {
    Text(
        text = text.uppercase(),
        color = color,
        fontFamily = FontFamily.Monospace,
        fontWeight = weight,
        fontSize = size.sp,
        letterSpacing = (size * 0.14f).sp,
        modifier = modifier,
    )
}

/** Thin horizontal rule with a bright leading segment. */
@Composable
fun HudRule(hud: JarHud, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(2.dp)) {
        drawLine(hud.stroke, Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 1f)
        drawLine(hud.accent.copy(alpha = 0.85f), Offset(0f, 1.dp.toPx()), Offset(34.dp.toPx(), 1.dp.toPx()), 1.5f)
    }
}

/** Section heading used on secondary pages. */
@Composable
fun HudPageHeader(
    page: JarPage,
    hud: JarHud,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 10.dp, end = 40.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = page.label.uppercase(),
                color = hud.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = page.code,
                color = hud.accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = page.blurb,
            color = hud.textDim,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            lineHeight = 13.sp,
        )
        Spacer(Modifier.height(8.dp))
        HudRule(hud)
    }
}

/** Standard margins for secondary pages inside the rail-offset content area. */
@Composable
fun Modifier.jarPagePadding(): Modifier =
    this.statusBarsPadding().padding(start = 12.dp, end = 12.dp)

/**
 * Renders page content into the shell. Pages can be mounted here so [JarNavigation] remains the
 * single owner of which page is visible and of the shared backdrop.
 */
@Composable
fun JarPageHost(
    page: JarPage,
    render: @Composable (JarPage) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        render(page)
    }
}

/**
 * Deterministic host-side page switcher used when a screen only wants the shell.
 * Exposed for pages that need to jump to another page (for example Diagnostics -> Settings).
 */
@Composable
fun JarPageJump(
    to: JarPage,
    onJump: (JarPage) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clickable(interactionSource = interaction, indication = null) { onJump(to) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        val hud = LocalJarHud.current
        Text(
            text = "→ ${to.label}",
            color = hud.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
    }
}

/** Error-safe page counter used by developer overlays; keeps recomposition stable across pages. */
@Composable
fun rememberPageCounter(initial: JarPage): Pair<JarPage, (JarPage) -> Unit> {
    var page by remember { mutableStateOf(initial) }
    var count by remember { mutableIntStateOf(0) }
    LaunchedEffect(page) { count += 1 }
    return page to { page = it }
}
