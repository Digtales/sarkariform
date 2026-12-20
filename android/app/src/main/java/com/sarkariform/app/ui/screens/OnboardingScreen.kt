package com.sarkariform.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sarkariform.app.R
import com.sarkariform.app.utils.AppLanguage
import com.sarkariform.app.utils.LocalAppStrings

private val STATES = listOf(
    "All-India",
    "Bihar",
    "Uttar Pradesh",
    "Jharkhand",
    "Rajasthan",
    "Madhya Pradesh",
    "Maharashtra",
    "Delhi"
)

private val QUALIFICATIONS = listOf(
    "10th",
    "12th",
    "ITI",
    "Diploma",
    "Graduate",
    "Engineering"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialState: String,
    initialQualification: String,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onContinue: (state: String, qualification: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedState by remember { mutableStateOf(initialState) }
    var selectedQual by remember { mutableStateOf(initialQualification) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.White)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.sarkariform_logo),
                contentDescription = strings.appTitle,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            )
            OutlinedButton(onClick = onToggleLanguage) {
                Text(if (currentLanguage == AppLanguage.EN) "हिंदी" else "English")
            }
        }
        Text(
            text = strings.appTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = strings.onboardingSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = strings.selectStateHeading,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            STATES.forEach { state ->
                FilterChip(
                    selected = selectedState == state,
                    onClick = { selectedState = state },
                    label = { Text(state) }
                )
            }
        }

        Text(
            text = strings.selectQualHeading,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUALIFICATIONS.forEach { qual ->
                FilterChip(
                    selected = selectedQual == qual,
                    onClick = { selectedQual = qual },
                    label = { Text(qual) }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            )
        ) {
            Text(
                text = strings.disclaimerNote,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { onContinue(selectedState, selectedQual) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("${strings.showFeedCta} ($selectedState • $selectedQual)")
        }
    }
}
