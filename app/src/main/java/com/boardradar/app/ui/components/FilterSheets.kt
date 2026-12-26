package com.boardradar.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.boardradar.app.domain.ALL_HARDWARE_CATEGORIES
import com.boardradar.app.domain.DiscoverFilterState
import com.boardradar.app.domain.SortOption
import com.boardradar.app.ui.theme.AccentBlue
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.CharcoalElevated
import com.boardradar.app.ui.theme.TextOnAccent
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverFilterSheet(
    filter: DiscoverFilterState,
    onChange: (DiscoverFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CharcoalElevated,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Filters & Sorting", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                TextButton(onClick = { onChange(DiscoverFilterState(query = filter.query)) }) {
                    Text("Reset all", color = AccentCyan)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Sort by", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SortOption.entries.forEach { option ->
                    GlassChip(
                        label = option.label,
                        selected = filter.sortOption == option,
                        onClick = { onChange(filter.copy(sortOption = option)) },
                        accentColor = AccentCyan
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Hardware Categories", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ALL_HARDWARE_CATEGORIES.forEach { cat ->
                    val sel = cat in filter.categories
                    GlassChip(
                        label = cat,
                        selected = sel,
                        onClick = {
                            val next = filter.categories.toMutableSet()
                            if (!next.add(cat)) next.remove(cat)
                            onChange(filter.copy(categories = next))
                        },
                        accentColor = AccentBlue
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Eligibility & Format", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassChip("India Eligible", filter.indiaEligibleOnly, { onChange(filter.copy(indiaEligibleOnly = !filter.indiaEligibleOnly)) }, accentColor = AccentMint)
                GlassChip("Undergrad / Student", filter.undergradEligibleOnly, { onChange(filter.copy(undergradEligibleOnly = !filter.undergradEligibleOnly)) })
                GlassChip("Individual", filter.individualOnly, { onChange(filter.copy(individualOnly = !filter.individualOnly)) })
                GlassChip("Team Allowed", filter.teamAllowedOnly, { onChange(filter.copy(teamAllowedOnly = !filter.teamAllowedOnly)) })
                GlassChip("Free Entry", filter.freeEntryOnly, { onChange(filter.copy(freeEntryOnly = !filter.freeEntryOnly)) })
                GlassChip("Cash Prize", filter.cashPrizeOnly, { onChange(filter.copy(cashPrizeOnly = !filter.cashPrizeOnly)) })
                listOf("ONLINE", "OFFLINE", "HYBRID").forEach { fmt ->
                    GlassChip(
                        label = fmt.lowercase().replaceFirstChar(Char::uppercase),
                        selected = filter.eventFormat == fmt,
                        onClick = { onChange(filter.copy(eventFormat = if (filter.eventFormat == fmt) null else fmt)) }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Hardware Support", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassChip("Free Hardware", filter.freeHardwareOnly, { onChange(filter.copy(freeHardwareOnly = !filter.freeHardwareOnly)) }, accentColor = AccentMint)
                GlassChip("Purchase Rebate", filter.purchaseRebateOnly, { onChange(filter.copy(purchaseRebateOnly = !filter.purchaseRebateOnly)) })
                GlassChip("Prize Only", filter.prizeOnly, { onChange(filter.copy(prizeOnly = !filter.prizeOnly)) })
                GlassChip("Intl. Shipping", filter.internationalShippingOnly, { onChange(filter.copy(internationalShippingOnly = !filter.internationalShippingOnly)) })
            }

            Spacer(Modifier.height(14.dp))
            Text("Deadline & Verification", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(7, 14, 30, 90).forEach { days ->
                    GlassChip(
                        label = "Next ${days}d",
                        selected = filter.maxDaysUntilDeadline == days,
                        onClick = { onChange(filter.copy(maxDaysUntilDeadline = if (filter.maxDaysUntilDeadline == days) null else days)) }
                    )
                }
                GlassChip("Show Needs Review", filter.includeNeedsReview, { onChange(filter.copy(includeNeedsReview = !filter.includeNeedsReview)) })
                GlassChip("Show Expired", filter.includeExpired, { onChange(filter.copy(includeExpired = !filter.includeExpired)) })
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = TextOnAccent)
            ) {
                Text("Apply Filters", fontWeight = FontWeight.Bold)
            }
        }
    }
}
