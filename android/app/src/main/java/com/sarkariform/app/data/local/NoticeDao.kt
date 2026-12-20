package com.sarkariform.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NoticeDao {
    @Query("SELECT * FROM cached_notices ORDER BY CASE WHEN applyEnd IS NULL THEN 1 ELSE 0 END, applyEnd ASC")
    fun observeAllCachedNotices(): Flow<List<CachedNoticeEntity>>

    @Query("SELECT * FROM cached_notices WHERE id = :id LIMIT 1")
    suspend fun getCachedNoticeById(id: String): CachedNoticeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotices(items: List<CachedNoticeEntity>)

    @Query("DELETE FROM cached_notices")
    suspend fun clearCachedNotices()

    @Query("DELETE FROM cached_notices WHERE cachedAtEpochMs < :cutoffMs")
    suspend fun purgeCachedOlderThan(cutoffMs: Long)

    @Transaction
    suspend fun replaceNotices(items: List<CachedNoticeEntity>) {
        clearCachedNotices()
        upsertNotices(items)
    }

    @Query("SELECT * FROM saved_exams ORDER BY savedAtEpochMs DESC")
    fun observeSavedExams(): Flow<List<SavedExamEntity>>

    @Query("SELECT noticeId FROM saved_exams")
    fun observeSavedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedExam(item: SavedExamEntity)

    @Query("DELETE FROM saved_exams WHERE noticeId = :noticeId")
    suspend fun deleteSavedExam(noticeId: String)

    @Query("UPDATE saved_exams SET trackingStage = :stage WHERE noticeId = :noticeId")
    suspend fun updateTrackingStage(noticeId: String, stage: String)

    @Query("SELECT COUNT(*) FROM cached_notices")
    suspend fun countCached(): Int
}
