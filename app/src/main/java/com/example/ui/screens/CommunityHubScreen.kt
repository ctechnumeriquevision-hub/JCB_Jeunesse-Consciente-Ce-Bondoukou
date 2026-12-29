package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Activity
import com.example.data.ActivityType
import com.example.data.ExecutiveMember
import com.example.data.JcbDocument
import com.example.data.JcbOfficialTexts
import com.example.data.JcbReferenceData
import com.example.data.NewsCategory
import com.example.data.NewsItem
import com.example.data.Section
import com.example.ui.components.JcbEmptyState
import com.example.ui.components.JcbSectionHeader
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens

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
    isAdmin: Boolean,
    memberName: String,
    memberNumber: String?,
    newsList: List<NewsItem>,
    activities: List<Activity>,
    sections: List<Section>,
    documents: List<JcbDocument>,
    executiveBoard: List<ExecutiveMember>,
    onRegisterAttendance: (String) -> Unit,
    onPublishNews: (String, String, String, NewsCategory, Boolean) -> Unit,
    onCreateActivity: (String, String, ActivityType, String, String, String, String) -> Unit,
    onSignInPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(HubTab.NEWS) }
    var showNewsDialog by remember { mutableStateOf(false) }
    var showActivityDialog by remember { mutableStateOf(false) }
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
                        if (shownNews.isEmpty()) {
                            item {
                                JcbEmptyState(
                                    "Aucune actualité publiée",
                                    "Les communiqués et convocations officiels du Bureau Exécutif apparaîtront ici."
                                )
                            }
                        } else {
                            items(shownNews, key = { it.id }) { item ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            JcbStatusBadge(
                                                label = item.categoryEnum.label,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            if (item.pinned) {
                                                Icon(Icons.Outlined.PushPin, contentDescription = "Épinglé", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Text(item.authorName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                        Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(item.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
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

        if (isAdmin && (selectedTab == HubTab.NEWS || selectedTab == HubTab.ACTIVITIES)) {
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
        PublishNewsDialog(
            onDismiss = { showNewsDialog = false },
            onSubmit = { title, summary, content, cat ->
                onPublishNews(title, summary, content, cat, false)
                showNewsDialog = false
            }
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
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, NewsCategory) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(NewsCategory.COMMUNIQUE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publier une information officielle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Titre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(summary, { summary = it }, label = { Text("Résumé") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(content, { content = it }, label = { Text("Contenu complet") }, minLines = 3, modifier = Modifier.fillMaxWidth())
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
                onClick = { if (title.trim().length >= 3 && summary.trim().length >= 3 && content.trim().length >= 5) onSubmit(title, summary, content, category) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Publier") }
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
