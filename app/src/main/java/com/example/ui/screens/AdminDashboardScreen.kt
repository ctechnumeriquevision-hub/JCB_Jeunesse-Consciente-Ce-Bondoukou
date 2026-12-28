package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppBranding
import com.example.data.AuditLog
import com.example.data.Contribution
import com.example.data.ContributionStatus
import com.example.data.ExecutiveMember
import com.example.data.JcbRole
import com.example.data.LogoImageEncoder
import com.example.data.MemberProfile
import com.example.data.MemberStatus
import com.example.data.MembershipRequest
import com.example.data.ProjectInitiative
import com.example.data.Section
import com.example.ui.components.JcbAnimatedLogo
import com.example.ui.components.JcbEmptyState
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens
import kotlinx.coroutines.launch

private enum class AdminTab(val label: String) {
    OVERVIEW("Aperçu"),
    BRANDING("Logo & Web"),
    REQUESTS("Demandes"),
    MEMBERS("Membres"),
    BOARD("Bureau"),
    AUDIT("Audit")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    actorName: String,
    branding: AppBranding?,
    users: List<MemberProfile>,
    requests: List<MembershipRequest>,
    sections: List<Section>,
    executiveBoard: List<ExecutiveMember>,
    contributions: List<Contribution>,
    projects: List<ProjectInitiative>,
    auditLogs: List<AuditLog>,
    isBusy: Boolean,
    onReviewRequest: (targetUid: String, approve: Boolean, memberNumber: String?, role: JcbRole, note: String) -> Unit,
    onUpdateMember: (targetUid: String, status: MemberStatus, role: JcbRole, fonction: String?) -> Unit,
    onSaveExecutiveMember: (docId: String?, fullName: String, pos: String, commission: String, mandate: String, bio: String, order: Long) -> Unit,
    onUpdateBrandingLogo: (String) -> Unit,
    onResetBrandingLogo: () -> Unit,
    onUpdateWebPortalUrl: (String?) -> Unit,
    onSeedReferenceData: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var searchQuery by remember { mutableStateOf("") }
    var reviewingRequest by remember { mutableStateOf<MembershipRequest?>(null) }
    var editingMember by remember { mutableStateOf<MemberProfile?>(null) }
    var showAddBoardDialog by remember { mutableStateOf(false) }

    val ext = JcbThemeTokens.extended
    val activeMembers = users.count { it.statusEnum == MemberStatus.ACTIVE }
    val pendingRequests = requests.count { it.status == "PENDING" }
    val totalConfirmedDues = contributions.filter { it.statusEnum == ContributionStatus.CONFIRMED }.sumOf { it.amountFcfa }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Administration JCB", color = ext.onHeaderSurface) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour", tint = ext.onHeaderSurface)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ext.headerSurface)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminTab.entries.forEach { tab ->
                val countSuffix = if (tab == AdminTab.REQUESTS && pendingRequests > 0) " ($pendingRequests)" else ""
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text("${tab.label}$countSuffix") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                AdminTab.OVERVIEW -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Membres validés", "$activeMembers", Modifier.weight(1f))
                            AdminKpiCard("Demandes en attente", "$pendingRequests", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Sections", "${sections.size}", Modifier.weight(1f))
                            AdminKpiCard("Cotisations enc.", "$totalConfirmedDues F", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AdminKpiCard("Projets", "${projects.size}", Modifier.weight(1f))
                            AdminKpiCard("Actions auditées", "${auditLogs.size}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Dataset, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Initialisation Firestore", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Text(
                                    "Crée les 6 sections locales, les postes du bureau exécutif, une actualité de bienvenue, une réunion et les documents statutaires de référence dans Cloud Firestore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Button(
                                    onClick = onSeedReferenceData,
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("admin_seed_button")
                                ) {
                                    Text(if (isBusy) "Initialisation…" else "Initialiser les données de référence")
                                }
                            }
                        }
                    }
                }

                AdminTab.BRANDING -> {
                    item {
                        BrandingAdminCard(
                            branding = branding,
                            isBusy = isBusy,
                            onUpdateLogo = onUpdateBrandingLogo,
                            onResetLogo = onResetBrandingLogo,
                            onUpdateWebPortalUrl = onUpdateWebPortalUrl
                        )
                    }
                }

                AdminTab.REQUESTS -> {
                    val pending = requests.filter { it.status == "PENDING" }
                    if (pending.isEmpty()) {
                        item { JcbEmptyState("Aucune demande en attente", "Toutes les demandes d'adhésion ont été traitées.") }
                    } else {
                        items(pending, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(req.fullName, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                        JcbStatusBadge("En attente", ext.warningContainer, ext.onWarningContainer)
                                    }
                                    Text("${req.commune} • ${req.telephone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Section demandée : ${req.sectionId}", style = MaterialTheme.typography.bodySmall, color = ext.accentIcon)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onReviewRequest(req.userId, false, null, JcbRole.MEMBER, "Dossier incomplet.") }, modifier = Modifier.weight(1f)) {
                                            Text("Refuser")
                                        }
                                        Button(
                                            onClick = { reviewingRequest = req },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Valider") }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.MEMBERS -> {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Rechercher un membre…") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val filtered = users.filter {
                        searchQuery.isBlank() ||
                            it.fullName.contains(searchQuery, ignoreCase = true) ||
                            (it.memberNumber?.contains(searchQuery, ignoreCase = true) == true) ||
                            it.commune.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        item { JcbEmptyState("Aucun membre trouvé", "Modifiez votre recherche.") }
                    } else {
                        items(filtered, key = { it.id }) { m ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(m.fullName, style = MaterialTheme.typography.titleSmall, color = ext.headingColor)
                                        Text("${m.roleEnum.label} • ${m.statusEnum.label}", style = MaterialTheme.typography.bodySmall, color = ext.accentIcon)
                                        Text(m.memberNumber ?: "N° non attribué", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = { editingMember = m }) { Text("Gérer") }
                                }
                            }
                        }
                    }
                }

                AdminTab.BOARD -> {
                    item {
                        Button(
                            onClick = { showAddBoardDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Ajouter un responsable au Bureau")
                        }
                    }
                    items(executiveBoard, key = { it.id }) { m ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(m.position, style = MaterialTheme.typography.titleSmall, color = ext.headingColor)
                                Text(m.fullName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${m.commission} • ${m.mandatePeriod}", style = MaterialTheme.typography.bodySmall, color = ext.accentIcon)
                            }
                        }
                    }
                }

                AdminTab.AUDIT -> {
                    if (auditLogs.isEmpty()) {
                        item { JcbEmptyState("Journal d'audit vide", "Les validations, confirmations et modifications administratives seront tracées ici.") }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        JcbStatusBadge(log.action, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                        Text(log.actorName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewingRequest?.let { req ->
        val suggestedId = remember(req.id) { "JCB-BDK-2026-${req.userId.take(4).uppercase()}" }
        var memberNum by remember { mutableStateOf(suggestedId) }
        var role by remember { mutableStateOf(JcbRole.MEMBER) }
        AlertDialog(
            onDismissRequest = { reviewingRequest = null },
            title = { Text("Valider ${req.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(memberNum, { memberNum = it }, label = { Text("Numéro de membre JCB") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Rôle initial :", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(JcbRole.MEMBER, JcbRole.SECTION_LEADER, JcbRole.TREASURER, JcbRole.SECRETARY_GENERAL).forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewRequest(req.userId, true, memberNum, role, "Validé par $actorName")
                        reviewingRequest = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Approuver") }
            },
            dismissButton = { TextButton(onClick = { reviewingRequest = null }) { Text("Annuler") } }
        )
    }

    editingMember?.let { m ->
        var status by remember { mutableStateOf(m.statusEnum) }
        var role by remember { mutableStateOf(m.roleEnum) }
        var fonction by remember { mutableStateOf(m.fonction ?: "") }
        AlertDialog(
            onDismissRequest = { editingMember = null },
            title = { Text("Gérer ${m.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Statut :", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MemberStatus.entries.forEach { s -> FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) }) }
                    }
                    Text("Rôle :", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JcbRole.entries.forEach { r -> FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) }) }
                    }
                    OutlinedTextField(fonction, { fonction = it }, label = { Text("Fonction / Responsabilité") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMember(m.userId, status, role, fonction.ifBlank { null })
                        editingMember = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { editingMember = null }) { Text("Annuler") } }
        )
    }

    if (showAddBoardDialog) {
        var name by remember { mutableStateOf("") }
        var pos by remember { mutableStateOf("Responsable") }
        var commission by remember { mutableStateOf("") }
        var mandate by remember { mutableStateOf("2026 – 2028") }
        var bio by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBoardDialog = false },
            title = { Text("Ajouter un responsable") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nom & Prénoms") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(pos, { pos = it }, label = { Text("Fonction") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(commission, { commission = it }, label = { Text("Commission") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(mandate, { mandate = it }, label = { Text("Mandat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(bio, { bio = it }, label = { Text("Attributions") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.trim().length >= 2) {
                            onSaveExecutiveMember(null, name, pos, commission, mandate, bio, (executiveBoard.size + 1).toLong())
                            showAddBoardDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Ajouter") }
            },
            dismissButton = { TextButton(onClick = { showAddBoardDialog = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun BrandingAdminCard(
    branding: AppBranding?,
    isBusy: Boolean,
    onUpdateLogo: (String) -> Unit,
    onResetLogo: () -> Unit,
    onUpdateWebPortalUrl: (String?) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val ext = JcbThemeTokens.extended

    var pendingLogoUrl by remember(branding?.logoVersion) { mutableStateOf<String?>(null) }
    var urlInput by remember { mutableStateOf("") }
    var encodingError by remember { mutableStateOf<String?>(null) }
    var isEncoding by remember { mutableStateOf(false) }
    var webUrlInput by remember(branding?.webPortalUrl) { mutableStateOf(branding?.webPortalUrl.orEmpty()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            encodingError = null
            isEncoding = true
            scope.launch {
                val encoded = LogoImageEncoder.encodeUriToDataUrl(context, uri)
                isEncoding = false
                encoded.onSuccess { dataUrl ->
                    pendingLogoUrl = dataUrl
                }.onFailure { err ->
                    encodingError = err.message ?: "Erreur lors du traitement de l'image."
                }
            }
        }
    }

    val previewUrl = pendingLogoUrl ?: branding?.logoDataUrl
    val hasCustomPreview = !previewUrl.isNullOrBlank()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = ext.accentIcon)
                    Text("Logo officiel de l'application", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                }
                Text(
                    "Remplacez le logo affiché sur l'accueil, l'écran de connexion, la carte membre et le portail web synchronisé. La transition s'applique avec une animation fluide en temps réel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Live animated preview (header & large emblem sizes)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.headerSurface, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(76.dp)
                            .border(2.dp, JcbGold, CircleShape)
                    ) {
                        JcbAnimatedLogo(
                            contentDescription = "Aperçu du logo JCB",
                            overrideLogoDataUrl = previewUrl,
                            useOverride = pendingLogoUrl != null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("JCB Bondoukou", style = MaterialTheme.typography.titleMedium, color = ext.onHeaderSurface)
                        Text(
                            when {
                                pendingLogoUrl != null -> "Nouveau logo prêt à appliquer"
                                hasCustomPreview -> "Logo personnalisé actif (v${branding?.logoVersion ?: 1})"
                                else -> "Emblème officiel par défaut"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = JcbGold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(30.dp)) {
                                JcbAnimatedLogo(
                                    contentDescription = "Aperçu compact",
                                    overrideLogoDataUrl = previewUrl,
                                    useOverride = pendingLogoUrl != null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.padding(2.dp)
                                )
                            }
                            Text("Aperçu en-tête", style = MaterialTheme.typography.labelSmall, color = ext.onHeaderSurface.copy(alpha = 0.8f))
                        }
                    }
                }

                // Zero-permission Android Photo Picker button
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isBusy && !isEncoding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_pick_logo_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEncoding) "Optimisation du logo…" else "Choisir une image depuis l'appareil")
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Ou coller une URL HTTPS de logo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val trimmed = urlInput.trim()
                            if (trimmed.startsWith("https://")) {
                                encodingError = null
                                pendingLogoUrl = trimmed
                            } else {
                                encodingError = "L'URL doit commencer par https://"
                            }
                        }
                    ) {
                        Text("Prévisualiser")
                    }
                }

                if (encodingError != null) {
                    Text(encodingError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            pendingLogoUrl = null
                            urlInput = ""
                            encodingError = null
                            onResetLogo()
                        },
                        enabled = !isBusy && (branding?.logoDataUrl != null || pendingLogoUrl != null),
                        modifier = Modifier.weight(1f).testTag("admin_reset_logo_button")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Par défaut")
                    }
                    Button(
                        onClick = {
                            val toSave = pendingLogoUrl ?: return@Button
                            onUpdateLogo(toSave)
                        },
                        enabled = !isBusy && !isEncoding && pendingLogoUrl != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("admin_apply_logo_button")
                    ) {
                        Text(if (isBusy) "Enregistrement…" else "Appliquer le logo")
                    }
                }

                Text(
                    "Note : le logo s'actualise instantanément dans l'application Android et sur l'espace web. L'icône du lanceur système Android reste fixée lors de l'installation de l'APK.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Synchronized Web Portal configuration card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Language, contentDescription = null, tint = ext.accentIcon)
                    Text("Espace Web synchronisé", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                }
                Text(
                    "Le portail web (dossier web/) utilise exactement la même base Cloud Firestore et les mêmes écrans (Accueil, Vie JCB, Projets, Cotisations, Profil/QR, Admin). Une fois hébergé, renseignez son adresse HTTPS ici pour l'ouvrir depuis l'application.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = webUrlInput,
                    onValueChange = { webUrlInput = it },
                    label = { Text("URL HTTPS du portail web") },
                    placeholder = { Text("https://jcb-bondoukou.web.app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onUpdateWebPortalUrl(webUrlInput.trim().ifBlank { null }) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Enregistrer l'URL")
                    }
                    val activeWebUrl = branding?.webPortalUrl
                    if (!activeWebUrl.isNullOrBlank() && activeWebUrl.startsWith("https://")) {
                        OutlinedButton(
                            onClick = { uriHandler.openUri(activeWebUrl) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Ouvrir")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = JcbThemeTokens.extended.accentIcon)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
