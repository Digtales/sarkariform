package com.sarkariform.app.utils

import android.content.Context
import android.content.Intent
import com.sarkariform.app.BuildConfig
import com.sarkariform.app.data.model.NoticeDto

object ShareFormatter {
    fun formatWhatsAppNotice(
        notice: NoticeDto,
        playStoreUrl: String = BuildConfig.PLAY_STORE_URL
    ): String {
        val qualLabel = if (notice.qualifications.isNotEmpty()) {
            notice.qualifications.joinToString(", ")
        } else {
            "Check Notification"
        }
        val lastDate = notice.importantDates.applyEnd ?: notice.importantDates.examDate ?: "See Official Notice"
        val postsLine = notice.vacanciesCount?.let { "\nPosts: $it" } ?: ""

        return buildString {
            append("*${notice.title}*\n")
            append("Org: ${notice.organization}")
            append(postsLine)
            append("\nQualification: $qualLabel")
            append("\nLast Date: $lastDate")
            append("\nOfficial Link: ${notice.officialSourceUrl}")
            append("\n\nFree Job Alerts, Admit Card & Exam Photo Resizer App:\n$playStoreUrl")
        }
    }

    /**
     * Opens WhatsApp directly when installed (or WhatsApp Business),
     * falling back to the system share sheet otherwise.
     */
    fun shareOnWhatsApp(context: Context, notice: NoticeDto) {
        val shareText = formatWhatsAppNotice(notice)
        val pm = context.packageManager
        val whatsAppPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            if (whatsAppPkg != null) {
                setPackage(whatsAppPkg)
            }
        }

        if (whatsAppPkg != null) {
            runCatching { context.startActivity(intent) }.onFailure {
                context.startActivity(Intent.createChooser(intent.setPackage(null), "Share Job on WhatsApp"))
            }
        } else {
            context.startActivity(Intent.createChooser(intent, "Share Exam Notice"))
        }
    }
}
