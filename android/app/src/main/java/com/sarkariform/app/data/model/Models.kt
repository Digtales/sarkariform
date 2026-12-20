package com.sarkariform.app.data.model

import com.google.gson.annotations.SerializedName

data class ImportantDatesDto(
    @SerializedName("apply_start") val applyStart: String? = null,
    @SerializedName("apply_end") val applyEnd: String? = null,
    @SerializedName("fee_last_date") val feeLastDate: String? = null,
    @SerializedName("exam_date") val examDate: String? = null,
    @SerializedName("admit_card_date") val admitCardDate: String? = null,
    @SerializedName("result_date") val resultDate: String? = null
)

data class AgeLimitDto(
    @SerializedName("min_age") val minAge: Int? = null,
    @SerializedName("max_age") val maxAge: Int? = null,
    @SerializedName("cutoff_date") val cutoffDate: String? = null,
    @SerializedName("relaxation_note") val relaxationNote: String = ""
)

data class TimelineStepDto(
    val stage: String,
    val status: String,
    @SerializedName("date_label") val dateLabel: String? = null
)

data class AffiliateResourceDto(
    val title: String,
    val provider: String,
    @SerializedName("resource_type") val resourceType: String,
    val url: String
)

data class NoticeDto(
    val id: String,
    val slug: String,
    val title: String,
    val organization: String,
    val category: String,
    val state: String,
    val qualifications: List<String> = emptyList(),
    @SerializedName("vacancies_count") val vacanciesCount: Int? = null,
    val summary: String = "",
    @SerializedName("important_dates") val importantDates: ImportantDatesDto = ImportantDatesDto(),
    @SerializedName("age_limit") val ageLimit: AgeLimitDto = AgeLimitDto(),
    @SerializedName("application_fee") val applicationFee: String = "",
    @SerializedName("official_source_url") val officialSourceUrl: String,
    @SerializedName("apply_url") val applyUrl: String? = null,
    @SerializedName("notification_pdf_url") val notificationPdfUrl: String? = null,
    @SerializedName("syllabus_pdf_url") val syllabusPdfUrl: String? = null,
    @SerializedName("timeline_events") val timelineEvents: List<TimelineStepDto> = emptyList(),
    @SerializedName("affiliate_resources") val affiliateResources: List<AffiliateResourceDto> = emptyList(),
    @SerializedName("fcm_topics") val fcmTopics: List<String> = emptyList(),
    val disclaimer: String = ""
)

data class NoticeListResponseDto(
    val items: List<NoticeDto>,
    val total: Int,
    val page: Int,
    val limit: Int
)

data class PhotoPreset(
    val id: String,
    @SerializedName("exam_name") val examName: String,
    @SerializedName("doc_type") val docType: String,
    @SerializedName("min_kb") val minKb: Int,
    @SerializedName("max_kb") val maxKb: Int,
    @SerializedName("width_px") val widthPx: Int,
    @SerializedName("height_px") val heightPx: Int,
    val dpi: Int = 200,
    val notes: String
)

data class UserProfile(
    val state: String = "All-India",
    val qualification: String = "12th",
    val onboardingCompleted: Boolean = false,
    val languageCode: String = "en"
)

enum class ExamTrackingStage(val label: String) {
    BOOKMARKED("Saved"),
    FORM_FILLED("Form Filled"),
    ADMIT_CARD("Admit Card"),
    EXAM_GIVEN("Exam Given"),
    RESULT_OUT("Result Checked")
}
