package com.boardradar.app.ui.screens.tracker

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.domain.LifecycleStage
import com.boardradar.app.ui.BoardRadarUiState
import com.boardradar.app.ui.components.GlassCard
import com.boardradar.app.ui.components.GlassChip
import com.boardradar.app.ui.components.StatusPill
import com.boardradar.app.ui.theme.AccentBlue
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.AccentViolet
import com.boardradar.app.ui.theme.GlassFillHigh
import com.boardradar.app.ui.theme.StatusWinner
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

@Composable
fun TrackerScreen(
    state: BoardRadarUiState,
    onOpenDetail: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ACTIVE") }

    val oppById = remember(state.opportunities) { state.opportunities.associateBy { it.id } }
    val tasksByOpp = remember(state.allTasks) { state.allTasks.groupBy { it.opportunityId } }

    val trackedItems = remember(state.trackerMap, oppById, selectedFilter) {
        state.trackerMap.values.filter { rec ->
            val st = LifecycleStage.from(rec.status)
            when (selectedFilter) {
                "ACTIVE" -> rec.isBookmarked || (st != LifecycleStage.DISCOVERED && st != LifecycleStage.IGNORED && st != LifecycleStage.COMPLETED)
                "APPLIED" -> st.isAppliedOrLater && st != LifecycleStage.COMPLETED && st != LifecycleStage.NOT_SELECTED
                "SAVED" -> rec.isBookmarked || st == LifecycleStage.INTERESTED || st == LifecycleStage.PLANNING_TO_APPLY
                "WON_DONE" -> st == LifecycleStage.WON || st == LifecycleStage.COMPLETED || st == LifecycleStage.NOT_SELECTED
                else -> true
            }
        }.mapNotNull { rec -> oppById[rec.opportunityId]?.let { it to rec } }
            .sortedByDescending { it.second.statusUpdatedAtEpoch }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Tracker", style = MaterialTheme.typography.displayLarge, color = TextPrimary)
        Spacer(Modifier.height(14.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val filters = listOf(
                "ACTIVE" to "Active",
                "APPLIED" to "Applied",
                "SAVED" to "Saved",
                "WON_DONE" to "Done"
            )
            items(filters, key = { it.first }) { (code, label) ->
                GlassChip(
                    label = label,
                    selected = selectedFilter == code,
                    onClick = { selectedFilter = code },
                    accentColor = AccentViolet
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (trackedItems.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Nothing tracked yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Save a competition or tap Apply to track milestones and tasks.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(trackedItems, key = { it.first.id }) { (opp, rec) ->
                    val stage = LifecycleStage.from(rec.status)
                    val oppTasks = tasksByOpp[opp.id].orEmpty()
                    val doneCount = oppTasks.count { it.state == "COMPLETED" }
                    val accent = when (stage) {
                        LifecycleStage.WON -> StatusWinner
                        LifecycleStage.SHORTLISTED, LifecycleStage.SELECTED -> AccentMint
                        LifecycleStage.APPLIED, LifecycleStage.BUILDING -> AccentCyan
                        else -> AccentBlue
                    }

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentTint = accent.copy(alpha = 0.55f),
                        onClick = { onOpenDetail(opp.id) },
                        contentPadding = 18.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(stage.label, accent)
                            Text(
                                text = DateTimeUtils.countdownLabel(opp.applicationDeadlineEpoch),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(opp.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 2)
                        Text(opp.organiser, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                        if (oppTasks.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { doneCount.toFloat() / oppTasks.size.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                                color = AccentMint,
                                trackColor = GlassFillHigh.copy(alpha = 0.25f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("$doneCount / ${oppTasks.size} tasks", style = MaterialTheme.typography.labelSmall, color = AccentMint)
                        }
                    }
                }
            }
        }
    }
}
