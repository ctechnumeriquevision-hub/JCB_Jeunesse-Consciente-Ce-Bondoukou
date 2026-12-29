package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Activity
import com.example.data.ActivityType
import com.example.data.ExecutiveMember
import com.example.data.JcbDocument
import com.example.data.JcbOfficialTexts
import com.example.data.JcbReferenceData
import com.example.data.LogoImageEncoder
import com.example.data.NewsCategory
import com.example.data.NewsItem
import com.example.data.NewsStatus
import com.example.data.Section
import com.example.ui.components.JcbEmptyState
import com.example.ui.components.JcbNewsImage
import com.example.ui.components.JcbSectionHeader
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens
import kotlinx.coroutines.launch

private enum class HubTab(val label: String) {
    NEWS("Actualités"),
    ACTIVITIES("Activités"),
    SECTIONS("Sections"),
    DOCUMENTS("Documents"),
    BOARD("Bureau")
}

@Composable
fun CommunityHubScreen(
    isSignedIn: Boolean,
    currentUserId: String = "",
    isAdmin: Boolean,
    canModerateNews: Boolean = false,
    isCommOfficer: Boolean = false,
    memberName: String,
    memberNumber: String?,
    newsList: List<NewsItem>,
    activities: List<Activity>,
    sections: List<Section>,
    documents: List<JcbDocument>,
    executiveBoard: List<ExecutiveMember>,
    onRegisterAttendance: (String) -> Unit,
    onPublishNews: (title: String, summary: String, content: String, category: NewsCategory, pinned: Boolean, imageDataUrl: String?) -> Unit,
    onUpdateNews: (newsId: String, title: String, summary: String, content: String, category: NewsCategory, pinned: Boolean, imageDataUrl: String?, removeImage: Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onModerateNews: (newsId: String, title: String, newStatus: NewsStatus, reviewNote: String?, pinned: Boolean) -> Unit = { _, _, _, _, _ -> },
    onDeleteNews: (newsId: String, title: String) -> Unit = { _, _ -> },
    onCreateActivity: (String, String, ActivityType, String, String, String, String) -> Unit,
    onSignInPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(HubTab.NEWS) }
    var showNewsDialog by remember { mutableStateOf(false) }
    var editingNewsItem by remember { mutableStateOf<NewsItem?>(null) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var moderatingItem by remember { mutableStateOf<Pair<NewsItem, NewsStatus>?>(null) }
    var expandStatutes by remember { mutableStateOf(false) }
    var expandBylaws by remember { mutableStateOf(false) }
    var expandSanctions by remember { mutableStateOf(false) }

    val ext = JcbThemeTokens.extended
    val shownNews = if (isSignedIn) newsList else JcbReferenceData.PUBLIC_NEWS_PREVIEW
    val shownActivities = if (isSignedIn) activities else JcbReferenceData.PUBLIC_ACTIVITIES_PREVIEW
    val shownSections = if (isSignedIn) sections else JcbReferenceData.DEFAULT_SECTIONS
    val shownBoard = if (isSignedIn && executiveBoard.isNotEmpty()) executiveBoard else JcbReferenceData.PUBLIC_EXECUTIVE_ROLES

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(top = 14.dp, bottom = 10.dp)
            ) {
                JcbSectionHeader(
                    eyebrow = "Vie associative",
                    title = "Informations & Organisation",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("hub_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    HubTab.NEWS -> {
                        if (isCommOfficer && !canModerateNews) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Espace Chargé de Communication", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Text("Appuyez sur + pour proposer une annonce (image + titre + texte). Le Secrétariat Général validera sa mise en ligne.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                }
                            }
                        }
                        if (shownNews.isEmpty()) {
                            item {
                                JcbEmptyState(
                                    "Aucune actualité publiée",
                                    "Les communiqués et convocations officiels du Bureau Exécutif apparaîtront ici."
                                )
                            }
                        } else {
                            items(shownNews, key = { it.id }) { item ->
                                val st = item.statusEnum
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Column {
                                        if (!item.imageDataUrl.isNullOrBlank()) {
                                            JcbNewsImage(
                                                imageDataUrl = item.imageDataUrl,
                                                contentDescription = item.title,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                JcbStatusBadge(
                                                    label = item.categoryEnum.label,
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                if (canModerateNews || isCommOfficer || st != NewsStatus.PUBLISHED) {
                                                    val (bg, fg) = when (st) {
                                                        NewsStatus.PUBLISHED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                                                        NewsStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                                        NewsStatus.FLAGGED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                                        NewsStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                                                    }
                                                    JcbStatusBadge(st.label, bg, fg)
                                                }
                                                if (item.pinned) {
                                                    Icon(Icons.Outlined.PushPin, contentDescription = "Épinglé", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                                }
                                                Spacer(Modifier.weight(1f))
                                                Text(item.authorName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                            Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(item.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                            if (!item.reviewNote.isNullOrBlank() && (canModerateNews || isCommOfficer)) {
                                                Text(
                                                    text = "Note SG (${item.reviewedBy ?: "SG"}) : ${item.reviewNote}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            val canEditThis = canModerateNews || (isCommOfficer && item.authorId == currentUserId)
                                            if (canModerateNews || canEditThis) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (canModerateNews && st != NewsStatus.PUBLISHED) {
                                                        Button(
                                                            onClick = { onModerateNews(item.id, item.title, NewsStatus.PUBLISHED, null, false) },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = MaterialTheme.colorScheme.primary,
                                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                                            )
                                                        ) { Text("Accepter") }
                                                    }
                                                    if (canEditThis) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                editingNewsItem = item
                                                                showNewsDialog = true
                                                            }
                                                        ) {
                                                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("Modifier")
                                                        }
                                                    }
                                                    if (canModerateNews) {
                                                        OutlinedButton(
                                                            onClick = { moderatingItem = item to NewsStatus.FLAGGED }
                                                        ) {
                                                            Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("Signaler")
                                                        }
                                                        if (st != NewsStatus.REJECTED) {
                                                            OutlinedButton(
                                                                onClick = { moderatingItem = item to NewsStatus.REJECTED }
                                                            ) { Text("Refuser") }
                                                        }
                                                        OutlinedButton(
                                                            onClick = { onDeleteNews(item.id, item.title) }
                                                        ) {
                                                            Icon(Icons.Outlined.Delete, contentDescription = "Supprimer", modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HubTab.ACTIVITIES -> {
                        if (shownActivities.isEmpty()) {
                            item {
                                JcbEmptyState(
                                    "Aucune activité programmée",
                                    "Les réunions, formations et rencontres de la JCB seront publiées ici."
                                )
                            }
                        } else {
                            items(shownActivities, key = { it.id }) { act ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            JcbStatusBadge(act.typeEnum.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                            Text(act.organizer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(act.title, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                        Text(act.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("${act.dateLabel} • ${act.timeLabel}", style = MaterialTheme.typography.bodySmall, color = ext.accentIcon)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(act.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        OutlinedButton(
                                            onClick = { if (isSignedIn) onRegisterAttendance(act.id) else onSignInPrompt() },
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.testTag("rsvp_activity_${act.id}")
                                        ) {
                                            Text(if (isSignedIn) "Confirmer ma présence" else "Se connecter pour participer")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HubTab.SECTIONS -> {
                        if (shownSections.isEmpty()) {
                            item {
                                JcbEmptyState(
                                    "Aucune section enregistrée",
                                    "Les administrateurs peuvent initialiser les sections locales depuis le tableau de bord."
                                )
                            }
                        } else {
                            items(shownSections, key = { it.id }) { sec ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(sec.name, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                                JcbStatusBadge(sec.code, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                            }
                                            Text(sec.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Commune : ${sec.commune} • ${sec.meetingSchedule}", style = MaterialTheme.typography.bodySmall, color = ext.accentIcon)
                                            Text("Responsable : ${sec.leaderName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HubTab.DOCUMENTS -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Textes officiels légalisés (2019)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${JcbReferenceData.LEGAL_BASIS}\n${JcbReferenceData.LEGALIZATION_REF}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "Siège : ${JcbReferenceData.HEADQUARTERS} • ${JcbReferenceData.POSTAL_ADDRESS}\nCEL : ${JcbReferenceData.PHONE_CONTACTS}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    .clickable { expandStatutes = !expandStatutes }
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, tint = ext.accentIcon)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Statuts officiels de la JCB", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                            Text("Articles 1 à 29 • Titres I à V", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(if (expandStatutes) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Afficher ou masquer")
                                    }
                                    if (expandStatutes) {
                                        JcbOfficialTexts.STATUTES_ARTICLES.forEach { art ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text("${art.number} : ${art.title}", style = MaterialTheme.typography.labelLarge, color = ext.headingColor)
                                                Text(art.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    .clickable { expandBylaws = !expandBylaws }
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, tint = ext.accentIcon)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Règlement Intérieur JCB", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                            Text("Articles 1 à 33 • Solidarité, prêts, organes & élections", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(if (expandBylaws) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Afficher ou masquer")
                                    }
                                    if (expandBylaws) {
                                        JcbOfficialTexts.BYLAWS_ARTICLES.forEach { art ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text("${art.number} : ${art.title}", style = MaterialTheme.typography.labelLarge, color = ext.headingColor)
                                                Text(art.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                        Text(
                                            text = JcbOfficialTexts.ADOPTION_FOOTER,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    .clickable { expandSanctions = !expandSanctions }
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Outlined.Gavel, contentDescription = null, tint = ext.accentIcon)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Tableau des sanctions (Art. 26 RI)", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                            Text("Avertissement, suspension, blâme, perte de poste & radiation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(if (expandSanctions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Afficher ou masquer")
                                    }
                                    if (expandSanctions) {
                                        JcbOfficialTexts.SANCTIONS_TABLE.forEach { row ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(row.nature, style = MaterialTheme.typography.labelLarge, color = ext.headingColor, modifier = Modifier.weight(1f))
                                                    JcbStatusBadge(row.authority, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                                }
                                                Text(row.motifs, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!isSignedIn) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Archives réservées aux membres", style = MaterialTheme.typography.titleSmall, color = ext.headingColor)
                                        Text("Connectez-vous pour accéder aux comptes rendus, rapports financiers et documents archivés.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Button(
                                            onClick = onSignInPrompt,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Accéder à l'espace membre")
                                        }
                                    }
                                }
                            }
                        } else if (documents.isNotEmpty()) {
                            items(documents, key = { it.id }) { doc ->
                                val confidential = doc.accessLevel == "CONFIDENTIAL_BOARD"
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (confidential) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (confidential) Icons.Outlined.Lock else Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = if (confidential) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                JcbStatusBadge(doc.categoryEnum.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                                if (confidential) {
                                                    JcbStatusBadge("Confidentiel", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                                }
                                            }
                                            Text(doc.title, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                            Text(doc.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Version ${doc.version} • ${doc.dateLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HubTab.BOARD -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Les 4 organes officiels (Art. 5 Statuts)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    JcbReferenceData.OFFICIAL_ORGANS.forEach { organ ->
                                        Text(
                                            text = "• $organ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = JcbReferenceData.MANDATE_PERIOD,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                        items(shownBoard, key = { it.id }) { m ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            ) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(JcbForestDark),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = JcbGold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(m.position, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                        Text("${m.fullName} • ${m.mandatePeriod}", style = MaterialTheme.typography.bodySmall, color = ext.accentIcon)
                                        Text(m.commission, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(m.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if ((selectedTab == HubTab.NEWS && (canModerateNews || isCommOfficer)) || (selectedTab == HubTab.ACTIVITIES && isAdmin)) {
            FloatingActionButton(
                onClick = { if (selectedTab == HubTab.NEWS) showNewsDialog = true else showActivityDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("hub_admin_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Publier")
            }
        }
    }

    if (showNewsDialog) {
        val editing = editingNewsItem
        PublishNewsDialog(
            canPublishDirectly = canModerateNews,
            editingItem = editing,
            onDismiss = {
                showNewsDialog = false
                editingNewsItem = null
            },
            onSubmit = { title, summary, content, cat, imgUrl, removeImg ->
                if (editing != null) {
                    onUpdateNews(editing.id, title, summary, content, cat, editing.pinned, imgUrl, removeImg)
                } else {
                    onPublishNews(title, summary, content, cat, false, imgUrl)
                }
                showNewsDialog = false
                editingNewsItem = null
            }
        )
    }
    moderatingItem?.let { (newsItem, targetStatus) ->
        var note by remember(newsItem.id, targetStatus) { mutableStateOf(newsItem.reviewNote.orEmpty()) }
        AlertDialog(
            onDismissRequest = { moderatingItem = null },
            title = { Text(if (targetStatus == NewsStatus.FLAGGED) "Signaler l'annonce" else "Refuser l'annonce") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(newsItem.title, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Motif / remarque du SG") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onModerateNews(newsItem.id, newsItem.title, targetStatus, note.ifBlank { null }, false)
                        moderatingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text(if (targetStatus == NewsStatus.FLAGGED) "Signaler" else "Refuser") }
            },
            dismissButton = { TextButton(onClick = { moderatingItem = null }) { Text("Annuler") } }
        )
    }
    if (showActivityDialog) {
        CreateActivityDialog(
            onDismiss = { showActivityDialog = false },
            onSubmit = { title, desc, type, date, time, loc, org ->
                onCreateActivity(title, desc, type, date, time, loc, org)
                showActivityDialog = false
            }
        )
    }
}

@Composable
private fun PublishNewsDialog(
    canPublishDirectly: Boolean,
    editingItem: NewsItem? = null,
    onDismiss: () -> Unit,
    onSubmit: (title: String, summary: String, content: String, category: NewsCategory, imageDataUrl: String?, removeImage: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(editingItem?.id) { mutableStateOf(editingItem?.title.orEmpty()) }
    var summary by remember(editingItem?.id) { mutableStateOf(editingItem?.summary.orEmpty()) }
    var content by remember(editingItem?.id) { mutableStateOf(editingItem?.content.orEmpty()) }
    var category by remember(editingItem?.id) { mutableStateOf(editingItem?.categoryEnum ?: NewsCategory.ANNONCE) }
    var imageDataUrl by remember(editingItem?.id) { mutableStateOf(editingItem?.imageDataUrl) }
    var removeImage by remember(editingItem?.id) { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = LogoImageEncoder.encodeAnnouncementUriToDataUrl(context, uri)
                res.onSuccess {
                    imageDataUrl = it
                    removeImage = false
                    imageError = null
                }.onFailure {
                    imageError = it.message ?: "Impossible de charger l'image."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    editingItem != null -> "Modifier l'annonce"
                    canPublishDirectly -> "Publier une annonce officielle"
                    else -> "Proposer une annonce au SG"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editingItem != null && !canPublishDirectly) {
                    Text(
                        "Toute modification sera renvoyée au Secrétariat Général pour revalidation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (!imageDataUrl.isNullOrBlank() && !removeImage) {
                    JcbNewsImage(
                        imageDataUrl = imageDataUrl,
                        contentDescription = "Aperçu de l'annonce",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageDataUrl.isNullOrBlank() || removeImage) "Importer une image" else "Changer l'image")
                    }
                    if (!imageDataUrl.isNullOrBlank() && !removeImage) {
                        OutlinedButton(onClick = {
                            imageDataUrl = null
                            removeImage = true
                        }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Retirer l'image", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text(
                    "Consigne image : privilégiez un format paysage 16:9 (ex. 1280×720 px, JPG/PNG/WebP). Les images portrait sont adaptées automatiquement dans le carrousel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                imageError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(title, { title = it }, label = { Text("Titre de l'annonce *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(summary, { summary = it }, label = { Text("Résumé court (optionnel)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(content, { content = it }, label = { Text("Texte de l'événement / annonce *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NewsCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanSummary = summary.trim().ifBlank { content.trim().take(180) }
                    if (title.trim().length >= 3 && cleanSummary.length >= 3 && content.trim().length >= 5) {
                        onSubmit(title, cleanSummary, content, category, imageDataUrl, removeImage)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    when {
                        editingItem != null && canPublishDirectly -> "Enregistrer"
                        editingItem != null -> "Renvoyer au SG"
                        canPublishDirectly -> "Publier"
                        else -> "Soumettre au SG"
                    }
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun CreateActivityDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, ActivityType, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("Samedi 23 Janvier 2027") }
    var time by remember { mutableStateOf("15h00") }
    var location by remember { mutableStateOf("Bondoukou Centre") }
    var organizer by remember { mutableStateOf("Bureau Exécutif") }
    var type by remember { mutableStateOf(ActivityType.REUNION) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Programmer une activité") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Titre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(time, { time = it }, label = { Text("Heure") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(location, { location = it }, label = { Text("Lieu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.trim().length >= 3) onSubmit(title, desc, type, date, time, location, organizer) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Créer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
