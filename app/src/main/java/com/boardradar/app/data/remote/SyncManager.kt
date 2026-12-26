package com.boardradar.app.data.remote

import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.core.JsonCodec
import com.boardradar.app.data.local.ActivityEventEntity
import com.boardradar.app.data.local.AnnouncementDao
import com.boardradar.app.data.local.AnnouncementEntity
import com.boardradar.app.data.local.DeadlineHistoryEntity
import com.boardradar.app.data.local.MilestoneEntity
import com.boardradar.app.data.local.OpportunityDao
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.SourceStateDao
import com.boardradar.app.data.local.SourceStateEntity
import com.boardradar.app.data.local.TrackerDao
import com.boardradar.app.data.prefs.UserPreferences
import com.boardradar.app.domain.WinnerMatcher
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

sealed class SyncResult {
    data class Success(
        val updatedCount: Int,
        val deadlineChanges: Int,
        val newAnnouncements: Int,
        val winnerMatches: Int,
        val notModified: Boolean = false
    ) : SyncResult()

    data class Failure(val message: String) : SyncResult()
}

/**
 * Fetches static JSON feeds published on GitHub Pages (or any HTTPS host),
 * detects deadline changes (never silently overwriting history),
 * evaluates official announcements against local team/project names,
 * and strictly preserves all private user tracker records and notes.
 */
class SyncManager(
    private val api: BoardRadarApi,
    private val opportunityDao: OpportunityDao,
    private val trackerDao: TrackerDao,
    private val announcementDao: AnnouncementDao,
    private val sourceStateDao: SourceStateDao,
    private val userPreferences: UserPreferences,
    private val defaultBaseUrl: String
) {
    suspend fun syncNow(): SyncResult {
        val prefs = userPreferences.prefsFlow.first()
        val baseUrl = prefs.feedBaseUrl.ifBlank { defaultBaseUrl }.trimEnd('/') + "/"
        if (baseUrl.contains("example.github.io")) {
            val msg = "No live feed URL configured yet — configure your GitHub Pages URL in Settings. Offline database remains active."
            userPreferences.recordSync(System.currentTimeMillis(), null, msg)
            return SyncResult.Failure(msg)
        }

        val opportunitiesUrl = "${baseUrl}opportunities.json"
        val announcementsUrl = "${baseUrl}announcements.json"
        val now = System.currentTimeMillis()

        return try {
            val response = api.fetchOpportunities(
                url = opportunitiesUrl,
                ifNoneMatch = prefs.lastSyncEtag.takeIf { it.isNotBlank() }
            )
            if (response.code() == 304) {
                userPreferences.recordSync(now, prefs.lastSyncEtag, "Up to date (HTTP 304 cached)")
                return SyncResult.Success(0, 0, 0, 0, notModified = true)
            }
            if (!response.isSuccessful) {
                val msg = "Feed returned HTTP ${response.code()}. Keeping local cache."
                userPreferences.recordSync(now, null, msg)
                return SyncResult.Failure(msg)
            }

            val envelope = response.body() ?: return SyncResult.Failure("Empty response body.")
            val newEtag = response.headers()["ETag"]
            val existingMap = opportunityDao.getAllOnce().associateBy { it.id }

            var deadlineChanges = 0
            val entities = mutableListOf<OpportunityEntity>()
            val milestones = mutableListOf<MilestoneEntity>()

            for (remote in envelope.opportunities) {
                val entity = remote.toEntity(envelope.isSampleData)
                val previous = existingMap[entity.id]

                // Detect & record deadline changes — never silently overwrite history!
                if (previous != null) {
                    if (!remote.applicationDeadline.isNullOrBlank() &&
                        previous.applicationDeadline != null &&
                        previous.applicationDeadline != remote.applicationDeadline
                    ) {
                        opportunityDao.insertDeadlineHistory(
                            DeadlineHistoryEntity(
                                opportunityId = entity.id,
                                fieldName = "application_deadline",
                                previousDateIso = previous.applicationDeadline,
                                previousTimezone = previous.applicationTimezone,
                                newDateIso = remote.applicationDeadline,
                                newTimezone = remote.applicationTimezone,
                                sourceUrl = remote.officialUrl,
                                evidence = remote.evidence.firstOrNull(),
                                detectedAtEpoch = now
                            )
                        )
                        trackerDao.insertActivity(
                            ActivityEventEntity(
                                opportunityId = entity.id,
                                eventType = "DEADLINE_CHANGED",
                                title = "Application deadline updated",
                                details = "${previous.applicationDeadline} → ${remote.applicationDeadline}",
                                evidenceUrl = remote.officialUrl,
                                timestampEpoch = now
                            )
                        )
                        deadlineChanges++
                    }
                    if (!remote.submissionDeadline.isNullOrBlank() &&
                        previous.submissionDeadline != null &&
                        previous.submissionDeadline != remote.submissionDeadline
                    ) {
                        opportunityDao.insertDeadlineHistory(
                            DeadlineHistoryEntity(
                                opportunityId = entity.id,
                                fieldName = "submission_deadline",
                                previousDateIso = previous.submissionDeadline,
                                previousTimezone = previous.submissionTimezone,
                                newDateIso = remote.submissionDeadline,
                                newTimezone = remote.submissionTimezone,
                                sourceUrl = remote.officialUrl,
                                evidence = remote.evidence.firstOrNull(),
                                detectedAtEpoch = now
                            )
                        )
                        deadlineChanges++
                    }
                } else {
                    trackerDao.insertActivity(
                        ActivityEventEntity(
                            opportunityId = entity.id,
                            eventType = "DISCOVERED",
                            title = "Competition discovered via sync",
                            details = "Status: ${entity.verificationStatus}",
                            evidenceUrl = entity.officialUrl,
                            timestampEpoch = now
                        )
                    )
                }

                entities.add(entity)
                remote.milestones.forEach { m ->
                    milestones.add(
                        MilestoneEntity(
                            id = m.id,
                            opportunityId = entity.id,
                            title = m.title,
                            milestoneType = m.milestoneType,
                            dateIso = m.dateIso,
                            timezone = m.timezone,
                            dateEpoch = DateTimeUtils.parseToEpochMillis(m.dateIso, m.timezone),
                            sourceUrl = m.sourceUrl,
                            evidence = m.evidence,
                            confidenceScore = m.confidenceScore,
                            lastVerified = m.lastVerified,
                            isVerified = m.isVerified
                        )
                    )
                }
            }

            opportunityDao.upsertAll(entities)
            if (milestones.isNotEmpty()) {
                opportunityDao.upsertMilestones(milestones)
            }
            if (envelope.sources.isNotEmpty()) {
                sourceStateDao.upsertAll(envelope.sources.map { s ->
                    SourceStateEntity(
                        sourceId = s.sourceId,
                        name = s.name,
                        url = s.url,
                        sourceType = s.sourceType,
                        isEnabled = true,
                        lastCheckedEpoch = now,
                        lastStatus = s.lastStatus,
                        itemCount = s.itemCount
                    )
                })
            }

            // Sync announcements + run local entity matching against private team/project names
            var newAnnouncements = 0
            var winnerMatches = 0
            runCatching {
                val annResp = api.fetchAnnouncements(announcementsUrl)
                if (annResp.isSuccessful) {
                    val annBody = annResp.body()
                    if (annBody != null && annBody.announcements.isNotEmpty()) {
                        val existingAnnIds = announcementDao.getAllOnce().map { it.id }.toSet()
                        val trackerMap = trackerDao.getAllOnce().associateBy { it.opportunityId }
                        val toUpsert = annBody.announcements.map { r ->
                            val raw = AnnouncementEntity(
                                id = r.id,
                                opportunityId = r.opportunityId,
                                title = r.title,
                                summary = r.summary,
                                announcementType = r.announcementType,
                                sourceUrl = r.sourceUrl,
                                evidenceSnippet = r.evidenceSnippet,
                                publishedAtIso = r.publishedAtIso,
                                publishedAtEpoch = DateTimeUtils.parseToEpochMillis(r.publishedAtIso, "UTC"),
                                detectedAtEpoch = now,
                                rawTextForMatching = r.rawTextForMatching,
                                isCompleteList = r.isCompleteList
                            )
                            val tracker = trackerMap[r.opportunityId]
                            val match = WinnerMatcher.evaluate(raw, tracker)
                            if (match.matchStatus != "NONE") winnerMatches++
                            if (raw.id !in existingAnnIds) newAnnouncements++
                            raw.copy(matchStatus = match.matchStatus, matchReason = match.reason)
                        }
                        announcementDao.upsertAll(toUpsert)
                    }
                }
            }

            userPreferences.recordSync(
                now,
                newEtag,
                "Synced ${entities.size} opportunities ($deadlineChanges changes, $newAnnouncements updates)"
            )
            SyncResult.Success(entities.size, deadlineChanges, newAnnouncements, winnerMatches)
        } catch (e: Exception) {
            val msg = "Offline or sync error: ${e.message ?: "Unknown network error"}. Using local database."
            userPreferences.recordSync(now, null, msg)
            SyncResult.Failure(msg)
        }
    }

    companion object {
        fun RemoteOpportunity.toEntity(envelopeSample: Boolean = false): OpportunityEntity {
            val listSer = ListSerializer(String.serializer())
            return OpportunityEntity(
                id = id,
                title = title,
                organiser = organiser,
                description = description,
                logoUrl = logoUrl,
                category = category,
                categoriesJson = JsonCodec.json.encodeToString(listSer, categories),
                technologiesJson = JsonCodec.json.encodeToString(listSer, technologies),
                officialUrl = officialUrl,
                applicationUrl = applicationUrl,
                rulesUrl = rulesUrl,
                resultsUrl = resultsUrl,
                announcementsUrl = announcementsUrl,
                eligibility = eligibility,
                indiaEligibility = indiaEligibility,
                studentEligibility = studentEligibility,
                teamSize = teamSize,
                applicationDeadline = applicationDeadline,
                applicationTimezone = applicationTimezone,
                applicationDeadlineEpoch = DateTimeUtils.parseToEpochMillis(applicationDeadline, applicationTimezone),
                submissionDeadline = submissionDeadline,
                submissionTimezone = submissionTimezone,
                submissionDeadlineEpoch = DateTimeUtils.parseToEpochMillis(submissionDeadline, submissionTimezone),
                prizes = prizes,
                prizeValueUsd = prizeValueUsd,
                hardwareSupportType = hardwareSupportType,
                hardwareDetails = hardwareDetails,
                boardManufacturer = boardManufacturer,
                boardName = boardName,
                boardCountDisclosed = boardCountDisclosed,
                purchaseRequired = purchaseRequired,
                rebateConditions = rebateConditions,
                shippingConditions = shippingConditions,
                customsConditions = customsConditions,
                entryFee = entryFee,
                isFreeEntry = isFreeEntry,
                projectRequirements = projectRequirements,
                selectionProcess = selectionProcess,
                eventFormat = eventFormat,
                finalLocation = finalLocation,
                travelRequirements = travelRequirements,
                verificationStatus = verificationStatus,
                verificationReason = verificationReason,
                confidenceScore = confidenceScore,
                evidenceJson = JsonCodec.json.encodeToString(listSer, evidence),
                conflictFlagsJson = JsonCodec.json.encodeToString(listSer, conflictFlags),
                firstDiscovered = firstDiscovered.ifBlank { "2026-12-26" },
                lastVerified = lastVerified,
                status = status,
                isSampleData = isSampleData || envelopeSample,
                sourceName = sourceName
            )
        }
    }
}
