package com.boardradar.app.ui.screens.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.domain.ALL_HARDWARE_CATEGORIES
import com.boardradar.app.ui.BoardRadarUiState
import com.boardradar.app.ui.BoardRadarViewModel
import com.boardradar.app.ui.components.GlassCard
import com.boardradar.app.ui.components.GlassChip
import com.boardradar.app.ui.components.StatusPill
import com.boardradar.app.ui.theme.AccentBlue
import com.boardradar.app.ui.theme.AccentCyan
import com.boardradar.app.ui.theme.AccentMint
import com.boardradar.app.ui.theme.AccentViolet
import com.boardradar.app.ui.theme.GlassBorderSubtle
import com.boardradar.app.ui.theme.GlassFillLow
import com.boardradar.app.ui.theme.StatusDanger
import com.boardradar.app.ui.theme.StatusReview
import com.boardradar.app.ui.theme.TextOnAccent
import com.boardradar.app.ui.theme.TextPrimary
import com.boardradar.app.ui.theme.TextSecondary
import com.boardradar.app.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: BoardRadarUiState,
    viewModel: BoardRadarViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = state.prefs

    var country by remember(prefs.country) { mutableStateOf(prefs.country) }
    var education by remember(prefs.education) { mutableStateOf(prefs.education) }
    var discipline by remember(prefs.discipline) { mutableStateOf(prefs.discipline) }
    var institution by remember(prefs.institution) { mutableStateOf(prefs.institution) }
    var timezone by remember(prefs.timezone) { mutableStateOf(prefs.timezone) }
    var feedUrl by remember(prefs.feedBaseUrl) { mutableStateOf(prefs.feedBaseUrl) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (raw != null) {
                    val res = viewModel.backupManager.importJson(raw)
                    feedbackBanner = res.fold(
                        onSuccess = { "Imported $it tracker records successfully." },
                        onFailure = { "Import failed: ${it.message}" }
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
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
            Spacer(Modifier.width(12.dp))
            Text("Settings & Intelligence", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (feedbackBanner != null) {
                item(key = "banner") {
                    StatusPill(feedbackBanner!!, AccentMint)
                }
            }

            // Profile
            item(key = "profile") {
                GlassCard {
                    Text("Student Profile", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    SettingField("Country", country) { country = it }
                    SettingField("Education", education) { education = it }
                    SettingField("Engineering discipline", discipline) { discipline = it }
                    SettingField("Institution", institution) { institution = it }
                    SettingField("Display timezone", timezone) { timezone = it }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                viewModel.userPreferences.updateProfile(country, education, discipline, institution, timezone)
                                feedbackBanner = "Profile saved locally."
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = TextOnAccent)
                    ) {
                        Text("Save Profile", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Preferred Categories
            item(key = "categories") {
                GlassCard {
                    Text("Preferred Categories", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ALL_HARDWARE_CATEGORIES.forEach { cat ->
                            val selected = cat in prefs.preferredCategories
                            GlassChip(
                                label = cat,
                                selected = selected,
                                onClick = { scope.launch { viewModel.userPreferences.togglePreferredCategory(cat) } },
                                accentColor = AccentBlue
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("Prioritise free hardware programmes", prefs.freeHardwarePriority) {
                        scope.launch { viewModel.userPreferences.setFreeHardwarePriority(it) }
                    }
                }
            }

            // Behavioural personalisation & privacy inspector
            item(key = "interest_profile") {
                GlassCard(accentTint = AccentViolet.copy(alpha = 0.4f)) {
                    Text("Local Recommendation Engine", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "100% on-device behavioural scoring. No browsing history or notes ever leave this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                    Spacer(Modifier.height(8.dp))
                    ToggleRow("Enable behavioural personalisation", prefs.personalisationEnabled) {
                        scope.launch { viewModel.userPreferences.setPersonalisationEnabled(it) }
                    }
                    val topInterests = state.interestWeights.filter { !it.isBlocked && it.score > 0.2f }.take(8)
                    if (topInterests.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Learned interest signals:", style = MaterialTheme.typography.labelLarge, color = AccentCyan)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            topInterests.forEach { w ->
                                StatusPill("${w.label} (${"%.1f".format(w.score)})", AccentBlue)
                            }
                        }
                    }
                    val blocked = state.interestWeights.filter { it.isBlocked }
                    if (blocked.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Muted types (tap to restore):", style = MaterialTheme.typography.labelLarge, color = StatusDanger)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            blocked.forEach { w ->
                                GlassChip(w.label, true, { viewModel.unblockFeature(w.featureKey) }, accentColor = StatusDanger)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassChip(
                        label = "Reset Recommendation Learning (${state.recentBehavior.size} events)",
                        selected = false,
                        accentColor = StatusDanger,
                        onClick = {
                            viewModel.resetInterestProfile()
                            feedbackBanner = "Behavioural learning profile reset."
                        }
                    )
                }
            }

            // Notifications & Quiet Hours
            item(key = "notifications") {
                GlassCard {
                    Text("Notifications & Quiet Hours", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    ToggleRow("Enable local notifications", prefs.notificationsEnabled) {
                        scope.launch { viewModel.userPreferences.updateNotifications(enabled = it) }
                    }
                    ToggleRow("New verified opportunities", prefs.notifyNewVerified) {
                        scope.launch { viewModel.userPreferences.updateNotifications(newVerified = it) }
                    }
                    ToggleRow("Approaching deadlines (1d / 3d / 7d)", prefs.notifyDeadlines) {
                        scope.launch { viewModel.userPreferences.updateNotifications(deadlines = it) }
                    }
                    ToggleRow("Official deadline changes", prefs.notifyDeadlineChanges) {
                        scope.launch { viewModel.userPreferences.updateNotifications(deadlineChanges = it) }
                    }
                    ToggleRow("Free hardware announcements", prefs.notifyFreeHardware) {
                        scope.launch { viewModel.userPreferences.updateNotifications(freeHardware = it) }
                    }
                    ToggleRow("Shortlists & official results", prefs.notifyResultsAndShortlists) {
                        scope.launch { viewModel.userPreferences.updateNotifications(results = it) }
                    }
                    ToggleRow("Project task reminders", prefs.notifyTaskReminders) {
                        scope.launch { viewModel.userPreferences.updateNotifications(tasks = it) }
                    }
                    ToggleRow("Quiet hours (${prefs.quietHoursStart}:00–${prefs.quietHoursEnd}:00 IST)", prefs.quietHoursEnabled) {
                        scope.launch { viewModel.userPreferences.updateNotifications(quietHoursEnabled = it) }
                    }
                }
            }

            // Sync & Sources
            item(key = "sync") {
                GlassCard {
                    Text("Data Sync & Sources", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (prefs.lastSyncEpoch > 0) "Last sync: ${DateTimeUtils.formatEpochIst(prefs.lastSyncEpoch, includeTime = true)}" else "Not synced yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentCyan
                    )
                    Text(prefs.lastSyncStatus, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    Spacer(Modifier.height(8.dp))
                    SettingField("GitHub Pages data URL (ends with /data/)", feedUrl) { feedUrl = it }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    viewModel.userPreferences.setFeedBaseUrl(feedUrl)
                                    viewModel.syncNow()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = TextOnAccent)
                        ) {
                            Text("Save & Sync")
                        }
                    }
                    if (state.sources.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Configured official sources:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        state.sources.forEach { src ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(src.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text("${src.sourceType} · ${src.lastStatus} · ${src.itemCount} items", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                                }
                                Switch(
                                    checked = src.isEnabled,
                                    onCheckedChange = { viewModel.toggleSourceEnabled(src.sourceId, it) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = AccentCyan)
                                )
                            }
                        }
                    }
                }
            }

            // Backup & Export/Import
            item(key = "backup") {
                GlassCard {
                    Text("Backup, Export & Import", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "Exports tracker statuses, notes, team matching fields, tasks, and activity history as JSON. Public GitHub Pages feeds never receive your personal data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val json = viewModel.backupManager.exportJson()
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "BoardRadar Tracker Backup")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(send, "Export tracker JSON"))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentMint, contentColor = TextOnAccent)
                        ) {
                            Text("Export JSON")
                        }
                        Button(
                            onClick = { importLauncher.launch("application/json") },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GlassFillLow, contentColor = TextPrimary)
                        ) {
                            Text("Import JSON")
                        }
                    }
                }
            }

            // About & honest limitations
            item(key = "about") {
                GlassCard {
                    Text("About BoardRadar", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Zero-paid-API hardware competition discovery & tracking platform. Operating cost target: ₹0 using open-source tools, local Room intelligence, GitHub Actions, and GitHub Pages (subject to provider free-tier terms).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Honest limitation: BoardRadar cannot read private emails, login-walled portals, or non-public registration results. Winner/shortlist checks run strictly on official public announcements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusReview
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = TextTertiary) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AccentCyan,
            unfocusedBorderColor = GlassBorderSubtle,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = GlassFillLow,
            unfocusedContainerColor = GlassFillLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AccentCyan)
        )
    }
}
