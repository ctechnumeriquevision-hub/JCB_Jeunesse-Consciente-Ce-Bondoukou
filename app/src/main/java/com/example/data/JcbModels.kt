package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class JcbRole(val label: String) {
    MEMBER("Membre"),
    SECTION_LEADER("Responsable de section"),
    COMMUNICATION_OFFICER("Chargé de Communication"),
    ADVISOR("Conseiller"),
    CONTROL_COMMITTEE("Comité de Contrôle"),
    STATUTORY_AUDITOR("Commissaire aux Comptes"),
    DEPUTY_TREASURER("Trésorier Général Adjoint"),
    TREASURER("Trésorier Général"),
    DEPUTY_SECRETARY_GENERAL("Secrétaire Général Adjoint"),
    SECRETARY_GENERAL("Secrétaire Général"),
    VICE_PRESIDENT("Vice-Président (Adjoint)"),
    PRESIDENT("Président"),
    SUPER_ADMIN("Super administrateur");

    companion object {
        fun fromRaw(raw: String): JcbRole =
            entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

enum class NewsStatus(val label: String) {
    PENDING("En attente"),
    PUBLISHED("Publiée"),
    FLAGGED("Signalée"),
    REJECTED("Refusée");

    companion object {
        fun fromRaw(raw: String?): NewsStatus =
            entries.firstOrNull { it.name == raw } ?: PUBLISHED
    }
}

enum class MemberStatus(val label: String) {
    PENDING("En attente"),
    ACTIVE("Validé"),
    REJECTED("Refusé"),
    SUSPENDED("Suspendu"),
    DISABLED("Désactivé");

    companion object {
        fun fromRaw(raw: String): MemberStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NewsCategory(val label: String) {
    COMMUNIQUE("Communiqué"),
    ANNONCE("Annonce"),
    CONVOCATION("Convocation"),
    RAPPORT("Rapport"),
    ACTUALITE("Actualité");

    companion object {
        fun fromRaw(raw: String): NewsCategory =
            entries.firstOrNull { it.name == raw } ?: ACTUALITE
    }
}

enum class PaymentMethod(val label: String) {
    ESPECES("Espèces"),
    ORANGE_MONEY("Orange Money"),
    MTN_MONEY("MTN MoMo"),
    MOOV_MONEY("Moov Money"),
    WAVE("Wave"),
    VIREMENT("Virement");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: ORANGE_MONEY
    }
}

enum class ContributionStatus(val label: String) {
    PENDING("En attente"),
    CONFIRMED("Confirmé"),
    REJECTED("Refusé");

    companion object {
        fun fromRaw(raw: String): ContributionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ActivityType(val label: String) {
    REUNION("Réunion"),
    FORMATION("Formation"),
    RENCONTRE("Rencontre"),
    EVENEMENT("Événement"),
    CONVOCATION("Convocation");

    companion object {
        fun fromRaw(raw: String): ActivityType =
            entries.firstOrNull { it.name == raw } ?: REUNION
    }
}

enum class ProjectCategory(val label: String) {
    EDUCATION("Éducation & formation"),
    ENVIRONNEMENT("Environnement & assainissement"),
    ENTREPRENEURIAT("Entrepreneuriat"),
    AGRICULTURE("Agriculture"),
    CULTURE_SPORT("Culture & sport"),
    NUMERIQUE("Innovation numérique"),
    COMMUNAUTAIRE("Développement communautaire");

    companion object {
        fun fromRaw(raw: String): ProjectCategory =
            entries.firstOrNull { it.name == raw } ?: COMMUNAUTAIRE
    }
}

enum class ProjectStatus(val label: String, val stepIndex: Int) {
    BROUILLON("Brouillon", 0),
    SOUMIS("Soumis", 1),
    EN_EXAMEN("En examen", 2),
    APPROUVE("Approuvé", 3),
    EN_COURS("En cours", 4),
    TERMINE("Terminé", 5),
    REJETE("Refusé", -1);

    companion object {
        fun fromRaw(raw: String): ProjectStatus =
            entries.firstOrNull { it.name == raw } ?: BROUILLON
    }
}

enum class DocumentCategory(val label: String) {
    STATUTS("Statuts"),
    REGLEMENT("Règlement intérieur"),
    COMPTE_RENDU("Compte rendu"),
    RAPPORT("Rapport"),
    ADMIN("Administratif"),
    ARCHIVE("Archives");

    companion object {
        fun fromRaw(raw: String): DocumentCategory =
            entries.firstOrNull { it.name == raw } ?: ADMIN
    }
}

enum class NotificationType(val label: String) {
    ACTUALITE("Actualité"),
    COMMUNIQUE("Communiqué"),
    REUNION("Réunion"),
    ACTIVITE("Activité"),
    CONVOCATION("Convocation"),
    ADHESION("Adhésion"),
    PROJET("Projet"),
    COTISATION("Cotisation");

    companion object {
        fun fromRaw(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw } ?: ACTUALITE
    }
}

@Keep
@IgnoreExtraProperties
data class MemberProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nom: String = "",
    val prenoms: String = "",
    val telephone: String = "",
    val email: String? = null,
    val commune: String = "",
    val sectionId: String = "",
    val role: String = "MEMBER",
    val status: String = "PENDING",
    val memberNumber: String? = null,
    val fonction: String? = null,
    val consentAccepted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fullName: String get() = "$prenoms $nom".trim()
    val roleEnum: JcbRole get() = JcbRole.fromRaw(role)
    val statusEnum: MemberStatus get() = MemberStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class MembershipRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nom: String = "",
    val prenoms: String = "",
    val telephone: String = "",
    val commune: String = "",
    val sectionId: String = "",
    val status: String = "PENDING",
    val consentAccepted: Boolean = false,
    val reviewNote: String? = null,
    val assignedMemberNumber: String? = null,
    val reviewedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fullName: String get() = "$prenoms $nom".trim()
}

@Keep
@IgnoreExtraProperties
data class Section(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val commune: String = "",
    val description: String = "",
    val leaderName: String = "",
    val leaderRole: String = "",
    val memberCount: Long = 0L,
    val meetingSchedule: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExecutiveMember(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val position: String = "",
    val commission: String = "",
    val mandatePeriod: String = "",
    val bio: String = "",
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NewsItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val category: String = "ACTUALITE",
    val authorName: String = "",
    val authorId: String = "",
    val authorRole: String? = null,
    val sectionId: String? = null,
    val imageDataUrl: String? = null,
    val status: String = "PUBLISHED",
    val reviewedBy: String? = null,
    val reviewNote: String? = null,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: NewsCategory get() = NewsCategory.fromRaw(category)
    val statusEnum: NewsStatus get() = NewsStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Contribution(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberName: String = "",
    val memberNumber: String? = null,
    val sectionId: String = "",
    val year: Long = 2026L,
    val month: Long = 1L,
    val amountFcfa: Long = 200L,
    val paymentMethod: String = "ORANGE_MONEY",
    val paymentReference: String? = null,
    val status: String = "PENDING",
    val confirmedBy: String? = null,
    val receiptCode: String? = null,
    val paidDateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ContributionStatus get() = ContributionStatus.fromRaw(status)
    val methodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class Activity(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val type: String = "REUNION",
    val dateLabel: String = "",
    val timeLabel: String = "",
    val location: String = "",
    val sectionId: String? = null,
    val organizer: String = "",
    val attendeeCount: Long = 0L,
    val summaryReport: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: ActivityType get() = ActivityType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberName: String = "",
    val memberNumber: String? = null,
    val status: String = "REGISTERED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectInitiative(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhone: String? = null,
    val sectionId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "COMMUNAUTAIRE",
    val locality: String = "",
    val objectives: String = "",
    val expectedResults: String = "",
    val needs: String = "",
    val status: String = "SOUMIS",
    val responsibleName: String? = null,
    val progressPercent: Long = 0L,
    val finalReport: String? = null,
    val meetingDate: String? = null,
    val meetingTime: String? = null,
    val meetingLocation: String? = null,
    val meetingNote: String? = null,
    val meetingScheduledBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ProjectCategory get() = ProjectCategory.fromRaw(category)
    val statusEnum: ProjectStatus get() = ProjectStatus.fromRaw(status)
    val hasMeeting: Boolean get() = !meetingDate.isNullOrBlank()
}

@Keep
@IgnoreExtraProperties
data class ProjectComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JcbDocument(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "ADMIN",
    val version: String = "v1.0",
    val dateLabel: String = "",
    val summary: String = "",
    val accessLevel: String = "PUBLIC_MEMBER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: DocumentCategory get() = DocumentCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "ACTUALITE",
    val targetUserId: String = "ALL",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: NotificationType get() = NotificationType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicStats(
    @DocumentId val id: String = "",
    val sectionsCount: Long = 0L,
    val projectsCount: Long = 0L,
    val activitiesCount: Long = 0L,
    val newsCount: Long = 0L,
    val activeMembersCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppBranding(
    @DocumentId val id: String = "",
    val logoDataUrl: String? = null,
    val logoVersion: Long = 0L,
    val webPortalUrl: String? = null,
    val updatedBy: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PresidentMessage(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val signature: String? = null,
    val photoDataUrl: String? = null,
    val version: Long = 0L,
    val updatedBy: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SiteBannerConfig(
    @DocumentId val id: String = "",
    val eyebrow: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val photoDataUrl: String? = null,
    val version: Long = 0L,
    val updatedBy: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppUpdateInfo(
    @DocumentId val id: String = "",
    val versionCode: Long = 0L,
    val versionName: String = "",
    val apkUrl: String = "",
    val releaseNotes: String? = null,
    val mandatory: Boolean = false,
    val updatedBy: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isValidHttpsApk: Boolean
        get() = apkUrl.startsWith("https://") && versionCode > 0L && versionName.isNotBlank()
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
