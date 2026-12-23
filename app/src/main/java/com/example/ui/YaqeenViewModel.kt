
package com.example.ui

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DefaultIslamicContent
import com.example.data.PreferencesRepository
import com.example.data.YaqeenFirestoreRepository
import com.example.localization.getStrings
import com.example.model.AppConfig
import com.example.model.AppLanguage
import com.example.model.AppTranslationOverride
import com.example.model.CityOption
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import com.example.model.DhikrProgress
import com.example.model.DhikrSubcategory
import com.example.model.FeaturedItem
import com.example.model.MediaItem
import com.example.model.NotificationPreferences
import com.example.model.PrayerRuling
import com.example.model.QuranCatalogItem
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.notifications.NotificationScheduler
import com.example.notifications.PrayerScheduleRefreshReceiver
import com.example.util.IslamicCalendarAndPrayerCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class YaqeenViewModel(
    private val appContext: Context,
    private val prefsRepo: PreferencesRepository,
    private val firestoreRepo: YaqeenFirestoreRepository,
    private val currentUserId: String
) : ViewModel() {

    val isGuest: Boolean get() = currentUserId.isBlank()

    private val _isOwner = MutableStateFlow(false)
    val isOwner: StateFlow<Boolean> = _isOwner.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val language: StateFlow<AppLanguage> = prefsRepo.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.AR)

    val themeMode: StateFlow<ThemeMode> = prefsRepo.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.AUTO)

    val selectedCity: StateFlow<CityOption> = prefsRepo.selectedCityFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.cities.first()
        )

    val notificationPrefs: StateFlow<NotificationPreferences> =
        prefsRepo.notificationPrefsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            NotificationPreferences()
        )

    private val firestoreConfigs: Flow<List<AppConfig>> = safeObserve(
        flowProvider = { firestoreRepo.observeAppConfigs(currentUserId) },
        fallback = emptyList()
    )

    private val firestoreFeatured: Flow<List<FeaturedItem>> = safeObserve(
        flowProvider = { firestoreRepo.observeFeaturedItems(currentUserId) },
        fallback = emptyList()
    )

    private val firestoreCategories: Flow<List<DhikrCategory>> = safeObserve(
        flowProvider = { firestoreRepo.observeDhikrCategories(currentUserId) },
        fallback = emptyList()
    )

    private val firestoreSubcategories: Flow<List<DhikrSubcategory>> = safeObserve(
        flowProvider = { firestoreRepo.observeDhikrSubcategories(currentUserId) },
        fallback = emptyList()
    )

    private val firestoreDhikrItems: Flow<List<DhikrItem>> = safeObserve(
        flowProvider = { firestoreRepo.observeDhikrItems(currentUserId) },
        fallback = emptyList()
    )

    private val firestoreRulings: Flow<List<PrayerRuling>> = safeObserve(
        flowProvider = { firestoreRepo.observePrayerRulings(currentUserId) },
        fallback = emptyList()
    )

    private val firestoreQuranCatalog: Flow<List<QuranCatalogItem>> = safeObserve(
        flowProvider = { firestoreRepo.observeQuranCatalog(currentUserId) },
        fallback = emptyList()
    )

    val translations: StateFlow<List<AppTranslationOverride>> = safeObserve(
        flowProvider = { firestoreRepo.observeTranslations(currentUserId) },
        fallback = emptyList()
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mediaItems: StateFlow<List<MediaItem>> = safeObserve(
        flowProvider = { firestoreRepo.observeMediaItems(currentUserId) },
        fallback = emptyList()
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userProfile: StateFlow<UserProfile?> = safeObserve(
        flowProvider = { firestoreRepo.observeUserProfile(currentUserId) },
        fallback = null
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val cloudDhikrProgress: Flow<List<DhikrProgress>> = safeObserve(
        flowProvider = { firestoreRepo.observeDhikrProgress(currentUserId) },
        fallback = emptyList()
    )

    val homeConfig: StateFlow<AppConfig> = firestoreConfigs
        .combine(flowOf(DefaultIslamicContent.defaultHomeConfig)) { list, default ->
            list.firstOrNull { it.configType == "home" || it.id == "home" } ?: default
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultHomeConfig
        )

    val aboutConfig: StateFlow<AppConfig> = firestoreConfigs
        .combine(flowOf(DefaultIslamicContent.defaultAboutConfig)) { list, default ->
            list.firstOrNull { it.configType == "about" || it.id == "about" } ?: default
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultAboutConfig
        )

    val featuredItems: StateFlow<List<FeaturedItem>> = firestoreFeatured
        .combine(flowOf(DefaultIslamicContent.defaultFeaturedItems)) { cloud, defaults ->
            if (cloud.isEmpty()) defaults else cloud.sortedBy { it.sortOrder }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultFeaturedItems
        )

    val dhikrCategories: StateFlow<List<DhikrCategory>> = firestoreCategories
        .combine(flowOf(DefaultIslamicContent.defaultDhikrCategories)) { cloud, defaults ->
            if (cloud.isEmpty()) defaults else cloud.sortedBy { it.sortOrder }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultDhikrCategories
        )

    val dhikrSubcategories: StateFlow<List<DhikrSubcategory>> = firestoreSubcategories
        .combine(flowOf(DefaultIslamicContent.defaultDhikrSubcategories)) { cloud, defaults ->
            if (cloud.isEmpty()) defaults else cloud.sortedBy { it.sortOrder }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultDhikrSubcategories
        )

    val dhikrItems: StateFlow<List<DhikrItem>> = firestoreDhikrItems
        .combine(flowOf(DefaultIslamicContent.defaultDhikrItems)) { cloud, defaults ->
            if (cloud.isEmpty()) defaults else cloud.sortedBy { it.sortOrder }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultDhikrItems
        )

    val prayerRulings: StateFlow<List<PrayerRuling>> = firestoreRulings
        .combine(flowOf(DefaultIslamicContent.defaultPrayerRulings)) { cloud, defaults ->
            if (cloud.isEmpty()) defaults else cloud.sortedBy { it.sortOrder }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultPrayerRulings
        )

    val quranCatalog: StateFlow<List<QuranCatalogItem>> = firestoreQuranCatalog
        .combine(flowOf(DefaultIslamicContent.defaultQuranCatalog)) { cloud, defaults ->
            if (cloud.isEmpty()) defaults else cloud.sortedBy { it.sortOrder }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DefaultIslamicContent.defaultQuranCatalog
        )

    val dhikrCounts: StateFlow<Map<String, Int>> = if (currentUserId.isBlank()) {
        prefsRepo.guestDhikrCountsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())
    } else {
        cloudDhikrProgress
            .combine(prefsRepo.guestDhikrCountsFlow) { cloud, local ->
                local + cloud.associate { it.dhikrId to it.currentCount.toInt() }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())
    }

    init {
        // تشغيل مستقبل تحديث المواقيت لبدء جدولة التحديث اليومي.
        // بعد ذلك يتولى المستقبل تحديث المواقيت في الخلفية.
        appContext.applicationContext.sendBroadcast(
            Intent(
                appContext.applicationContext,
                PrayerScheduleRefreshReceiver::class.java
            ).apply {
                action = PrayerScheduleRefreshReceiver.ACTION_DAILY_REFRESH
            }
        )

        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                val user = Firebase.auth.currentUser

                if (user != null) {
                    firestoreRepo.ensureUserProfile(
                        uid = user.uid,
                        displayName = user.displayName ?: "مستخدم يقين",
                        email = user.email ?: "",
                        photoUrl = user.photoUrl?.toString() ?: ""
                    )
                }

                _isOwner.value = firestoreRepo.checkIsOwner()
            }
        }

        // مزامنة الإشعارات عند تغيير الإعدادات أو المدينة أو اللغة.
        viewModelScope.launch {
            combine(
                notificationPrefs,
                selectedCity,
                language
            ) { nPrefs, city, lang ->
                Triple(nPrefs, city, lang)
            }.collect { (nPrefs, city, lang) ->

                val strings = getStrings(lang)

                val schedule =
                    IslamicCalendarAndPrayerCalculator.calculateTodayPrayerSchedule(
                        latitude = city.latitude,
                        longitude = city.longitude,
                        timezoneHours = city.timezoneHours,
                        strings = strings
                    )

                NotificationScheduler.syncAllNotifications(
                    context = appContext,
                    prefs = nPrefs,
                    schedule = schedule,
                    lang = lang,
                    strings = strings
                )
            }
        }
    }

    private fun <T> safeObserve(
        flowProvider: () -> Flow<List<T>>,
        fallback: List<T>
    ): Flow<List<T>> {
        if (currentUserId.isBlank()) return flowOf(fallback)

        return flowProvider().catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()

            if (firestoreError == null && error is CancellationException) {
                throw error
            }

            Log.w(TAG, "Stream fallback triggered: ${(firestoreError ?: error).message}")
            emit(fallback)
        }
    }

    @JvmName("safeObserveSingle")
    private fun <T> safeObserve(
        flowProvider: () -> Flow<T?>,
        fallback: T?
    ): Flow<T?> {
        if (currentUserId.isBlank()) return flowOf(fallback)

        return flowProvider().catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()

            if (firestoreError == null && error is CancellationException) {
                throw error
            }

            Log.w(TAG, "Doc stream fallback: ${(firestoreError ?: error).message}")
            emit(fallback)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(lang)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun selectCity(city: CityOption) {
        viewModelScope.launch {
            val name = city.localizedName(language.value)

            prefsRepo.setLocation(
                city.id,
                name,
                city.latitude,
                city.longitude,
                city.timezoneHours
            )
        }
    }

    fun setCustomCoordinates(label: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            val tz = java.util.TimeZone.getDefault().rawOffset / 3600000.0

            prefsRepo.setLocation(
                "gps_location",
                label,
                lat,
                lon,
                tz
            )
        }
    }

    fun updateNotificationPrefs(
        transform: (NotificationPreferences) -> NotificationPreferences
    ) {
        viewModelScope.launch {
            prefsRepo.updateNotificationPrefs(transform)
        }
    }

    fun incrementDhikrCount(item: DhikrItem) {
        val current = dhikrCounts.value[item.id] ?: 0

        val next = if (
            item.targetCount > 0 &&
            current >= item.targetCount.toInt()
        ) {
            current
        } else {
            current + 1
        }

        val completed =
            if (item.targetCount > 0 && next >= item.targetCount.toInt()) 1 else 0

        viewModelScope.launch {
            prefsRepo.setGuestDhikrCount(item.id, next)

            if (currentUserId.isNotBlank()) {
                firestoreRepo.saveDhikrProgress(
                    currentUserId,
                    item.id,
                    next,
                    completed
                )
            }
        }
    }

    fun resetDhikrCount(item: DhikrItem) {
        viewModelScope.launch {
            prefsRepo.setGuestDhikrCount(item.id, 0)

            if (currentUserId.isNotBlank()) {
                firestoreRepo.saveDhikrProgress(
                    currentUserId,
                    item.id,
                    0,
                    0
                )
            }
        }
    }

    fun saveProfile(
        displayName: String,
        bio: String,
        city: String,
        successMsg: String
    ) {
        if (currentUserId.isBlank()) return

        viewModelScope.launch {
            val res = firestoreRepo.updateUserProfile(
                currentUserId,
                displayName,
                bio,
                city
            )

            _statusMessage.value =
                if (res.isSuccess) {
                    successMsg
                } else {
                    res.exceptionOrNull()?.localizedMessage
                }
        }
    }

    // --- OWNER CONTENT MANAGEMENT (Strict isOwner guard) ---

    private inline fun runOwnerAction(
        crossinline block: suspend () -> Result<Unit>
    ) {
        if (!_isOwner.value || currentUserId.isBlank()) {
            _statusMessage.value = "Owner permission required"
            return
        }

        viewModelScope.launch {
            val res = block()

            if (res.isFailure) {
                _statusMessage.value =
                    res.exceptionOrNull()?.localizedMessage ?: "Operation failed"
            }
        }
    }

    fun saveHomeConfig(config: AppConfig) = runOwnerAction {
        firestoreRepo.saveAppConfig(
            config.copy(id = "home", configType = "home")
        )
    }

    fun saveAboutConfig(config: AppConfig) = runOwnerAction {
        firestoreRepo.saveAppConfig(
            config.copy(id = "about", configType = "about")
        )
    }

    fun saveFeaturedItem(item: FeaturedItem) = runOwnerAction {
        firestoreRepo.saveFeaturedItem(item)
    }

    fun deleteFeaturedItem(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("featured_items", id)
    }

    fun saveDhikrCategory(cat: DhikrCategory) = runOwnerAction {
        seedAdhkarIfFirstCloudWrite()
        firestoreRepo.saveDhikrCategory(cat)
    }

    fun deleteDhikrCategory(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("dhikr_categories", id)
    }

    fun saveDhikrSubcategory(sub: DhikrSubcategory) = runOwnerAction {
        seedAdhkarIfFirstCloudWrite()
        firestoreRepo.saveDhikrSubcategory(sub)
    }

    fun deleteDhikrSubcategory(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("dhikr_subcategories", id)
    }

    fun saveDhikrItem(item: DhikrItem) = runOwnerAction {
        seedAdhkarIfFirstCloudWrite()
        firestoreRepo.saveDhikrItem(item)
    }

    fun deleteDhikrItem(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("dhikr_items", id)
    }

    fun savePrayerRuling(ruling: PrayerRuling) = runOwnerAction {
        if (prayerRulings.value === DefaultIslamicContent.defaultPrayerRulings) {
            DefaultIslamicContent.defaultPrayerRulings.forEach {
                firestoreRepo.savePrayerRuling(it)
            }
        }

        firestoreRepo.savePrayerRuling(ruling)
    }

    fun deletePrayerRuling(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("prayer_rulings", id)
    }

    fun saveQuranItem(item: QuranCatalogItem) = runOwnerAction {
        if (quranCatalog.value === DefaultIslamicContent.defaultQuranCatalog) {
            DefaultIslamicContent.defaultQuranCatalog.forEach {
                firestoreRepo.saveQuranItem(it)
            }
        }

        firestoreRepo.saveQuranItem(item)
    }

    fun deleteQuranItem(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("quran_items", id)
    }

    fun saveTranslation(item: AppTranslationOverride) = runOwnerAction {
        firestoreRepo.saveTranslation(item)
    }

    fun deleteTranslation(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("translations", id)
    }

    fun saveMediaItem(item: MediaItem) = runOwnerAction {
        firestoreRepo.saveMediaItem(item)
    }

    fun deleteMediaItem(id: String) = runOwnerAction {
        firestoreRepo.deleteDocument("media_items", id)
    }

    private suspend fun seedAdhkarIfFirstCloudWrite() {
        if (dhikrCategories.value === DefaultIslamicContent.defaultDhikrCategories) {
            DefaultIslamicContent.defaultDhikrCategories.forEach {
                firestoreRepo.saveDhikrCategory(it)
            }
        }

        if (dhikrSubcategories.value === DefaultIslamicContent.defaultDhikrSubcategories) {
            DefaultIslamicContent.defaultDhikrSubcategories.forEach {
                firestoreRepo.saveDhikrSubcategory(it)
            }
        }

        if (dhikrItems.value === DefaultIslamicContent.defaultDhikrItems) {
            DefaultIslamicContent.defaultDhikrItems.forEach {
                firestoreRepo.saveDhikrItem(it)
            }
        }
    }

    private companion object {
        const val TAG = "YaqeenVM"
    }
}
