package com.sarkariform.app.data.repository

import com.google.gson.Gson
import com.sarkariform.app.data.local.CachedNoticeEntity
import com.sarkariform.app.data.local.NoticeDao
import com.sarkariform.app.data.local.SavedExamEntity
import com.sarkariform.app.data.model.ExamTrackingStage
import com.sarkariform.app.data.model.NoticeDto
import com.sarkariform.app.data.model.PhotoPreset
import com.sarkariform.app.data.remote.SarkariApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SarkariRepository(
    private val dao: NoticeDao,
    private val api: SarkariApiService,
    private val gson: Gson = Gson()
) {
    fun observeCachedNotices(): Flow<List<NoticeDto>> {
        return dao.observeAllCachedNotices().map { list ->
            list.mapNotNull { entity ->
                runCatching { gson.fromJson(entity.payloadJson, NoticeDto::class.java) }.getOrNull()
            }
        }
    }

    fun observeSavedExams(): Flow<List<SavedExamEntity>> = dao.observeSavedExams()

    fun observeSavedIds(): Flow<Set<String>> = dao.observeSavedIds().map { it.toSet() }

    suspend fun getNoticeById(id: String): NoticeDto? {
        val local = dao.getCachedNoticeById(id)?.let {
            runCatching { gson.fromJson(it.payloadJson, NoticeDto::class.java) }.getOrNull()
        }
        return runCatching { api.getNoticeDetail(id) }.getOrDefault(local)
    }

    suspend fun refreshFromBackend(
        state: String? = null,
        qualification: String? = null,
        triggerLiveScrape: Boolean = false
    ): Result<Int> {
        val thirtyDaysAgoMs = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L
        dao.purgeCachedOlderThan(thirtyDaysAgoMs)
        return runCatching {
            if (triggerLiveScrape) {
                runCatching { api.triggerLiveSync() }
            }
            val response = api.getNotices(
                state = state,
                qualification = qualification,
                limit = 100
            )
            val now = System.currentTimeMillis()
            val entities = response.items.map { dto ->
                CachedNoticeEntity(
                    id = dto.id,
                    slug = dto.slug,
                    title = dto.title,
                    organization = dto.organization,
                    category = dto.category,
                    state = dto.state,
                    qualificationsCsv = dto.qualifications.joinToString(","),
                    vacanciesCount = dto.vacanciesCount,
                    summary = dto.summary,
                    applyEnd = dto.importantDates.applyEnd,
                    officialSourceUrl = dto.officialSourceUrl,
                    payloadJson = gson.toJson(dto),
                    cachedAtEpochMs = now
                )
            }
            dao.replaceNotices(entities)
            entities.size
        }
    }

    suspend fun fetchPhotoPresets(): List<PhotoPreset> {
        return runCatching { api.getPhotoPresets() }.getOrElse { defaultPhotoPresets() }
    }

    suspend fun toggleBookmark(notice: NoticeDto, currentlySaved: Boolean) {
        if (currentlySaved) {
            dao.deleteSavedExam(notice.id)
        } else {
            dao.upsertSavedExam(
                SavedExamEntity(
                    noticeId = notice.id,
                    title = notice.title,
                    organization = notice.organization,
                    category = notice.category,
                    applyEnd = notice.importantDates.applyEnd,
                    officialSourceUrl = notice.officialSourceUrl,
                    trackingStage = ExamTrackingStage.BOOKMARKED.name,
                    savedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateTrackingStage(noticeId: String, stage: ExamTrackingStage) {
        dao.updateTrackingStage(noticeId, stage.name)
    }

    companion object {
        fun defaultPhotoPresets(): List<PhotoPreset> = listOf(
            PhotoPreset(
                id = "ssc_photo",
                examName = "SSC (CGL / CHSL / MTS)",
                docType = "photo",
                minKb = 20,
                maxKb = 50,
                widthPx = 275,
                heightPx = 354,
                notes = "3.5 cm x 4.5 cm JPEG, light background."
            ),
            PhotoPreset(
                id = "ssc_signature",
                examName = "SSC (CGL / CHSL / MTS)",
                docType = "signature",
                minKb = 10,
                maxKb = 20,
                widthPx = 315,
                heightPx = 157,
                notes = "4.0 cm x 2.0 cm JPEG, black ink on white paper."
            ),
            PhotoPreset(
                id = "rrb_photo",
                examName = "Railway RRB (ALP / NTPC)",
                docType = "photo",
                minKb = 30,
                maxKb = 70,
                widthPx = 320,
                heightPx = 240,
                notes = "Recent colour passport photo, plain white background."
            ),
            PhotoPreset(
                id = "upsc_photo",
                examName = "UPSC (CSE / NDA / CDS)",
                docType = "photo",
                minKb = 20,
                maxKb = 300,
                widthPx = 350,
                heightPx = 350,
                notes = "Square 350x350 px JPG."
            ),
            PhotoPreset(
                id = "ibps_photo",
                examName = "IBPS (PO / Clerk)",
                docType = "photo",
                minKb = 20,
                maxKb = 50,
                widthPx = 200,
                heightPx = 230,
                notes = "200x230 px passport photo."
            )
        )
    }
}
