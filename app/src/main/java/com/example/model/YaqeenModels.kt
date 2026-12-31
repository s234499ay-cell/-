package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val nativeName: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false),
    FR("fr", "Français", false),
    TR("tr", "Türkçe", false),
    ID("id", "Bahasa Indonesia", false),
    UR("ur", "اردو", true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class ThemeMode(val key: String) {
    AUTO("auto"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class AppSection(val route: String) {
    HOME("home"),
    QURAN("quran"),
    ADHKAR("adhkar"),
    PRAYER_RULINGS("prayer_rulings"),
    QIBLA("qibla"),
    SETTINGS("settings"),
    NOTIFICATIONS("notifications"),
    PROFILE("profile"),
    EDIT_PROFILE("edit_profile"),
    ABOUT("about"),
    MORE("more"),
    OWNER_STUDIO("owner_studio")
}

enum class SunnahFilter(val key: String) {
    SAYINGS("sunnah_sayings"),
    ACTIONS("sunnah_actions"),
    ALL("all")
}

enum class PrayerRulingCategory(val key: String) {
    CONDITIONS("conditions"),
    PILLARS("pillars"),
    OBLIGATIONS("obligations"),
    SUNNAH("sunnah");

    companion object {
        fun fromKey(key: String?): PrayerRulingCategory =
            entries.firstOrNull { it.key == key } ?: CONDITIONS
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val bio: String = "",
    val city: String = "",
    val photoUrl: String = "",
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DhikrProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dhikrId: String = "",
    val currentCount: Long = 0L,
    val completedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val configType: String = "home",
    val titleAr: String = "",
    val titleEn: String = "",
    val titleFr: String = "",
    val titleTr: String = "",
    val titleId: String = "",
    val titleUr: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val bodyFr: String = "",
    val bodyTr: String = "",
    val bodyId: String = "",
    val bodyUr: String = "",
    val goalAr: String = "",
    val goalEn: String = "",
    val copyrightAr: String = "",
    val copyrightEn: String = "",
    val version: String = "1.0.0",
    val contactEmail: String = "",
    val dailyDhikrText: String = "",
    val dailyDhikrSource: String = "",
    val heroImageUrl: String = "",
    val announcementText: String = "",
    val sectionOrder: List<String> = emptyList(),
    val hiddenSections: List<String> = emptyList(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = pickLocalized(
        lang, titleAr, titleEn, titleFr, titleTr, titleId, titleUr
    )

    fun localizedBody(lang: AppLanguage): String = pickLocalized(
        lang, bodyAr, bodyEn, bodyFr, bodyTr, bodyId, bodyUr
    )
}

@Keep
@IgnoreExtraProperties
data class FeaturedItem(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val titleFr: String = "",
    val titleTr: String = "",
    val titleId: String = "",
    val titleUr: String = "",
    val summaryAr: String = "",
    val summaryEn: String = "",
    val targetSection: String = "adhkar",
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val visible: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = pickLocalized(
        lang, titleAr, titleEn, titleFr, titleTr, titleId, titleUr
    )

    fun localizedSummary(lang: AppLanguage): String =
        if (lang == AppLanguage.AR) summaryAr else summaryEn.ifBlank { summaryAr }
}

@Keep
@IgnoreExtraProperties
data class MediaItem(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val imageUrl: String = "",
    val sectionKey: String = "home",
    val sortOrder: Long = 0L,
    val visible: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.AR || lang == AppLanguage.UR) titleAr else titleEn.ifBlank { titleAr }
}

@Keep
@IgnoreExtraProperties
data class DhikrCategory(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val titleFr: String = "",
    val titleTr: String = "",
    val titleId: String = "",
    val titleUr: String = "",
    val iconKey: String = "tasbih",
    val sortOrder: Long = 0L,
    val visible: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = pickLocalized(
        lang, titleAr, titleEn, titleFr, titleTr, titleId, titleUr
    )
}

@Keep
@IgnoreExtraProperties
data class DhikrSubcategory(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val titleFr: String = "",
    val titleTr: String = "",
    val titleId: String = "",
    val titleUr: String = "",
    val sortOrder: Long = 0L,
    val visible: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = pickLocalized(
        lang, titleAr, titleEn, titleFr, titleTr, titleId, titleUr
    )
}

@Keep
@IgnoreExtraProperties
data class DhikrItem(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val subcategoryId: String = "",
    val arabicText: String = "",
    val translationEn: String = "",
    val translationFr: String = "",
    val translationTr: String = "",
    val translationId: String = "",
    val translationUr: String = "",
    val reference: String = "",
    val hasCounter: Boolean = true,
    val targetCount: Long = 1L,
    val sortOrder: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTranslation(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> ""
        AppLanguage.EN -> translationEn
        AppLanguage.FR -> translationFr.ifBlank { translationEn }
        AppLanguage.TR -> translationTr.ifBlank { translationEn }
        AppLanguage.ID -> translationId.ifBlank { translationEn }
        AppLanguage.UR -> translationUr.ifBlank { translationEn }
    }
}

@Keep
@IgnoreExtraProperties
data class PrayerRuling(
    @DocumentId val id: String = "",
    val category: String = "conditions",
    val titleAr: String = "",
    val titleEn: String = "",
    val titleFr: String = "",
    val titleTr: String = "",
    val titleId: String = "",
    val titleUr: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val bodyFr: String = "",
    val bodyTr: String = "",
    val bodyId: String = "",
    val bodyUr: String = "",
    val evidence: String = "",
    val sortOrder: Long = 0L,
    val visible: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String = pickLocalized(
        lang, titleAr, titleEn, titleFr, titleTr, titleId, titleUr
    )

    fun localizedBody(lang: AppLanguage): String = pickLocalized(
        lang, bodyAr, bodyEn, bodyFr, bodyTr, bodyId, bodyUr
    )
}

@Keep
@IgnoreExtraProperties
data class QuranCatalogItem(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val surahNumber: Long = 0L,
    val ayahCount: Long = 0L,
    val revelationType: String = "mushaf",
    val sortOrder: Long = 0L,
    val visible: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppTranslationOverride(
    @DocumentId val id: String = "",
    val translationKey: String = "",
    val ar: String = "",
    val en: String = "",
    val fr: String = "",
    val tr: String = "",
    val idLang: String = "",
    val ur: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "translationKey" to translationKey,
        "ar" to ar,
        "en" to en,
        "fr" to fr,
        "tr" to tr,
        "idLang" to idLang,
        "ur" to ur,
        "updatedBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class SurahEntry(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val ayahCount: Int,
    val isMeccan: Boolean,
    val ayahs: List<AyahEntry> = emptyList()
)

data class AyahEntry(
    val number: Int,
    val arabic: String,
    val translationEn: String = ""
)

data class CityOption(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val countryEn: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneHours: Double
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.AR || lang == AppLanguage.UR) "$nameAr، $countryAr" else "$nameEn, $countryEn"
}

data class NotificationPreferences(
    val persistentEnabled: Boolean = false,
    val prePrayerVoiceEnabled: Boolean = false,
    val prePrayerMinutes: Int = 10,
    val adhanEnabled: Boolean = false,
    val fajrSpecialPhraseEnabled: Boolean = true,
    val salawatEnabled: Boolean = false,
    val salawatIntervalMinutes: Int = 60,
    val iqamahEnabled: Boolean = false,
    val iqamahDelayMinutes: Int = 15,
    val adhkarMorningEveningEnabled: Boolean = false,
    val adhkarPostPrayerEnabled: Boolean = false // Strictly 20 min after Adhan
)

data class BreadcrumbNode(
    val id: String,
    val label: String,
    val onClick: (() -> Unit)? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun pickLocalized(
    lang: AppLanguage,
    ar: String,
    en: String,
    fr: String = "",
    tr: String = "",
    id: String = "",
    ur: String = ""
): String = when (lang) {
    AppLanguage.AR -> ar
    AppLanguage.EN -> en.ifBlank { ar }
    AppLanguage.FR -> fr.ifBlank { en.ifBlank { ar } }
    AppLanguage.TR -> tr.ifBlank { en.ifBlank { ar } }
    AppLanguage.ID -> id.ifBlank { en.ifBlank { ar } }
    AppLanguage.UR -> ur.ifBlank { ar }
}

@Suppress("UNCHECKED_CAST")
fun nonNullMap(vararg pairs: Pair<String, Any?>): Map<String, Any> =
    pairs.toMap().filterValues { it != null } as Map<String, Any>
