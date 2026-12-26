package com.boardradar.app.ui.screens.calendar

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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.ui.BoardRadarUiState
import com.boardradar.app.ui.components.GlassCard
import com.boardradar.app.ui.components.GlassChip
import com.boardradar.app.ui.theme.AccentBlue
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.AccentViolet
import com.boardradar.app.ui.theme.StatusDanger
import com.boardradar.app.ui.theme.StatusReview
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

private data class CalendarEventItem(
    val id: String,
    val opportunityId: String,
    val competitionTitle: String,
    val label: String,
    val eventType: String,
    val epochMillis: Long,
    val rawIso: String?,
    val officialTimezone: String?,
    val isOverdue: Boolean,
    val badgeColor: Color
)

@Composable
fun CalendarScreen(
    state: BoardRadarUiState,
    onOpenDetail: (String) -> Unit
) {
    var filterType by remember { mutableStateOf("ALL") }
    val now = remember { System.currentTimeMillis() }

    val events = remember(state.opportunities, state.allMilestones, state.allTasks, state.trackerMap, filterType) {
        val oppMap = state.opportunities.associateBy { it.id }
        val items = mutableListOf<CalendarEventItem>()

        state.opportunities.forEach { opp ->
            if (opp.verificationStatus == "EXPIRED") return@forEach
            opp.applicationDeadlineEpoch?.let { ep ->
                items.add(CalendarEventItem("app_${opp.id}", opp.id, opp.title, "Application", "APPLICATION", ep, opp.applicationDeadline, opp.applicationTimezone, ep < now, StatusDanger))
            }
            opp.submissionDeadlineEpoch?.let { ep ->
                if (ep != opp.applicationDeadlineEpoch) {
                    items.add(CalendarEventItem("sub_${opp.id}", opp.id, opp.title, "Submission", "SUBMISSION", ep, opp.submissionDeadline, opp.submissionTimezone, ep < now, AccentViolet))
                }
            }
        }
        state.allMilestones.forEach { m ->
            val opp = oppMap[m.opportunityId] ?: return@forEach
            val ep = m.dateEpoch ?: return@forEach
            items.add(CalendarEventItem("ms_${m.id}", m.opportunityId, opp.title, m.title, "MILESTONE", ep, m.dateIso, m.timezone, ep < now, AccentCyan))
        }
        state.allTasks.filter { it.state != "COMPLETED" && it.dueDateEpoch != null }.forEach { t ->
            val opp = oppMap[t.opportunityId] ?: return@forEach
            val ep = t.dueDateEpoch ?: return@forEach
            items.add(CalendarEventItem("tk_${t.id}", t.opportunityId, opp.title, t.title, "TASK", ep, null, "Asia/Kolkata", ep < now, if (ep < now) StatusDanger else AccentMint))
        }
        state.trackerMap.values.filter { it.personalDeadlineEpoch != null }.forEach { tr ->
            val opp = oppMap[tr.opportunityId] ?: return@forEach
            val ep = tr.personalDeadlineEpoch ?: return@forEach
            items.add(CalendarEventItem("pd_${tr.opportunityId}", tr.opportunityId, opp.title, "Personal Deadline", "PERSONAL", ep, null, "Asia/Kolkata", ep < now, StatusReview))
        }

        items.filter {
            when (filterType) {
                "ALL" -> true
                "OVERDUE" -> it.isOverdue
                else -> it.eventType == filterType
            }
        }.sortedBy { it.epochMillis }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Calendar", style = MaterialTheme.typography.displayLarge, color = TextPrimary)
        Spacer(Modifier.height(14.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val filters = listOf("ALL" to "All", "APPLICATION" to "Apply", "SUBMISSION" to "Submit", "MILESTONE" to "Milestones", "TASK" to "Tasks")
            items(filters, key = { it.first }) { (code, label) ->
                GlassChip(label, filterType == code, { filterType = code }, accentColor = AccentBlue)
            }
        }

        Spacer(Modifier.height(16.dp))

        if (events.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No upcoming dates", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(events, key = { it.id }) { ev ->
                    val dual = ev.rawIso?.let { DateTimeUtils.formatDualTimezone(it, ev.officialTimezone, state.prefs.timezone) }
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenDetail(ev.opportunityId) },
                        contentPadding = 16.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.width(62.dp)) {
                                Text(
                                    text = DateTimeUtils.formatEpochShort(ev.epochMillis).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ev.badgeColor
                                )
                                Text(
                                    text = if (ev.isOverdue) "Past" else DateTimeUtils.countdownLabel(ev.epochMillis, now).replace(" left", ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.competitionTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ev.label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                                if (dual != null && dual.hasTimezoneMismatch) {
                                    Text(dual.originalFormatted, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
