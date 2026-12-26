package com.boardradar.app.ui.screens.hardware

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.domain.HardwareSupportType
import com.boardradar.app.ui.BoardRadarUiState
import com.boardradar.app.ui.components.GlassCard
import com.boardradar.app.ui.components.GlassChip
import com.boardradar.app.ui.components.HardwareBadge
import com.boardradar.app.ui.components.StatusPill
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.StatusDanger
import com.boardradar.app.ui.theme.StatusPartial
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

@Composable
fun FreeHardwareScreen(
    state: BoardRadarUiState,
    onOpenDetail: (String) -> Unit
) {
    var selectedType by remember { mutableStateOf<String?>(null) }

    val hwOpportunities = remember(state.opportunities, selectedType) {
        state.opportunities.filter {
            val t = HardwareSupportType.from(it.hardwareSupportType)
            t.isHardwareListing && (selectedType == null || it.hardwareSupportType == selectedType)
        }.sortedBy { HardwareSupportType.from(it.hardwareSupportType).priorityRank }
    }

    val typeFilters = listOf(
        null to "All",
        "DIRECT_FREE" to "Direct",
        "FREE_AFTER_SELECTION" to "Selection",
        "PURCHASE_REBATE" to "Rebate",
        "SELECTIVE_ASSISTANCE" to "Selective",
        "HARDWARE_PRIZE_ONLY" to "Prize"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Boards", style = MaterialTheme.typography.displayLarge, color = TextPrimary)
        Spacer(Modifier.height(14.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(typeFilters, key = { it.first ?: "all" }) { (code, label) ->
                GlassChip(
                    label = label,
                    selected = selectedType == code,
                    onClick = { selectedType = code },
                    accentColor = AccentMint
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (hwOpportunities.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No boards in this filter", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Select \"All\" to view every hardware programme.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(hwOpportunities, key = { it.id }) { opp ->
                    MinimalBoardCard(opp = opp, onClick = { onOpenDetail(opp.id) })
                }
            }
        }
    }
}

@Composable
private fun MinimalBoardCard(opp: OpportunityEntity, onClick: () -> Unit) {
    val hwType = HardwareSupportType.from(opp.hardwareSupportType)
    val days = DateTimeUtils.daysRemaining(opp.applicationDeadlineEpoch)
    val accent = when (hwType) {
        HardwareSupportType.DIRECT_FREE -> AccentMint
        HardwareSupportType.FREE_AFTER_SELECTION -> AccentCyan
        HardwareSupportType.PURCHASE_REBATE -> StatusPartial
        else -> null
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentTint = accent,
        onClick = onClick,
        contentPadding = 18.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = opp.boardManufacturer ?: opp.organiser,
                style = MaterialTheme.typography.labelLarge,
                color = AccentCyan,
                maxLines = 1
            )
            HardwareBadge(opp.hardwareSupportType)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = opp.boardName ?: opp.title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = opp.title,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    opp.boardCountDisclosed != null -> "${opp.boardCountDisclosed}+ kits"
                    opp.purchaseRequired == true -> "Purchase + rebate"
                    else -> opp.shippingConditions?.take(26) ?: "Tap for terms"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
            StatusPill(
                text = when {
                    days != null && days < 0 -> "Closed"
                    days != null -> "${days}d left"
                    else -> "TBA"
                },
                color = if (days != null && days in 0..7) StatusDanger else AccentCyan
            )
        }
    }
}
