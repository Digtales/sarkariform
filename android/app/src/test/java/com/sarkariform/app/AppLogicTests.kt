package com.sarkariform.app

import com.sarkariform.app.data.model.ImportantDatesDto
import com.sarkariform.app.data.model.NoticeDto
import com.sarkariform.app.data.model.UserProfile
import com.sarkariform.app.data.remote.RetrofitClient
import com.sarkariform.app.notifications.DeadlineReminderScheduler
import com.sarkariform.app.ui.theme.JobSector
import com.sarkariform.app.ui.theme.SectorStyler
import com.sarkariform.app.utils.AgeCalculator
import com.sarkariform.app.utils.AppLanguage
import com.sarkariform.app.utils.ImageResizer
import com.sarkariform.app.utils.NoticeFilter
import com.sarkariform.app.utils.SarkariStrings
import com.sarkariform.app.utils.ShareFormatter
import com.sarkariform.app.utils.TopicHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AppLogicTests {
    @Test
    fun ageCalculatorHandlesMonthBorrowAndEligibility() {
        val result = AgeCalculator.calculate(
            dob = LocalDate.of(2000, 8, 15),
            cutoffDate = LocalDate.of(2026, 8, 1),
            minAge = 18,
            maxAge = 27
        )
        assertEquals(25, result.years)
        assertEquals(11, result.months)
        assertEquals(17, result.days)
        assertEquals(true, result.isEligible)
    }

    @Test
    fun ageCalculatorFlagsOverage() {
        val result = AgeCalculator.calculate(
            dob = LocalDate.of(1995, 1, 1),
            cutoffDate = LocalDate.of(2026, 8, 1),
            minAge = 18,
            maxAge = 27
        )
        assertFalse(result.isEligible ?: true)
    }

    @Test
    fun shareFormatterIncludesRequiredFields() {
        val dto = NoticeDto(
            id = "1",
            slug = "bssc-inter",
            title = "BSSC Inter Level Vacancy",
            organization = "BSSC",
            category = "latest_job",
            state = "Bihar",
            qualifications = listOf("12th"),
            vacanciesCount = 12199,
            importantDates = ImportantDatesDto(applyEnd = "2026-12-30"),
            officialSourceUrl = "https://bssc.bihar.gov.in"
        )
        val text = ShareFormatter.formatWhatsAppNotice(dto, "https://play.google.com/store/apps/details?id=com.sarkariform.app")
        assertTrue(text.contains("BSSC Inter Level Vacancy"))
        assertTrue(text.contains("2026-12-30"))
        assertTrue(text.contains("https://bssc.bihar.gov.in"))
        assertTrue(text.contains("play.google.com"))
    }

    @Test
    fun topicHelperGeneratesExpectedFcmTopics() {
        val topics = TopicHelper.buildUserTopics("Bihar", "12th")
        assertTrue(topics.contains("topic_bihar_12th"))
        assertTrue(topics.contains("topic_all_india_12th"))
    }

    @Test
    fun imageResizerBinarySearchHitsTargetByteWindow() {
        val (quality, bytes) = ImageResizer.findBestJpegBytes(
            minBytes = 20_000,
            maxBytes = 50_000
        ) { q ->
            // Monotonic mock encoder: quality 10..100 -> 10KB..100KB
            ByteArray(q * 1000)
        }
        assertEquals(50, quality)
        assertTrue(bytes.size in 20_000..50_000)
    }

    @Test
    fun photoStampLinesNormalizeNameAndDate() {
        val lines = ImageResizer.formatStampLines("  rahul kumar ", "20-12-2026")
        assertEquals(listOf("RAHUL KUMAR", "DOP: 20-12-2026"), lines)
    }

    @Test
    fun deadlineSchedulerComputes3DayAnd1DayReminders() {
        val now = LocalDateTime.of(2026, 12, 10, 8, 0)
        val schedules = DeadlineReminderScheduler.computeReminderSchedules("2026-12-15", now)
        assertEquals(listOf(3, 1), schedules.map { it.daysBefore })
        assertTrue(schedules.all { it.delayMillis > 0 })
    }

    @Test
    fun bilingualStringsReturnEnglishAndHindi() {
        val en = SarkariStrings.forLanguage(AppLanguage.fromCode("en"))
        val hi = SarkariStrings.forLanguage(AppLanguage.fromCode("hi"))
        assertEquals("Latest Jobs", en.tabLatestJobs)
        assertEquals("नई भर्तियाँ", hi.tabLatestJobs)
    }

    @Test
    fun retrofitCandidateUrlsIncludeLocalhostAndEmulatorFallbacks() {
        val localUrls = RetrofitClient.candidateBaseUrls("http://192.168.31.179:8000/")
        assertEquals(
            listOf(
                "http://192.168.31.179:8000/",
                "http://127.0.0.1:8000/",
                "http://10.0.2.2:8000/"
            ),
            localUrls
        )
        val prodUrls = RetrofitClient.candidateBaseUrls("https://sarkariform-production.up.railway.app/")
        assertEquals(listOf("https://sarkariform-production.up.railway.app/"), prodUrls)
    }

    @Test
    fun sectorStylerDetectsRailwayBankingDefenceAndStateJobs() {
        assertEquals(
            JobSector.RAILWAY,
            SectorStyler.detectSector("Railway Recruitment Board (RRB)", "RRB ALP Recruitment", "All-India")
        )
        assertEquals(
            JobSector.BANKING,
            SectorStyler.detectSector("IBPS", "IBPS PO Recruitment", "All-India")
        )
        assertEquals(
            JobSector.DEFENCE_POLICE,
            SectorStyler.detectSector("UPPRPB", "UP Police Constable Admit Card", "Uttar Pradesh")
        )
        assertEquals(
            JobSector.STATE_GOVT,
            SectorStyler.detectSector("BSSC", "BSSC 2nd Inter Level Vacancy", "Bihar")
        )
    }

    @Test
    fun noticeFilterEnforcesStrictQualificationWhenForYouActive() {
        val tenthJob = NoticeDto(
            id = "1",
            slug = "mts",
            title = "SSC MTS",
            organization = "SSC",
            category = "latest_job",
            state = "All-India",
            qualifications = listOf("10th"),
            officialSourceUrl = "https://ssc.gov.in"
        )
        val twelfthJob = NoticeDto(
            id = "2",
            slug = "chsl",
            title = "SSC CHSL",
            organization = "SSC",
            category = "latest_job",
            state = "All-India",
            qualifications = listOf("12th"),
            officialSourceUrl = "https://ssc.gov.in"
        )
        val biharTenthProfile = UserProfile(state = "Bihar", qualification = "10th", onboardingCompleted = true)

        assertTrue(NoticeFilter.matches(tenthJob, biharTenthProfile, "latest_job", "", showAllPortals = false))
        assertFalse(NoticeFilter.matches(twelfthJob, biharTenthProfile, "latest_job", "", showAllPortals = false))
        assertTrue(NoticeFilter.matches(twelfthJob, biharTenthProfile, "latest_job", "", showAllPortals = true))
    }

    @Test
    fun interleaveByOrganizationMixesSectorsAtTop() {
        val rrc1 = NoticeDto("1", "r1", "RRC 1", "RRC", "latest_job", "All-India", officialSourceUrl = "https://rrcer.org")
        val rrc2 = NoticeDto("2", "r2", "RRC 2", "RRC", "latest_job", "All-India", officialSourceUrl = "https://rrcer.org")
        val ibps1 = NoticeDto("3", "i1", "IBPS 1", "IBPS", "latest_job", "All-India", officialSourceUrl = "https://ibps.in")
        val ssc1 = NoticeDto("4", "s1", "SSC 1", "SSC", "latest_job", "All-India", officialSourceUrl = "https://ssc.gov.in")

        val mixed = NoticeFilter.interleaveByOrganization(listOf(rrc1, rrc2, ibps1, ssc1))
        assertEquals(listOf("1", "3", "4", "2"), mixed.map { it.id })
    }
}
