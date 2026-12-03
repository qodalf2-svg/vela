package com.metrolist.shared.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class VelamareNavTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector = icon,
)

@Immutable
data class VelamareGlassyNavColors(
    val pillTop: Color,
    val pillBottom: Color,
    val border: Color,
    val topHighlight: Color,
    val waveGlow: Color,
    val waveStroke: Color,
    val waveCore: Color,
    val domeFillTop: Color,
    val domeFillMid: Color,
    val domeFillBottom: Color,
    val activeDot: Color,
    val activeContent: Color,
    val inactiveContent: Color,
    val glowStrength: Float = 1f,
)

object VelamareGlassyNavDefaults {
    fun obsidian() = VelamareGlassyNavColors(
        pillTop = Color(0xCC1E232F),
        pillBottom = Color(0xE610131A),
        border = Color(0x24FFFFFF),
        topHighlight = Color(0x29FFFFFF),
        waveGlow = Color(0xFFE8554E),
        waveStroke = Color(0xFFF26B64),
        waveCore = Color(0xFFFFB8B3),
        domeFillTop = Color(0x45F26B64),
        domeFillMid = Color(0x14FFFFFF),
        domeFillBottom = Color(0x05E8554E),
        activeDot = Color(0xFFFF8E88),
        activeContent = Color(0xFFFFFFFF),
        inactiveContent = Color(0xFF8A92A3),
        glowStrength = 1.0f,
    )

    fun mellowFolk() = VelamareGlassyNavColors(
        pillTop = Color(0xD6FFFFFC),
        pillBottom = Color(0xE0F0EDE6),
        border = Color(0x241D251E),
        topHighlight = Color(0xE0FFFFFF),
        waveGlow = Color(0xFF4C604D),
        waveStroke = Color(0xFF4C604D),
        waveCore = Color(0xFF6A836B),
        domeFillTop = Color(0x294C604D),
        domeFillMid = Color(0x124C604D),
        domeFillBottom = Color(0x034C604D),
        activeDot = Color(0xFF4C604D),
        activeContent = Color(0xFF1D251E),
        inactiveContent = Color(0xFF6E7A70),
        glowStrength = 0.45f,
    )

    fun romance() = VelamareGlassyNavColors(
        pillTop = Color(0xDBFCF5F7),
        pillBottom = Color(0xE6F4E2E7),
        border = Color(0x384C604D),
        topHighlight = Color(0xD9FFFFFF),
        waveGlow = Color(0xFF4C604D),
        waveStroke = Color(0xFF4C604D),
        waveCore = Color(0xFF69826A),
        domeFillTop = Color(0x2B4C604D),
        domeFillMid = Color(0x124C604D),
        domeFillBottom = Color(0x05FAF1F3),
        activeDot = Color(0xFF4C604D),
        activeContent = Color(0xFF1E1716),
        inactiveContent = Color(0xFF755E61),
        glowStrength = 0.48f,
    )

    fun rnb() = VelamareGlassyNavColors(
        pillTop = Color(0xB3222220),
        pillBottom = Color(0xD10E0E0D),
        border = Color(0x33FFFFFF),
        topHighlight = Color(0x33FFFFFF),
        waveGlow = Color(0xFFFFFFFF),
        waveStroke = Color(0xFFFFFFFF),
        waveCore = Color(0xFFFFFFFF),
        domeFillTop = Color(0x42FFFFFF),
        domeFillMid = Color(0x17FFFFFF),
        domeFillBottom = Color(0x05FFFFFF),
        activeDot = Color(0xFFFFFFFF),
        activeContent = Color(0xFFFFFFFF),
        inactiveContent = Color(0x94FFFFFF),
        glowStrength = 0.92f,
    )
}

/**
 * Velamare Glassy Wave Floating Navigation Bar.
 *
 * Floating frosted-glass capsule pill featuring a continuous luminous bottom ridge
 * that rises smoothly into a translucent bell-curve dome over the active tab,
 * paired with a subtle active indicator dot and springy icon lift.
 */
@Composable
fun VelamareGlassyNavBar(
    tabs: List<VelamareNavTab>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    colors: VelamareGlassyNavColors = VelamareGlassyNavDefaults.obsidian(),
) {
    if (tabs.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    val animatedIndex by animateFloatAsState(
        targetValue = clampedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = 380f,
        ),
        label = "VelamareWaveTabIndex",
    )

    val pillShape = RoundedCornerShape(percent = 50)
    val horizontalPad = 10.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(60.dp)
            .shadow(
                elevation = 14.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(pillShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.pillTop, colors.pillBottom),
                ),
            )
            .border(
                width = 1.dp,
                color = colors.border,
                shape = pillShape,
            ),
    ) {
        // Glassy bell-curve wave ridge + translucent dome fill
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padPx = horizontalPad.toPx()
            val usableW = (w - padPx * 2f).coerceAtLeast(1f)
            val slotW = usableW / tabs.size.toFloat()
            val cx = padPx + slotW * (animatedIndex + 0.5f)

            val baseY = h - 1.5.dp.toPx()
            val peakY = 3.2.dp.toPx()
            val halfW = (slotW * 0.58f).coerceIn(38.dp.toPx(), 54.dp.toPx())
            val c1 = halfW * 0.49f
            val c2 = halfW * 0.46f
            val leftX = cx - halfW
            val rightX = cx + halfW

            val ridgePath = Path().apply {
                moveTo(-8.dp.toPx(), baseY)
                lineTo(leftX, baseY)
                cubicTo(
                    leftX + c1, baseY,
                    cx - c2, peakY,
                    cx, peakY,
                )
                cubicTo(
                    cx + c2, peakY,
                    rightX - c1, baseY,
                    rightX, baseY,
                )
                lineTo(w + 8.dp.toPx(), baseY)
            }

            val fillPath = Path().apply {
                addPath(ridgePath)
                lineTo(w + 8.dp.toPx(), h)
                lineTo(-8.dp.toPx(), h)
                close()
            }

            // Soft frosted glass dome gradient inside the wave
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to colors.domeFillTop,
                        0.58f to colors.domeFillMid,
                        1.0f to colors.domeFillBottom,
                    ),
                    startY = peakY,
                    endY = h,
                ),
            )

            // Multi-layered soft luminous bloom (hardware-safe across all Android API levels)
            val g = colors.glowStrength.coerceIn(0f, 1.2f)
            if (g > 0f) {
                drawPath(
                    path = ridgePath,
                    color = colors.waveGlow.copy(alpha = 0.14f * g),
                    style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = ridgePath,
                    color = colors.waveGlow.copy(alpha = 0.28f * g),
                    style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // Crisp luminous ridge line + specular core
            drawPath(
                path = ridgePath,
                color = colors.waveStroke.copy(alpha = 0.85f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = ridgePath,
                color = colors.waveCore.copy(alpha = 0.96f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Subtle inner top glass highlight
            drawLine(
                color = colors.topHighlight,
                start = androidx.compose.ui.geometry.Offset(h * 0.45f, 1.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(w - h * 0.45f, 1.dp.toPx()),
                strokeWidth = 0.8.dp.toPx(),
            )
        }

        // Foreground tab buttons
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == clampedIndex
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.activeContent else colors.inactiveContent,
                    animationSpec = tween(220),
                    label = "VelamareTabColor",
                )
                val iconOffsetY by animateDpAsState(
                    targetValue = if (isSelected) (-1).dp else 0.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "VelamareTabLift",
                )
                val dotAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = tween(220),
                    label = "VelamareTabDot",
                )

                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(index) },
                        )
                        .padding(top = 3.dp, bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isSelected) tab.activeIcon else tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier
                            .size(18.dp)
                            .offset(y = iconOffsetY),
                    )
                    Spacer(modifier = Modifier.height(2.5.dp))
                    Box(
                        modifier = Modifier
                            .size(3.5.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(colors.activeDot),
                    )
                    Spacer(modifier = Modifier.height(1.5.dp))
                    Text(
                        text = tab.label,
                        color = contentColor,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
