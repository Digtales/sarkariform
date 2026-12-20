package com.sarkariform.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CachedNoticeEntity::class, SavedExamEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SarkariDatabase : RoomDatabase() {
    abstract fun noticeDao(): NoticeDao

    companion object {
        @Volatile
        private var INSTANCE: SarkariDatabase? = null

        fun getInstance(context: Context): SarkariDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SarkariDatabase::class.java,
                    "sarkari_form.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
