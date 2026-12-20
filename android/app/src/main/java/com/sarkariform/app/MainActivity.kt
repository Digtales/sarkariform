package com.sarkariform.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sarkariform.app.ui.ads.AdPlacementController
import com.sarkariform.app.ui.screens.HomeFeedScreen
import com.sarkariform.app.ui.screens.NoticeDetailScreen
import com.sarkariform.app.ui.screens.OfficialPortalWebViewScreen
import com.sarkariform.app.ui.screens.OnboardingScreen
import com.sarkariform.app.ui.screens.SavedExamsScreen
import com.sarkariform.app.ui.screens.ToolkitScreen
import com.sarkariform.app.ui.theme.SarkariFormTheme
import com.sarkariform.app.ui.viewmodel.MainViewModel
import com.sarkariform.app.utils.AppLanguage
import com.sarkariform.app.utils.LocalAppStrings
import com.sarkariform.app.utils.SarkariStrings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SarkariFormTheme {
                SarkariRoot()
            }
        }
    }
}

private enum class BottomTab(val label: String) {
    FEED("Jobs & Alerts"),
    SAVED("Saved"),
    TOOLKIT("Toolkit")
}

@Composable
private fun SarkariRoot(vm: MainViewModel = viewModel()) {
    val profile by vm.userProfile.collectAsStateWithLifecycle()
    val notices by vm.filteredNotices.collectAsStateWithLifecycle()
    val savedExams by vm.savedExams.collectAsStateWithLifecycle()
    val savedIds by vm.savedIds.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val showAllPortals by vm.showAllPortals.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val photoPresets by vm.photoPresets.collectAsStateWithLifecycle()

    val adController = remember { AdPlacementController() }
    var currentTab by remember { mutableStateOf(BottomTab.FEED) }
    var selectedNoticeId by remember { mutableStateOf<String?>(null) }
    var portalSession by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingOnboarding by remember { mutableStateOf(false) }

    val activeProfile = profile
    if (activeProfile == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val currentLang = AppLanguage.fromCode(activeProfile.languageCode)
    val strings = remember(currentLang) { SarkariStrings.forLanguage(currentLang) }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        if (!activeProfile.onboardingCompleted || editingOnboarding) {
            OnboardingScreen(
                initialState = activeProfile.state,
                initialQualification = activeProfile.qualification,
                currentLanguage = currentLang,
                onToggleLanguage = vm::toggleLanguage,
                onContinue = { state, qual ->
                    vm.completeOnboarding(state, qual)
                    editingOnboarding = false
                }
            )
            return@CompositionLocalProvider
        }

        val activePortal = portalSession
        if (activePortal != null) {
            OfficialPortalWebViewScreen(
                initialUrl = activePortal.first,
                portalTitle = activePortal.second,
                onBack = { portalSession = null },
                onOpenToolkit = {
                    portalSession = null
                    selectedNoticeId = null
                    currentTab = BottomTab.TOOLKIT
                }
            )
            return@CompositionLocalProvider
        }

        val detailId = selectedNoticeId
        if (detailId != null) {
            NoticeDetailScreen(
                noticeId = detailId,
                isSaved = savedIds.contains(detailId),
                adController = adController,
                loadNotice = { vm.getNoticeDetail(it) },
                onBack = { selectedNoticeId = null },
                onToggleBookmark = { vm.toggleBookmark(it) },
                onOpenInAppPortal = { url, title -> portalSession = url to title }
            )
            return@CompositionLocalProvider
        }

        Scaffold(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = currentTab == BottomTab.FEED,
                        onClick = { currentTab = BottomTab.FEED },
                        icon = { Icon(Icons.Default.Work, contentDescription = null) },
                        label = { Text(strings.navJobs) }
                    )
                    NavigationBarItem(
                        selected = currentTab == BottomTab.SAVED,
                        onClick = { currentTab = BottomTab.SAVED },
                        icon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                        label = { Text("${strings.navSaved} (${savedExams.size})") }
                    )
                    NavigationBarItem(
                        selected = currentTab == BottomTab.TOOLKIT,
                        onClick = { currentTab = BottomTab.TOOLKIT },
                        icon = { Icon(Icons.Default.Build, contentDescription = null) },
                        label = { Text(strings.navToolkit) }
                    )
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                when (currentTab) {
                    BottomTab.FEED -> HomeFeedScreen(
                        profile = activeProfile,
                        notices = notices,
                        savedIds = savedIds,
                        selectedCategory = selectedCategory,
                        showAllPortals = showAllPortals,
                        searchQuery = searchQuery,
                        isRefreshing = isRefreshing,
                        statusMessage = statusMessage,
                        currentLanguage = currentLang,
                        onToggleLanguage = vm::toggleLanguage,
                        onSetShowAllPortals = vm::setShowAllPortals,
                        onSelectCategory = vm::selectCategory,
                        onSearchChange = vm::updateSearchQuery,
                        onRefresh = { vm.refreshFeed() },
                        onChangeFilterClick = { editingOnboarding = true },
                        onNoticeClick = { selectedNoticeId = it },
                        onToggleBookmark = vm::toggleBookmark,
                        onOpenToolkitClick = { currentTab = BottomTab.TOOLKIT }
                    )
                    BottomTab.SAVED -> SavedExamsScreen(
                        savedExams = savedExams,
                        onNoticeClick = { selectedNoticeId = it },
                        onUpdateStage = vm::updateSavedStage
                    )
                    BottomTab.TOOLKIT -> ToolkitScreen(
                        presets = photoPresets,
                        adController = adController
                    )
                }
            }
        }
    }
}
