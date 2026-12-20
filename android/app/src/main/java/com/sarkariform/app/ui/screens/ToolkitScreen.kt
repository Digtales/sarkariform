package com.sarkariform.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sarkariform.app.data.model.PhotoPreset
import com.sarkariform.app.ui.ads.AdPlacementController
import com.sarkariform.app.utils.AgeCalculationResult
import com.sarkariform.app.utils.AgeCalculator
import com.sarkariform.app.utils.ImageResizer
import com.sarkariform.app.utils.LocalAppStrings
import com.sarkariform.app.utils.PhotoStampOptions
import com.sarkariform.app.utils.ResizedImageResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ToolkitScreen(
    presets: List<PhotoPreset>,
    adController: AdPlacementController
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = strings.toolkitHeader,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.tabPhotoResizer) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.tabAgeCalc) }
            )
        }

        when (selectedTab) {
            0 -> PhotoResizerTab(presets = presets, adController = adController)
            1 -> AgeCalculatorTab()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoResizerTab(
    presets: List<PhotoPreset>,
    adController: AdPlacementController
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var selectedPreset by remember(presets) { mutableStateOf(presets.firstOrNull()) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var addNameDateStamp by remember { mutableStateOf(false) }
    var candidateName by remember { mutableStateOf("") }
    var photoDateText by remember {
        mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")))
    }
    var resizedResult by remember { mutableStateOf<ResizedImageResult?>(null) }

    LaunchedEffect(selectedUri, selectedPreset, addNameDateStamp, candidateName, photoDateText) {
        val uri = selectedUri ?: return@LaunchedEffect
        val preset = selectedPreset ?: return@LaunchedEffect
        ImageResizer.resizeAndCompress(
            context = context,
            sourceUri = uri,
            preset = preset,
            stampOptions = PhotoStampOptions(
                enabled = addNameDateStamp,
                candidateName = candidateName,
                photoDateText = photoDateText
            )
        )
            .onSuccess { resizedResult = it }
            .onFailure {
                Toast.makeText(context, it.message ?: "Failed to process image", Toast.LENGTH_SHORT).show()
            }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = strings.selectPresetHeading,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = selectedPreset?.id == preset.id,
                    onClick = {
                        selectedPreset = preset
                        resizedResult = null
                    },
                    label = {
                        Text("${preset.examName.substringBefore(" ")} ${preset.docType.uppercase()} (${preset.minKb}-${preset.maxKb}KB)")
                    }
                )
            }
        }

        selectedPreset?.let { preset ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(preset.examName, fontWeight = FontWeight.Bold)
                    Text("Target Size: ${preset.minKb} KB – ${preset.maxKb} KB")
                    Text("Dimensions: ${preset.widthPx} × ${preset.heightPx} px (${preset.dpi} DPI)")
                    Text(preset.notes, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (preset.docType == "photo") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.stampToggleTitle,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.stampToggleSubtitle,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = addNameDateStamp,
                                onCheckedChange = { addNameDateStamp = it }
                            )
                        }
                        if (addNameDateStamp) {
                            OutlinedTextField(
                                value = candidateName,
                                onValueChange = { candidateName = it },
                                label = { Text("Candidate Name") },
                                placeholder = { Text("e.g. RAHUL KUMAR") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = photoDateText,
                                onValueChange = { photoDateText = it },
                                label = { Text("Date of Photo (DD-MM-YYYY)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                pickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(strings.selectGalleryCta)
        }

        resizedResult?.let { result ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        bitmap = result.previewBitmap.asImageBitmap(),
                        contentDescription = "Resized preview",
                        modifier = Modifier.height(140.dp)
                    )
                    Text(
                        text = "Compressed Size: ${"%.1f".format(result.sizeKb)} KB • ${result.widthPx}×${result.heightPx}px",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (result.withinTargetRange) {
                            "Exact KB requirement matched! (JPEG Quality: ${result.qualityUsed}%)"
                        } else {
                            "Closest achievable size (JPEG Quality: ${result.qualityUsed}%)"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            adController.onRewardedSaveRequested {
                                val prefix = selectedPreset?.id ?: "sarkari_photo"
                                ImageResizer.saveJpegToGallery(context, result.bytes, prefix)
                                    .onSuccess {
                                        Toast.makeText(
                                            context,
                                            "Saved to Pictures/SarkariForm!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            it.message ?: "Save failed",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.saveExactKbCta)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgeCalculatorTab() {
    val strings = LocalAppStrings.current
    var dobText by remember { mutableStateOf("2002-05-10") }
    var cutoffText by remember { mutableStateOf("${LocalDate.now().year}-08-01") }
    var minAgeText by remember { mutableStateOf("18") }
    var maxAgeText by remember { mutableStateOf("27") }
    var result by remember { mutableStateOf<AgeCalculationResult?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = strings.ageCalcHeading,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = dobText,
            onValueChange = { dobText = it },
            label = { Text("Date of Birth (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = cutoffText,
            onValueChange = { cutoffText = it },
            label = { Text("Exam Cut-off Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = minAgeText,
                onValueChange = { minAgeText = it },
                label = { Text("Min Age") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = maxAgeText,
                onValueChange = { maxAgeText = it },
                label = { Text("Max Age") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Button(
            onClick = {
                runCatching {
                    val dob = LocalDate.parse(dobText.trim())
                    val cutoff = LocalDate.parse(cutoffText.trim())
                    AgeCalculator.calculate(
                        dob = dob,
                        cutoffDate = cutoff,
                        minAge = minAgeText.trim().toIntOrNull(),
                        maxAge = maxAgeText.trim().toIntOrNull()
                    )
                }.onSuccess {
                    result = it
                    errorText = null
                }.onFailure {
                    errorText = "Enter valid dates in YYYY-MM-DD format (Cut-off >= DOB)."
                    result = null
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(strings.calculateAgeCta)
        }

        errorText?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        result?.let { ageRes ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = ageRes.formatted,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ageRes.eligibilityReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ageRes.isEligible == false) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        }
                    )
                }
            }
        }
    }
}
