package com.sarkariform.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sarkariform.app.data.model.NoticeDto
import com.sarkariform.app.ui.ads.AdPlacementController
import com.sarkariform.app.ui.theme.SectorStyler
import com.sarkariform.app.utils.LocalAppStrings
import com.sarkariform.app.utils.ShareFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeDetailScreen(
    noticeId: String,
    isSaved: Boolean,
    adController: AdPlacementController,
    loadNotice: suspend (String) -> NoticeDto?,
    onBack: () -> Unit,
    onToggleBookmark: (NoticeDto) -> Unit,
    onOpenInAppPortal: (url: String, title: String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var notice by remember { mutableStateOf<NoticeDto?>(null) }

    LaunchedEffect(noticeId) {
        notice = loadNotice(noticeId)
    }

    fun openPortalInsideApp(url: String, title: String) {
        adController.onOpenOfficialPdfOrNotice {
            onOpenInAppPortal(url, title)
        }
    }

    fun openExternalUrl(url: String) {
        adController.onOpenOfficialPdfOrNotice {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = { Text("Exam Details", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    notice?.let { item ->
                        IconButton(onClick = { ShareFormatter.shareOnWhatsApp(context, item) }) {
                            Icon(Icons.Default.Share, contentDescription = "Share on WhatsApp")
                        }
                        IconButton(onClick = { onToggleBookmark(item) }) {
                            Icon(
                                if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        val item = notice
        if (item == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp)
            ) {
                Text("Loading notice details...")
            }
        } else {
            val sectorStyle = SectorStyler.styleFor(item.organization, item.title, item.state)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Modern light sector-themed hero banner
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, sectorStyle.borderTint),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(sectorStyle.bgStart, Color.White)
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(sectorStyle.chipBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = sectorStyle.icon,
                                    contentDescription = null,
                                    tint = sectorStyle.accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sectorStyle.sector.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = sectorStyle.accentColor
                                )
                                Text(
                                    text = item.organization,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF334155)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, sectorStyle.borderTint)
                            ) {
                                Text(
                                    text = item.state,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sectorStyle.accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (item.vacanciesCount != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = sectorStyle.bgEnd
                            ) {
                                Text(
                                    text = "Total Vacancies: ${item.vacanciesCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = sectorStyle.accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Important Dates
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Important Dates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        item.importantDates.applyStart?.let { Text("Apply Start: $it", style = MaterialTheme.typography.bodyMedium) }
                        item.importantDates.applyEnd?.let {
                            Text(
                                "Last Date: $it",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        item.importantDates.examDate?.let { Text("Exam Date: $it", style = MaterialTheme.typography.bodyMedium) }
                        item.importantDates.admitCardDate?.let { Text("Admit Card: $it", style = MaterialTheme.typography.bodyMedium) }
                        item.importantDates.resultDate?.let { Text("Result: $it", style = MaterialTheme.typography.bodyMedium) }
                    }
                }

                // Eligibility & Fee
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Eligibility & Application Fee", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Qualifications: ${item.qualifications.joinToString(", ")}")
                        val minAge = item.ageLimit.minAge?.toString() ?: "N/A"
                        val maxAge = item.ageLimit.maxAge?.toString() ?: "N/A"
                        Text("Age Limit: $minAge to $maxAge Years")
                        if (item.applicationFee.isNotBlank()) {
                            Text("Fee: ${item.applicationFee}")
                        }
                    }
                }

                // Exam Timeline
                if (item.timelineEvents.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Exam Timeline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            item.timelineEvents.forEach { step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (step.status == "active") sectorStyle.accentColor else Color(0xFFCBD5E1)
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(step.stage, fontWeight = FontWeight.Medium)
                                    }
                                    Text(
                                        text = step.dateLabel ?: step.status.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = sectorStyle.accentColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Official Action Buttons (opens inside app portal browser)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            openPortalInsideApp(
                                item.applyUrl ?: item.officialSourceUrl,
                                item.organization
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.applyInsideApp)
                    }
                    item.notificationPdfUrl?.let { pdfUrl ->
                        OutlinedButton(
                            onClick = { openPortalInsideApp(pdfUrl, "${item.organization} PDF") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Official PDF")
                        }
                    }
                }

                // Prominent 1-Tap WhatsApp Viral Share Button
                Button(
                    onClick = { ShareFormatter.shareOnWhatsApp(context, item) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF047857),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.shareWhatsAppCta)
                }

                // Affiliate Study Books / Test Series
                if (item.affiliateResources.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Recommended Books & Mock Tests", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            item.affiliateResources.forEach { res ->
                                OutlinedButton(
                                    onClick = { openExternalUrl(res.url) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${res.provider}: ${res.title}")
                                }
                            }
                        }
                    }
                }

                // Mandatory Legal Disclaimer + Official Source
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
                    border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Official Source & Disclaimer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF9A3412))
                        Text("Official Portal: ${item.officialSourceUrl}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = item.disclaimer.ifBlank { strings.legalFooter },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF7C2D12)
                        )
                    }
                }
            }
        }
    }
}
