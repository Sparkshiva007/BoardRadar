package com.boardradar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.GlassBorderBottom
import com.boardradar.app.ui.theme.GlassBorderSheen
import com.boardradar.app.ui.theme.GlassBorderSubtle
import com.boardradar.app.ui.theme.GlassBorderTop
import com.boardradar.app.ui.theme.GlassFillHigh
import com.boardradar.app.ui.theme.GlassFillLow
import com.boardradar.app.ui.theme.GlassFillMid
import com.boardradar.app.ui.theme.GlowBlue
import com.boardradar.app.ui.theme.GlowCyan
import com.boardradar.app.ui.theme.GlowViolet
import com.boardradar.app.ui.theme.ObsidianBg
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

/**
 * Rich, static ambient color field behind Liquid Glass panels so refraction & specular edges
 * visibly catch light — zero continuous animation, 60 FPS on low-end Android devices.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(ObsidianBg)
            .drawBehind {
                val w = size.width
                val h = size.height
                // Top-left sapphire orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlowBlue, Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.10f),
                        radius = w * 0.78f
                    ),
                    center = Offset(w * 0.12f, h * 0.10f),
                    radius = w * 0.78f
                )
                // Mid-right cyan refraction orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlowCyan, Color.Transparent),
                        center = Offset(w * 0.94f, h * 0.36f),
                        radius = w * 0.68f
                    ),
                    center = Offset(w * 0.94f, h * 0.36f),
                    radius = w * 0.68f
                )
                // Bottom-left violet depth orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlowViolet, Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.84f),
                        radius = w * 0.82f
                    ),
                    center = Offset(w * 0.18f, h * 0.84f),
                    radius = w * 0.82f
                )
            },
        content = content
    )
}

/**
 * Authentic iOS-inspired Liquid Glass surface:
 *  - Luminous translucent frosted fill with vertical light falloff
 *  - Diagonal specular glass rim stroke (bright top-left, cool cyan top-right, crisp bottom reflection)
 *  - Subtle top-edge inner glass highlight streak
 * Zero per-item blur overhead -> silky smooth 60 FPS scrolling even with large lists.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentTint: Color? = null,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fillBrush = remember(elevated, accentTint) {
        val top = when {
            accentTint != null -> accentTint.copy(alpha = 0.18f)
            elevated -> Color(0x2BFFFFFF)
            else -> Color(0x1EFFFFFF)
        }
        val mid = if (elevated) Color(0x16FFFFFF) else Color(0x0EFFFFFF)
        val bottom = if (accentTint != null) accentTint.copy(alpha = 0.08f) else Color(0x12FFFFFF)
        Brush.verticalGradient(listOf(top, mid, bottom))
    }
    val rimColors = remember(accentTint) {
        if (accentTint != null) {
            listOf(
                Color.White.copy(alpha = 0.45f),
                accentTint.copy(alpha = 0.55f),
                Color.White.copy(alpha = 0.08f),
                accentTint.copy(alpha = 0.25f)
            )
        } else {
            listOf(
                GlassBorderTop,
                AccentCyan.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.20f)
            )
        }
    }

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Column(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .drawWithContent {
                drawContent()
                val r = cornerRadius.toPx()
                // Crisp outer glass refraction rim
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = rimColors,
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Inner top specular highlight streak (the iOS Liquid Glass glint)
                val inset = r * 0.65f
                if (size.width > inset * 2.2f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, GlassBorderSheen.copy(alpha = 0.52f), Color.Transparent),
                            startX = inset,
                            endX = size.width - inset
                        ),
                        start = Offset(inset, 1.dp.toPx()),
                        end = Offset(size.width - inset, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Ultra-clean minimal stat tile: bold metric + quiet label. Zero clutter.
 */
@Composable
fun GlassStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        elevated = false,
        contentPadding = 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Sleek Liquid Glass capsule pill.
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color = AccentCyan
) {
    val shape = remember { RoundedCornerShape(100.dp) }
    val bgBrush = if (selected) {
        Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.34f), accentColor.copy(alpha = 0.16f)))
    } else {
        Brush.verticalGradient(listOf(GlassFillHigh.copy(alpha = 0.12f), GlassFillLow))
    }
    val borderColor = if (selected) accentColor.copy(alpha = 0.72f) else GlassBorderSubtle

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(0.85.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) TextPrimary else TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = AccentCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
