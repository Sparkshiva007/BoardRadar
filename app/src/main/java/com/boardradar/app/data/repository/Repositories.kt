package com.boardradar.app.data.repository

import com.boardradar.app.core.JsonCodec
import com.boardradar.app.data.local.ActivityEventEntity
import com.boardradar.app.data.local.AnnouncementDao
import com.boardradar.app.data.local.AnnouncementEntity
import com.boardradar.app.data.local.ApplicationAttemptEntity
import com.boardradar.app.data.local.IntelligenceDao
import com.boardradar.app.data.local.InterestWeightEntity
import com.boardradar.app.data.local.MilestoneEntity
import com.boardradar.app.data.local.OpportunityDao
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.TaskDao
import com.boardradar.app.data.local.TaskEntity
import com.boardradar.app.data.local.TrackerDao
import com.boardradar.app.data.local.TrackerRecordEntity
import com.boardradar.app.data.local.UserBehaviorEventEntity
import com.boardradar.app.domain.LifecycleStage
import com.boardradar.app.domain.RecommendationEngine
import com.boardradar.app.domain.TaskScheduleGenerator
import com.boardradar.app.domain.WinnerMatcher
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Coordinates user tracking lifecycle, explicit apply-click confirmations,
 * behavioral learning signals, tasks, and local team-name/winner matching.
 *
 * CRITICAL SAFETY INVARIANT:
 * Never automatically marks a competition as APPLIED, COMPLETED, or IGNORED
 * without explicit user confirmation.
 */
class TrackerRepository(
    private val trackerDao: TrackerDao,
    private val opportunityDao: OpportunityDao,
    private val taskDao: TaskDao,
    private val announcementDao: AnnouncementDao,
    private val intelligenceDao: IntelligenceDao
) {
    suspend fun recordBehavior(
        opportunityId: String,
        eventType: String,
        targetKey: String? = null,
        durationMs: Long = 0L,
        weightValue: Float = 1.0f
    ) {
        intelligenceDao.insertBehaviorEvent(
            UserBehaviorEventEntity(
                opportunityId = opportunityId,
                eventType = eventType,
                targetKey = targetKey,
                weightValue = weightValue,
                durationMs = durationMs,
                timestampEpoch = System.currentTimeMillis()
            )
        )
        recomputeInterestWeights()
    }

    suspend fun recomputeInterestWeights() {
        val events = intelligenceDao.getAllBehaviorOnce()
        val opps = opportunityDao.getAllOnce().associateBy { it.id }
        val existing = intelligenceDao.getAllWeightsOnce().associateBy { it.featureKey }
        val updated = RecommendationEngine.recomputeWeights(events, opps, existing)
        intelligenceDao.upsertWeights(updated)
    }

    suspend fun resetInterestProfile() {
        intelligenceDao.clearBehaviorEvents()
        intelligenceDao.clearWeights()
    }

    suspend fun unblockFeature(featureKey: String) {
        val existing = intelligenceDao.getAllWeightsOnce().firstOrNull { it.featureKey == featureKey } ?: return
        intelligenceDao.upsertWeight(existing.copy(isBlocked = false, score = 0f, updatedAtEpoch = System.currentTimeMillis()))
    }

    suspend fun deleteBehaviorEvent(id: Long) {
        intelligenceDao.deleteBehaviorById(id)
        recomputeInterestWeights()
    }

    suspend fun deleteActivityEvent(id: Long) {
        trackerDao.deleteActivityById(id)
    }

    suspend fun toggleBookmark(opportunityId: String) {
        val current = trackerDao.getById(opportunityId) ?: TrackerRecordEntity(opportunityId = opportunityId)
        val newBookmarked = !current.isBookmarked
        val newStatus = if (newBookmarked && current.status == LifecycleStage.DISCOVERED.name) {
            LifecycleStage.INTERESTED.name
        } else current.status
        trackerDao.upsert(
            current.copy(
                isBookmarked = newBookmarked,
                status = newStatus,
                statusUpdatedAtEpoch = System.currentTimeMillis()
            )
        )
        trackerDao.insertActivity(
            ActivityEventEntity(
                opportunityId = opportunityId,
                eventType = if (newBookmarked) "STATUS_CHANGED" else "STATUS_CHANGED",
                title = if (newBookmarked) "Saved to tracker" else "Removed bookmark",
                details = null
            )
        )
        recordBehavior(opportunityId, if (newBookmarked) "SAVE" else "UNSAVE")
    }

    suspend fun updateStatus(
        opportunityId: String,
        newStage: LifecycleStage,
        autoSuggestTasksOnApply: Boolean = true,
        sourceNote: String? = null
    ) {
        val now = System.currentTimeMillis()
        val current = trackerDao.getById(opportunityId) ?: TrackerRecordEntity(opportunityId = opportunityId)
        val appliedAt = if (newStage == LifecycleStage.APPLIED && current.appliedAtEpoch == null) now else current.appliedAtEpoch

        trackerDao.upsert(
            current.copy(
                status = newStage.name,
                appliedAtEpoch = appliedAt,
                statusUpdatedAtEpoch = now,
                pendingApplyClickAtEpoch = if (newStage.isAppliedOrLater || newStage == LifecycleStage.IGNORED) null else current.pendingApplyClickAtEpoch
            )
        )
        trackerDao.insertActivity(
            ActivityEventEntity(
                opportunityId = opportunityId,
                eventType = "STATUS_CHANGED",
                title = "Status changed to ${newStage.label}",
                details = sourceNote ?: "Previous: ${LifecycleStage.from(current.status).label}",
                timestampEpoch = now
            )
        )

        // Behavioral signal
        when (newStage) {
            LifecycleStage.APPLIED -> recordBehavior(opportunityId, "APPLIED")
            LifecycleStage.SHORTLISTED, LifecycleStage.SELECTED, LifecycleStage.WON -> recordBehavior(opportunityId, newStage.name)
            LifecycleStage.COMPLETED -> recordBehavior(opportunityId, "COMPLETE")
            LifecycleStage.IGNORED -> recordBehavior(opportunityId, "IGNORE")
            LifecycleStage.INTERESTED, LifecycleStage.PLANNING_TO_APPLY -> recordBehavior(opportunityId, "SAVE")
            else -> {}
        }

        // When user confirms Applied, suggest milestone-aware tasks if none exist yet
        if (newStage == LifecycleStage.APPLIED && autoSuggestTasksOnApply) {
            val existingTasks = taskDao.getAllOnce().filter { it.opportunityId == opportunityId }
            if (existingTasks.isEmpty()) {
                val opp = opportunityDao.getById(opportunityId)
                val milestones = opportunityDao.getAllMilestonesOnce().filter { it.opportunityId == opportunityId }
                if (opp != null) {
                    val suggested = TaskScheduleGenerator.generateSuggestedTasks(opp, milestones, now)
                    taskDao.upsertAll(suggested)
                    trackerDao.insertActivity(
                        ActivityEventEntity(
                            opportunityId = opportunityId,
                            eventType = "TASK_CREATED",
                            title = "Generated ${suggested.size} suggested project tasks",
                            details = "Based on official milestones and time remaining. Fully editable.",
                            timestampEpoch = now
                        )
                    )
                }
            }
        }
    }

    /**
     * Records explicit click on "Apply / Visit Official Website" WITHOUT marking as Applied.
     * Upon returning to the app, MainActivity prompts the user to confirm.
     */
    suspend fun recordApplyLinkClick(opportunityId: String, url: String) {
        val now = System.currentTimeMillis()
        trackerDao.insertAttempt(
            ApplicationAttemptEntity(
                opportunityId = opportunityId,
                clickedUrl = url,
                clickedAtEpoch = now,
                userResponse = "PENDING"
            )
        )
        val current = trackerDao.getById(opportunityId) ?: TrackerRecordEntity(opportunityId = opportunityId)
        trackerDao.upsert(
            current.copy(pendingApplyClickAtEpoch = now)
        )
        trackerDao.insertActivity(
            ActivityEventEntity(
                opportunityId = opportunityId,
                eventType = "APPLY_CLICKED",
                title = "Opened official website",
                details = "Awaiting user confirmation on whether application was submitted",
                evidenceUrl = url,
                timestampEpoch = now
            )
        )
        recordBehavior(opportunityId, "APPLY_CLICK")
    }

    suspend fun resolveApplyConfirmation(opportunityId: String, response: String) {
        val now = System.currentTimeMillis()
        trackerDao.resolvePendingAttempts(opportunityId, response, now)
        val current = trackerDao.getById(opportunityId) ?: TrackerRecordEntity(opportunityId = opportunityId)
        trackerDao.upsert(current.copy(pendingApplyClickAtEpoch = null))

        when (response) {
            "APPLIED" -> updateStatus(opportunityId, LifecycleStage.APPLIED, sourceNote = "Confirmed by user after visiting official website")
            "DECIDED_NOT_TO" -> updateStatus(opportunityId, LifecycleStage.IGNORED, sourceNote = "User decided not to apply")
            "NOT_YET" -> trackerDao.insertActivity(
                ActivityEventEntity(
                    opportunityId = opportunityId,
                    eventType = "STATUS_CHANGED",
                    title = "Not applied yet",
                    details = "Kept open in tracker for later",
                    timestampEpoch = now
                )
            )
            "REMIND_LATER" -> trackerDao.insertActivity(
                ActivityEventEntity(
                    opportunityId = opportunityId,
                    eventType = "STATUS_CHANGED",
                    title = "Deferred apply confirmation",
                    details = "Will keep competition deadline reminders active",
                    timestampEpoch = now
                )
            )
        }
    }

    suspend fun updateNotesAndMatchingInfo(
        opportunityId: String,
        notes: String,
        personalDeadlineEpoch: Long?,
        teamName: String,
        projectName: String,
        applicationCode: String
    ) {
        val now = System.currentTimeMillis()
        val current = trackerDao.getById(opportunityId) ?: TrackerRecordEntity(opportunityId = opportunityId)
        val updated = current.copy(
            notes = notes,
            personalDeadlineEpoch = personalDeadlineEpoch,
            teamName = teamName.trim(),
            projectName = projectName.trim(),
            applicationCode = applicationCode.trim(),
            statusUpdatedAtEpoch = now
        )
        trackerDao.upsert(updated)
        trackerDao.insertActivity(
            ActivityEventEntity(
                opportunityId = opportunityId,
                eventType = "NOTE_UPDATED",
                title = "Updated personal notes / team details",
                details = if (teamName.isNotBlank()) "Matching enabled locally for team \"$teamName\"" else null,
                timestampEpoch = now
            )
        )
        // Re-evaluate all existing announcements for this competition with updated identifiers
        reEvaluateAnnouncementsFor(opportunityId, updated)
    }

    suspend fun reEvaluateAnnouncementsFor(opportunityId: String, tracker: TrackerRecordEntity) {
        val announcements = announcementDao.getAllOnce().filter { it.opportunityId == opportunityId }
        val updated = announcements.map { ann ->
            val result = WinnerMatcher.evaluate(ann, tracker)
            ann.copy(matchStatus = result.matchStatus, matchReason = result.reason)
        }
        if (updated.isNotEmpty()) {
            announcementDao.upsertAll(updated)
        }
    }

    suspend fun markWinnerCelebrationShown(opportunityId: String) {
        val current = trackerDao.getById(opportunityId) ?: return
        trackerDao.upsert(current.copy(winnerCelebrationShown = true))
    }

    suspend fun confirmAnnouncementMatch(announcement: AnnouncementEntity, confirmedWin: Boolean) {
        val now = System.currentTimeMillis()
        announcementDao.upsert(announcement.copy(userVerifiedMatch = true, matchStatus = if (confirmedWin) "CONFIRMED_WIN" else "CONFIRMED_SHORTLIST"))
        val current = trackerDao.getById(announcement.opportunityId) ?: TrackerRecordEntity(opportunityId = announcement.opportunityId)
        trackerDao.upsert(
            current.copy(
                status = if (confirmedWin) LifecycleStage.WON.name else LifecycleStage.SHORTLISTED.name,
                resultEvidenceUrl = announcement.sourceUrl,
                resultVerifiedAtEpoch = now,
                statusUpdatedAtEpoch = now
            )
        )
        trackerDao.insertActivity(
            ActivityEventEntity(
                opportunityId = announcement.opportunityId,
                eventType = "WINNER_MATCH",
                title = if (confirmedWin) "Confirmed official win" else "Confirmed shortlist announcement",
                details = announcement.title,
                evidenceUrl = announcement.sourceUrl,
                timestampEpoch = now
            )
        )
    }

    suspend fun addTask(
        opportunityId: String,
        title: String,
        description: String,
        dueDateEpoch: Long?,
        priority: String,
        referenceLink: String? = null
    ) {
        val now = System.currentTimeMillis()
        val task = TaskEntity(
            id = "task_${opportunityId}_${UUID.randomUUID().toString().take(8)}",
            opportunityId = opportunityId,
            title = title.trim(),
            description = description.trim(),
            dueDateEpoch = dueDateEpoch,
            priority = priority,
            state = "PENDING",
            referenceLink = referenceLink?.trim()?.takeIf { it.isNotBlank() },
            createdAtEpoch = now
        )
        taskDao.upsert(task)
        trackerDao.insertActivity(
            ActivityEventEntity(
                opportunityId = opportunityId,
                eventType = "TASK_CREATED",
                title = "Task added: ${task.title}",
                timestampEpoch = now
            )
        )
    }

    suspend fun updateTaskState(task: TaskEntity, newState: String) {
        val now = System.currentTimeMillis()
        taskDao.update(
            task.copy(
                state = newState,
                completedAtEpoch = if (newState == "COMPLETED") now else null
            )
        )
        if (newState == "COMPLETED") {
            trackerDao.insertActivity(
                ActivityEventEntity(
                    opportunityId = task.opportunityId,
                    eventType = "TASK_COMPLETED",
                    title = "Completed task: ${task.title}",
                    timestampEpoch = now
                )
            )
        }
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteById(task.id)
    }

    suspend fun regenerateSuggestedTasks(opportunity: OpportunityEntity, milestones: List<MilestoneEntity>) {
        val now = System.currentTimeMillis()
        val suggested = TaskScheduleGenerator.generateSuggestedTasks(opportunity, milestones, now)
        taskDao.upsertAll(suggested)
        trackerDao.insertActivity(
            ActivityEventEntity(
                opportunityId = opportunity.id,
                eventType = "TASK_CREATED",
                title = "Added ${suggested.size} suggested milestone tasks",
                timestampEpoch = now
            )
        )
    }
}

@Serializable
data class TrackerBackupPayload(
    val backupVersion: Int = 1,
    val exportedAtEpoch: Long,
    val trackerRecords: List<ExportedTrackerRecord>,
    val tasks: List<ExportedTask>,
    val activityEvents: List<ExportedActivity>
)

@Serializable
data class ExportedTrackerRecord(
    val opportunityId: String,
    val status: String,
    val isBookmarked: Boolean,
    val notes: String,
    val personalDeadlineEpoch: Long? = null,
    val appliedAtEpoch: Long? = null,
    val statusUpdatedAtEpoch: Long,
    val teamName: String = "",
    val projectName: String = "",
    val applicationCode: String = ""
)

@Serializable
data class ExportedTask(
    val id: String,
    val opportunityId: String,
    val title: String,
    val description: String = "",
    val dueDateEpoch: Long? = null,
    val priority: String = "MEDIUM",
    val state: String = "PENDING",
    val referenceLink: String? = null,
    val isSuggested: Boolean = false
)

@Serializable
data class ExportedActivity(
    val opportunityId: String,
    val eventType: String,
    val title: String,
    val details: String? = null,
    val evidenceUrl: String? = null,
    val timestampEpoch: Long
)

class BackupManager(
    private val trackerDao: TrackerDao,
    private val taskDao: TaskDao
) {
    suspend fun exportJson(): String {
        val payload = TrackerBackupPayload(
            exportedAtEpoch = System.currentTimeMillis(),
            trackerRecords = trackerDao.getAllOnce().map { r ->
                ExportedTrackerRecord(
                    opportunityId = r.opportunityId,
                    status = r.status,
                    isBookmarked = r.isBookmarked,
                    notes = r.notes,
                    personalDeadlineEpoch = r.personalDeadlineEpoch,
                    appliedAtEpoch = r.appliedAtEpoch,
                    statusUpdatedAtEpoch = r.statusUpdatedAtEpoch,
                    teamName = r.teamName,
                    projectName = r.projectName,
                    applicationCode = r.applicationCode
                )
            },
            tasks = taskDao.getAllOnce().map { t ->
                ExportedTask(
                    id = t.id,
                    opportunityId = t.opportunityId,
                    title = t.title,
                    description = t.description,
                    dueDateEpoch = t.dueDateEpoch,
                    priority = t.priority,
                    state = t.state,
                    referenceLink = t.referenceLink,
                    isSuggested = t.isSuggested
                )
            },
            activityEvents = trackerDao.getAllActivityOnce().map { a ->
                ExportedActivity(
                    opportunityId = a.opportunityId,
                    eventType = a.eventType,
                    title = a.title,
                    details = a.details,
                    evidenceUrl = a.evidenceUrl,
                    timestampEpoch = a.timestampEpoch
                )
            }
        )
        return JsonCodec.prettyJson.encodeToString(TrackerBackupPayload.serializer(), payload)
    }

    suspend fun importJson(rawJson: String): Result<Int> = runCatching {
        val payload = JsonCodec.json.decodeFromString(TrackerBackupPayload.serializer(), rawJson)
        trackerDao.upsertAll(
            payload.trackerRecords.map { r ->
                TrackerRecordEntity(
                    opportunityId = r.opportunityId,
                    status = r.status,
                    isBookmarked = r.isBookmarked,
                    notes = r.notes,
                    personalDeadlineEpoch = r.personalDeadlineEpoch,
                    appliedAtEpoch = r.appliedAtEpoch,
                    statusUpdatedAtEpoch = r.statusUpdatedAtEpoch,
                    teamName = r.teamName,
                    projectName = r.projectName,
                    applicationCode = r.applicationCode
                )
            }
        )
        taskDao.upsertAll(
            payload.tasks.map { t ->
                TaskEntity(
                    id = t.id,
                    opportunityId = t.opportunityId,
                    title = t.title,
                    description = t.description,
                    dueDateEpoch = t.dueDateEpoch,
                    priority = t.priority,
                    state = t.state,
                    referenceLink = t.referenceLink,
                    isSuggested = t.isSuggested
                )
            }
        )
        if (payload.activityEvents.isNotEmpty()) {
            trackerDao.insertAllActivity(
                payload.activityEvents.map { a ->
                    ActivityEventEntity(
                        opportunityId = a.opportunityId,
                        eventType = a.eventType,
                        title = a.title,
                        details = a.details,
                        evidenceUrl = a.evidenceUrl,
                        timestampEpoch = a.timestampEpoch
                    )
                }
            )
        }
        payload.trackerRecords.size
    }
}
