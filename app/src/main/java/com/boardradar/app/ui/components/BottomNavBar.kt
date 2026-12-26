package com.boardradar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.GlassBorderSheen
import com.boardradar.app.ui.theme.GlassBorderTop
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextTertiary

enum class TopTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Outlined.Home, Icons.Rounded.Home),
    DISCOVER("discover", "Discover", Icons.Outlined.Explore, Icons.Rounded.Explore),
    HARDWARE("hardware", "Boards", Icons.Outlined.Memory, Icons.Rounded.Memory),
    TRACKER("tracker", "Tracker", Icons.Outlined.BookmarkBorder, Icons.Rounded.Bookmark),
    CALENDAR("calendar", "Calendar", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth)
}

/**
 * Floating iOS-style Liquid Glass capsule tab bar with specular rim & illuminated active lens.
 */
@Composable
fun LiquidGlassBottomBar(
    currentRoute: String?,
    onSelect: (TopTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        val capsule = RoundedCornerShape(36.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(18.dp, capsule, ambientColor = Color.Black, spotColor = Color(0x66000000))
                .clip(capsule)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xD61A2236),
                            Color(0xE00C111E)
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    val r = 36.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(
                                GlassBorderTop,
                                AccentCyan.copy(alpha = 0.26f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.28f)
                            )
                        ),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, GlassBorderSheen.copy(alpha = 0.65f), Color.Transparent),
                            startX = 48f,
                            endX = size.width - 48f
                        ),
                        start = Offset(48f, 1.dp.toPx()),
                        end = Offset(size.width - 48f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val lens = RoundedCornerShape(28.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(lens)
                        .then(
                            if (selected) Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x36FFFFFF), Color(0x18FFFFFF))
                                    )
                                )
                                .border(0.75.dp, Color(0x52FFFFFF), lens)
                            else Modifier
                        )
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) TextPrimary else TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) TextPrimary else TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
