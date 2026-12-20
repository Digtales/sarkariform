package com.sarkariform.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sarkariform.app.data.local.PreferencesManager
import com.sarkariform.app.data.local.SarkariDatabase
import com.sarkariform.app.data.local.SavedExamEntity
import com.sarkariform.app.data.model.ExamTrackingStage
import com.sarkariform.app.data.model.NoticeDto
import com.sarkariform.app.data.model.PhotoPreset
import com.sarkariform.app.data.model.UserProfile
import com.sarkariform.app.data.remote.RetrofitClient
import com.sarkariform.app.data.repository.SarkariRepository
import com.sarkariform.app.notifications.DeadlineReminderScheduler
import com.sarkariform.app.utils.NoticeFilter
import com.sarkariform.app.utils.TopicHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesManager(application)
    private val dao = SarkariDatabase.getInstance(application).noticeDao()
    private val repo = SarkariRepository(dao = dao, api = RetrofitClient.api)

    val userProfile: StateFlow<UserProfile?> = prefs.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val savedExams: StateFlow<List<SavedExamEntity>> = repo.observeSavedExams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedIds: StateFlow<Set<String>> = repo.observeSavedIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _selectedCategory = MutableStateFlow("latest_job")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _showAllPortals = MutableStateFlow(false)
    val showAllPortals: StateFlow<Boolean> = _showAllPortals.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _photoPresets = MutableStateFlow(SarkariRepository.defaultPhotoPresets())
    val photoPresets: StateFlow<List<PhotoPreset>> = _photoPresets.asStateFlow()

    private val _subscribedTopics = MutableStateFlow<List<String>>(emptyList())
    val subscribedTopics: StateFlow<List<String>> = _subscribedTopics.asStateFlow()

    val filteredNotices: StateFlow<List<NoticeDto>> = combine(
        repo.observeCachedNotices(),
        prefs.userProfile,
        _selectedCategory,
        _searchQuery,
        _showAllPortals
    ) { allNotices, profile, category, query, showAll ->
        val matched = allNotices.filter { notice ->
            NoticeFilter.matches(
                notice = notice,
                profile = profile,
                category = category,
                query = query,
                showAllPortals = showAll
            )
        }
        NoticeFilter.interleaveByOrganization(matched)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _photoPresets.value = repo.fetchPhotoPresets()
        }
        viewModelScope.launch {
            prefs.userProfile.collect { profile ->
                if (profile.onboardingCompleted) {
                    _subscribedTopics.value = TopicHelper.buildUserTopics(
                        profile.state,
                        profile.qualification
                    )
                    refreshFeed(triggerLiveScrape = false)
                }
            }
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setShowAllPortals(showAll: Boolean) {
        _showAllPortals.value = showAll
    }

    fun toggleShowAllPortals() {
        _showAllPortals.value = !_showAllPortals.value
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun completeOnboarding(state: String, qualification: String) {
        viewModelScope.launch {
            prefs.saveOnboarding(state, qualification)
            _showAllPortals.value = false
            _subscribedTopics.value = TopicHelper.buildUserTopics(state, qualification)
            refreshFeed(triggerLiveScrape = false)
        }
    }

    fun toggleLanguage() {
        val current = userProfile.value?.languageCode ?: "en"
        val next = if (current == "hi") "en" else "hi"
        viewModelScope.launch {
            prefs.setLanguage(next)
        }
    }

    fun refreshFeed(triggerLiveScrape: Boolean = true) {
        viewModelScope.launch {
            _isRefreshing.value = true
            // Fetch all live synced notices from backend and apply personalized filtering client-side
            val result = repo.refreshFromBackend(
                state = null,
                qualification = null,
                triggerLiveScrape = triggerLiveScrape
            )
            _statusMessage.value = if (result.isFailure) {
                "OFFLINE_CACHE"
            } else {
                null
            }
            _isRefreshing.value = false
        }
    }

    fun toggleBookmark(notice: NoticeDto) {
        viewModelScope.launch {
            val currentlySaved = savedIds.value.contains(notice.id)
            repo.toggleBookmark(notice, currentlySaved)
            val appCtx = getApplication<Application>()
            if (currentlySaved) {
                DeadlineReminderScheduler.cancelForExam(appCtx, notice.id)
            } else {
                DeadlineReminderScheduler.scheduleForSavedExam(
                    context = appCtx,
                    noticeId = notice.id,
                    title = notice.title,
                    applyEndIso = notice.importantDates.applyEnd
                )
            }
        }
    }

    fun updateSavedStage(noticeId: String, stage: ExamTrackingStage) {
        viewModelScope.launch {
            repo.updateTrackingStage(noticeId, stage)
        }
    }

    suspend fun getNoticeDetail(noticeId: String): NoticeDto? = repo.getNoticeById(noticeId)
}
