package com.sarkariform.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.DirectionsRailway
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class JobSector(val badgeLabel: String) {
    RAILWAY("RAILWAY"),
    BANKING("BANKING"),
    DEFENCE_POLICE("DEFENCE & POLICE"),
    CIVIL_SERVICES("CIVIL SERVICES"),
    SSC_CENTRAL("SSC CENTRAL"),
    STATE_GOVT("STATE GOVT"),
    GENERAL("GOVT EXAM")
}

data class SectorVisualStyle(
    val sector: JobSector,
    val accentColor: Color,
    val bgStart: Color,
    val bgEnd: Color,
    val chipBg: Color,
    val borderTint: Color,
    val icon: ImageVector
)

object SectorStyler {
    private fun containsWord(text: String, words: List<String>): Boolean {
        return words.any { word ->
            Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(text)
        }
    }

    fun detectSector(organization: String, title: String, state: String): JobSector {
        val text = "$organization $title".lowercase()
        return when {
            containsWord(text, listOf("rrb", "rrc", "railway", "railways", "loco pilot", "ntpc", "rpf", "act apprentice")) ->
                JobSector.RAILWAY
            containsWord(text, listOf("ibps", "sbi", "rbi", "bank", "banking", "nabard", "lic")) ->
                JobSector.BANKING
            containsWord(
                text,
                listOf("police", "uppbpb", "upprpb", "defence", "defense", "army", "navy", "air force", "nda", "cds", "bsf", "crpf", "cisf", "constable", "havaldar")
            ) ->
                JobSector.DEFENCE_POLICE
            containsWord(text, listOf("upsc", "ias", "ips", "civil services")) ->
                JobSector.CIVIL_SERVICES
            containsWord(text, listOf("ssc", "staff selection")) && !state.equals("Bihar", ignoreCase = true) ->
                JobSector.SSC_CENTRAL
            !state.equals("All-India", ignoreCase = true) || containsWord(text, listOf("bssc", "bpsc", "jssc", "uppsc", "rpsc")) ->
                JobSector.STATE_GOVT
            else -> JobSector.GENERAL
        }
    }

    fun styleFor(organization: String, title: String, state: String): SectorVisualStyle {
        return when (detectSector(organization, title, state)) {
            JobSector.RAILWAY -> SectorVisualStyle(
                sector = JobSector.RAILWAY,
                accentColor = Color(0xFF0369A1),
                bgStart = Color(0xFFF0F9FF),
                bgEnd = Color(0xFFE0F2FE),
                chipBg = Color(0xFFE0F2FE),
                borderTint = Color(0xFFBAE6FD),
                icon = Icons.Default.DirectionsRailway
            )
            JobSector.BANKING -> SectorVisualStyle(
                sector = JobSector.BANKING,
                accentColor = Color(0xFF047857),
                bgStart = Color(0xFFECFDF5),
                bgEnd = Color(0xFFD1FAE5),
                chipBg = Color(0xFFD1FAE5),
                borderTint = Color(0xFFA7F3D0),
                icon = Icons.Default.AccountBalance
            )
            JobSector.DEFENCE_POLICE -> SectorVisualStyle(
                sector = JobSector.DEFENCE_POLICE,
                accentColor = Color(0xFFB45309),
                bgStart = Color(0xFFFFFBEB),
                bgEnd = Color(0xFFFEF3C7),
                chipBg = Color(0xFFFEF3C7),
                borderTint = Color(0xFFFDE68A),
                icon = Icons.Default.Shield
            )
            JobSector.CIVIL_SERVICES -> SectorVisualStyle(
                sector = JobSector.CIVIL_SERVICES,
                accentColor = Color(0xFF6D28D9),
                bgStart = Color(0xFFF5F3FF),
                bgEnd = Color(0xFFEDE9FE),
                chipBg = Color(0xFFEDE9FE),
                borderTint = Color(0xFFDDD6FE),
                icon = Icons.Default.WorkspacePremium
            )
            JobSector.SSC_CENTRAL -> SectorVisualStyle(
                sector = JobSector.SSC_CENTRAL,
                accentColor = Color(0xFF3730A3),
                bgStart = Color(0xFFEEF2FF),
                bgEnd = Color(0xFFE0E7FF),
                chipBg = Color(0xFFE0E7FF),
                borderTint = Color(0xFFC7D2FE),
                icon = Icons.Default.AssignmentTurnedIn
            )
            JobSector.STATE_GOVT -> SectorVisualStyle(
                sector = JobSector.STATE_GOVT,
                accentColor = Color(0xFF0F766E),
                bgStart = Color(0xFFF0FDFA),
                bgEnd = Color(0xFFCCFBF1),
                chipBg = Color(0xFFCCFBF1),
                borderTint = Color(0xFF99F6E4),
                icon = Icons.Default.LocationCity
            )
            JobSector.GENERAL -> SectorVisualStyle(
                sector = JobSector.GENERAL,
                accentColor = Color(0xFF1E3A8A),
                bgStart = Color(0xFFF8FAFC),
                bgEnd = Color(0xFFEFF6FF),
                chipBg = Color(0xFFE2E8F0),
                borderTint = Color(0xFFCBD5E1),
                icon = Icons.Default.WorkOutline
            )
        }
    }
}
