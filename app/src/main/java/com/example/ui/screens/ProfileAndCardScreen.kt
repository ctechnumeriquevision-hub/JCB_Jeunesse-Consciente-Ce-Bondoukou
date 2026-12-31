package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContactMail
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateInfo
import com.example.data.JcbReferenceData
import com.example.data.MemberProfile
import com.example.data.MemberStatus
import com.example.data.NotificationItem
import com.example.data.ProjectCategory
import com.example.data.ProjectInitiative
import com.example.data.ProjectStatus
import com.example.data.Section
import com.example.ui.components.JcbDigitalMemberCard
import com.example.ui.components.JcbSectionHeader
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens

@Composable
fun ProfileAndCardScreen(
    profile: MemberProfile?,
    authEmail: String?,
    isEmailVerified: Boolean = true,
    isAdmin: Boolean,
    canAccessConsole: Boolean = isAdmin,
    hasNotificationPermission: Boolean = true,
    notificationsPaused: Boolean = false,
    sections: List<Section>,
    notifications: List<NotificationItem>,
    readNotifIds: Set<String>,
    myProjects: List<ProjectInitiative> = emptyList(),
    availableUpdate: AppUpdateInfo? = null,
    isCheckingUpdate: Boolean = false,
    onRequestNotificationPermission: () -> Unit = {},
    onToggleNotificationsPaused: (Boolean) -> Unit = {},
    onResendVerificationEmail: () -> Unit = {},
    onCheckVerificationEmail: () -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    onDownloadUpdate: (AppUpdateInfo) -> Unit = {},
    onSubmitProjectRequest: (title: String, authorPhone: String?, desc: String, cat: ProjectCategory, locality: String, objectives: String, results: String, needs: String, submitNow: Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpdateProfile: (nom: String, prenoms: String, tel: String, commune: String, notifEnabled: Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JcbThemeTokens.extended
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showProjectDialog by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    val sectionName = remember(profile, sections) {
        sections.firstOrNull { it.id == profile?.sectionId }?.name
            ?: JcbReferenceData.DEFAULT_SECTIONS.firstOrNull { it.id == profile?.sectionId }?.name
            ?: "Bondoukou Centre"
    }
    val unreadCount = remember(notifications, readNotifIds) {
        notifications.count { it.id !in readNotifIds }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            JcbSectionHeader(
                eyebrow = "Espace personnel",
                title = "Carte & Profil Membre"
            )
        }

        if (!isEmailVerified) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Adresse e-mail non vérifiée (${authEmail.orEmpty()})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "Ouvrez le lien reçu dans votre boîte mail pour valider définitivement votre compte (et vos accès vérifiés).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onResendVerificationEmail,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f).testTag("resend_verification_btn")
                            ) {
                                Text("Renvoyer le lien", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onCheckVerificationEmail,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f).testTag("refresh_verification_btn")
                            ) {
                                Text("J'ai vérifié", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Digital member card with REAL scannable QR code (non-PII verification token)
        item {
            JcbDigitalMemberCard(
                fullName = profile?.fullName?.ifBlank { authEmail ?: "Membre JCB" } ?: (authEmail ?: "Membre JCB"),
                memberNumber = profile?.memberNumber,
                sectionName = sectionName,
                roleLabel = if (isAdmin) "Administrateur • ${profile?.roleEnum?.label ?: "Bureau"}" else (profile?.roleEnum?.label ?: "Membre"),
                statusLabel = profile?.statusEnum?.label ?: "En attente",
                isActive = profile?.statusEnum == MemberStatus.ACTIVE || isAdmin
            )
        }

        // Admin & Secretary General console button if authorized
        if (canAccessConsole) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = JcbForestDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdmin)
                        .testTag("open_admin_dashboard_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(JcbGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = JcbForestDark)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isAdmin) "Tableau de bord Administrateur" else "Console Secrétariat Général",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                if (isAdmin) "Sections, validation des membres, bureau exécutif & audit"
                                else "Créer des sections, affecter les rôles, valider adhésions & annonces",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Personal info summary
        if (profile != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Informations administratives", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                            TextButton(onClick = { showEditDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Modifier")
                            }
                        }
                        InfoLine("Téléphone", profile.telephone)
                        InfoLine("E-mail", profile.email ?: authEmail ?: "—")
                        InfoLine("Commune", profile.commune)
                        InfoLine("Section", sectionName)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Préférences de notifications", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Switch(
                                checked = profile.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateProfile(profile.nom, profile.prenoms, profile.telephone, profile.commune, enabled)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Member's own project requests (confidential: visible only to the author & Executive Board)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.RocketLaunch, contentDescription = null, tint = ext.accentIcon)
                            Spacer(Modifier.width(8.dp))
                            Text("Mes requêtes de projet", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                        }
                        if (myProjects.isNotEmpty()) {
                            JcbStatusBadge("${myProjects.size}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Text(
                        "Soumettez une idée de projet avec votre numéro de téléphone. Seul le Bureau Exécutif peut consulter votre demande et fixer un rendez-vous.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showProjectDialog = true },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_submit_project_btn")
                    ) {
                        Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Soumettre une requête de projet")
                    }
                    if (myProjects.isEmpty()) {
                        Text(
                            "Aucune requête envoyée pour le moment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        myProjects.forEach { proj ->
                            val (badgeBg, badgeFg) = when (proj.statusEnum) {
                                ProjectStatus.APPROUVE, ProjectStatus.TERMINE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                ProjectStatus.EN_COURS -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                ProjectStatus.SOUMIS, ProjectStatus.EN_EXAMEN -> ext.warningContainer to ext.onWarningContainer
                                ProjectStatus.REJETE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                                ProjectStatus.BROUILLON -> ext.neutralContainer to ext.onNeutralContainer
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    JcbStatusBadge(proj.statusEnum.label, badgeBg, badgeFg)
                                    JcbStatusBadge(proj.categoryEnum.label, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(proj.title, style = MaterialTheme.typography.titleSmall, color = ext.headingColor)
                                Text(
                                    "Localité : ${proj.locality}" + (if (!proj.authorPhone.isNullOrBlank()) " • Tél. : ${proj.authorPhone}" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (proj.hasMeeting) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Outlined.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "Rendez-vous confirmé",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        val dateTime = listOfNotNull(
                                            proj.meetingDate?.takeIf { it.isNotBlank() },
                                            proj.meetingTime?.takeIf { it.isNotBlank() }
                                        ).joinToString(" à ")
                                        if (dateTime.isNotBlank()) {
                                            Text(dateTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        if (!proj.meetingLocation.isNullOrBlank()) {
                                            Text("Lieu : ${proj.meetingLocation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        if (!proj.meetingNote.isNullOrBlank()) {
                                            Text(proj.meetingNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                                        }
                                        if (!proj.meetingScheduledBy.isNullOrBlank()) {
                                            Text(
                                                "Fixé par ${proj.meetingScheduledBy}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notifications center
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = ext.accentIcon)
                            Spacer(Modifier.width(8.dp))
                            Text("Centre de notifications", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                        }
                        if (unreadCount > 0) {
                            JcbStatusBadge("$unreadCount non lue(s)", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    if (!hasNotificationPermission) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Activer les notifications JCB (rappel 20 min)")
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Rappels automatiques toutes les 20 min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = !notificationsPaused,
                                onCheckedChange = { enabled -> onToggleNotificationsPaused(!enabled) }
                            )
                        }
                    }
                    if (notifications.isEmpty()) {
                        Text("Aucune notification officielle pour le moment.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        notifications.take(6).forEach { n ->
                            val isRead = n.id in readNotifIds
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isRead) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer)
                                    .clickable { if (!isRead) onMarkNotificationRead(n.id) }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        n.typeEnum.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isRead) ext.accentIcon else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(Modifier.weight(1f))
                                    if (!isRead) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(JcbGold))
                                    }
                                }
                                Text(
                                    n.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isRead) ext.headingColor else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    n.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Institutional & Legal links
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    MenuLinkRow(Icons.Outlined.PrivacyTip, "Politique de confidentialité") {
                        infoDialogTitle = "Politique de confidentialité"
                        infoDialogBody = "La JCB applique le principe de minimisation des données. Aucun annuaire nominatif n'est public, les codes QR ne contiennent aucune donnée personnelle (PII), et aucune affiliation politique n'est exposée publiquement."
                    }
                    MenuLinkRow(Icons.Outlined.Gavel, "Conditions d'utilisation") {
                        infoDialogTitle = "Conditions d'utilisation"
                        infoDialogBody = "L'application JCB Bondoukou est un outil administratif et collaboratif réservé aux membres respectant les statuts et le règlement intérieur. Les rôles et validations sont exclusivement gérés par le Bureau Exécutif."
                    }
                    MenuLinkRow(Icons.Outlined.ContactMail, "Contact & Secrétariat") {
                        infoDialogTitle = "Contacter la JCB"
                        infoDialogBody = "Secrétariat Général — Bondoukou, Région du Gontougo, Côte d'Ivoire.\nE-mail administratif : ctechnumeriquevision@gmail.com\nLes réunions générales sont annoncées dans l'onglet Vie JCB."
                    }
                    MenuLinkRow(Icons.AutoMirrored.Outlined.HelpOutline, "Aide & FAQ") {
                        infoDialogTitle = "Aide & Guide rapide"
                        infoDialogBody = "• Adhésion : validée par le Secrétariat Général après inscription.\n• Cotisations (200 FCFA/mois) : confirmées manuellement par la Trésorerie.\n• Projets : soumettez une initiative et suivez les 6 étapes.\n• Notifications push FCM / Cloud Storage : nécessitent une activation manuelle complémentaire dans la console Firebase."
                    }
                }
            }
        }

        // App version & APK update checker
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = ext.accentIcon)
                            Spacer(Modifier.width(8.dp))
                            Text("Version & Mises à jour", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                        }
                        JcbStatusBadge(
                            "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (availableUpdate != null) {
                        Text(
                            "Nouvelle mise à jour disponible : v${availableUpdate.versionName} (build ${availableUpdate.versionCode}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Button(
                            onClick = { onDownloadUpdate(availableUpdate) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_download_update_btn")
                        ) {
                            Text("Télécharger la mise à jour APK")
                        }
                    } else {
                        Text(
                            "Vous utilisez la version installée v${BuildConfig.VERSION_NAME}. Les nouvelles versions publiées sur GitHub sont détectées automatiquement.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onCheckForUpdate,
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_check_update_btn")
                    ) {
                        Text(if (isCheckingUpdate) "Vérification en cours…" else "Vérifier les mises à jour")
                    }
                    if (availableUpdate == null) {
                        OutlinedButton(
                            onClick = { AppUpdateChecker.openApkDownload(context, AppUpdateChecker.DEFAULT_APK_URL) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_direct_apk_btn")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Télécharger l'APK officiel")
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Se déconnecter")
            }
        }
    }

    if (showEditDialog && profile != null) {
        var nom by remember { mutableStateOf(profile.nom) }
        var prenoms by remember { mutableStateOf(profile.prenoms) }
        var tel by remember { mutableStateOf(profile.telephone) }
        var commune by remember { mutableStateOf(profile.commune) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Modifier mon profil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nom, { nom = it }, label = { Text("Nom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(prenoms, { prenoms = it }, label = { Text("Prénoms") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tel, { tel = it }, label = { Text("Téléphone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(commune, { commune = it }, label = { Text("Commune") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nom, prenoms, tel, commune, profile.notificationsEnabled)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Annuler") } }
        )
    }

    if (showProjectDialog) {
        CreateProjectDialog(
            defaultPhone = profile?.telephone.orEmpty(),
            onDismiss = { showProjectDialog = false },
            onSubmit = { title, phone, desc, cat, loc, obj, res, needs, submitNow ->
                onSubmitProjectRequest(title, phone, desc, cat, loc, obj, res, needs, submitNow)
                showProjectDialog = false
            }
        )
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(infoDialogTitle ?: "") },
            text = { Text(infoDialogBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { infoDialogTitle = null }) { Text("Fermer") } }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun MenuLinkRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = JcbThemeTokens.extended.accentIcon, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
