package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MemoryEntity::class,
        LearnedTaskEntity::class,
        TaskHistoryEntity::class,
        ChatMessageEntity::class,
        ScanHistoryEntity::class,
        MayaRuleEntity::class,
        DocumentNoteEntity::class,
        NotificationItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MayaDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun learnedTaskDao(): LearnedTaskDao
    abstract fun taskHistoryDao(): TaskHistoryDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun mayaRuleDao(): MayaRuleDao
    abstract fun documentNoteDao(): DocumentNoteDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: MayaDatabase? = null

        fun getInstance(context: Context): MayaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MayaDatabase::class.java,
                    "maya_assistant_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
