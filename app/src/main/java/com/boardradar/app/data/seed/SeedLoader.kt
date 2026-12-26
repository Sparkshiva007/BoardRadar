package com.boardradar.app.data.seed

import android.content.Context
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.core.JsonCodec
import com.boardradar.app.data.local.ActivityEventEntity
import com.boardradar.app.data.local.AnnouncementDao
import com.boardradar.app.data.local.AnnouncementEntity
import com.boardradar.app.data.local.MilestoneEntity
import com.boardradar.app.data.local.OpportunityDao
import com.boardradar.app.data.local.SourceStateDao
import com.boardradar.app.data.local.SourceStateEntity
import com.boardradar.app.data.local.TrackerDao
import com.boardradar.app.data.prefs.UserPreferences
import com.boardradar.app.data.remote.AnnouncementsFeedEnvelope
import com.boardradar.app.data.remote.OpportunityFeedEnvelope
import com.boardradar.app.data.remote.SyncManager.Companion.toEntity
import kotlinx.coroutines.flow.first

/**
 * Loads the clearly labelled local seed dataset on first launch so the app is immediately
 * usable offline without presenting sample/seed candidates as live verified active contests.
 */
class SeedLoader(
    private val context: Context,
    private val opportunityDao: OpportunityDao,
    private val announcementDao: AnnouncementDao,
    private val sourceStateDao: SourceStateDao,
    private val trackerDao: TrackerDao,
    private val userPreferences: UserPreferences
) {
    private val currentSeedVersion = 3

    suspend fun ensureSeedLoaded() {
        val prefs = userPreferences.prefsFlow.first()
        val count = opportunityDao.countAll()
        if (count > 0 && prefs.seedLoadedVersion >= currentSeedVersion) return

        // Remove any legacy sample rows on upgrade so the app contains only real records
        if (prefs.seedLoadedVersion < currentSeedVersion && count > 0) {
            opportunityDao.getAllOnce().filter { it.isSampleData }.forEach {
                opportunityDao.deleteById(it.id)
            }
        }

        val oppsRaw = runCatching {
            context.assets.open("seed_opportunities.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return

        val envelope = runCatching {
            JsonCodec.json.decodeFromString(OpportunityFeedEnvelope.serializer(), oppsRaw)
        }.getOrNull() ?: return

        val now = System.currentTimeMillis()
        val entities = envelope.opportunities.map { it.toEntity(envelope.isSampleData) }
        opportunityDao.upsertAll(entities)

        val milestones = envelope.opportunities.flatMap { remote ->
            remote.milestones.map { m ->
                MilestoneEntity(
                    id = m.id,
                    opportunityId = remote.id,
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
            }
        }
        if (milestones.isNotEmpty()) {
            opportunityDao.upsertMilestones(milestones)
        }

        if (envelope.sources.isNotEmpty()) {
            sourceStateDao.upsertAll(
                envelope.sources.map { s ->
                    SourceStateEntity(
                        sourceId = s.sourceId,
                        name = s.name,
                        url = s.url,
                        sourceType = s.sourceType,
                        isEnabled = true,
                        lastCheckedEpoch = null,
                        lastStatus = s.lastStatus,
                        itemCount = s.itemCount
                    )
                }
            )
        }

        // Seed initial discovery audit timeline entries for new opportunities
        if (count == 0) {
            entities.forEach { e ->
                trackerDao.insertActivity(
                    ActivityEventEntity(
                        opportunityId = e.id,
                        eventType = "DISCOVERED",
                        title = if (e.isSampleData) "Loaded sample/seed candidate" else "Discovered opportunity",
                        details = e.verificationReason ?: "Verification status: ${e.verificationStatus}",
                        evidenceUrl = e.officialUrl,
                        timestampEpoch = now
                    )
                )
            }
        }

        // Load sample announcements
        runCatching {
            val annRaw = context.assets.open("seed_announcements.json").bufferedReader().use { it.readText() }
            val annEnvelope = JsonCodec.json.decodeFromString(AnnouncementsFeedEnvelope.serializer(), annRaw)
            announcementDao.upsertAll(
                annEnvelope.announcements.map { r ->
                    AnnouncementEntity(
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
                }
            )
        }

        userPreferences.setSeedLoadedVersion(currentSeedVersion)
    }
}
