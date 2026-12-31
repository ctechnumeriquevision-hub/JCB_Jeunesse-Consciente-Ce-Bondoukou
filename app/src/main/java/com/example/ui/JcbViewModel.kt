package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Activity
import com.example.data.ActivityType
import com.example.data.AppBranding
import com.example.data.AuditLog
import com.example.data.Contribution
import com.example.data.ExecutiveMember
import com.example.data.JcbDocument
import com.example.data.JcbRepository
import com.example.data.JcbRole
import com.example.data.MemberProfile
import com.example.data.MemberStatus
import com.example.data.MembershipRequest
import com.example.data.NewsCategory
import com.example.data.NewsItem
import com.example.data.NewsStatus
import com.example.data.NotificationItem
import com.example.data.PaymentMethod
import com.example.data.PresidentMessage
import com.example.data.SiteBannerConfig
import com.example.data.ProjectCategory
import com.example.data.ProjectComment
import com.example.data.ProjectInitiative
import com.example.data.ProjectStatus
import com.example.data.PublicStats
import com.example.data.Section
import com.example.data.UiState
import com.example.data.userFriendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class JcbViewModel(
    private val repository: JcbRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminChecked = MutableStateFlow(false)
    val adminChecked: StateFlow<Boolean> = _adminChecked.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        refreshAdminStatus()
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
            _adminChecked.value = true
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun <T> Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error [$tag]", root)
                emit(UiState.Error(userFriendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val myProfile: StateFlow<UiState<MemberProfile?>> =
        repository.observeMyProfile(currentUserId).asUiState("myProfile")

    val myMembershipRequest: StateFlow<UiState<MembershipRequest?>> =
        repository.observeMyMembershipRequest(currentUserId).asUiState("myMembershipRequest")

    val publicStats: StateFlow<PublicStats?> =
        repository.observePublicStats()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val branding: StateFlow<AppBranding?> =
        repository.observeBranding()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val presidentMessage: StateFlow<PresidentMessage?> =
        repository.observePresidentMessage()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val heroBanner: StateFlow<SiteBannerConfig?> =
        repository.observeSiteBanner("hero_banner")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val identityBanner: StateFlow<SiteBannerConfig?> =
        repository.observeSiteBanner("identity_banner")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val projectsBanner: StateFlow<SiteBannerConfig?> =
        repository.observeSiteBanner("projects_banner")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val sections: StateFlow<UiState<List<Section>>> =
        repository.observeSections().asUiState("sections")

    val executiveBoard: StateFlow<UiState<List<ExecutiveMember>>> =
        repository.observeExecutiveBoard().asUiState("executiveBoard")

    val canModerateNews: StateFlow<Boolean> = kotlinx.coroutines.flow.combine(isAdmin, myProfile) { admin, pState ->
        val p = (pState as? UiState.Success)?.data
        admin || (p?.statusEnum == MemberStatus.ACTIVE && p.roleEnum in setOf(
            JcbRole.SECRETARY_GENERAL,
            JcbRole.DEPUTY_SECRETARY_GENERAL,
            JcbRole.PRESIDENT,
            JcbRole.SUPER_ADMIN
        ))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val canAccessConsole: StateFlow<Boolean> = canModerateNews

    val isCommOfficer: StateFlow<Boolean> = myProfile.map { pState ->
        val p = (pState as? UiState.Success)?.data
        p?.statusEnum == MemberStatus.ACTIVE && p.roleEnum == JcbRole.COMMUNICATION_OFFICER
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    /** True only when the user is a verified Admin OR an ACTIVE member assigned a role beyond MEMBER. */
    val hasAssignedRole: StateFlow<Boolean> = kotlinx.coroutines.flow.combine(isAdmin, myProfile) { admin, pState ->
        val p = (pState as? UiState.Success)?.data
        admin || (p?.statusEnum == MemberStatus.ACTIVE && p.roleEnum != JcbRole.MEMBER)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    /** True only for Executive Board members (mirrors Firestore isExecutiveBoard()). */
    val isExecutiveBoard: StateFlow<Boolean> = kotlinx.coroutines.flow.combine(isAdmin, myProfile) { admin, pState ->
        val p = (pState as? UiState.Success)?.data
        admin || (p?.statusEnum == MemberStatus.ACTIVE && p.roleEnum in setOf(
            JcbRole.PRESIDENT,
            JcbRole.VICE_PRESIDENT,
            JcbRole.SECRETARY_GENERAL,
            JcbRole.DEPUTY_SECRETARY_GENERAL,
            JcbRole.TREASURER,
            JcbRole.DEPUTY_TREASURER,
            JcbRole.CONTROL_COMMITTEE,
            JcbRole.STATUTORY_AUDITOR,
            JcbRole.ADVISOR,
            JcbRole.SUPER_ADMIN
        ))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val news: StateFlow<UiState<List<NewsItem>>> =
        kotlinx.coroutines.flow.combine(canModerateNews, isCommOfficer) { canMod, isComm -> canMod to isComm }
            .flatMapLatest { (canMod, isComm) ->
                repository.observeNews(currentUserId, canMod, isComm)
            }.asUiState("news")

    val activities: StateFlow<UiState<List<Activity>>> =
        repository.observeActivities().asUiState("activities")

    val contributions: StateFlow<UiState<List<Contribution>>> =
        isAdmin.flatMapLatest { admin ->
            repository.observeContributions(currentUserId, admin)
        }.asUiState("contributions")

    val projects: StateFlow<UiState<List<ProjectInitiative>>> =
        isExecutiveBoard.flatMapLatest { isBe ->
            repository.observeProjects(currentUserId, isBe)
        }.asUiState("projects")

    val documents: StateFlow<UiState<List<JcbDocument>>> =
        isAdmin.flatMapLatest { admin ->
            repository.observeDocuments(admin)
        }.asUiState("documents")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        canModerateNews.flatMapLatest { canMod ->
            repository.observeNotifications(currentUserId, canMod)
        }.asUiState("notifications")

    val readNotificationIds: StateFlow<Set<String>> =
        repository.observeReadNotificationIds(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    // Management reactive streams (Admin & Secretary General / President)
    val allUsers: StateFlow<UiState<List<MemberProfile>>> =
        canModerateNews.flatMapLatest { canMod ->
            if (canMod) repository.observeAllUsers() else flowOf(emptyList())
        }.asUiState("allUsers")

    val membershipRequests: StateFlow<UiState<List<MembershipRequest>>> =
        canModerateNews.flatMapLatest { canMod ->
            if (canMod) repository.observeAllMembershipRequests() else flowOf(emptyList())
        }.asUiState("membershipRequests")

    val auditLogs: StateFlow<UiState<List<AuditLog>>> =
        canModerateNews.flatMapLatest { canMod ->
            if (canMod) repository.observeAuditLogs() else flowOf(emptyList())
        }.asUiState("auditLogs")

    fun observeProjectComments(projectId: String): Flow<List<ProjectComment>> =
        repository.observeProjectComments(projectId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    _feedbackMessage.value = successMessage
                }.onFailure { err ->
                    _feedbackMessage.value = userFriendlyFirestoreMessage(err)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitApplication(
        nom: String,
        prenoms: String,
        telephone: String,
        commune: String,
        sectionId: String,
        consentAccepted: Boolean
    ) = runMutation("Demande d'adhésion envoyée ! En attente de validation du Secrétariat Général.") {
        repository.submitMembershipApplication(nom, prenoms, telephone, commune, sectionId, consentAccepted)
    }

    fun updateProfile(
        nom: String,
        prenoms: String,
        telephone: String,
        commune: String,
        notificationsEnabled: Boolean
    ) = runMutation("Profil mis à jour.") {
        repository.updateMyProfileInfo(nom, prenoms, telephone, commune, notificationsEnabled)
    }

    fun reviewMembership(
        targetUid: String,
        approve: Boolean,
        memberNumber: String?,
        role: JcbRole,
        note: String,
        actorName: String
    ) = runMutation(if (approve) "Adhésion validée et numéro attribué." else "Demande refusée.") {
        repository.reviewMembershipRequest(targetUid, approve, memberNumber, role, note, actorName)
    }

    fun updateMemberRole(
        targetUid: String,
        status: MemberStatus,
        role: JcbRole,
        fonction: String?,
        sectionId: String? = null,
        actorName: String
    ) = runMutation("Statut, rôle et section mis à jour.") {
        repository.updateMemberStatusAndRole(targetUid, status, role, fonction, sectionId, actorName)
    }

    fun saveSection(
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
    ) = runMutation(if (sectionId.isNullOrBlank()) "Nouvelle section créée et publiée." else "Section mise à jour.") {
        repository.saveSection(
            sectionId = sectionId,
            name = name,
            code = code,
            commune = commune,
            description = description,
            leaderName = leaderName,
            leaderRole = leaderRole,
            meetingSchedule = meetingSchedule,
            memberCount = memberCount,
            actorName = actorName
        )
    }

    fun saveExecutiveMember(
        docId: String?,
        fullName: String,
        position: String,
        commission: String,
        mandatePeriod: String,
        bio: String,
        orderIndex: Long,
        actorName: String
    ) = runMutation("Bureau exécutif mis à jour.") {
        repository.saveExecutiveMember(docId, fullName, position, commission, mandatePeriod, bio, orderIndex, actorName)
    }

    fun publishNews(
        title: String,
        summary: String,
        content: String,
        category: NewsCategory,
        authorName: String,
        authorRole: String,
        pinned: Boolean,
        imageDataUrl: String?,
        publishImmediately: Boolean
    ) = runMutation(
        if (publishImmediately) "Annonce publiée à l'accueil."
        else "Annonce soumise au Secrétariat Général pour validation."
    ) {
        val status = if (publishImmediately) NewsStatus.PUBLISHED else NewsStatus.PENDING
        repository.publishNews(title, summary, content, category, authorName, authorRole, pinned, imageDataUrl, status)
    }

    fun moderateNews(
        newsId: String,
        newsTitle: String,
        newStatus: NewsStatus,
        reviewNote: String?,
        actorName: String,
        pinned: Boolean = false
    ) = runMutation(
        when (newStatus) {
            NewsStatus.PUBLISHED -> "Annonce acceptée et publiée à l'accueil."
            NewsStatus.FLAGGED -> "Annonce signalée à l'auteur."
            NewsStatus.REJECTED -> "Annonce refusée."
            NewsStatus.PENDING -> "Annonce remise en attente."
        }
    ) {
        repository.moderateNews(newsId, newsTitle, newStatus, reviewNote, actorName, pinned)
    }

    fun updateNews(
        newsId: String,
        title: String,
        summary: String,
        content: String,
        category: NewsCategory,
        pinned: Boolean,
        imageDataUrl: String?,
        removeImage: Boolean,
        publishImmediately: Boolean,
        actorName: String,
        canAudit: Boolean
    ) = runMutation(
        if (publishImmediately) "Annonce modifiée et enregistrée."
        else "Annonce modifiée et renvoyée au Secrétariat Général pour validation."
    ) {
        val status = if (publishImmediately) NewsStatus.PUBLISHED else NewsStatus.PENDING
        repository.updateNews(newsId, title, summary, content, category, pinned, imageDataUrl, removeImage, status, actorName, canAudit)
    }

    fun deleteNews(newsId: String, title: String, actorName: String) =
        runMutation("Annonce supprimée.") {
            repository.deleteNews(newsId, title, actorName)
        }

    fun submitContribution(
        memberName: String,
        memberNumber: String?,
        sectionId: String,
        year: Long,
        month: Long,
        amountFcfa: Long,
        method: PaymentMethod,
        reference: String?
    ) = runMutation("Versement enregistré (en attente de confirmation du trésorier).") {
        repository.submitContribution(currentUserId, memberName, memberNumber, sectionId, year, month, amountFcfa, method, reference)
    }

    fun confirmContribution(contribution: Contribution, approve: Boolean, actorName: String) =
        runMutation(if (approve) "Cotisation confirmée et reçu généré." else "Cotisation marquée comme refusée.") {
            repository.confirmContribution(contribution, approve, actorName)
        }

    fun createActivity(
        title: String,
        description: String,
        type: ActivityType,
        dateLabel: String,
        timeLabel: String,
        location: String,
        organizer: String,
        actorName: String
    ) = runMutation("Activité programmée.") {
        repository.createActivity(title, description, type, dateLabel, timeLabel, location, organizer, actorName)
    }

    fun registerForActivity(activityId: String, memberName: String, memberNumber: String?) =
        runMutation("Participation enregistrée.") {
            repository.registerAttendance(activityId, memberName, memberNumber)
        }

    fun createProject(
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
    ) = runMutation(if (submitImmediately) "Requête de projet transmise au Bureau Exécutif." else "Brouillon enregistré.") {
        repository.createProject(authorName, authorPhone, sectionId, title, description, category, locality, objectives, expectedResults, needs, submitImmediately)
    }

    fun updateProjectLifecycle(
        project: ProjectInitiative,
        newStatus: ProjectStatus,
        progressPercent: Long,
        responsibleName: String?,
        finalReport: String?,
        actorName: String,
        meetingDate: String? = null,
        meetingTime: String? = null,
        meetingLocation: String? = null,
        meetingNote: String? = null
    ) = runMutation(
        if (!meetingDate.isNullOrBlank()) "Rendez-vous planifié ($meetingDate) et projet mis à jour."
        else "Projet mis à jour (${newStatus.label})."
    ) {
        repository.updateProjectLifecycle(
            project = project,
            newStatus = newStatus,
            progressPercent = progressPercent,
            responsibleName = responsibleName,
            finalReport = finalReport,
            actorName = actorName,
            canAudit = _isAdmin.value,
            meetingDate = meetingDate,
            meetingTime = meetingTime,
            meetingLocation = meetingLocation,
            meetingNote = meetingNote
        )
    }

    fun addProjectComment(projectId: String, authorName: String, text: String) {
        viewModelScope.launch {
            val res = repository.addProjectComment(projectId, authorName, text)
            res.onFailure { _feedbackMessage.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun seedReferenceData(actorName: String) =
        runMutation("Données de référence JCB initialisées dans Firestore.") {
            repository.seedReferenceData(actorName)
        }

    fun updateBrandingLogo(logoDataUrl: String, actorName: String) =
        runMutation("Logo JCB mis à jour en temps réel dans toute l'application !") {
            repository.updateBranding(
                logoDataUrl = logoDataUrl,
                keepExistingLogo = false,
                webPortalUrl = null,
                keepExistingWebUrl = true,
                actorName = actorName
            )
        }

    fun resetBrandingLogo(actorName: String) =
        runMutation("Emblème JCB officiel restauré.") {
            repository.updateBranding(
                logoDataUrl = null,
                keepExistingLogo = false,
                webPortalUrl = null,
                keepExistingWebUrl = true,
                actorName = actorName
            )
        }

    fun updateWebPortalUrl(webPortalUrl: String?, actorName: String) =
        runMutation("URL de l'espace web enregistrée.") {
            repository.updateBranding(
                logoDataUrl = null,
                keepExistingLogo = true,
                webPortalUrl = webPortalUrl,
                keepExistingWebUrl = false,
                actorName = actorName
            )
        }

    fun updatePresidentMessage(
        title: String,
        message: String,
        signature: String?,
        photoDataUrl: String?,
        removePhoto: Boolean,
        actorName: String
    ) = runMutation("Mot du Président mis à jour à l'accueil !") {
        repository.updatePresidentMessage(
            title = title,
            message = message,
            signature = signature,
            photoDataUrl = photoDataUrl,
            removePhoto = removePhoto,
            actorName = actorName
        )
    }

    fun updateSiteBanner(
        docId: String,
        eyebrow: String?,
        title: String,
        subtitle: String?,
        photoDataUrl: String?,
        removePhoto: Boolean,
        actorName: String
    ) = runMutation("Photo et texte mis à jour sur la plateforme !") {
        repository.updateSiteBanner(
            docId = docId,
            eyebrow = eyebrow,
            title = title,
            subtitle = subtitle,
            photoDataUrl = photoDataUrl,
            removePhoto = removePhoto,
            actorName = actorName
        )
    }

    private companion object {
        const val TAG = "JcbViewModel"
    }
}
