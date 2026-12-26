package com.boardradar.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.boardradar.app.BoardRadarApp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.data.remote.SyncResult
import kotlinx.coroutines.flow.first

/**
 * Periodic background worker that synchronises official opportunity JSON + announcements,
 * evaluates winner/shortlist matches locally, and sends deduplicated contextual notifications.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as BoardRadarApp).container
        val prefs = container.userPreferences.prefsFlow.first()

        val syncResult = container.syncManager.syncNow()

        // Always run local deadline & task reminder checks even if offline!
        runLocalReminderChecks()

        if (syncResult is SyncResult.Success && prefs.notificationsEnabled && !syncResult.notModified) {
            val quiet = prefs.quietHoursEnabled && DateTimeUtils.isInQuietHours(
                System.currentTimeMillis(),
                prefs.quietHoursStart,
                prefs.quietHoursEnd
            )
            if (!quiet && syncResult.deadlineChanges > 0 && prefs.notifyDeadlineChanges) {
                NotificationHelper.sendOnce(
                    context = applicationContext,
                    logDao = container.database.notificationLogDao(),
                    dedupKey = "deadline_changes_${System.currentTimeMillis() / 3_600_000L}",
                    channelId = NotificationHelper.CHANNEL_RESULTS,
                    category = "DEADLINE_CHANGE",
                    title = "Official deadline update detected",
                    body = "${syncResult.deadlineChanges} competition deadline(s) changed. Previous dates are preserved in history.",
                    highPriority = true
                )
            }
            if (syncResult.winnerMatches > 0 && prefs.notifyResultsAndShortlists) {
                val matches = container.database.announcementDao().getAllOnce()
                    .filter { it.matchStatus != "NONE" && !it.userVerifiedMatch }
                for (ann in matches) {
                    val opp = container.database.opportunityDao().getById(ann.opportunityId)
                    val compTitle = opp?.title ?: "your competition"
                    when (ann.matchStatus) {
                        "CONFIRMED_WIN" -> NotificationHelper.sendOnce(
                            context = applicationContext,
                            logDao = container.database.notificationLogDao(),
                            dedupKey = "win_${ann.id}",
                            channelId = NotificationHelper.CHANNEL_RESULTS,
                            category = "WINNER",
                            title = "Congratulations! Official winner match",
                            body = "Your team has been announced as a winner of $compTitle! Check the official results.",
                            opportunityId = ann.opportunityId,
                            highPriority = true
                        )
                        "CONFIRMED_SHORTLIST" -> NotificationHelper.sendOnce(
                            context = applicationContext,
                            logDao = container.database.notificationLogDao(),
                            dedupKey = "shortlist_${ann.id}",
                            channelId = NotificationHelper.CHANNEL_RESULTS,
                            category = "SHORTLIST",
                            title = "Shortlist announcement detected",
                            body = "$compTitle mentions your team or project in an official shortlist update.",
                            opportunityId = ann.opportunityId,
                            highPriority = true
                        )
                        "POSSIBLE_MATCH" -> NotificationHelper.sendOnce(
                            context = applicationContext,
                            logDao = container.database.notificationLogDao(),
                            dedupKey = "possible_${ann.id}",
                            channelId = NotificationHelper.CHANNEL_RESULTS,
                            category = "POSSIBLE_MATCH",
                            title = "Possible result match — verify",
                            body = "Your team may be mentioned in $compTitle results. Open BoardRadar to verify the official source.",
                            opportunityId = ann.opportunityId,
                            highPriority = true
                        )
                    }
                }
            }
        }

        return Result.success()
    }

    private suspend fun runLocalReminderChecks() {
        val container = (applicationContext as BoardRadarApp).container
        val prefs = container.userPreferences.prefsFlow.first()
        if (!prefs.notificationsEnabled) return

        val now = System.currentTimeMillis()
        if (prefs.quietHoursEnabled && DateTimeUtils.isInQuietHours(now, prefs.quietHoursStart, prefs.quietHoursEnd)) {
            return
        }

        val logDao = container.database.notificationLogDao()
        val opps = container.database.opportunityDao().getAllOnce()
        val trackerMap = container.database.trackerDao().getAllOnce().associateBy { it.opportunityId }
        val leadDays = prefs.reminderLeadDays.mapNotNull { it.toLongOrNull() }.toSet()

        if (prefs.notifyDeadlines) {
            for (opp in opps) {
                if (opp.verificationStatus == "EXPIRED") continue
                val tracker = trackerMap[opp.id]
                if (tracker?.status == "IGNORED" || tracker?.status == "COMPLETED") continue

                val days = DateTimeUtils.daysRemaining(opp.applicationDeadlineEpoch, now) ?: continue
                if (days in leadDays && (tracker?.isBookmarked == true || tracker?.status != null || opp.indiaEligibility == "ELIGIBLE")) {
                    NotificationHelper.sendOnce(
                        context = applicationContext,
                        logDao = logDao,
                        dedupKey = "deadline_${opp.id}_d$days",
                        channelId = NotificationHelper.CHANNEL_DEADLINES,
                        category = "DEADLINE",
                        title = if (days == 1L) "Deadline tomorrow: ${opp.title}" else "Closes in $days days: ${opp.title}",
                        body = "Official: ${opp.applicationDeadline ?: "TBA"} (${opp.applicationTimezone ?: "TZ unconfirmed"})",
                        opportunityId = opp.id,
                        highPriority = days <= 2L
                    )
                }
            }
        }

        if (prefs.notifyTaskReminders) {
            val tasks = container.database.taskDao().getIncompleteWithDueDate()
            val byOpp = tasks.filter {
                val days = DateTimeUtils.daysRemaining(it.dueDateEpoch, now)
                days != null && days <= 1L
            }.groupBy { it.opportunityId }

            for ((oppId, dueTasks) in byOpp) {
                val opp = opps.firstOrNull { it.id == oppId } ?: continue
                val dayBucket = now / 86_400_000L
                val title = if (dueTasks.size == 1) {
                    "Task due: ${dueTasks.first().title}"
                } else {
                    "You have ${dueTasks.size} due tasks for ${opp.title}"
                }
                NotificationHelper.sendOnce(
                    context = applicationContext,
                    logDao = logDao,
                    dedupKey = "task_${oppId}_$dayBucket",
                    channelId = NotificationHelper.CHANNEL_DEADLINES,
                    category = "TASK",
                    title = title,
                    body = "Open ${opp.title} to update task status.",
                    opportunityId = oppId,
                    highPriority = true
                )
            }
        }
    }
}
