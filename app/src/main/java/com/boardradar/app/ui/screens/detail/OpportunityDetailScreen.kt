package com.boardradar.app.ui.screens.detail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.data.local.AnnouncementEntity
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.TaskEntity
import com.boardradar.app.domain.HardwareSupportType
import com.boardradar.app.domain.IndiaEligibility
import com.boardradar.app.domain.LifecycleStage
import com.boardradar.app.domain.RecommendationEngine
import com.boardradar.app.ui.BoardRadarViewModel
import com.boardradar.app.ui.components.GlassCard
import com.boardradar.app.ui.components.GlassChip
import com.boardradar.app.ui.components.HardwareBadge
import com.boardradar.app.ui.components.StatusPill
import com.boardradar.app.ui.components.VerificationBadge
import com.boardradar.app.ui.theme.AccentBlue
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.AccentViolet
import com.boardradar.app.ui.theme.GlassBorderSubtle
import com.boardradar.app.ui.theme.GlassFillLow
import com.boardradar.app.ui.theme.StatusDanger
import com.boardradar.app.ui.theme.StatusReview
import com.boardradar.app.ui.theme.StatusWinner
import com.boardradar.app.ui.theme.TextOnAccent
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpportunityDetailScreen(
    opportunityId: String,
    viewModel: BoardRadarViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val opp by viewModel.observeOpportunity(opportunityId).collectAsState(initial = null)
    val tracker by viewModel.observeTracker(opportunityId).collectAsState(initial = null)
    val milestones by viewModel.observeMilestones(opportunityId).collectAsState(initial = emptyList())
    val deadlineHistory by viewModel.observeDeadlineHistory(opportunityId).collectAsState(initial = emptyList())
    val tasks by viewModel.observeTasks(opportunityId).collectAsState(initial = emptyList())
    val announcements by viewModel.observeAnnouncements(opportunityId).collectAsState(initial = emptyList())
    val activity by viewModel.observeActivity(opportunityId).collectAsState(initial = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) }

    // Record open + dwell time locally for behavioral personalisation
    val openedAt = remember(opportunityId) { System.currentTimeMillis() }
    LaunchedEffect(opportunityId) { viewModel.recordOpen(opportunityId) }
    DisposableEffect(opportunityId) {
        onDispose {
            viewModel.recordDwell(opportunityId, System.currentTimeMillis() - openedAt)
        }
    }

    val currentOpp = opp
    if (currentOpp == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Loading competition…", color = TextSecondary)
        }
        return
    }

    val stage = tracker?.let { LifecycleStage.from(it.status) } ?: LifecycleStage.DISCOVERED
    val evidence = remember(currentOpp.evidenceJson) { RecommendationEngine.parseStringList(currentOpp.evidenceJson) }
    val conflicts = remember(currentOpp.conflictFlagsJson) { RecommendationEngine.parseStringList(currentOpp.conflictFlagsJson) }
    val technologies = remember(currentOpp.technologiesJson) { RecommendationEngine.parseStringList(currentOpp.technologiesJson) }

    fun openExternal(url: String, isApplyAction: Boolean) {
        if (isApplyAction) viewModel.recordApplyClick(currentOpp.id, url)
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    var notesInput by remember(tracker?.opportunityId, tracker?.notes) { mutableStateOf(tracker?.notes.orEmpty()) }
    var teamInput by remember(tracker?.opportunityId, tracker?.teamName) { mutableStateOf(tracker?.teamName.orEmpty()) }
    var projectInput by remember(tracker?.opportunityId, tracker?.projectName) { mutableStateOf(tracker?.projectName.orEmpty()) }
    var appCodeInput by remember(tracker?.opportunityId, tracker?.applicationCode) { mutableStateOf(tracker?.applicationCode.orEmpty()) }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskDesc by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Top action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GlassFillLow)
                    .border(0.75.dp, GlassBorderSubtle, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GlassFillLow)
                        .border(0.75.dp, GlassBorderSubtle, CircleShape)
                        .clickable {
                            viewModel.recordShare(currentOpp.id)
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${currentOpp.title} — ${currentOpp.officialUrl}")
                            }
                            context.startActivity(Intent.createChooser(send, "Share competition"))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = TextPrimary, modifier = Modifier.size(19.dp))
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GlassFillLow)
                        .border(0.75.dp, GlassBorderSubtle, CircleShape)
                        .clickable { viewModel.toggleBookmark(currentOpp.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (tracker?.isBookmarked == true) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (tracker?.isBookmarked == true) AccentCyan else TextPrimary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header card
            item(key = "header") {
                GlassCard(accentTint = AccentBlue.copy(alpha = 0.45f)) {
                    Text(currentOpp.organiser, style = MaterialTheme.typography.labelLarge, color = AccentCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(currentOpp.title, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VerificationBadge(currentOpp.verificationStatus)
                        if (currentOpp.isSampleData) StatusPill("SAMPLE / SEED", StatusReview)
                        HardwareBadge(currentOpp.hardwareSupportType)
                        StatusPill(IndiaEligibility.from(currentOpp.indiaEligibility).label, AccentMint)
                        if (stage != LifecycleStage.DISCOVERED) StatusPill(stage.label, if (stage == LifecycleStage.WON) StatusWinner else AccentViolet)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(currentOpp.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(14.dp))

                    // Primary Apply / Official Website CTA
                    Button(
                        onClick = { openExternal(currentOpp.applicationUrl ?: currentOpp.officialUrl, isApplyAction = true) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = TextOnAccent)
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Apply / Visit Official Website", fontWeight = FontWeight.Bold)
                    }
                    if (!currentOpp.rulesUrl.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { openExternal(currentOpp.rulesUrl, isApplyAction = false) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Read Official Rules", color = AccentBlue)
                        }
                    }

                    // Verification reason
                    if (!currentOpp.verificationReason.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Status note: ${currentOpp.verificationReason} (Confidence: ${(currentOpp.confidenceScore * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusReview
                        )
                    }
                    if (conflicts.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Conflict detected: ${conflicts.joinToString("; ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusDanger
                        )
                    }
                }
            }

            // Lifecycle status selector
            item(key = "lifecycle") {
                Column {
                    Text("Your tracking status (explicitly controlled)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LifecycleStage.visibleTrackerStages) { st ->
                            GlassChip(
                                label = st.label,
                                selected = stage == st,
                                onClick = { viewModel.updateStatus(currentOpp.id, st) },
                                accentColor = if (st == LifecycleStage.WON) StatusWinner else AccentViolet
                            )
                        }
                    }
                }
            }

            // Feedback controls
            item(key = "feedback_row") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("More like this", false, { viewModel.giveFeedback(currentOpp.id, "MORE_LIKE_THIS") }, accentColor = AccentMint)
                    GlassChip("Not interested", false, { viewModel.giveFeedback(currentOpp.id, "NOT_INTERESTED") }, accentColor = StatusDanger)
                    GlassChip("Mute ${currentOpp.category}", false, { viewModel.giveFeedback(currentOpp.id, "NEVER_SHOW_CATEGORY", currentOpp.category) }, accentColor = StatusDanger)
                }
            }

            // Section tabs
            item(key = "tabs") {
                val tabs = listOf("Overview", "Tasks & Milestones (${tasks.size})", "Results (${announcements.size})", "Timeline & Evidence")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs.size) { idx ->
                        GlassChip(
                            label = tabs[idx],
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            accentColor = AccentCyan
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item(key = "deadlines_card") {
                        val appDual = DateTimeUtils.formatDualTimezone(currentOpp.applicationDeadline, currentOpp.applicationTimezone)
                        val subDual = DateTimeUtils.formatDualTimezone(currentOpp.submissionDeadline, currentOpp.submissionTimezone)
                        GlassCard {
                            Text("Official Deadlines", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            KeyValue("Application (Official)", appDual.originalFormatted)
                            KeyValue("Application (IST)", appDual.localFormatted)
                            if (currentOpp.submissionDeadline != null) {
                                Spacer(Modifier.height(6.dp))
                                KeyValue("Submission (Official)", subDual.originalFormatted)
                                KeyValue("Submission (IST)", subDual.localFormatted)
                            }
                        }
                    }
                    item(key = "elig_card") {
                        GlassCard {
                            Text("Eligibility & Format", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            KeyValue("Eligibility", currentOpp.eligibility ?: "Unconfirmed — check official rules")
                            KeyValue("India student eligibility", IndiaEligibility.from(currentOpp.indiaEligibility).label)
                            KeyValue("Student tier", currentOpp.studentEligibility.replace("_", " "))
                            KeyValue("Team size", currentOpp.teamSize ?: "Not disclosed")
                            KeyValue("Format", currentOpp.eventFormat ?: "Unconfirmed")
                            KeyValue("Final location", currentOpp.finalLocation ?: "Online / Not disclosed")
                            KeyValue("Travel requirements", currentOpp.travelRequirements ?: "None disclosed")
                            KeyValue("Entry fee", currentOpp.entryFee ?: "Unconfirmed")
                            if (technologies.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    technologies.forEach { StatusPill(it, AccentBlue) }
                                }
                            }
                        }
                    }
                    item(key = "hw_card") {
                        GlassCard {
                            Text("Hardware, Prizes & Deliverables", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            KeyValue("Support tier", HardwareSupportType.from(currentOpp.hardwareSupportType).label)
                            KeyValue("Board / Kit", listOfNotNull(currentOpp.boardManufacturer, currentOpp.boardName).joinToString(" · ").ifBlank { currentOpp.hardwareDetails ?: "None / Unconfirmed" })
                            KeyValue("Purchase required", when (currentOpp.purchaseRequired) { true -> "Yes — check rebate terms"; false -> "No"; null -> "Unconfirmed" })
                            KeyValue("Rebate conditions", currentOpp.rebateConditions ?: "Not applicable / unconfirmed")
                            KeyValue("Shipping", currentOpp.shippingConditions ?: "Unconfirmed")
                            KeyValue("Customs coverage", currentOpp.customsConditions ?: "Unconfirmed")
                            KeyValue("Cash prizes", currentOpp.prizes ?: "Not disclosed")
                            KeyValue("Selection process", currentOpp.selectionProcess ?: "Unconfirmed")
                            KeyValue("Deliverables", currentOpp.projectRequirements ?: "Check official rules")
                        }
                    }
                    // Private notes & team matching fields
                    item(key = "notes_card") {
                        GlassCard(accentTint = AccentViolet.copy(alpha = 0.4f)) {
                            Text("Private Notes & Result Matching", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Stored strictly on this device. Optional team/project/ID lets BoardRadar check public winner & shortlist lists.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextTertiary
                            )
                            Spacer(Modifier.height(8.dp))
                            GlassField("Your notes", notesInput) { notesInput = it }
                            Spacer(Modifier.height(6.dp))
                            GlassField("Team name (optional, for result matching)", teamInput) { teamInput = it }
                            Spacer(Modifier.height(6.dp))
                            GlassField("Project name (optional)", projectInput) { projectInput = it }
                            Spacer(Modifier.height(6.dp))
                            GlassField("Application ID (optional)", appCodeInput) { appCodeInput = it }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    viewModel.updateNotesAndMatching(
                                        currentOpp.id, notesInput, tracker?.personalDeadlineEpoch, teamInput, projectInput, appCodeInput
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet, contentColor = TextOnAccent)
                            ) {
                                Text("Save Private Details", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                1 -> {
                    if (milestones.isNotEmpty()) {
                        item(key = "milestones_header") {
                            GlassCard {
                                Text("Official Milestones", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(8.dp))
                                milestones.forEach { m ->
                                    val dual = DateTimeUtils.formatDualTimezone(m.dateIso, m.timezone)
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Text("${m.milestoneType.replace("_", " ")} · ${m.title}", style = MaterialTheme.typography.labelLarge, color = AccentCyan)
                                        Text("IST: ${dual.localFormatted}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        if (dual.hasTimezoneMismatch) Text("Official: ${dual.originalFormatted}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                                    }
                                }
                            }
                        }
                    }
                    item(key = "add_task_card") {
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Project Tasks", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                GlassChip(
                                    label = "Auto-suggest",
                                    selected = false,
                                    leadingIcon = Icons.Outlined.AutoAwesome,
                                    accentColor = AccentMint,
                                    onClick = { viewModel.regenerateTasks(currentOpp, milestones) }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            GlassField("New task title", newTaskTitle) { newTaskTitle = it }
                            Spacer(Modifier.height(6.dp))
                            GlassField("Details / notes (optional)", newTaskDesc) { newTaskDesc = it }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (newTaskTitle.isNotBlank()) {
                                        val defaultDue = currentOpp.submissionDeadlineEpoch ?: currentOpp.applicationDeadlineEpoch
                                        viewModel.addTask(currentOpp.id, newTaskTitle, newTaskDesc, defaultDue, "MEDIUM", null)
                                        newTaskTitle = ""
                                        newTaskDesc = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = TextOnAccent)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Task", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    items(tasks, key = { it.id }) { task ->
                        TaskRowCard(
                            task = task,
                            onToggle = { viewModel.toggleTaskCompleted(task) },
                            onDelete = { viewModel.deleteTask(task) }
                        )
                    }
                }

                2 -> {
                    if (announcements.isEmpty()) {
                        item(key = "no_ann") {
                            GlassCard {
                                Text("No announcements detected yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "Public-source monitoring checks official announcements/results URLs. Private email or registration-portal notifications cannot be read without authorised integrations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        items(announcements, key = { it.id }) { ann ->
                            AnnouncementCard(
                                ann = ann,
                                onOpenSource = { openExternal(ann.sourceUrl, isApplyAction = false) },
                                onConfirmWin = { viewModel.confirmAnnouncement(ann, true) },
                                onConfirmShortlist = { viewModel.confirmAnnouncement(ann, false) }
                            )
                        }
                    }
                }

                3 -> {
                    item(key = "evidence_card") {
                        GlassCard {
                            Text("Verification & Evidence", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(6.dp))
                            KeyValue("First discovered", currentOpp.firstDiscovered)
                            KeyValue("Last verified", currentOpp.lastVerified ?: "Not yet verified against live official page")
                            KeyValue("Official URL", currentOpp.officialUrl)
                            if (evidence.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Evidence snippets:", style = MaterialTheme.typography.labelLarge, color = AccentCyan)
                                evidence.forEach { snip ->
                                    Text("• $snip", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                    if (deadlineHistory.isNotEmpty()) {
                        item(key = "dl_hist") {
                            GlassCard(accentTint = StatusReview.copy(alpha = 0.4f)) {
                                Text("Deadline Change History", style = MaterialTheme.typography.titleMedium, color = StatusReview)
                                deadlineHistory.forEach { h ->
                                    Text(
                                        "• ${h.fieldName}: ${h.previousDateIso ?: "TBA"} → ${h.newDateIso ?: "TBA"} (${DateTimeUtils.formatEpochShort(h.detectedAtEpoch)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                    items(activity, key = { it.id }) { ev ->
                        GlassCard(contentPadding = 11.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ev.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.weight(1f))
                                Text(DateTimeUtils.formatEpochShort(ev.timestampEpoch), style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                            }
                            if (!ev.details.isNullOrBlank()) {
                                Text(ev.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun GlassField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = TextTertiary) },
        singleLine = label != "Your notes",
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AccentCyan,
            unfocusedBorderColor = GlassBorderSubtle,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = GlassFillLow,
            unfocusedContainerColor = GlassFillLow
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TaskRowCard(task: TaskEntity, onToggle: () -> Unit, onDelete: () -> Unit) {
    val done = task.state == "COMPLETED"
    val overdue = !done && (task.dueDateEpoch ?: Long.MAX_VALUE) < System.currentTimeMillis()
    GlassCard(
        accentTint = if (overdue) StatusDanger.copy(alpha = 0.4f) else null,
        contentPadding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = "Toggle task",
                tint = if (done) AccentMint else TextTertiary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onToggle)
                    .padding(4.dp)
                    .size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (done) TextTertiary else TextPrimary,
                    textDecoration = if (done) TextDecoration.LineThrough else null
                )
                if (task.description.isNotBlank()) {
                    Text(task.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    StatusPill(task.priority, if (task.priority == "CRITICAL") StatusDanger else AccentBlue)
                    if (task.isSuggested) StatusPill("SUGGESTED", AccentViolet)
                    task.dueDateEpoch?.let {
                        StatusPill(
                            text = if (overdue) "OVERDUE · ${DateTimeUtils.formatEpochShort(it)}" else DateTimeUtils.formatEpochShort(it),
                            color = if (overdue) StatusDanger else TextSecondary
                        )
                    }
                }
            }
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = "Delete task",
                tint = TextTertiary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDelete)
                    .padding(6.dp)
                    .size(18.dp)
            )
        }
    }
}

@Composable
private fun AnnouncementCard(
    ann: AnnouncementEntity,
    onOpenSource: () -> Unit,
    onConfirmWin: () -> Unit,
    onConfirmShortlist: () -> Unit
) {
    val accent = when (ann.matchStatus) {
        "CONFIRMED_WIN" -> StatusWinner
        "CONFIRMED_SHORTLIST" -> AccentMint
        "POSSIBLE_MATCH" -> StatusReview
        else -> null
    }
    GlassCard(accentTint = accent) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(ann.announcementType.replace("_", " "), AccentCyan)
            if (ann.matchStatus != "NONE") StatusPill(ann.matchStatus.replace("_", " "), accent ?: StatusReview)
        }
        Spacer(Modifier.height(6.dp))
        Text(ann.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(ann.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (!ann.matchReason.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(ann.matchReason, style = MaterialTheme.typography.labelMedium, color = accent ?: StatusReview)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            GlassChip("Official Source", false, onOpenSource, accentColor = AccentBlue)
            if (ann.matchStatus == "POSSIBLE_MATCH" && !ann.userVerifiedMatch) {
                GlassChip("Confirm Win", false, onConfirmWin, accentColor = StatusWinner)
                GlassChip("Shortlisted", false, onConfirmShortlist, accentColor = AccentMint)
            }
        }
    }
}
