package com.boardradar.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        OpportunityEntity::class,
        MilestoneEntity::class,
        DeadlineHistoryEntity::class,
        TrackerRecordEntity::class,
        ApplicationAttemptEntity::class,
        TaskEntity::class,
        AnnouncementEntity::class,
        ActivityEventEntity::class,
        UserBehaviorEventEntity::class,
        InterestWeightEntity::class,
        NotificationLogEntity::class,
        SourceStateEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class BoardRadarDatabase : RoomDatabase() {
    abstract fun opportunityDao(): OpportunityDao
    abstract fun trackerDao(): TrackerDao
    abstract fun taskDao(): TaskDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun intelligenceDao(): IntelligenceDao
    abstract fun notificationLogDao(): NotificationLogDao
    abstract fun sourceStateDao(): SourceStateDao
}
