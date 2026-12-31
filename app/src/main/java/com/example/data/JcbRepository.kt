package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JcbRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Utilisateur non connecté.")

    private fun isEmailVerifiedAdmin(): Boolean {
        val u = auth.currentUser ?: return false
        return u.email == JCB_ADMIN_EMAIL && u.isEmailVerified
    }

    private fun mapNotNull(vararg pairs: Pair<String, Any?>): Map<String, Any> {
        val result = linkedMapOf<String, Any>()
        for ((k, v) in pairs) {
            if (v != null) result[k] = v
        }
        return result
    }

    // --- ADMIN STATUS ---
    suspend fun checkIsAdmin(uid: String): Boolean {
        if (isEmailVerifiedAdmin()) return true
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$uid")
            false
        }
    }

    // --- PUBLIC REAL-TIME COUNTERS (NON-PII) ---
    fun observePublicStats(): Flow<PublicStats?> =
        db.collection("public_stats").document("summary").snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(PublicStats::class.java, estimate) else null }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }

    suspend fun syncPublicStats() {
        try {
            val sectionsCount = db.collection("sections").get().await().size().toLong()
            val projectsCount = db.collection("projects").get().await().size().toLong()
            val activitiesCount = db.collection("activities").get().await().size().toLong()
            val newsCount = db.collection("news").get().await().size().toLong()
            val activeMembersCount = db.collection("users").get().await().documents
                .count { it.getString("status") == "ACTIVE" }.toLong()
            db.collection("public_stats").document("summary").set(
                mapOf(
                    "sectionsCount" to sectionsCount,
                    "projectsCount" to projectsCount,
                    "activitiesCount" to activitiesCount,
                    "newsCount" to newsCount,
                    "activeMembersCount" to activeMembersCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_stats/summary")
        }
    }

    // --- REAL-TIME BRANDING (CUSTOM LOGO & WEB PORTAL URL) ---
    fun observeBranding(): Flow<AppBranding?> =
        db.collection("public_config").document("branding").snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(AppBranding::class.java, estimate) else null }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }

    suspend fun updateBranding(
        logoDataUrl: String?,
        keepExistingLogo: Boolean,
        webPortalUrl: String?,
        keepExistingWebUrl: Boolean,
        actorName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val docRef = db.collection("public_config").document("branding")
            val currentSnap = docRef.get().await()
            val currentVersion = currentSnap.getLong("logoVersion") ?: 0L
            val currentLogo = currentSnap.getString("logoDataUrl")
            val currentWebUrl = currentSnap.getString("webPortalUrl")

            val finalLogo = if (keepExistingLogo) currentLogo else logoDataUrl?.trim()?.takeIf { it.isNotBlank() }
            if (finalLogo != null) {
                require(finalLogo.length <= 300_000) { "Le logo est trop volumineux (max 280 Ko)." }
                val validData = Regex("^data:image/(png|jpeg|jpg|webp);base64,[A-Za-z0-9+/=]+$").matches(finalLogo)
                val validHttps = finalLogo.startsWith("https://")
                require(validData || validHttps) { "Format de logo invalide. Utilisez une image PNG/JPG ou un lien HTTPS." }
            }

            val finalWebUrl = if (keepExistingWebUrl) currentWebUrl else webPortalUrl?.trim()?.takeIf { it.isNotBlank() }
            if (finalWebUrl != null) {
                require(finalWebUrl.length <= 400 && finalWebUrl.startsWith("https://")) {
                    "L'URL du portail web doit commencer par https://"
                }
            }

            val payload = linkedMapOf<String, Any>(
                "logoVersion" to (currentVersion + 1L),
                "updatedBy" to actorName.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (finalLogo != null) payload["logoDataUrl"] = finalLogo
            if (finalWebUrl != null) payload["webPortalUrl"] = finalWebUrl

            docRef.set(payload).await()
            logAudit(
                actorId = adminUid,
                actorName = actorName,
                action = when {
                    !keepExistingLogo && finalLogo == null -> "RESET_BRANDING_LOGO"
                    !keepExistingLogo -> "UPDATE_BRANDING_LOGO"
                    else -> "UPDATE_WEB_PORTAL_URL"
                },
                targetType = "public_config",
                targetId = "branding",
                details = when {
                    !keepExistingLogo && finalLogo == null -> "Logo JCB réinitialisé vers l'emblème officiel."
                    !keepExistingLogo -> "Nouveau logo JCB appliqué en temps réel (v${currentVersion + 1})."
                    else -> "URL du portail web mise à jour."
                }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_config/branding")
            Result.failure(e)
        }
    }

    // --- REAL-TIME PRESIDENT MESSAGE (PHOTO + TITLE + MESSAGE + SIGNATURE) ---
    fun observePresidentMessage(): Flow<PresidentMessage?> =
        db.collection("public_config").document("president_message").snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(PresidentMessage::class.java, estimate) else null }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }

    fun observeSiteBanner(docId: String): Flow<SiteBannerConfig?> =
        db.collection("public_config").document(docId).snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(SiteBannerConfig::class.java, estimate) else null }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }

    suspend fun updateSiteBanner(
        docId: String,
        eyebrow: String?,
        title: String,
        subtitle: String?,
        photoDataUrl: String?,
        removePhoto: Boolean,
        actorName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(docId in setOf("hero_banner", "identity_banner", "projects_banner")) { "Section invalide." }
            val cleanTitle = title.trim()
            val cleanEyebrow = eyebrow?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            val cleanSubtitle = subtitle?.trim()?.takeIf { it.isNotBlank() }?.take(600)
            require(cleanTitle.length in 2..160) { "Le titre doit contenir entre 2 et 160 caractères." }

            val docRef = db.collection("public_config").document(docId)
            val currentSnap = docRef.get().await()
            val currentVersion = currentSnap.getLong("version") ?: 0L
            val existingPhoto = currentSnap.getString("photoDataUrl")

            val finalPhoto = when {
                removePhoto -> null
                !photoDataUrl.isNullOrBlank() -> photoDataUrl.trim()
                else -> existingPhoto
            }
            if (finalPhoto != null) {
                require(finalPhoto.length <= 300_000) { "La photo est trop volumineuse (max 280 Ko)." }
                val validData = Regex("^data:image/(png|jpeg|jpg|webp);base64,[A-Za-z0-9+/=]+$").matches(finalPhoto)
                val validHttps = finalPhoto.startsWith("https://")
                require(validData || validHttps) { "Format de photo invalide. Utilisez une image PNG/JPG ou un lien HTTPS." }
            }

            val payload = linkedMapOf<String, Any>(
                "title" to cleanTitle,
                "version" to (currentVersion + 1L),
                "updatedBy" to actorName.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanEyebrow != null) payload["eyebrow"] = cleanEyebrow
            if (cleanSubtitle != null) payload["subtitle"] = cleanSubtitle
            if (finalPhoto != null) payload["photoDataUrl"] = finalPhoto

            docRef.set(payload).await()
            logAudit(
                actorId = adminUid,
                actorName = actorName,
                action = "SITE_BANNER_UPDATED",
                targetType = "public_config",
                targetId = docId,
                details = "Mise à jour bannière ($docId) : $cleanTitle"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_config/$docId")
            Result.failure(e)
        }
    }

    suspend fun updatePresidentMessage(
        title: String,
        message: String,
        signature: String?,
        photoDataUrl: String?,
        removePhoto: Boolean,
        actorName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val cleanTitle = title.trim()
            val cleanMessage = message.trim()
            val cleanSignature = signature?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            require(cleanTitle.length in 2..160) { "Le titre doit contenir entre 2 et 160 caractères." }
            require(cleanMessage.length in 5..4000) { "Le message doit contenir entre 5 et 4000 caractères." }

            val docRef = db.collection("public_config").document("president_message")
            val currentSnap = docRef.get().await()
            val currentVersion = currentSnap.getLong("version") ?: 0L
            val existingPhoto = currentSnap.getString("photoDataUrl")

            val finalPhoto = when {
                removePhoto -> null
                !photoDataUrl.isNullOrBlank() -> photoDataUrl.trim()
                else -> existingPhoto
            }
            if (finalPhoto != null) {
                require(finalPhoto.length <= 300_000) { "La photo est trop volumineuse (max 280 Ko)." }
                val validData = Regex("^data:image/(png|jpeg|jpg|webp);base64,[A-Za-z0-9+/=]+$").matches(finalPhoto)
                val validHttps = finalPhoto.startsWith("https://")
                require(validData || validHttps) { "Format de photo invalide. Utilisez une image PNG/JPG ou un lien HTTPS." }
            }

            val payload = linkedMapOf<String, Any>(
                "title" to cleanTitle,
                "message" to cleanMessage,
                "version" to (currentVersion + 1L),
                "updatedBy" to actorName.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanSignature != null) payload["signature"] = cleanSignature
            if (finalPhoto != null) payload["photoDataUrl"] = finalPhoto

            docRef.set(payload).await()
            logAudit(
                actorId = adminUid,
                actorName = actorName,
                action = "UPDATE_PRESIDENT_MESSAGE",
                targetType = "public_config",
                targetId = "president_message",
                details = "Mot du Président mis à jour (v${currentVersion + 1}) : ${cleanTitle.take(80)}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_config/president_message")
            Result.failure(e)
        }
    }

    // --- PROFILE & ONBOARDING ---
    fun observeMyProfile(uid: String): Flow<MemberProfile?> =
        db.collection("users").document(uid).snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(MemberProfile::class.java, estimate) else null }
            .catch { error ->
                logIfActive(error, OperationType.GET, "users/$uid", uid)
                throw error
            }

    fun observeMyMembershipRequest(uid: String): Flow<MembershipRequest?> =
        db.collection("membership_requests").document(uid).snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(MembershipRequest::class.java, estimate) else null }
            .catch { error ->
                logIfActive(error, OperationType.GET, "membership_requests/$uid", uid)
                throw error
            }

    fun observeAllUsers(): Flow<List<MemberProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(MemberProfile::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, "users", uid)
                    throw error
                }
        )
    }

    fun observeAllMembershipRequests(): Flow<List<MembershipRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("membership_requests").snapshots()
                .map { snap ->
                    snap.toObjects(MembershipRequest::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, "membership_requests", uid)
                    throw error
                }
        )
    }

    suspend fun submitMembershipApplication(
        nom: String,
        prenoms: String,
        telephone: String,
        commune: String,
        sectionId: String,
        consentAccepted: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(nom.trim().length in 1..80) { "Nom invalide (1 à 80 caractères)." }
            require(prenoms.trim().length in 1..120) { "Prénoms invalides (1 à 120 caractères)." }
            require(telephone.trim().length in 6..30) { "Numéro de téléphone invalide." }
            require(consentAccepted) { "Vous devez accepter les conditions d'adhésion." }

            val email = auth.currentUser?.email?.takeIf { it.isNotBlank() }
            val userRef = db.collection("users").document(uid)
            val reqRef = db.collection("membership_requests").document(uid)

            val userPayload = mapNotNull(
                "userId" to uid,
                "nom" to nom.trim(),
                "prenoms" to prenoms.trim(),
                "telephone" to telephone.trim(),
                "email" to email,
                "commune" to commune.trim(),
                "sectionId" to sectionId.trim(),
                "role" to "MEMBER",
                "status" to "PENDING",
                "consentAccepted" to true,
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val reqPayload = mapNotNull(
                "userId" to uid,
                "nom" to nom.trim(),
                "prenoms" to prenoms.trim(),
                "telephone" to telephone.trim(),
                "commune" to commune.trim(),
                "sectionId" to sectionId.trim(),
                "status" to "PENDING",
                "consentAccepted" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(userRef, userPayload)
            batch.set(reqRef, reqPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateMyProfileInfo(
        nom: String,
        prenoms: String,
        telephone: String,
        commune: String,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "nom" to nom.trim(),
                    "prenoms" to prenoms.trim(),
                    "telephone" to telephone.trim(),
                    "commune" to commune.trim(),
                    "notificationsEnabled" to notificationsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun reviewMembershipRequest(
        targetUid: String,
        approve: Boolean,
        memberNumber: String?,
        assignedRole: JcbRole,
        note: String,
        actorName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            val userRef = db.collection("users").document(targetUid)
            val reqRef = db.collection("membership_requests").document(targetUid)
            val userUpdates = mutableMapOf<String, Any>(
                "status" to if (approve) "ACTIVE" else "REJECTED",
                "role" to assignedRole.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (approve && !memberNumber.isNullOrBlank()) {
                userUpdates["memberNumber"] = memberNumber.trim()
            }
            val reqUpdates = mutableMapOf<String, Any>(
                "status" to if (approve) "APPROVED" else "REJECTED",
                "reviewedBy" to adminUid,
                "reviewNote" to note.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (approve && !memberNumber.isNullOrBlank()) {
                reqUpdates["assignedMemberNumber"] = memberNumber.trim()
            }
            batch.update(userRef, userUpdates)
            batch.update(reqRef, reqUpdates)
            batch.commit().await()

            logAudit(
                actorId = adminUid,
                actorName = actorName,
                action = if (approve) "APPROVE_MEMBER" else "REJECT_MEMBER",
                targetType = "users",
                targetId = targetUid,
                details = if (approve) "Validation adhésion (${memberNumber.orEmpty()})" else "Demande refusée : ${note.take(120)}"
            )
            createNotification(
                title = if (approve) "Adhésion JCB validée" else "Mise à jour de votre demande",
                message = if (approve) "Félicitations ! Votre numéro de membre est ${memberNumber.orEmpty()}."
                else "Votre demande d'adhésion n'a pas été retenue. ${note.take(200)}",
                type = NotificationType.ADHESION,
                targetUserId = targetUid
            )
            syncPublicStats()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun updateMemberStatusAndRole(
        targetUid: String,
        status: MemberStatus,
        role: JcbRole,
        fonction: String?,
        sectionId: String? = null,
        actorName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "role" to role.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!fonction.isNullOrBlank()) updates["fonction"] = fonction.trim().take(100)
            val cleanSectionId = sectionId?.trim().orEmpty()
            if (cleanSectionId.isNotBlank()) updates["sectionId"] = cleanSectionId.take(64)
            db.collection("users").document(targetUid).update(updates).await()
            logAudit(
                actorId = adminUid,
                actorName = actorName,
                action = "UPDATE_MEMBER_ROLE",
                targetType = "users",
                targetId = targetUid,
                details = "Rôle=${role.label}, Statut=${status.label}" +
                    if (cleanSectionId.isNotBlank()) ", Section=$cleanSectionId" else ""
            )
            createNotification(
                title = "Mise à jour de votre affectation JCB",
                message = "Votre statut est « ${status.label} » avec le rôle « ${role.label} »" +
                    (if (!fonction.isNullOrBlank()) " (${fonction.trim()})" else "") + ".",
                type = NotificationType.ADHESION,
                targetUserId = targetUid
            )
            syncPublicStats()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    // --- SECTIONS & EXECUTIVE BOARD ---
    fun observeSections(): Flow<List<Section>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("sections").snapshots()
                .map { snap -> snap.toObjects(Section::class.java, estimate).sortedBy { it.name } }
                .catch { error -> logIfActive(error, OperationType.LIST, "sections", uid); throw error }
        )
    }

    suspend fun saveSection(
        sectionId: String?,
        name: String,
        code: String,
        commune: String,
        description: String,
        leaderName: String,
        leaderRole: String,
        meetingSchedule: String,
        memberCount: Long,
        actorName: String
    ): Result<Unit> {
        val actorUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val cleanName = name.trim().take(100)
            val cleanCode = code.trim().uppercase().take(20)
            val cleanCommune = commune.trim().take(80)
            require(cleanName.length >= 2) { "Nom de section invalide (2 caractères min.)." }
            require(cleanCode.length >= 2) { "Code de section invalide (2 caractères min.)." }
            require(cleanCommune.length >= 2) { "Commune invalide (2 caractères min.)." }

            val col = db.collection("sections")
            val isCreate = sectionId.isNullOrBlank()
            val ref = if (isCreate) {
                val slug = cleanCode.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
                    .trim('_')
                    .ifBlank { "sec_${System.currentTimeMillis()}" }
                val candidateId = if (slug.startsWith("sec_")) slug else "sec_$slug"
                val existingDoc = col.document(candidateId).get().await()
                if (!existingDoc.exists()) col.document(candidateId) else col.document()
            } else {
                col.document(sectionId!!)
            }

            if (isCreate) {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "code" to cleanCode,
                        "commune" to cleanCommune,
                        "description" to description.trim().take(500),
                        "leaderName" to leaderName.trim().take(120),
                        "leaderRole" to leaderRole.trim().ifBlank { "Responsable de section" }.take(80),
                        "memberCount" to memberCount.coerceAtLeast(0L),
                        "meetingSchedule" to meetingSchedule.trim().ifBlank { "À définir" }.take(160),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createNotification(
                    title = "Nouvelle section : $cleanName",
                    message = "Section $cleanCode ouverte sur $cleanCommune (${meetingSchedule.trim().ifBlank { "programme à venir" }}).",
                    type = NotificationType.ADHESION,
                    targetUserId = "ALL"
                )
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "code" to cleanCode,
                        "commune" to cleanCommune,
                        "description" to description.trim().take(500),
                        "leaderName" to leaderName.trim().take(120),
                        "leaderRole" to leaderRole.trim().ifBlank { "Responsable de section" }.take(80),
                        "memberCount" to memberCount.coerceAtLeast(0L),
                        "meetingSchedule" to meetingSchedule.trim().ifBlank { "À définir" }.take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            logAudit(
                actorId = actorUid,
                actorName = actorName,
                action = if (isCreate) "CREATE_SECTION" else "UPDATE_SECTION",
                targetType = "sections",
                targetId = ref.id,
                details = "$cleanName ($cleanCode • $cleanCommune)"
            )
            syncPublicStats()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "sections")
            Result.failure(e)
        }
    }

    fun observeExecutiveBoard(): Flow<List<ExecutiveMember>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("executive_board").snapshots()
                .map { snap -> snap.toObjects(ExecutiveMember::class.java, estimate).sortedBy { it.orderIndex } }
                .catch { error -> logIfActive(error, OperationType.LIST, "executive_board", uid); throw error }
        )
    }

    suspend fun saveExecutiveMember(
        docId: String?,
        fullName: String,
        position: String,
        commission: String,
        mandatePeriod: String,
        bio: String,
        orderIndex: Long,
        actorName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val col = db.collection("executive_board")
            val ref = if (docId.isNullOrBlank()) col.document() else col.document(docId)
            if (docId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "fullName" to fullName.trim(),
                        "position" to position.trim(),
                        "commission" to commission.trim(),
                        "mandatePeriod" to mandatePeriod.trim(),
                        "bio" to bio.trim(),
                        "orderIndex" to orderIndex,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "fullName" to fullName.trim(),
                        "position" to position.trim(),
                        "commission" to commission.trim(),
                        "mandatePeriod" to mandatePeriod.trim(),
                        "bio" to bio.trim(),
                        "orderIndex" to orderIndex,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(adminUid, actorName, "SAVE_BOARD_MEMBER", "executive_board", ref.id, "$fullName ($position)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "executive_board")
            Result.failure(e)
        }
    }

    // --- NEWS ---
    fun observeNews(uid: String, canModerate: Boolean, isCommOfficer: Boolean): Flow<List<NewsItem>> = flow {
        val comparator = compareByDescending<NewsItem> { it.pinned }
            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
        if (canModerate) {
            emitAll(
                db.collection("news").snapshots()
                    .map { snap -> snap.toObjects(NewsItem::class.java, estimate).sortedWith(comparator) }
                    .catch { error -> logIfActive(error, OperationType.LIST, "news", uid); throw error }
            )
        } else if (isCommOfficer) {
            val publishedFlow = db.collection("news")
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { it.toObjects(NewsItem::class.java, estimate) }
            val mineFlow = db.collection("news")
                .whereEqualTo("authorId", uid)
                .snapshots()
                .map { it.toObjects(NewsItem::class.java, estimate) }
            emitAll(
                kotlinx.coroutines.flow.combine(publishedFlow, mineFlow) { pub, mine ->
                    (pub + mine).associateBy { it.id }.values.sortedWith(comparator)
                }.catch { error -> logIfActive(error, OperationType.LIST, "news", uid); throw error }
            )
        } else {
            emitAll(
                db.collection("news")
                    .whereEqualTo("status", "PUBLISHED")
                    .snapshots()
                    .map { snap -> snap.toObjects(NewsItem::class.java, estimate).sortedWith(comparator) }
                    .catch { error -> logIfActive(error, OperationType.LIST, "news", uid); throw error }
            )
        }
    }

    suspend fun publishNews(
        title: String,
        summary: String,
        content: String,
        category: NewsCategory,
        authorName: String,
        authorRole: String,
        pinned: Boolean,
        imageDataUrl: String?,
        status: NewsStatus
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val ref = db.collection("news").document()
            val cleanSummary = summary.trim().ifBlank { content.trim().take(180) }
            val data = mutableMapOf<String, Any>(
                "title" to title.trim(),
                "summary" to cleanSummary,
                "content" to content.trim(),
                "category" to category.name,
                "authorName" to authorName.trim(),
                "authorId" to uid,
                "authorRole" to authorRole,
                "status" to status.name,
                "pinned" to (pinned && status == NewsStatus.PUBLISHED),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!imageDataUrl.isNullOrBlank()) {
                data["imageDataUrl"] = imageDataUrl.trim()
            }
            ref.set(data).await()
            if (status == NewsStatus.PUBLISHED) {
                createNotification(title.trim(), cleanSummary, NotificationType.ACTUALITE, "ALL")
                logAudit(uid, authorName, "PUBLISH_NEWS", "news", ref.id, title.trim())
                syncPublicStats()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "news")
            Result.failure(e)
        }
    }

    suspend fun moderateNews(
        newsId: String,
        newsTitle: String,
        newStatus: NewsStatus,
        reviewNote: String?,
        actorName: String,
        pinned: Boolean = false
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "reviewedBy" to actorName.trim(),
                "pinned" to (pinned && newStatus == NewsStatus.PUBLISHED),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!reviewNote.isNullOrBlank()) {
                updates["reviewNote"] = reviewNote.trim().take(400)
            }
            db.collection("news").document(newsId).update(updates).await()
            val action = when (newStatus) {
                NewsStatus.PUBLISHED -> "APPROVE_NEWS"
                NewsStatus.FLAGGED -> "FLAG_NEWS"
                NewsStatus.REJECTED -> "REJECT_NEWS"
                NewsStatus.PENDING -> "RESET_NEWS"
            }
            logAudit(uid, actorName, action, "news", newsId, "$newsTitle (${newStatus.label})")
            if (newStatus == NewsStatus.PUBLISHED) {
                createNotification("Annonce publiée", newsTitle, NotificationType.ACTUALITE, "ALL")
            }
            syncPublicStats()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "news/$newsId")
            Result.failure(e)
        }
    }

    suspend fun updateNews(
        newsId: String,
        title: String,
        summary: String,
        content: String,
        category: NewsCategory,
        pinned: Boolean,
        imageDataUrl: String?,
        removeImage: Boolean,
        newStatus: NewsStatus,
        actorName: String,
        canAudit: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val cleanSummary = summary.trim().ifBlank { content.trim().take(180) }
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim(),
                "summary" to cleanSummary,
                "content" to content.trim(),
                "category" to category.name,
                "status" to newStatus.name,
                "pinned" to (pinned && newStatus == NewsStatus.PUBLISHED),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            when {
                removeImage -> updates["imageDataUrl"] = FieldValue.delete()
                !imageDataUrl.isNullOrBlank() -> updates["imageDataUrl"] = imageDataUrl.trim()
            }
            db.collection("news").document(newsId).update(updates).await()
            if (canAudit) {
                logAudit(uid, actorName, "UPDATE_NEWS", "news", newsId, title.trim())
                syncPublicStats()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "news/$newsId")
            Result.failure(e)
        }
    }

    suspend fun deleteNews(newsId: String, title: String, actorName: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("news").document(newsId).delete().await()
            logAudit(uid, actorName, "DELETE_NEWS", "news", newsId, title)
            syncPublicStats()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "news/$newsId")
            Result.failure(e)
        }
    }

    // --- CONTRIBUTIONS (200 FCFA) ---
    fun observeContributions(uid: String, isAdmin: Boolean): Flow<List<Contribution>> = flow {
        val query = if (isAdmin) {
            db.collection("contributions")
        } else {
            db.collection("contributions").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Contribution::class.java, estimate)
                        .sortedWith(compareByDescending<Contribution> { it.year }.thenByDescending { it.month })
                }
                .catch { error -> logIfActive(error, OperationType.LIST, "contributions", uid); throw error }
        )
    }

    suspend fun submitContribution(
        userId: String,
        memberName: String,
        memberNumber: String?,
        sectionId: String,
        year: Long,
        month: Long,
        amountFcfa: Long,
        method: PaymentMethod,
        reference: String?
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(amountFcfa >= JcbReferenceData.MONTHLY_DUES_FCFA) { "La cotisation minimale est de 200 FCFA." }
            require(month in 1..12) { "Mois invalide." }
            // Deterministic document ID prevents duplicate payments for the same member, month & year
            val docId = "${userId}_${year}_${month}"
            val docRef = db.collection("contributions").document(docId)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                return Result.failure(IllegalStateException("Une cotisation existe déjà pour ce mois."))
            }
            val dateLabel = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date())
            val payload = mapNotNull(
                "userId" to userId,
                "memberName" to memberName.trim(),
                "memberNumber" to memberNumber?.takeIf { it.isNotBlank() },
                "sectionId" to sectionId.ifBlank { "sec_bdk_centre" },
                "year" to year,
                "month" to month,
                "amountFcfa" to amountFcfa,
                "paymentMethod" to method.name,
                "paymentReference" to reference?.trim()?.takeIf { it.isNotBlank() },
                "status" to "PENDING",
                "paidDateLabel" to dateLabel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "contributions/${userId}_${year}_${month}")
            Result.failure(e)
        }
    }

    suspend fun confirmContribution(
        contribution: Contribution,
        approve: Boolean,
        actorName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val receiptCode = "JCB-${contribution.year}-${contribution.month.toString().padStart(2, '0')}-${contribution.id.takeLast(5).uppercase()}"
            val updates = mutableMapOf<String, Any>(
                "status" to if (approve) "CONFIRMED" else "REJECTED",
                "confirmedBy" to actorName.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (approve) updates["receiptCode"] = receiptCode
            db.collection("contributions").document(contribution.id).update(updates).await()
            logAudit(
                adminUid, actorName,
                if (approve) "CONFIRM_CONTRIBUTION" else "REJECT_CONTRIBUTION",
                "contributions", contribution.id,
                "${contribution.memberName} • ${contribution.month}/${contribution.year} • ${contribution.amountFcfa} FCFA"
            )
            createNotification(
                title = if (approve) "Cotisation confirmée" else "Cotisation refusée",
                message = if (approve) "Votre cotisation (${contribution.month}/${contribution.year}) de ${contribution.amountFcfa} FCFA est confirmée. Reçu : $receiptCode"
                else "Votre versement (${contribution.month}/${contribution.year}) nécessite une vérification auprès de la trésorerie.",
                type = NotificationType.COTISATION,
                targetUserId = contribution.userId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "contributions/${contribution.id}")
            Result.failure(e)
        }
    }

    // --- ACTIVITIES & ATTENDANCE ---
    fun observeActivities(): Flow<List<Activity>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("activities").snapshots()
                .map { snap ->
                    snap.toObjects(Activity::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logIfActive(error, OperationType.LIST, "activities", uid); throw error }
        )
    }

    suspend fun createActivity(
        title: String,
        description: String,
        type: ActivityType,
        dateLabel: String,
        timeLabel: String,
        location: String,
        organizer: String,
        actorName: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val ref = db.collection("activities").document()
            ref.set(
                mapOf(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "type" to type.name,
                    "dateLabel" to dateLabel.trim(),
                    "timeLabel" to timeLabel.trim(),
                    "location" to location.trim(),
                    "organizer" to organizer.trim(),
                    "attendeeCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotification(title.trim(), "$dateLabel à $timeLabel • $location", NotificationType.ACTIVITE, "ALL")
            logAudit(uid, actorName, "CREATE_ACTIVITY", "activities", ref.id, title.trim())
            syncPublicStats()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activities")
            Result.failure(e)
        }
    }

    suspend fun registerAttendance(
        activityId: String,
        memberName: String,
        memberNumber: String?
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val ref = db.collection("activities").document(activityId).collection("attendance").document(uid)
            val payload = mapNotNull(
                "userId" to uid,
                "memberName" to memberName.trim(),
                "memberNumber" to memberNumber?.takeIf { it.isNotBlank() },
                "status" to "REGISTERED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activities/$activityId/attendance/$uid")
            Result.failure(e)
        }
    }

    // --- PROJECTS & INITIATIVES ---
    fun observeProjects(uid: String, isExecutiveBoard: Boolean): Flow<List<ProjectInitiative>> = flow {
        if (isExecutiveBoard) {
            emitAll(
                db.collection("projects").snapshots()
                    .map { snap ->
                        snap.toObjects(ProjectInitiative::class.java, estimate)
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    }
                    .catch { error -> logIfActive(error, OperationType.LIST, "projects", uid); throw error }
            )
        } else {
            emitAll(
                db.collection("projects")
                    .whereEqualTo("authorId", uid)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(ProjectInitiative::class.java, estimate)
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    }
                    .catch { error -> logIfActive(error, OperationType.LIST, "projects", uid); throw error }
            )
        }
    }

    suspend fun createProject(
        authorName: String,
        authorPhone: String?,
        sectionId: String,
        title: String,
        description: String,
        category: ProjectCategory,
        locality: String,
        objectives: String,
        expectedResults: String,
        needs: String,
        submitImmediately: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val ref = db.collection("projects").document()
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName.trim(),
                "sectionId" to sectionId.ifBlank { "sec_bdk_centre" },
                "title" to title.trim(),
                "description" to description.trim(),
                "category" to category.name,
                "locality" to locality.trim(),
                "objectives" to objectives.trim(),
                "expectedResults" to expectedResults.trim(),
                "needs" to needs.trim(),
                "status" to if (submitImmediately) "SOUMIS" else "BROUILLON",
                "progressPercent" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanPhone = authorPhone?.trim().orEmpty()
            if (cleanPhone.isNotBlank()) {
                payload["authorPhone"] = cleanPhone.take(30)
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "projects")
            Result.failure(e)
        }
    }

    suspend fun updateProjectLifecycle(
        project: ProjectInitiative,
        newStatus: ProjectStatus,
        progressPercent: Long,
        responsibleName: String?,
        finalReport: String?,
        actorName: String,
        canAudit: Boolean = false,
        meetingDate: String? = null,
        meetingTime: String? = null,
        meetingLocation: String? = null,
        meetingNote: String? = null
    ): Result<Unit> {
        val actorUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "progressPercent" to progressPercent.coerceIn(0, 100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!responsibleName.isNullOrBlank()) updates["responsibleName"] = responsibleName.trim().take(120)
            if (!finalReport.isNullOrBlank()) updates["finalReport"] = finalReport.trim().take(2500)
            val cleanDate = meetingDate?.trim().orEmpty()
            if (cleanDate.isNotBlank()) {
                updates["meetingDate"] = cleanDate.take(40)
                updates["meetingScheduledBy"] = actorName.trim().take(120)
                val cleanTime = meetingTime?.trim().orEmpty()
                if (cleanTime.isNotBlank()) updates["meetingTime"] = cleanTime.take(30)
                val cleanLoc = meetingLocation?.trim().orEmpty()
                if (cleanLoc.isNotBlank()) updates["meetingLocation"] = cleanLoc.take(160)
                val cleanNote = meetingNote?.trim().orEmpty()
                if (cleanNote.isNotBlank()) updates["meetingNote"] = cleanNote.take(400)
            }
            db.collection("projects").document(project.id).update(updates).await()
            if (canAudit) {
                logAudit(
                    actorUid,
                    actorName,
                    if (cleanDate.isNotBlank()) "SCHEDULE_PROJECT_MEETING" else "UPDATE_PROJECT_STATUS",
                    "projects",
                    project.id,
                    "${project.title} -> ${newStatus.label}${if (cleanDate.isNotBlank()) " (RDV $cleanDate)" else ""}"
                )
                createNotification(
                    title = if (cleanDate.isNotBlank()) "Rendez-vous projet fixé" else "Mise à jour de projet",
                    message = if (cleanDate.isNotBlank())
                        "« ${project.title} » : RDV le $cleanDate${meetingTime?.takeIf { it.isNotBlank() }?.let { " à $it" }.orEmpty()}${meetingLocation?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()}."
                    else
                        "« ${project.title} » passe au statut : ${newStatus.label} (${progressPercent}%).",
                    type = NotificationType.PROJET,
                    targetUserId = project.authorId
                )
                syncPublicStats()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "projects/${project.id}")
            Result.failure(e)
        }
    }

    fun observeProjectComments(projectId: String): Flow<List<ProjectComment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("projects").document(projectId).collection("comments").snapshots()
                .map { snap ->
                    snap.toObjects(ProjectComment::class.java, estimate)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logIfActive(error, OperationType.LIST, "projects/$projectId/comments", uid); throw error }
        )
    }

    suspend fun addProjectComment(projectId: String, authorName: String, text: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(text.trim().isNotEmpty()) { "Le commentaire est vide." }
            db.collection("projects").document(projectId).collection("comments").document().set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.trim(),
                    "text" to text.trim().take(800),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "projects/$projectId/comments")
            Result.failure(e)
        }
    }

    // --- DOCUMENTS ---
    fun observeDocuments(isAdmin: Boolean): Flow<List<JcbDocument>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("documents")
        } else {
            db.collection("documents").whereEqualTo("accessLevel", "PUBLIC_MEMBER")
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(JcbDocument::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logIfActive(error, OperationType.LIST, "documents", uid); throw error }
        )
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(uid: String, isAdmin: Boolean): Flow<List<NotificationItem>> = flow {
        val query = if (isAdmin) {
            db.collection("notifications")
        } else {
            db.collection("notifications").whereIn("targetUserId", listOf("ALL", uid))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logIfActive(error, OperationType.LIST, "notifications", uid); throw error }
        )
    }

    fun observeReadNotificationIds(uid: String): Flow<Set<String>> =
        db.collection("users").document(uid).collection("read_notifications").snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .catch { error -> logIfActive(error, OperationType.LIST, "users/$uid/read_notifications", uid); throw error }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).collection("read_notifications").document(notifId).set(
                mapOf(
                    "notifId" to notifId,
                    "readAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/read_notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun createNotification(
        title: String,
        message: String,
        type: NotificationType,
        targetUserId: String
    ): Result<Unit> {
        return try {
            db.collection("notifications").document().set(
                mapOf(
                    "title" to title.trim().take(140),
                    "message" to message.trim().take(800),
                    "type" to type.name,
                    "targetUserId" to targetUserId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    // --- AUDIT LOGS ---
    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logIfActive(error, OperationType.LIST, "audit_logs", uid); throw error }
        )
    }

    private suspend fun logAudit(
        actorId: String,
        actorName: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorId" to actorId,
                    "actorName" to actorName.trim().take(120),
                    "action" to action.take(100),
                    "targetType" to targetType.take(60),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }

    // --- ADMIN SEEDING OF INSTITUTIONAL REFERENCE DATA ---
    suspend fun seedReferenceData(actorName: String): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val batch = db.batch()
            JcbReferenceData.DEFAULT_SECTIONS.forEach { sec ->
                batch.set(
                    db.collection("sections").document(sec.id),
                    mapOf(
                        "name" to sec.name,
                        "code" to sec.code,
                        "commune" to sec.commune,
                        "description" to sec.description,
                        "leaderName" to sec.leaderName,
                        "leaderRole" to sec.leaderRole,
                        "memberCount" to sec.memberCount,
                        "meetingSchedule" to sec.meetingSchedule,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            JcbReferenceData.PUBLIC_EXECUTIVE_ROLES.forEach { m ->
                batch.set(
                    db.collection("executive_board").document(m.id),
                    mapOf(
                        "fullName" to m.fullName,
                        "position" to m.position,
                        "commission" to m.commission,
                        "mandatePeriod" to m.mandatePeriod,
                        "bio" to m.bio,
                        "orderIndex" to m.orderIndex,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("news").document("news_welcome"),
                mapOf(
                    "title" to "Bienvenue sur la plateforme officielle JCB",
                    "summary" to "L'espace numérique unifié pour les membres et les sections de Bondoukou.",
                    "content" to "Cette plateforme permet désormais le suivi des adhésions, des cotisations mensuelles (200 FCFA), des réunions et des projets proposés par la jeunesse de Bondoukou.",
                    "category" to "COMMUNIQUE",
                    "authorName" to actorName,
                    "authorId" to adminUid,
                    "status" to "PUBLISHED",
                    "pinned" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("activities").document("act_ag_2027"),
                mapOf(
                    "title" to "Assemblée Générale d'Orientation",
                    "description" to "Présentation des objectifs annuels, revue des sections et validation des commissions de travail.",
                    "type" to "REUNION",
                    "dateLabel" to "Samedi 16 Janvier 2027",
                    "timeLabel" to "15h00 – 17h30",
                    "location" to "Salle de conférences, Bondoukou Centre",
                    "organizer" to "Bureau Exécutif",
                    "attendeeCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("documents").document("doc_statuts"),
                mapOf(
                    "title" to "Statuts officiels de la JCB (Art. 1 à 29)",
                    "category" to "STATUTS",
                    "version" to "2019",
                    "dateLabel" to "10/11/2019 • Mairie N° 2019/3818",
                    "summary" to "Loi n° 60-315 du 21/09/1960 : buts, siège (Zanzan résidentiel), 4 organes (AG, BE, TG, CC), droits, devoirs et mandat de 3 ans.",
                    "accessLevel" to "PUBLIC_MEMBER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("documents").document("doc_reglement"),
                mapOf(
                    "title" to "Règlement intérieur JCB (Art. 1 à 33)",
                    "category" to "REGLEMENT",
                    "version" to "2019",
                    "dateLabel" to "10/11/2019 • Mairie N° 2019/3818",
                    "summary" to "Adhésion (1 000 F / 2 000 F), cotisation (200 F), solidarité, prêts (12 mois / 500 000 F), attributions des organes et sanctions (Art. 26).",
                    "accessLevel" to "PUBLIC_MEMBER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("documents").document("doc_pv_bureau"),
                mapOf(
                    "title" to "PV — Réunion du Bureau Exécutif",
                    "category" to "COMPTE_RENDU",
                    "version" to "v1.0",
                    "dateLabel" to "Décembre 2026",
                    "summary" to "Document interne réservé aux responsables habilités du bureau exécutif.",
                    "accessLevel" to "CONFIDENTIAL_BOARD",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAudit(adminUid, actorName, "SEED_REFERENCE_DATA", "system", "init", "Initialisation des sections, bureau, actualités et documents de référence.")
            createNotification("Plateforme JCB prête", "Les sections locales et les textes officiels ont été initialisés.", NotificationType.COMMUNIQUE, "ALL")
            syncPublicStats()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed")
            Result.failure(e)
        }
    }

    private fun logIfActive(error: Throwable, op: OperationType, path: String, uid: String) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val exceptionToLog = fsErr ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
