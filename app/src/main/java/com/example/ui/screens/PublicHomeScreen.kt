package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Activity
import com.example.data.ExecutiveMember
import com.example.data.JcbReferenceData
import com.example.data.NewsItem
import com.example.data.NewsStatus
import com.example.data.PublicStats
import com.example.ui.components.JcbAnimatedLogo
import com.example.ui.components.JcbAnnouncementCardImage
import com.example.ui.components.JcbDrawableImage
import com.example.ui.components.JcbNewsDetailDialog
import com.example.ui.components.JcbSectionHeader
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbEmerald
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens

@Composable
fun PublicHomeScreen(
    isSignedIn: Boolean,
    canAccessFullPortal: Boolean = false,
    memberDisplayName: String?,
    memberStatusLabel: String?,
    unreadNotifications: Int,
    newsItems: List<NewsItem>,
    activities: List<Activity>,
    executiveMembers: List<ExecutiveMember>,
    liveSectionCount: Int?,
    liveProjectCount: Int?,
    liveActivityCount: Int?,
    liveNewsCount: Int?,
    publicStats: PublicStats?,
    onJoinClick: () -> Unit,
    onOpenHub: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedNewsForModal by remember { mutableStateOf<NewsItem?>(null) }
    val publishedNews = newsItems.filter { it.statusEnum == NewsStatus.PUBLISHED }
    val displayedNews = if (publishedNews.isNotEmpty()) publishedNews else if (isSignedIn) emptyList() else JcbReferenceData.PUBLIC_NEWS_PREVIEW
    val displayedActivities = if (isSignedIn) activities else JcbReferenceData.PUBLIC_ACTIVITIES_PREVIEW
    val displayedBoard = if (isSignedIn && executiveMembers.isNotEmpty()) executiveMembers else JcbReferenceData.PUBLIC_EXECUTIVE_ROLES

    val ext = JcbThemeTokens.extended
    val sectionsLabel = when {
        isSignedIn && liveSectionCount != null -> "$liveSectionCount"
        publicStats != null -> "${publicStats.sectionsCount}"
        else -> "—"
    }
    val projectsLabel = when {
        isSignedIn && liveProjectCount != null -> "$liveProjectCount"
        publicStats != null -> "${publicStats.projectsCount}"
        else -> "—"
    }
    val activitiesLabel = when {
        isSignedIn && liveActivityCount != null -> "$liveActivityCount"
        publicStats != null -> "${publicStats.activitiesCount}"
        else -> "—"
    }
    val newsLabel = when {
        isSignedIn && liveNewsCount != null -> "$liveNewsCount"
        publicStats != null -> "${publicStats.newsCount}"
        else -> "—"
    }
    val hasLiveSource = isSignedIn || publicStats != null

    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // --- INSTITUTIONAL TOP BAR + HERO BANNER ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.headerSurface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier.size(42.dp)
                    ) {
                        JcbAnimatedLogo(
                            contentDescription = stringResource(R.string.cd_jcb_emblem),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.padding(3.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "JCB Bondoukou",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.onHeaderSurface
                        )
                        Text(
                            text = stringResource(R.string.jcb_motto),
                            style = MaterialTheme.typography.bodySmall,
                            color = JcbGold
                        )
                    }
                    if (isSignedIn) {
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            Box {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = ext.onHeaderSurface
                                )
                                if (unreadNotifications > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(JcbGold)
                                            .align(Alignment.TopEnd)
                                    )
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onJoinClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JcbGold,
                                contentColor = JcbForestDark
                            ),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("header_join_button")
                        ) {
                            Text("Rejoindre", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                ) {
                    JcbDrawableImage(
                        drawableRes = R.drawable.img_jcb_hero,
                        contentDescription = stringResource(R.string.cd_jcb_hero),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        JcbForestDark.copy(alpha = 0.55f),
                                        JcbForestDark.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = JcbGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Bondoukou • Région du Gontougo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.jcb_full_name),
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Ensemble, bâtissons une jeunesse unie, responsable et engagée pour le développement de notre région.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = if (isSignedIn) onOpenProfile else onJoinClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JcbGold,
                                    contentColor = JcbForestDark
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("hero_primary_cta")
                            ) {
                                Text(
                                    text = if (isSignedIn) "Mon espace" else stringResource(R.string.action_join_jcb),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (canAccessFullPortal) {
                                OutlinedButton(
                                    onClick = onOpenHub,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("hero_secondary_cta")
                                ) {
                                    Text("Statuts & Vie JCB", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onOpenDues,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("hero_secondary_cta")
                                ) {
                                    Text("Mes cotisations", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Welcome banner for signed-in user
        if (isSignedIn && !memberDisplayName.isNullOrBlank()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenProfile)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bienvenue, $memberDisplayName",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Accédez à votre carte numérique, vos cotisations et vos projets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            if (!memberStatusLabel.isNullOrBlank()) {
                                JcbStatusBadge(
                                    label = memberStatusLabel,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- COMPTEURS EN TEMPS RÉEL (AUCUN CHIFFRE DÉMO) ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .alpha(if (hasLiveSource) pulseAlpha else 0.4f)
                                .clip(CircleShape)
                                .background(if (hasLiveSource) ext.liveDot else MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (hasLiveSource) "Chiffres en temps réel (Firestore)" else "Compteurs en attente de synchronisation",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiveMetricTile(
                        value = sectionsLabel,
                        label = "Sections",
                        icon = Icons.Outlined.Groups,
                        onClick = onOpenHub,
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricTile(
                        value = projectsLabel,
                        label = "Projets",
                        icon = Icons.Outlined.RocketLaunch,
                        onClick = onOpenProjects,
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricTile(
                        value = activitiesLabel,
                        label = "Activités",
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = onOpenHub,
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricTile(
                        value = newsLabel,
                        label = "Infos",
                        icon = Icons.Outlined.Article,
                        onClick = onOpenHub,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (publicStats != null && !isSignedIn) {
                    Text(
                        text = "Membres actifs validés : ${publicStats.activeMembersCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- QUICK ACTIONS GRID ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canAccessFullPortal) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickModuleCard("Actualités &\nCommuniqués", Icons.Outlined.Article, onOpenHub, Modifier.weight(1f))
                        QuickModuleCard("Projets &\nInitiatives", Icons.Outlined.RocketLaunch, onOpenProjects, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickModuleCard("Cotisations\n(200 FCFA / mois)", Icons.Outlined.Payments, onOpenDues, Modifier.weight(1f))
                        QuickModuleCard("Statuts &\nDocuments", Icons.Outlined.Description, onOpenHub, Modifier.weight(1f))
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickModuleCard("Mes cotisations\n(200 FCFA / mois)", Icons.Outlined.Payments, onOpenDues, Modifier.weight(1f))
                        QuickModuleCard("Mon profil &\nCarte membre", Icons.Outlined.VerifiedUser, onOpenProfile, Modifier.weight(1f))
                    }
                }
            }
        }

        // --- MOT DU PRÉSIDENT ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                ) {
                    Column {
                        JcbDrawableImage(
                            drawableRes = R.drawable.img_jcb_community,
                            contentDescription = stringResource(R.string.cd_jcb_community),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JcbStatusBadge(
                                label = "MOT DU PRÉSIDENT",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "« La maturité d'une jeunesse se mesure à sa capacité à s'organiser. »",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ext.headingColor
                            )
                            Text(
                                text = "Chers membres et sympathisants de la JCB, cette plateforme numérique incarne notre engagement pour une gouvernance claire, solidaire et orientée vers des actions concrètes au service de Bondoukou et de l'ensemble du Gontougo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "— Le Bureau Exécutif • JCB Bondoukou",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.accentIcon
                            )
                        }
                    }
                }
            }
        }

        // --- HISTOIRE, VISION, MISSION & OBJECTIFS ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JcbSectionHeader(
                    eyebrow = "Notre Identité",
                    title = "Histoire, Vision & Mission",
                    subtitle = "Née de la volonté de rassembler les jeunes de Bondoukou autour de l'excellence citoyenne et de la solidarité."
                )
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        JcbReferenceData.PUBLIC_VISION_POINTS.forEach { point ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.accentIcon,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = point,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- BUREAU EXÉCUTIF ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JcbSectionHeader(
                    eyebrow = "Organisation officielle • 4 organes",
                    title = "Organes & Bureau Exécutif",
                    subtitle = "AG, Bureau Exécutif, Trésorerie Générale et Commissariat aux Comptes (2 commissaires) — ${JcbReferenceData.MANDATE_PERIOD}."
                )
                displayedBoard.forEach { member ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.position, style = MaterialTheme.typography.titleSmall, color = ext.headingColor)
                                Text(member.fullName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(member.commission, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // --- DERNIÈRES ACTUALITÉS ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    JcbSectionHeader(
                        eyebrow = "Communications",
                        title = "Dernières actualités",
                        modifier = Modifier.weight(1f)
                    )
                    if (canAccessFullPortal) {
                        IconButton(onClick = onOpenHub) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Voir toutes les actualités",
                                tint = ext.accentIcon
                            )
                        }
                    }
                }
                if (!isSignedIn && publishedNews.isEmpty()) {
                    Text(
                        text = "Présentation institutionnelle — connectez-vous pour consulter votre profil et vos cotisations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (displayedNews.isEmpty()) {
                    Text(
                        text = "Aucune actualité publiée pour le moment.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val itemsToShow = displayedNews.take(6)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val twoCols = maxWidth >= 640.dp
                        val rows = if (twoCols) itemsToShow.chunked(2) else itemsToShow.map { listOf(it) }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { news ->
                                        val previewText = news.summary.ifBlank { news.content }
                                        val needsSeeMore = news.content.length > 110 || news.content.contains('\n') || previewText.length > 110 || !news.imageDataUrl.isNullOrBlank()
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                                .clickable { selectedNewsForModal = news }
                                        ) {
                                            Column {
                                                if (!news.imageDataUrl.isNullOrBlank()) {
                                                    JcbAnnouncementCardImage(
                                                        imageDataUrl = news.imageDataUrl,
                                                        contentDescription = news.title,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        JcbStatusBadge(
                                                            label = news.categoryEnum.label,
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                        Text(
                                                            news.authorName,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        news.title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        previewText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (needsSeeMore) {
                                                        Text(
                                                            "Voir plus →",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = ext.accentIcon,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(top = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (twoCols && rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- ACTIVITÉS À VENIR ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                JcbSectionHeader(
                    eyebrow = "Agenda",
                    title = "Activités à venir"
                )
                if (displayedActivities.isEmpty()) {
                    Text(
                        text = "Aucune activité enregistrée dans Firestore pour le moment.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    displayedActivities.take(2).forEach { act ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenHub)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(act.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${act.dateLabel} • ${act.timeLabel}", style = MaterialTheme.typography.bodySmall, color = ext.accentIcon)
                                    Text(act.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- SIÈGE SOCIAL, CONTACTS & REPÈRES STATUTAIRES ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JcbSectionHeader(
                    eyebrow = "Références officielles",
                    title = "Siège social & Contacts",
                    subtitle = "Association créée le ${JcbReferenceData.FOUNDED_DATE} • ${JcbReferenceData.LEGALIZATION_REF}"
                )
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Siège : ${JcbReferenceData.HEADQUARTERS}\nBoîte postale : ${JcbReferenceData.POSTAL_ADDRESS}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Phone, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "CEL : ${JcbReferenceData.PHONE_CONTACTS}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Adhésion : 1 000 F (actif) / 2 000 F (BE) • Cotisation : 200 F / réunion • Prêts dès le 12e mois (≥ 500 000 F).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // --- FINAL CTA FOOTER ---
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = JcbEmerald),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when {
                                isSignedIn && canAccessFullPortal -> "Proposez une initiative pour Bondoukou"
                                isSignedIn -> "Suivez vos cotisations & votre profil"
                                else -> "Prêt à vous engager pour Bondoukou ?"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = when {
                                isSignedIn && canAccessFullPortal -> "Chaque responsable peut soumettre un projet de développement communautaire suivi par le bureau exécutif."
                                isSignedIn -> "Consultez votre calendrier de cotisations mensuelles (200 FCFA) et votre carte numérique de membre JCB."
                                else -> "Créez votre compte membre en deux étapes. Après validation par le Secrétariat Général, votre carte numérique avec QR code sera activée."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Button(
                            onClick = when {
                                isSignedIn && canAccessFullPortal -> onOpenProjects
                                isSignedIn -> onOpenDues
                                else -> onJoinClick
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JcbGold,
                                contentColor = JcbForestDark
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("footer_cta_button")
                        ) {
                            Text(
                                text = when {
                                    isSignedIn && canAccessFullPortal -> "Soumettre un projet"
                                    isSignedIn -> "Voir mes cotisations"
                                    else -> stringResource(R.string.action_join_jcb)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    selectedNewsForModal?.let { news ->
        JcbNewsDetailDialog(
            title = news.title,
            categoryLabel = news.categoryEnum.label,
            authorName = news.authorName.ifBlank { "Secrétariat Général" },
            content = news.content.ifBlank { news.summary },
            imageDataUrl = news.imageDataUrl,
            isPinned = news.pinned,
            onDismiss = { selectedNewsForModal = null }
        )
    }
}

@Composable
private fun LiveMetricTile(
    value: String,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JcbThemeTokens.extended
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = ext.headingColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickModuleCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JcbThemeTokens.extended
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = ext.headingColor
            )
        }
    }
}
