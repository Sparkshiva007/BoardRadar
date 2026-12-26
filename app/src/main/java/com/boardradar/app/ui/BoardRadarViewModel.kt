package com.boardradar.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.boardradar.app.BoardRadarApp
import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.data.local.AnnouncementEntity
import com.boardradar.app.data.local.InterestWeightEntity
import com.boardradar.app.data.local.MilestoneEntity
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.SourceStateEntity
import com.boardradar.app.data.local.TaskEntity
import com.boardradar.app.data.local.TrackerRecordEntity
import com.boardradar.app.data.local.UserBehaviorEventEntity
import com.boardradar.app.data.prefs.UserProfilePrefs
import com.boardradar.app.data.remote.SyncResult
import com.boardradar.app.domain.DiscoverFilterState
import com.boardradar.app.domain.FilterEngine
import com.boardradar.app.domain.LifecycleStage
import com.boardradar.app.domain.RecommendationEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BoardRadarUiState(
    val opportunities: List<OpportunityEntity> = emptyList(),
    val scoredOpportunities: List<RecommendationEngine.ScoredOpportunity> = emptyList(),
    val filteredOpportunities: List<RecommendationEngine.ScoredOpportunity> = emptyList(),
    val trackerMap: Map<String, TrackerRecordEntity> = emptyMap(),
    val allMilestones: List<MilestoneEntity> = emptyList(),
    val allTasks: List<TaskEntity> = emptyList(),
    val allAnnouncements: List<AnnouncementEntity> = emptyList(),
    val interestWeights: List<InterestWeightEntity> = emptyList(),
    val recentBehavior: List<UserBehaviorEventEntity> = emptyList(),
    val sources: List<SourceStateEntity> = emptyList(),
    val prefs: UserProfilePrefs = UserProfilePrefs(),
    val filter: DiscoverFilterState = DiscoverFilterState(),
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val pendingApplyPrompt: OpportunityEntity? = null,
    val pendingWinnerCelebration: Pair<OpportunityEntity, AnnouncementEntity>? = null,
    // Derived live statistics (never hardcoded)
    val openCount: Int = 0,
    val freeHardwareCount: Int = 0,
    val approachingCount: Int = 0,
    val savedCount: Int = 0
)

class BoardRadarViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as BoardRadarApp).container
    private val db = container.database
    val trackerRepository = container.trackerRepository
    val userPreferences = container.userPreferences
    val backupManager = container.backupManager

    private val _filter = MutableStateFlow(DiscoverFilterState())
    val filter: StateFlow<DiscoverFilterState> = _filter.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    private val _syncMessage = MutableStateFlow<String?>(null)
    private val _pendingApplyPrompt = MutableStateFlow<OpportunityEntity?>(null)
    private val _pendingWinnerCelebration = MutableStateFlow<Pair<OpportunityEntity, AnnouncementEntity>?>(null)

    private data class DbBundle(
        val opps: List<OpportunityEntity>,
        val trackers: List<TrackerRecordEntity>,
        val milestones: List<MilestoneEntity>,
        val tasks: List<TaskEntity>,
        val announcements: List<AnnouncementEntity>
    )

    private val dbBundleFlow = combine(
        db.opportunityDao().observeAll(),
        db.trackerDao().observeAll(),
        db.opportunityDao().observeAllMilestones(),
        db.taskDao().observeAll(),
        db.announcementDao().observeAll()
    ) { opps, trackers, milestones, tasks, announcements ->
        DbBundle(opps, trackers, milestones, tasks, announcements)
    }

    private data class IntelBundle(
        val weights: List<InterestWeightEntity>,
        val behavior: List<UserBehaviorEventEntity>,
        val sources: List<SourceStateEntity>,
        val prefs: UserProfilePrefs,
        val filter: DiscoverFilterState
    )

    private val intelBundleFlow = combine(
        db.intelligenceDao().observeInterestWeights(),
        db.intelligenceDao().observeRecentBehavior(),
        db.sourceStateDao().observeAll(),
        userPreferences.prefsFlow,
        _filter
    ) { weights, behavior, sources, prefs, filter ->
        IntelBundle(weights, behavior, sources, prefs, filter)
    }

    private val uiOverlayFlow = combine(
        _isSyncing,
        _syncMessage,
        _pendingApplyPrompt,
        _pendingWinnerCelebration
    ) { syncing, msg, applyPrompt, winner ->
        arrayOf(syncing, msg, applyPrompt, winner)
    }

    val uiState: StateFlow<BoardRadarUiState> = combine(
        dbBundleFlow,
        intelBundleFlow,
        uiOverlayFlow
    ) { dbBundle, intel, overlay ->
        val trackerMap = dbBundle.trackers.associateBy { it.opportunityId }
        val now = System.currentTimeMillis()

        val scored = RecommendationEngine.scoreOpportunities(
            opportunities = dbBundle.opps,
            weights = intel.weights,
            trackerMap = trackerMap,
            preferredCategories = intel.prefs.preferredCategories,
            freeHardwarePriority = intel.prefs.freeHardwarePriority,
            personalisationEnabled = intel.prefs.personalisationEnabled
        )

        val filtered = FilterEngine.apply(scored, intel.filter, now)

        val openCount = dbBundle.opps.count {
            it.verificationStatus != "EXPIRED" && it.indiaEligibility != "EXCLUDED"
        }
        val freeHwCount = dbBundle.opps.count {
            it.verificationStatus != "EXPIRED" && it.hardwareSupportType in setOf(
                "DIRECT_FREE", "FREE_AFTER_SELECTION", "PURCHASE_REBATE", "WAITLIST", "SELECTIVE_ASSISTANCE"
            )
        }
        val approachingCount = dbBundle.opps.count { opp ->
            val d = DateTimeUtils.daysRemaining(opp.applicationDeadlineEpoch, now)
            opp.verificationStatus != "EXPIRED" && d != null && d in 0..21
        }
        val savedCount = dbBundle.trackers.count {
            it.isBookmarked || LifecycleStage.from(it.status).isAppliedOrLater
        }

        @Suppress("UNCHECKED_CAST")
        BoardRadarUiState(
            opportunities = dbBundle.opps,
            scoredOpportunities = scored,
            filteredOpportunities = filtered,
            trackerMap = trackerMap,
            allMilestones = dbBundle.milestones,
            allTasks = dbBundle.tasks,
            allAnnouncements = dbBundle.announcements,
            interestWeights = intel.weights,
            recentBehavior = intel.behavior,
            sources = intel.sources,
            prefs = intel.prefs,
            filter = intel.filter,
            isSyncing = overlay[0] as Boolean,
            syncMessage = overlay[1] as String?,
            pendingApplyPrompt = overlay[2] as OpportunityEntity?,
            pendingWinnerCelebration = overlay[3] as Pair<OpportunityEntity, AnnouncementEntity>?,
            openCount = openCount,
            freeHardwareCount = freeHwCount,
            approachingCount = approachingCount,
            savedCount = savedCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BoardRadarUiState()
    )

    fun updateFilter(next: DiscoverFilterState) {
        _filter.value = next
    }

    fun updateSearchQuery(q: String) {
        _filter.value = _filter.value.copy(query = q)
    }

    fun toggleBookmark(opportunityId: String) {
        viewModelScope.launch { trackerRepository.toggleBookmark(opportunityId) }
    }

    fun giveFeedback(opportunityId: String, eventType: String, targetKey: String? = null) {
        viewModelScope.launch { trackerRepository.recordBehavior(opportunityId, eventType, targetKey = targetKey) }
    }

    fun recordOpen(opportunityId: String) {
        viewModelScope.launch { trackerRepository.recordBehavior(opportunityId, "OPEN") }
    }

    fun recordDwell(opportunityId: String, durationMs: Long) {
        if (durationMs < 2500L) return
        viewModelScope.launch { trackerRepository.recordBehavior(opportunityId, "DWELL", durationMs = durationMs) }
    }

    fun recordShare(opportunityId: String) {
        viewModelScope.launch { trackerRepository.recordBehavior(opportunityId, "SHARE") }
    }

    fun recordApplyClick(opportunityId: String, url: String) {
        viewModelScope.launch { trackerRepository.recordApplyLinkClick(opportunityId, url) }
    }

    fun checkPendingOnResume() {
        viewModelScope.launch {
            val pending = db.trackerDao().getPendingApplyConfirmation()
            if (pending != null) {
                val opp = db.opportunityDao().getById(pending.opportunityId)
                if (opp != null) {
                    _pendingApplyPrompt.value = opp
                }
            }
            // Also check for any unshown confirmed official winner match
            val winningAnn = db.announcementDao().getAllOnce().firstOrNull { it.matchStatus == "CONFIRMED_WIN" }
            if (winningAnn != null) {
                val tr = db.trackerDao().getById(winningAnn.opportunityId)
                if (tr != null && !tr.winnerCelebrationShown) {
                    val opp = db.opportunityDao().getById(winningAnn.opportunityId)
                    if (opp != null) {
                        _pendingWinnerCelebration.value = opp to winningAnn
                    }
                }
            }
        }
    }

    fun resolveApplyPrompt(response: String) {
        val opp = _pendingApplyPrompt.value ?: return
        _pendingApplyPrompt.value = null
        viewModelScope.launch { trackerRepository.resolveApplyConfirmation(opp.id, response) }
    }

    fun dismissApplyPrompt() {
        _pendingApplyPrompt.value = null
    }

    fun dismissWinnerCelebration() {
        val pair = _pendingWinnerCelebration.value ?: return
        _pendingWinnerCelebration.value = null
        viewModelScope.launch { trackerRepository.markWinnerCelebrationShown(pair.first.id) }
    }

    fun syncNow() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = "Syncing official feed…"
            val result = container.syncManager.syncNow()
            _syncMessage.value = when (result) {
                is SyncResult.Success -> if (result.notModified) "Already up to date (cached)"
                else "Synced ${result.updatedCount} records (${result.deadlineChanges} deadline updates)"
                is SyncResult.Failure -> result.message
            }
            _isSyncing.value = false
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun updateStatus(opportunityId: String, stage: LifecycleStage) {
        viewModelScope.launch { trackerRepository.updateStatus(opportunityId, stage) }
    }

    fun updateNotesAndMatching(
        opportunityId: String,
        notes: String,
        personalDeadlineEpoch: Long?,
        teamName: String,
        projectName: String,
        applicationCode: String
    ) {
        viewModelScope.launch {
            trackerRepository.updateNotesAndMatchingInfo(
                opportunityId, notes, personalDeadlineEpoch, teamName, projectName, applicationCode
            )
        }
    }

    fun addTask(opportunityId: String, title: String, description: String, dueEpoch: Long?, priority: String, link: String?) {
        viewModelScope.launch { trackerRepository.addTask(opportunityId, title, description, dueEpoch, priority, link) }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        val next = if (task.state == "COMPLETED") "PENDING" else "COMPLETED"
        viewModelScope.launch { trackerRepository.updateTaskState(task, next) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { trackerRepository.deleteTask(task) }
    }

    fun regenerateTasks(opp: OpportunityEntity, milestones: List<MilestoneEntity>) {
        viewModelScope.launch { trackerRepository.regenerateSuggestedTasks(opp, milestones) }
    }

    fun confirmAnnouncement(ann: AnnouncementEntity, confirmedWin: Boolean) {
        viewModelScope.launch { trackerRepository.confirmAnnouncementMatch(ann, confirmedWin) }
    }

    fun toggleSourceEnabled(sourceId: String, enabled: Boolean) {
        viewModelScope.launch { db.sourceStateDao().setEnabled(sourceId, enabled) }
    }

    fun resetInterestProfile() {
        viewModelScope.launch { trackerRepository.resetInterestProfile() }
    }

    fun unblockFeature(featureKey: String) {
        viewModelScope.launch { trackerRepository.unblockFeature(featureKey) }
    }

    fun deleteBehaviorEvent(id: Long) {
        viewModelScope.launch { trackerRepository.deleteBehaviorEvent(id) }
    }

    fun observeOpportunity(id: String) = db.opportunityDao().observeById(id)
    fun observeTracker(id: String) = db.trackerDao().observeById(id)
    fun observeMilestones(id: String) = db.opportunityDao().observeMilestones(id)
    fun observeDeadlineHistory(id: String) = db.opportunityDao().observeDeadlineHistory(id)
    fun observeTasks(id: String) = db.taskDao().observeForOpportunity(id)
    fun observeAnnouncements(id: String) = db.announcementDao().observeForOpportunity(id)
    fun observeActivity(id: String) = db.trackerDao().observeActivity(id)
}
