package com.boardradar.app.ui.screens.discover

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.boardradar.app.domain.DiscoverFilterState
import com.boardradar.app.domain.SortOption
import com.boardradar.app.ui.BoardRadarUiState
import com.boardradar.app.ui.components.DiscoverFilterSheet
import com.boardradar.app.ui.components.GlassCard
import com.boardradar.app.ui.components.GlassChip
import com.boardradar.app.ui.components.OpportunityCard
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.GlassBorderTop
import com.boardradar.app.ui.theme.GlassFillHigh
import com.boardradar.app.ui.theme.GlassFillLow
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

@Composable
fun DiscoverScreen(
    state: BoardRadarUiState,
    onFilterChange: (DiscoverFilterState) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onFeedback: (String, String) -> Unit
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var chronologicalMode by remember { mutableStateOf(false) }

    val displayed = remember(state.filteredOpportunities, chronologicalMode) {
        if (chronologicalMode) {
            state.filteredOpportunities.sortedByDescending { it.opportunity.firstDiscovered }
        } else {
            state.filteredOpportunities
        }
    }

    if (showFilterSheet) {
        DiscoverFilterSheet(
            filter = state.filter,
            onChange = onFilterChange,
            onDismiss = { showFilterSheet = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Discover", style = MaterialTheme.typography.displayLarge, color = TextPrimary)
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (state.filter.activeCount > 0) AccentCyan.copy(alpha = 0.25f) else GlassFillHigh.copy(alpha = 0.14f))
                    .border(0.85.dp, if (state.filter.activeCount > 0) AccentCyan else GlassBorderTop.copy(alpha = 0.6f), CircleShape)
                    .clickable { showFilterSheet = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Tune, contentDescription = "Filters", tint = if (state.filter.activeCount > 0) AccentCyan else TextPrimary, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = state.filter.query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search boards, MCUs, contests…", color = TextTertiary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = AccentCyan) },
            trailingIcon = {
                if (state.filter.query.isNotEmpty()) {
                    Icon(
                        Icons.Outlined.Clear,
                        contentDescription = "Clear",
                        tint = TextSecondary,
                        modifier = Modifier.clickable { onQueryChange("") }
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassFillHigh.copy(alpha = 0.12f),
                unfocusedContainerColor = GlassFillLow,
                focusedBorderColor = AccentCyan.copy(alpha = 0.7f),
                unfocusedBorderColor = GlassBorderTop.copy(alpha = 0.35f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(14.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                GlassChip(
                    label = "For You",
                    selected = !chronologicalMode && state.filter.sortOption == SortOption.BEST_MATCH,
                    onClick = {
                        chronologicalMode = false
                        onFilterChange(state.filter.copy(sortOption = SortOption.BEST_MATCH))
                    }
                )
            }
            item {
                GlassChip(
                    label = "Latest",
                    selected = chronologicalMode,
                    onClick = { chronologicalMode = !chronologicalMode }
                )
            }
            item {
                GlassChip(
                    label = "India",
                    selected = state.filter.indiaEligibleOnly,
                    onClick = { onFilterChange(state.filter.copy(indiaEligibleOnly = !state.filter.indiaEligibleOnly)) },
                    accentColor = AccentMint
                )
            }
            item {
                GlassChip(
                    label = "Free HW",
                    selected = state.filter.freeHardwareOnly,
                    onClick = { onFilterChange(state.filter.copy(freeHardwareOnly = !state.filter.freeHardwareOnly)) },
                    accentColor = AccentMint
                )
            }
            item {
                GlassChip(
                    label = "Soon",
                    selected = state.filter.sortOption == SortOption.DEADLINE_SOONEST,
                    onClick = {
                        chronologicalMode = false
                        onFilterChange(state.filter.copy(sortOption = SortOption.DEADLINE_SOONEST))
                    }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (displayed.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No matches", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Clear filters or try another keyword.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(displayed, key = { it.opportunity.id }) { scored ->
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
}
