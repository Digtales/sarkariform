package com.sarkariform.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_notices")
data class CachedNoticeEntity(
    @PrimaryKey val id: String,
    val slug: String,
    val title: String,
    val organization: String,
    val category: String,
    val state: String,
    val qualificationsCsv: String,
    val vacanciesCount: Int?,
    val summary: String,
    val applyEnd: String?,
    val officialSourceUrl: String,
    val payloadJson: String,
    val cachedAtEpochMs: Long
)

@Entity(tableName = "saved_exams")
data class SavedExamEntity(
    @PrimaryKey val noticeId: String,
    val title: String,
    val organization: String,
    val category: String,
    val applyEnd: String?,
    val officialSourceUrl: String,
    val trackingStage: String,
    val savedAtEpochMs: Long
)
