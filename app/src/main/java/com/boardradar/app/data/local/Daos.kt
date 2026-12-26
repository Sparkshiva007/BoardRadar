package com.boardradar.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OpportunityDao {
    @Query("SELECT * FROM opportunities ORDER BY COALESCE(applicationDeadlineEpoch, 9223372036854775807) ASC")
    fun observeAll(): Flow<List<OpportunityEntity>>

    @Query("SELECT * FROM opportunities")
    suspend fun getAllOnce(): List<OpportunityEntity>

    @Query("SELECT * FROM opportunities WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<OpportunityEntity?>

    @Query("SELECT * FROM opportunities WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OpportunityEntity?

    @Query("SELECT * FROM opportunities WHERE hardwareSupportType IN ('DIRECT_FREE', 'FREE_AFTER_SELECTION', 'PURCHASE_REBATE', 'WAITLIST', 'SELECTIVE_ASSISTANCE', 'HARDWARE_PRIZE_ONLY') ORDER BY COALESCE(applicationDeadlineEpoch, 9223372036854775807) ASC")
    fun observeFreeHardware(): Flow<List<OpportunityEntity>>

    @Query("SELECT COUNT(*) FROM opportunities")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<OpportunityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: OpportunityEntity)

    @Query("DELETE FROM opportunities WHERE id = :id")
    suspend fun deleteById(id: String)

    // Milestones
    @Query("SELECT * FROM milestones WHERE opportunityId = :opportunityId ORDER BY COALESCE(dateEpoch, 9223372036854775807) ASC")
    fun observeMilestones(opportunityId: String): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones ORDER BY COALESCE(dateEpoch, 9223372036854775807) ASC")
    fun observeAllMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones")
    suspend fun getAllMilestonesOnce(): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestones(milestones: List<MilestoneEntity>)

    // Deadline history
    @Query("SELECT * FROM deadline_history WHERE opportunityId = :opportunityId ORDER BY detectedAtEpoch DESC")
    fun observeDeadlineHistory(opportunityId: String): Flow<List<DeadlineHistoryEntity>>

    @Query("SELECT * FROM deadline_history ORDER BY detectedAtEpoch DESC")
    suspend fun getAllDeadlineHistoryOnce(): List<DeadlineHistoryEntity>

    @Insert
    suspend fun insertDeadlineHistory(entry: DeadlineHistoryEntity)
}

@Dao
interface TrackerDao {
    @Query("SELECT * FROM tracker_records")
    fun observeAll(): Flow<List<TrackerRecordEntity>>

    @Query("SELECT * FROM tracker_records")
    suspend fun getAllOnce(): List<TrackerRecordEntity>

    @Query("SELECT * FROM tracker_records WHERE opportunityId = :opportunityId LIMIT 1")
    fun observeById(opportunityId: String): Flow<TrackerRecordEntity?>

    @Query("SELECT * FROM tracker_records WHERE opportunityId = :opportunityId LIMIT 1")
    suspend fun getById(opportunityId: String): TrackerRecordEntity?

    @Query("SELECT * FROM tracker_records WHERE pendingApplyClickAtEpoch IS NOT NULL ORDER BY pendingApplyClickAtEpoch DESC LIMIT 1")
    suspend fun getPendingApplyConfirmation(): TrackerRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: TrackerRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<TrackerRecordEntity>)

    @Query("DELETE FROM tracker_records WHERE opportunityId = :opportunityId")
    suspend fun deleteById(opportunityId: String)

    // Application attempts
    @Insert
    suspend fun insertAttempt(attempt: ApplicationAttemptEntity): Long

    @Query("SELECT * FROM application_attempts WHERE opportunityId = :opportunityId ORDER BY clickedAtEpoch DESC")
    fun observeAttempts(opportunityId: String): Flow<List<ApplicationAttemptEntity>>

    @Query("SELECT * FROM application_attempts ORDER BY clickedAtEpoch DESC")
    suspend fun getAllAttemptsOnce(): List<ApplicationAttemptEntity>

    @Query("UPDATE application_attempts SET userResponse = :response, respondedAtEpoch = :respondedAt WHERE opportunityId = :opportunityId AND userResponse = 'PENDING'")
    suspend fun resolvePendingAttempts(opportunityId: String, response: String, respondedAt: Long)

    // Activity timeline
    @Insert
    suspend fun insertActivity(event: ActivityEventEntity)

    @Query("SELECT * FROM activity_events WHERE opportunityId = :opportunityId ORDER BY timestampEpoch DESC")
    fun observeActivity(opportunityId: String): Flow<List<ActivityEventEntity>>

    @Query("SELECT * FROM activity_events ORDER BY timestampEpoch DESC LIMIT 500")
    suspend fun getAllActivityOnce(): List<ActivityEventEntity>

    @Query("DELETE FROM activity_events WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    @Insert
    suspend fun insertAllActivity(events: List<ActivityEventEntity>)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE opportunityId = :opportunityId ORDER BY COALESCE(dueDateEpoch, 9223372036854775807) ASC, priority DESC")
    fun observeForOpportunity(opportunityId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY COALESCE(dueDateEpoch, 9223372036854775807) ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE state != 'COMPLETED' AND dueDateEpoch IS NOT NULL ORDER BY dueDateEpoch ASC")
    suspend fun getIncompleteWithDueDate(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks WHERE opportunityId = :opportunityId")
    suspend fun deleteForOpportunity(opportunityId: String)
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements WHERE opportunityId = :opportunityId ORDER BY COALESCE(publishedAtEpoch, detectedAtEpoch) DESC")
    fun observeForOpportunity(opportunityId: String): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements ORDER BY COALESCE(publishedAtEpoch, detectedAtEpoch) DESC")
    fun observeAll(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements")
    suspend fun getAllOnce(): List<AnnouncementEntity>

    @Query("SELECT * FROM announcements WHERE matchStatus IN ('CONFIRMED_WIN', 'CONFIRMED_SHORTLIST', 'POSSIBLE_MATCH') ORDER BY detectedAtEpoch DESC")
    fun observeMatches(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AnnouncementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AnnouncementEntity)
}

@Dao
interface IntelligenceDao {
    @Insert
    suspend fun insertBehaviorEvent(event: UserBehaviorEventEntity)

    @Query("SELECT * FROM user_behavior_events ORDER BY timestampEpoch DESC LIMIT 400")
    fun observeRecentBehavior(): Flow<List<UserBehaviorEventEntity>>

    @Query("SELECT * FROM user_behavior_events ORDER BY timestampEpoch DESC")
    suspend fun getAllBehaviorOnce(): List<UserBehaviorEventEntity>

    @Query("DELETE FROM user_behavior_events WHERE id = :id")
    suspend fun deleteBehaviorById(id: Long)

    @Query("DELETE FROM user_behavior_events")
    suspend fun clearBehaviorEvents()

    @Query("SELECT * FROM interest_weights ORDER BY score DESC")
    fun observeInterestWeights(): Flow<List<InterestWeightEntity>>

    @Query("SELECT * FROM interest_weights")
    suspend fun getAllWeightsOnce(): List<InterestWeightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeights(weights: List<InterestWeightEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeight(weight: InterestWeightEntity)

    @Query("DELETE FROM interest_weights")
    suspend fun clearWeights()
}

@Dao
interface NotificationLogDao {
    @Query("SELECT COUNT(*) > 0 FROM notification_log WHERE dedupKey = :dedupKey")
    suspend fun exists(dedupKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: NotificationLogEntity): Long

    @Query("SELECT * FROM notification_log ORDER BY sentAtEpoch DESC LIMIT 100")
    fun observeRecent(): Flow<List<NotificationLogEntity>>

    @Query("SELECT * FROM notification_log ORDER BY sentAtEpoch DESC LIMIT 200")
    suspend fun getAllOnce(): List<NotificationLogEntity>
}

@Dao
interface SourceStateDao {
    @Query("SELECT * FROM source_states ORDER BY name ASC")
    fun observeAll(): Flow<List<SourceStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sources: List<SourceStateEntity>)

    @Query("UPDATE source_states SET isEnabled = :enabled WHERE sourceId = :sourceId")
    suspend fun setEnabled(sourceId: String, enabled: Boolean)
}
