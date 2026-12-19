package com.example.data

import com.example.model.AppConfig
import com.example.model.AppTranslationOverride
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import com.example.model.DhikrProgress
import com.example.model.DhikrSubcategory
import com.example.model.FeaturedItem
import com.example.model.MediaItem
import com.example.model.PrayerRuling
import com.example.model.QuranCatalogItem
import com.example.model.UserProfile
import com.example.model.nonNullMap
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class YaqeenFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val BOOTSTRAP_OWNER_EMAIL = "s234499at@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    /**
     * Server-backed Owner verification (§4):
     * Never grants privileges solely from displayed UI email. Verifies stored administrative role
     * record in `/admins/{uid}` (or Firebase ID token custom claims), and atomically registers
     * `/admins/{uid}` on first verified bootstrap owner sign-in under `firestore.rules`.
     */
    suspend fun checkIsOwner(): Boolean {
        val user = auth.currentUser ?: return false
        try {
            val adminRef = db.collection("admins").document(user.uid)
            val adminDoc = adminRef.get().await()
            if (adminDoc.exists() &&
                adminDoc.getString("role") == "owner" &&
                adminDoc.getString("status") == "active"
            ) {
                return true
            }
            val tokenClaims = user.getIdToken(false).await().claims
            if (tokenClaims["role"] == "owner" || tokenClaims["admin"] == true) {
                return true
            }
            if (user.email.equals(BOOTSTRAP_OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified) {
                if (!adminDoc.exists()) {
                    adminRef.set(
                        mapOf(
                            "userId" to user.uid,
                            "role" to "owner",
                            "status" to "active",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val verified = adminRef.get().await()
                return verified.exists() &&
                    verified.getString("role") == "owner" &&
                    verified.getString("status") == "active"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return false
        }
        return false
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Signed-in user changed." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.ifBlank { "مستخدم يقين" }.take(80)
                val payload = nonNullMap(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.take(120),
                    "photoUrl" to photoUrl.take(500),
                    "role" to "user",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        displayName: String,
        bio: String,
        city: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Signed-in user changed." }
            require(displayName.trim().length in 1..80) { "Display name must be 1..80 chars" }
            val updates = nonNullMap(
                "displayName" to displayName.trim().take(80),
                "bio" to bio.trim().take(300),
                "city" to city.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeDhikrProgress(uid: String): Flow<List<DhikrProgress>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/dhikr_progress"
        emitAll(
            db.collection("users").document(uid).collection("dhikr_progress")
                .snapshots()
                .map { it.toObjects(DhikrProgress::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveDhikrProgress(
        uid: String,
        dhikrId: String,
        currentCount: Int,
        completedCount: Int
    ): Result<Unit> {
        val safeId = dhikrId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/$uid/dhikr_progress/$safeId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val ref = db.collection("users").document(uid).collection("dhikr_progress").document(safeId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "currentCount" to currentCount.coerceIn(0, 100000),
                        "completedCount" to completedCount.coerceIn(0, 100000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dhikrId" to safeId,
                        "currentCount" to currentCount.coerceIn(0, 100000),
                        "completedCount" to completedCount.coerceIn(0, 100000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAppConfigs(uid: String): Flow<List<AppConfig>> = observeCollection(
        uid = uid,
        collection = "app_configs",
        clazz = AppConfig::class.java
    )

    fun observeFeaturedItems(uid: String): Flow<List<FeaturedItem>> = observeCollection(
        uid = uid,
        collection = "featured_items",
        clazz = FeaturedItem::class.java
    )

    fun observeDhikrCategories(uid: String): Flow<List<DhikrCategory>> = observeCollection(
        uid = uid,
        collection = "dhikr_categories",
        clazz = DhikrCategory::class.java
    )

    fun observeDhikrSubcategories(uid: String): Flow<List<DhikrSubcategory>> = observeCollection(
        uid = uid,
        collection = "dhikr_subcategories",
        clazz = DhikrSubcategory::class.java
    )

    fun observeDhikrItems(uid: String): Flow<List<DhikrItem>> = observeCollection(
        uid = uid,
        collection = "dhikr_items",
        clazz = DhikrItem::class.java
    )

    fun observePrayerRulings(uid: String): Flow<List<PrayerRuling>> = observeCollection(
        uid = uid,
        collection = "prayer_rulings",
        clazz = PrayerRuling::class.java
    )

    fun observeQuranCatalog(uid: String): Flow<List<QuranCatalogItem>> = observeCollection(
        uid = uid,
        collection = "quran_items",
        clazz = QuranCatalogItem::class.java
    )

    fun observeTranslations(uid: String): Flow<List<AppTranslationOverride>> = observeCollection(
        uid = uid,
        collection = "translations",
        clazz = AppTranslationOverride::class.java
    )

    fun observeMediaItems(uid: String): Flow<List<MediaItem>> = observeCollection(
        uid = uid,
        collection = "media_items",
        clazz = MediaItem::class.java
    )

    private fun <T> observeCollection(uid: String, collection: String, clazz: Class<T>): Flow<List<T>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection(collection)
                .snapshots()
                .map { it.toObjects(clazz, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, collection, uid)
                    throw error
                }
        )
    }

    // --- OWNER MUTATIONS ---

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val docId = config.id.ifBlank { config.configType }
        val path = "app_configs/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("app_configs").document(docId)
            val existing = ref.get().await()
            val baseMap = nonNullMap(
                "titleAr" to config.titleAr.ifBlank { "يقين" }.take(200),
                "titleEn" to config.titleEn.take(200),
                "titleFr" to config.titleFr.take(200),
                "titleTr" to config.titleTr.take(200),
                "titleId" to config.titleId.take(200),
                "titleUr" to config.titleUr.take(200),
                "bodyAr" to config.bodyAr.take(4000),
                "bodyEn" to config.bodyEn.take(4000),
                "bodyFr" to config.bodyFr.take(4000),
                "bodyTr" to config.bodyTr.take(4000),
                "bodyId" to config.bodyId.take(4000),
                "bodyUr" to config.bodyUr.take(4000),
                "goalAr" to config.goalAr.take(2000),
                "goalEn" to config.goalEn.take(2000),
                "copyrightAr" to config.copyrightAr.take(2000),
                "copyrightEn" to config.copyrightEn.take(2000),
                "version" to config.version.take(40),
                "contactEmail" to config.contactEmail.take(120),
                "dailyDhikrText" to config.dailyDhikrText.take(1500),
                "dailyDhikrSource" to config.dailyDhikrSource.take(200),
                "heroImageUrl" to sanitizeImageRef(config.heroImageUrl),
                "announcementText" to config.announcementText.take(500),
                "sectionOrder" to config.sectionOrder.take(15),
                "hiddenSections" to config.hiddenSections.take(15),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(baseMap).await()
            } else {
                val createMap = baseMap.toMutableMap().apply {
                    put("configType", config.configType)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFeaturedItem(item: FeaturedItem): Result<Unit> {
        val docId = item.id.ifBlank { newDocId("feat") }
        val path = "featured_items/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("featured_items").document(docId)
            val existing = ref.get().await()
            val updates = nonNullMap(
                "titleAr" to item.titleAr.trim().take(200),
                "titleEn" to item.titleEn.trim().take(200),
                "titleFr" to item.titleFr.trim().take(200),
                "titleTr" to item.titleTr.trim().take(200),
                "titleId" to item.titleId.trim().take(200),
                "titleUr" to item.titleUr.trim().take(200),
                "summaryAr" to item.summaryAr.trim().take(1000),
                "summaryEn" to item.summaryEn.trim().take(1000),
                "targetSection" to item.targetSection.ifBlank { "adhkar" }.take(50),
                "imageUrl" to sanitizeImageRef(item.imageUrl),
                "sortOrder" to item.sortOrder.coerceIn(0L, 1000L),
                "visible" to item.visible,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMediaItem(item: MediaItem): Result<Unit> {
        val docId = item.id.ifBlank { newDocId("media") }
        val path = "media_items/$docId"
        return try {
            val uid = requireUserId()
            val safeUrl = sanitizeImageRef(item.imageUrl)
            require(safeUrl.isNotBlank()) { "Image URL must start with https:// or asset://" }
            val ref = db.collection("media_items").document(docId)
            val existing = ref.get().await()
            val updates = nonNullMap(
                "titleAr" to item.titleAr.trim().take(150),
                "titleEn" to item.titleEn.trim().take(150),
                "imageUrl" to safeUrl,
                "sectionKey" to item.sectionKey.ifBlank { "home" },
                "sortOrder" to item.sortOrder.coerceIn(0L, 1000L),
                "visible" to item.visible,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeImageRef(raw: String): String {
        val trimmed = raw.trim().take(600)
        return if (trimmed.isEmpty() || trimmed.startsWith("https://") || trimmed.startsWith("asset://")) {
            trimmed
        } else {
            ""
        }
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank())
            db.collection(collection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDhikrCategory(cat: DhikrCategory): Result<Unit> {
        val docId = cat.id.ifBlank { newDocId("cat") }
        val path = "dhikr_categories/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("dhikr_categories").document(docId)
            val existing = ref.get().await()
            val updates = nonNullMap(
                "titleAr" to cat.titleAr.trim().take(150),
                "titleEn" to cat.titleEn.trim().take(150),
                "titleFr" to cat.titleFr.trim().take(150),
                "titleTr" to cat.titleTr.trim().take(150),
                "titleId" to cat.titleId.trim().take(150),
                "titleUr" to cat.titleUr.trim().take(150),
                "iconKey" to cat.iconKey.ifBlank { "tasbih" }.take(50),
                "sortOrder" to cat.sortOrder.coerceIn(0L, 1000L),
                "visible" to cat.visible,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDhikrSubcategory(sub: DhikrSubcategory): Result<Unit> {
        val docId = sub.id.ifBlank { newDocId("sub") }
        val path = "dhikr_subcategories/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("dhikr_subcategories").document(docId)
            val existing = ref.get().await()
            val updates = nonNullMap(
                "categoryId" to sub.categoryId.take(128),
                "titleAr" to sub.titleAr.trim().take(150),
                "titleEn" to sub.titleEn.trim().take(150),
                "titleFr" to sub.titleFr.trim().take(150),
                "titleTr" to sub.titleTr.trim().take(150),
                "titleId" to sub.titleId.trim().take(150),
                "titleUr" to sub.titleUr.trim().take(150),
                "sortOrder" to sub.sortOrder.coerceIn(0L, 1000L),
                "visible" to sub.visible,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDhikrItem(item: DhikrItem): Result<Unit> {
        val docId = item.id.ifBlank { newDocId("dhikr") }
        val path = "dhikr_items/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("dhikr_items").document(docId)
            val existing = ref.get().await()
            val safeTarget = if (item.hasCounter) item.targetCount.coerceIn(1L, 10000L) else 0L
            val updates = nonNullMap(
                "categoryId" to item.categoryId.take(128),
                "subcategoryId" to item.subcategoryId.take(128),
                "arabicText" to item.arabicText.trim().take(3000),
                "translationEn" to item.translationEn.trim().take(3000),
                "translationFr" to item.translationFr.trim().take(3000),
                "translationTr" to item.translationTr.trim().take(3000),
                "translationId" to item.translationId.trim().take(3000),
                "translationUr" to item.translationUr.trim().take(3000),
                "reference" to item.reference.trim().take(300),
                "hasCounter" to item.hasCounter,
                "targetCount" to safeTarget,
                "sortOrder" to item.sortOrder.coerceIn(0L, 1000L),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePrayerRuling(ruling: PrayerRuling): Result<Unit> {
        val docId = ruling.id.ifBlank { newDocId("ruling") }
        val path = "prayer_rulings/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("prayer_rulings").document(docId)
            val existing = ref.get().await()
            val updates = nonNullMap(
                "category" to ruling.category,
                "titleAr" to ruling.titleAr.trim().take(200),
                "titleEn" to ruling.titleEn.trim().take(200),
                "titleFr" to ruling.titleFr.trim().take(200),
                "titleTr" to ruling.titleTr.trim().take(200),
                "titleId" to ruling.titleId.trim().take(200),
                "titleUr" to ruling.titleUr.trim().take(200),
                "bodyAr" to ruling.bodyAr.trim().take(3000),
                "bodyEn" to ruling.bodyEn.trim().take(3000),
                "bodyFr" to ruling.bodyFr.trim().take(3000),
                "bodyTr" to ruling.bodyTr.trim().take(3000),
                "bodyId" to ruling.bodyId.trim().take(3000),
                "bodyUr" to ruling.bodyUr.trim().take(3000),
                "evidence" to ruling.evidence.trim().take(500),
                "sortOrder" to ruling.sortOrder.coerceIn(0L, 1000L),
                "visible" to ruling.visible,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuranItem(item: QuranCatalogItem): Result<Unit> {
        val docId = item.id.ifBlank { newDocId("quran") }
        val path = "quran_items/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("quran_items").document(docId)
            val existing = ref.get().await()
            val updates = nonNullMap(
                "titleAr" to item.titleAr.trim().take(200),
                "titleEn" to item.titleEn.trim().take(200),
                "descriptionAr" to item.descriptionAr.trim().take(1500),
                "descriptionEn" to item.descriptionEn.trim().take(1500),
                "surahNumber" to item.surahNumber.coerceIn(0L, 114L),
                "ayahCount" to item.ayahCount.coerceIn(0L, 300L),
                "revelationType" to item.revelationType,
                "sortOrder" to item.sortOrder.coerceIn(0L, 1000L),
                "visible" to item.visible,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTranslation(item: AppTranslationOverride): Result<Unit> {
        val docId = item.id.ifBlank { item.translationKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120) }
        val path = "translations/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("translations").document(docId)
            val existing = ref.get().await()
            val updates = nonNullMap(
                "translationKey" to item.translationKey.trim().take(120),
                "ar" to item.ar.trim().take(2000),
                "en" to item.en.trim().take(2000),
                "fr" to item.fr.trim().take(2000),
                "tr" to item.tr.trim().take(2000),
                "idLang" to item.idLang.trim().take(2000),
                "ur" to item.ur.trim().take(2000),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(updates).await()
            } else {
                ref.set(updates + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
