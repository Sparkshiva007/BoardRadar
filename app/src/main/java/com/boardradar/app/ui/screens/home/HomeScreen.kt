package com.boardradar.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.domain.DiscoverFilterState
import com.boardradar.app.ui.BoardRadarUiState
import com.boardradar.app.ui.components.GlassCard
import com.boardradar.app.ui.components.GlassStatCard
import com.boardradar.app.ui.components.OpportunityCard
import com.boardradar.app.ui.components.SectionHeader
import com.boardradar.app.ui.components.StatusPill
import com.boardradar.app.ui.theme.AccentBlue
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.AccentViolet
import com.boardradar.app.ui.theme.GlassBorderTop
import com.boardradar.app.ui.theme.GlassFillHigh
import com.boardradar.app.ui.theme.StatusDanger
import com.boardradar.app.ui.theme.StatusWinner
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

@Composable
fun HomeScreen(
    state: BoardRadarUiState,
    onOpenDetail: (String) -> Unit,
    onOpenDiscover: (DiscoverFilterState?) -> Unit,
    onOpenFreeHardware: () -> Unit,
    onOpenTracker: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onFeedback: (String, String) -> Unit,
    onSync: () -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val recommended = remember(state.scoredOpportunities) {
        state.scoredOpportunities.filter { !it.isBlocked && it.opportunity.verificationStatus != "EXPIRED" }.take(6)
    }
    val closingSoon = remember(state.opportunities) {
        state.opportunities.filter {
            val d = DateTimeUtils.daysRemaining(it.applicationDeadlineEpoch, now)
            it.verificationStatus != "EXPIRED" && d != null && d in 0..30
        }.sortedBy { it.applicationDeadlineEpoch }.take(5)
    }
    val resultMatches = remember(state.allAnnouncements) {
        state.allAnnouncements.filter { it.matchStatus != "NONE" && !it.userVerifiedMatch }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimal editorial header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = DateTimeUtils.formatTodayHeader(now).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "BoardRadar",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCircleButton(Icons.Outlined.Search, "Search") { onOpenDiscover(null) }
                    GlassCircleButton(Icons.Outlined.Settings, "Settings", onOpenSettings)
                }
            }
        }

        // Only shown when there is an actual official result match
        if (resultMatches.isNotEmpty()) {
            item(key = "result_alert") {
                val top = resultMatches.first()
                GlassCard(accentTint = StatusWinner, onClick = { onOpenDetail(top.opportunityId) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = StatusWinner, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (top.matchStatus == "CONFIRMED_WIN") "Winner match found" else "Result needs review",
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusWinner
                            )
                            Text(top.title, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Calm 2×2 luminous glass stats
        item(key = "stats") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassStatCard("Open", state.openCount.toString(), Icons.Outlined.Explore, AccentBlue, Modifier.weight(1f)) {
                        onOpenDiscover(DiscoverFilterState())
                    }
                    GlassStatCard("Free Boards", state.freeHardwareCount.toString(), Icons.Outlined.Memory, AccentMint, Modifier.weight(1f), onClick = onOpenFreeHardware)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassStatCard("Closing Soon", state.approachingCount.toString(), Icons.Outlined.Schedule, StatusDanger, Modifier.weight(1f), onClick = onOpenCalendar)
                    GlassStatCard("Tracked", state.savedCount.toString(), Icons.Outlined.BookmarkBorder, AccentViolet, Modifier.weight(1f), onClick = onOpenTracker)
                }
            }
        }

        // Horizontal closing-soon strip (ultra clean)
        if (closingSoon.isNotEmpty()) {
            item(key = "closing_header") {
                SectionHeader("Closing soon", actionLabel = "Calendar", onAction = onOpenCalendar)
            }
            item(key = "closing_strip") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(closingSoon, key = { "cs_${it.id}" }) { opp ->
                        GlassCard(
                            modifier = Modifier.width(220.dp),
                            accentTint = StatusDanger.copy(alpha = 0.7f),
                            onClick = { onOpenDetail(opp.id) },
                            contentPadding = 16.dp
                        ) {
                            StatusPill(DateTimeUtils.countdownLabel(opp.applicationDeadlineEpoch, now), StatusDanger)
                            Spacer(Modifier.height(12.dp))
                            Text(opp.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2)
                            Spacer(Modifier.height(6.dp))
                            Text(opp.organiser, style = MaterialTheme.typography.bodySmall, color = TextTertiary, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Minimal recommended feed
        if (recommended.isNotEmpty()) {
            item(key = "for_you_header") {
                SectionHeader("For you", actionLabel = "See all", onAction = { onOpenDiscover(null) })
            }
            items(recommended, key = { "rec_${it.opportunity.id}" }) { scored ->
                OpportunityCard(
                    opportunity = scored.opportunity,
                    tracker = state.trackerMap[scored.opportunity.id],
                    onClick = { onOpenDetail(scored.opportunity.id) },
                    onBookmarkToggle = { onToggleBookmark(scored.opportunity.id) }
                )
            }
        }
    }
}

@Composable
private fun GlassCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(GlassFillHigh.copy(alpha = 0.14f))
            .border(0.85.dp, GlassBorderTop.copy(alpha = 0.65f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = TextPrimary, modifier = Modifier.size(20.dp))
    }
}
