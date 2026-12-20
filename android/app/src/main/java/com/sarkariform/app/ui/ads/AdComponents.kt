package com.sarkariform.app.ui.ads

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Official Google AdMob Test Unit IDs for safe development.
 * Replace with production Ad Unit IDs before Play Store release.
 */
object AdUnitIds {
    const val BANNER = "ca-app-pub-3940256099942544/6300978111"
    const val NATIVE = "ca-app-pub-3940256099942544/2247696110"
    const val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val REWARDED = "ca-app-pub-3940256099942544/5224354917"
}

/**
 * Frequency-capped ad controller:
 * - Interstitial triggers at most once every 3 PDF/Notice opens to keep retention high.
 * - Rewarded triggers when user saves Exact KB compressed Photo/Signature.
 */
class AdPlacementController {
    private var pdfOpenCount = 0

    fun onOpenOfficialPdfOrNotice(onProceed: () -> Unit): Boolean {
        pdfOpenCount += 1
        val shouldShowInterstitial = (pdfOpenCount % 3 == 0)
        // Hook: If Google Mobile Ads InterstitialAd is loaded and shouldShowInterstitial == true,
        // show interstitial and call onProceed() inside FullScreenContentCallback.onAdDismissedFullScreenContent.
        onProceed()
        return shouldShowInterstitial
    }

    fun onRewardedSaveRequested(onRewardEarned: () -> Unit) {
        // Hook: Present AdMob RewardedAd (AdUnitIds.REWARDED) and invoke onRewardEarned() in OnUserEarnedRewardListener.
        onRewardEarned()
    }
}

@Composable
fun FeedNativeAdCard(
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text("Sponsored • Ad", style = MaterialTheme.typography.labelSmall) }
                )
                Text(
                    text = "Exam Prep Partner",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SSC, Railway & State PSC Mock Test Pass",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Practice Hindi & English previous year papers with All-India rank.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onActionClick) {
                Text("Explore Test Series")
            }
        }
    }
}
