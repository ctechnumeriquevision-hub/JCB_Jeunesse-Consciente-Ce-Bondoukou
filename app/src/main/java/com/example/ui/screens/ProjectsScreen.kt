package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProjectCategory
import com.example.data.ProjectComment
import com.example.data.ProjectInitiative
import com.example.data.ProjectStatus
import com.example.data.SiteBannerConfig
import com.example.ui.components.JcbDrawableImage
import com.example.ui.components.JcbEditableBannerImage
import com.example.ui.components.JcbEmptyState
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    isSignedIn: Boolean,
    isExecutiveBoard: Boolean,
    memberName: String,
    defaultPhone: String,
    memberSectionId: String,
    projectsBanner: SiteBannerConfig? = null,
    projects: List<ProjectInitiative>,
    observeComments: (String) -> Flow<List<ProjectComment>>,
    onCreateProject: (title: String, authorPhone: String?, desc: String, cat: ProjectCategory, locality: String, objectives: String, results: String, needs: String, submitNow: Boolean) -> Unit,
    onUpdateLifecycle: (ProjectInitiative, ProjectStatus, Long, String?, String?, String?, String?, String?, String?) -> Unit,
    onAddComment: (String, String) -> Unit,
    onSignInPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<ProjectCategory?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedProject by remember { mutableStateOf<ProjectInitiative?>(null) }

    val filtered = remember(projects, selectedCategory) {
        if (selectedCategory == null) projects else projects.filter { it.categoryEnum == selectedCategory }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f)
                ) {
                    JcbEditableBannerImage(
                        imageDataUrl = projectsBanner?.photoDataUrl,
                        fallbackDrawableRes = R.drawable.img_jcb_project_eco,
                        contentDescription = projectsBanner?.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.cd_jcb_eco_project),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(JcbForestDark.copy(alpha = 0.35f), JcbForestDark.copy(alpha = 0.88f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            projectsBanner?.eyebrow?.takeIf { it.isNotBlank() } ?: "MODULE STRATÉGIQUE",
                            style = MaterialTheme.typography.labelMedium,
                            color = JcbGold
                        )
                        Text(
                            projectsBanner?.title?.takeIf { it.isNotBlank() } ?: "Projets & Initiatives",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            projectsBanner?.subtitle?.takeIf { it.isNotBlank() } ?: "De la soumission au bilan final pour le développement de Bondoukou.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Lifecycle overview strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("1. Soumission", "2. Examen", "3. Validation", "4. Mise en œuvre", "5. Suivi", "6. Bilan").forEach { step ->
                        JcbStatusBadge(step, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }

            // Category filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Tous (${projects.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    ProjectCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            if (!isSignedIn) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        JcbEmptyState(
                            "Espace collaboratif des initiatives",
                            "Connectez-vous pour proposer vos projets, suivre leur avancement et commenter les initiatives validées."
                        )
                    }
                }
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Button(
                            onClick = onSignInPrompt,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("projects_signin_btn")
                        ) {
                            Text("Se connecter pour proposer un projet")
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        JcbEmptyState(
                            "Aucune initiative dans cette catégorie",
                            "Appuyez sur le bouton + pour soumettre un nouveau projet au Bureau Exécutif."
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { proj ->
                    ProjectCard(
                        project = proj,
                        onClick = { selectedProject = proj },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        if (isSignedIn) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("create_project_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Proposer un projet")
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            defaultPhone = defaultPhone,
            onDismiss = { showCreateDialog = false },
            onSubmit = { title, phone, desc, cat, loc, obj, res, needs, submitNow ->
                onCreateProject(title, phone, desc, cat, loc, obj, res, needs, submitNow)
                showCreateDialog = false
            }
        )
    }

    selectedProject?.let { proj ->
        val comments by observeComments(proj.id).collectAsState(initial = emptyList())
        ModalBottomSheet(onDismissRequest = { selectedProject = null }) {
            ProjectDetailSheet(
                project = proj,
                isExecutiveBoard = isExecutiveBoard,
                comments = comments,
                onUpdateLifecycle = { status, progress, resp, report, mDate, mTime, mLoc, mNote ->
                    onUpdateLifecycle(proj, status, progress, resp, report, mDate, mTime, mLoc, mNote)
                    selectedProject = null
                },
                onAddComment = { text -> onAddComment(proj.id, text) }
            )
        }
    }
}

@Composable
private fun ProjectCard(
    project: ProjectInitiative,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JcbThemeTokens.extended
    val (badgeBg, badgeFg) = statusColors(project.statusEnum)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("project_card_${project.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JcbStatusBadge(project.statusEnum.label, badgeBg, badgeFg)
                JcbStatusBadge(project.categoryEnum.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text(project.title, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
            Text(project.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(project.locality, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text("${project.progressPercent}%", style = MaterialTheme.typography.labelSmall, color = ext.accentIcon)
            }
            LinearProgressIndicator(
                progress = { (project.progressPercent / 100f).coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = ext.chartTrack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Porteur : ${project.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                if (project.hasMeeting) {
                    JcbStatusBadge("RDV : ${project.meetingDate}", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                } else {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Commentaires", tint = ext.accentIcon, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ProjectDetailSheet(
    project: ProjectInitiative,
    isExecutiveBoard: Boolean,
    comments: List<ProjectComment>,
    onUpdateLifecycle: (ProjectStatus, Long, String?, String?, String?, String?, String?, String?) -> Unit,
    onAddComment: (String) -> Unit
) {
    val context = LocalContext.current
    var commentText by remember { mutableStateOf("") }
    var targetStatus by remember(project.id) { mutableStateOf(project.statusEnum) }
    var progress by remember(project.id) { mutableFloatStateOf(project.progressPercent.toFloat()) }
    var responsible by remember(project.id) { mutableStateOf(project.responsibleName ?: "") }
    var finalReport by remember(project.id) { mutableStateOf(project.finalReport ?: "") }
    var meetingDate by remember(project.id) { mutableStateOf(project.meetingDate ?: "") }
    var meetingTime by remember(project.id) { mutableStateOf(project.meetingTime ?: "") }
    var meetingLocation by remember(project.id) { mutableStateOf(project.meetingLocation ?: "Siège social JCB, quartier Zanzan résidentiel") }
    var meetingNote by remember(project.id) { mutableStateOf(project.meetingNote ?: "") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val ext = JcbThemeTokens.extended
        val (bg, fg) = statusColors(project.statusEnum)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JcbStatusBadge(project.statusEnum.label, bg, fg)
            JcbStatusBadge(project.categoryEnum.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(project.title, style = MaterialTheme.typography.headlineMedium, color = ext.headingColor)
        Text("Localité : ${project.locality} • Porteur : ${project.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (!project.authorPhone.isNullOrBlank()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Téléphone du porteur", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
                        Text(project.authorPhone, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Button(
                        onClick = {
                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${project.authorPhone.filter { it.isDigit() || it == '+' }}"))
                            context.startActivity(dial)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Appeler")
                    }
                }
            }
        }

        if (project.hasMeeting) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                        Text("Rendez-vous établi avec le Bureau", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Text("Date : ${project.meetingDate}${project.meetingTime?.takeIf { it.isNotBlank() }?.let { " à $it" }.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    if (!project.meetingLocation.isNullOrBlank()) {
                        Text("Lieu : ${project.meetingLocation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    if (!project.meetingNote.isNullOrBlank()) {
                        Text("Note : ${project.meetingNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    if (!project.meetingScheduledBy.isNullOrBlank()) {
                        Text("Fixé par : ${project.meetingScheduledBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
                    }
                }
            }
        }

        // Lifecycle stepper dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(ProjectStatus.SOUMIS, ProjectStatus.EN_EXAMEN, ProjectStatus.APPROUVE, ProjectStatus.EN_COURS, ProjectStatus.TERMINE).forEachIndexed { idx, step ->
                val done = project.statusEnum.stepIndex >= step.stepIndex && project.statusEnum != ProjectStatus.REJETE
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(step.label.take(7), style = MaterialTheme.typography.bodySmall, color = if (done) ext.accentIcon else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Text(project.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        DetailBlock("Objectifs", project.objectives)
        DetailBlock("Résultats attendus", project.expectedResults)
        DetailBlock("Besoins identifiés", project.needs)
        if (!project.responsibleName.isNullOrBlank()) DetailBlock("Responsable désigné", project.responsibleName)
        if (!project.finalReport.isNullOrBlank()) DetailBlock("Bilan final", project.finalReport)

        if (isExecutiveBoard) {
            HorizontalDivider()
            Text("Validation & Rendez-vous (Bureau Exécutif)", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProjectStatus.entries.forEach { st ->
                    FilterChip(
                        selected = targetStatus == st,
                        onClick = { targetStatus = st },
                        label = { Text(st.label) }
                    )
                }
            }
            OutlinedTextField(meetingDate, { meetingDate = it }, label = { Text("Date du rendez-vous (ex: 15/01/2027)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(meetingTime, { meetingTime = it }, label = { Text("Heure (ex: 15h00)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(meetingLocation, { meetingLocation = it }, label = { Text("Lieu du rendez-vous") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(meetingNote, { meetingNote = it }, label = { Text("Consignes / pièces à apporter") }, modifier = Modifier.fillMaxWidth())
            Text("Avancement : ${progress.toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Slider(
                value = progress,
                onValueChange = { progress = it },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            OutlinedTextField(responsible, { responsible = it }, label = { Text("Responsable désigné") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(finalReport, { finalReport = it }, label = { Text("Rapport d'avancement / bilan") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onUpdateLifecycle(
                        targetStatus,
                        progress.toLong(),
                        responsible.ifBlank { null },
                        finalReport.ifBlank { null },
                        meetingDate.ifBlank { null },
                        meetingTime.ifBlank { null },
                        meetingLocation.ifBlank { null },
                        meetingNote.ifBlank { null }
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (meetingDate.isNotBlank()) "Valider & Fixer le rendez-vous" else "Enregistrer le suivi")
            }
        }

        HorizontalDivider()
        Text("Espace de collaboration (${comments.size})", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
        comments.forEach { c ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(c.authorName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(c.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = commentText,
                onValueChange = { commentText = it },
                placeholder = { Text("Ajouter une contribution…") },
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (commentText.trim().isNotEmpty()) {
                        onAddComment(commentText.trim())
                        commentText = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Envoyer", tint = ext.accentIcon)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DetailBlock(label: String, body: String) {
    if (body.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = JcbThemeTokens.extended.accentIcon)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun CreateProjectDialog(
    defaultPhone: String = "",
    onDismiss: () -> Unit,
    onSubmit: (title: String, authorPhone: String?, desc: String, cat: ProjectCategory, locality: String, objectives: String, results: String, needs: String, submitNow: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var desc by remember { mutableStateOf("") }
    var locality by remember { mutableStateOf("Bondoukou Centre") }
    var objectives by remember { mutableStateOf("") }
    var results by remember { mutableStateOf("") }
    var needs by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ProjectCategory.EDUCATION) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.RocketLaunch, contentDescription = null, tint = JcbThemeTokens.extended.accentIcon) },
        title = { Text("Soumettre une requête de projet") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Seuls les membres du Bureau Exécutif pourront consulter votre demande et vous contacter pour fixer un rendez-vous.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(title, { title = it }, label = { Text("Titre du projet *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("Votre numéro de téléphone *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProjectCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                OutlinedTextField(locality, { locality = it }, label = { Text("Localité concernée *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(objectives, { objectives = it }, label = { Text("Objectifs") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(results, { results = it }, label = { Text("Résultats attendus") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(needs, { needs = it }, label = { Text("Besoins identifiés") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        if (title.trim().length >= 3 && desc.trim().length >= 5) {
                            onSubmit(title, phone.trim().ifBlank { null }, desc, category, locality, objectives, results, needs, false)
                        }
                    }
                ) { Text("Brouillon") }
                Button(
                    onClick = {
                        if (title.trim().length >= 3 && desc.trim().length >= 5 && phone.trim().length >= 6) {
                            onSubmit(title, phone.trim(), desc, category, locality, objectives, results, needs, true)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Soumettre") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun statusColors(status: ProjectStatus): Pair<Color, Color> {
    val ext = JcbThemeTokens.extended
    return when (status) {
        ProjectStatus.APPROUVE, ProjectStatus.TERMINE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ProjectStatus.EN_COURS -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ProjectStatus.SOUMIS, ProjectStatus.EN_EXAMEN -> ext.warningContainer to ext.onWarningContainer
        ProjectStatus.REJETE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ProjectStatus.BROUILLON -> ext.neutralContainer to ext.onNeutralContainer
    }
}
