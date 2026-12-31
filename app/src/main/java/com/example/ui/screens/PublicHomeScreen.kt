package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Activity
import com.example.data.JcbReferenceData
import com.example.data.LogoImageEncoder
import com.example.data.NewsItem
import com.example.data.NewsStatus
import com.example.data.NotificationItem
import com.example.data.PresidentMessage
import com.example.data.PublicStats
import com.example.ui.components.JcbAnimatedLogo
import com.example.ui.components.JcbAnnouncementCardImage
import com.example.ui.components.JcbDrawableImage
import com.example.ui.components.JcbNewsDetailDialog
import com.example.ui.components.JcbNotificationsSpotlightCard
import com.example.ui.components.JcbSectionHeader
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbEmerald
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicHomeScreen(
    isSignedIn: Boolean,
    canAccessFullPortal: Boolean = false,
    memberDisplayName: String?,
    memberStatusLabel: String?,
    unreadNotifications: Int,
    newsItems: List<NewsItem>,
    seenNewsIds: Set<String> = emptySet(),
    memberNotifications: List<NotificationItem> = emptyList(),
    readNotifIds: Set<String> = emptySet(),
    hasNotificationPermission: Boolean = true,
    notificationsPaused: Boolean = false,
    activities: List<Activity>,
    presidentMessage: PresidentMessage? = null,
    liveSectionCount: Int?,
    liveProjectCount: Int?,
    liveActivityCount: Int?,
    liveNewsCount: Int?,
    publicStats: PublicStats?,
    onRequestNotificationPermission: () -> Unit = {},
    onToggleNotificationsPaused: (Boolean) -> Unit = {},
    onMarkNewsSeen: (String) -> Unit = {},
    onMarkAllNewsSeen: () -> Unit = {},
    onMarkNotificationRead: (String) -> Unit = {},
    onJoinClick: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenHub: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedNewsForModal by remember { mutableStateOf<NewsItem?>(null) }
    val publishedNews = newsItems.filter { it.statusEnum == NewsStatus.PUBLISHED }
    val unseenPublishedNews = remember(publishedNews, seenNewsIds) {
        publishedNews.filter { it.id.isNotBlank() && it.id !in seenNewsIds }
    }
    val displayedNews = if (publishedNews.isNotEmpty()) publishedNews else if (isSignedIn) emptyList() else JcbReferenceData.PUBLIC_NEWS_PREVIEW
    val displayedActivities = if (isSignedIn) activities else JcbReferenceData.PUBLIC_ACTIVITIES_PREVIEW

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
        initialValue = 0.38f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 940.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // --- INSTITUTIONAL TOP BAR + BREATHABLE HERO ---
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.headerSurface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "JCB Bondoukou",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.onHeaderSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.jcb_motto),
                                style = MaterialTheme.typography.bodySmall,
                                color = JcbGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAbout,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, JcbGold.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("header_about_button")
                        ) {
                            Icon(
                                Icons.Outlined.Info,
                                contentDescription = null,
                                tint = JcbGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("À propos", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.width(6.dp))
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
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("header_join_button")
                            ) {
                                Text("Connexion", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 136.dp, max = 166.dp)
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
                                            JcbForestDark.copy(alpha = 0.56f),
                                            JcbForestDark.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = JcbGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Bondoukou • Région du Gontougo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.jcb_full_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = if (isSignedIn) onOpenProfile else onJoinClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = JcbGold,
                                        contentColor = JcbForestDark
                                    ),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hero_primary_cta")
                                ) {
                                    Text(
                                        text = if (isSignedIn) "Mon espace" else stringResource(R.string.action_join_jcb),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenAbout,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hero_about_cta")
                                ) {
                                    Text("À propos", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // --- POSITION 1 : CHIFFRES EN TEMPS RÉEL (DÈS L'ENTRÉE) ---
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .alpha(if (hasLiveSource) pulseAlpha else 0.45f)
                                    .clip(CircleShape)
                                    .background(if (hasLiveSource) ext.liveDot else MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (hasLiveSource) "Chiffres en temps réel" else "Synchronisation en attente",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.headingColor
                            )
                        }
                        if (publicStats != null && !isSignedIn) {
                            Text(
                                text = "${publicStats.activeMembersCount} membres actifs",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.accentIcon
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            val fourColumns = maxWidth >= 560.dp
                            if (fourColumns) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiveMetricTile(sectionsLabel, "Sections", Icons.Outlined.Groups, 0, onOpenHub, Modifier.weight(1f).fillMaxHeight())
                                    LiveMetricTile(projectsLabel, "Projets", Icons.Outlined.RocketLaunch, 1, onOpenProjects, Modifier.weight(1f).fillMaxHeight())
                                    LiveMetricTile(activitiesLabel, "Activités", Icons.Outlined.CalendarMonth, 2, onOpenHub, Modifier.weight(1f).fillMaxHeight())
                                    LiveMetricTile(newsLabel, "Annonces", Icons.Outlined.Article, 3, onOpenHub, Modifier.weight(1f).fillMaxHeight())
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LiveMetricTile(sectionsLabel, "Sections", Icons.Outlined.Groups, 0, onOpenHub, Modifier.weight(1f).fillMaxHeight())
                                        LiveMetricTile(projectsLabel, "Projets", Icons.Outlined.RocketLaunch, 1, onOpenProjects, Modifier.weight(1f).fillMaxHeight())
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LiveMetricTile(activitiesLabel, "Activités", Icons.Outlined.CalendarMonth, 2, onOpenHub, Modifier.weight(1f).fillMaxHeight())
                                        LiveMetricTile(newsLabel, "Annonces", Icons.Outlined.Article, 3, onOpenHub, Modifier.weight(1f).fillMaxHeight())
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- SIGNED-IN WELCOME STRIP ---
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
                                        text = "Consultez votre carte numérique, vos cotisations et les communications.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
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

            // --- POSITION 2 : NOTIFICATIONS & RAPPELS JCB (AU PREMIER SCROLL) ---
            item {
                JcbNotificationsSpotlightCard(
                    unseenNews = unseenPublishedNews,
                    memberNotifications = memberNotifications,
                    readNotifIds = readNotifIds,
                    hasSystemPermission = hasNotificationPermission,
                    notificationsPaused = notificationsPaused,
                    onRequestPermission = onRequestNotificationPermission,
                    onTogglePaused = onToggleNotificationsPaused,
                    onOpenNews = { news ->
                        if (news.id.isNotBlank()) onMarkNewsSeen(news.id)
                        selectedNewsForModal = news
                    },
                    onMarkNewsSeen = onMarkNewsSeen,
                    onMarkAllSeen = onMarkAllNewsSeen,
                    onMarkNotificationRead = onMarkNotificationRead,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // --- POSITION 3 : COMMUNICATIONS & ANNONCES OFFICIELLES ---
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        JcbSectionHeader(
                            eyebrow = "Communications",
                            title = "Annonces officielles",
                            modifier = Modifier.weight(1f)
                        )
                        if (canAccessFullPortal) {
                            IconButton(onClick = onOpenHub) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Voir toutes les annonces",
                                    tint = ext.accentIcon
                                )
                            }
                        }
                    }
                    if (!isSignedIn && publishedNews.isEmpty()) {
                        Text(
                            text = "Actualités institutionnelles — connectez-vous pour accéder à votre espace membre.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (displayedNews.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        ) {
                            Text(
                                text = "Aucune annonce publiée pour le moment.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        val itemsToShow = displayedNews.take(6)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val twoCols = maxWidth >= 620.dp
                            val rows = if (twoCols) itemsToShow.chunked(2) else itemsToShow.map { listOf(it) }
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowItems.forEach { news ->
                                            val previewText = news.summary.ifBlank { news.content }
                                            val needsSeeMore = news.content.length > 100 || news.content.contains('\n') || previewText.length > 100 || !news.imageDataUrl.isNullOrBlank()
                                            Card(
                                                shape = RoundedCornerShape(18.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                                    .clickable {
                                                        if (news.id.isNotBlank()) onMarkNewsSeen(news.id)
                                                        selectedNewsForModal = news
                                                    }
                                            ) {
                                                Column(modifier = Modifier.fillMaxHeight()) {
                                                    if (!news.imageDataUrl.isNullOrBlank()) {
                                                        JcbAnnouncementCardImage(
                                                            imageDataUrl = news.imageDataUrl,
                                                            contentDescription = news.title,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .padding(16.dp)
                                                            .fillMaxHeight(),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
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
                                                        Spacer(Modifier.weight(1f))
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

            // --- MOT DU PRÉSIDENT (MODIFIABLE PAR L'ADMIN, AVEC BOUTON VOIR PLUS) ---
            item {
                PresidentMessageHomeCard(
                    presidentMessage = presidentMessage,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // --- ACCÈS RAPIDES ---
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (canAccessFullPortal) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickModuleCard("Actualités &\nCommuniqués", Icons.Outlined.Article, onOpenHub, Modifier.weight(1f).fillMaxHeight())
                            QuickModuleCard("Projets &\nInitiatives", Icons.Outlined.RocketLaunch, onOpenProjects, Modifier.weight(1f).fillMaxHeight())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickModuleCard("Cotisations\n(200 FCFA / mois)", Icons.Outlined.Payments, onOpenDues, Modifier.weight(1f).fillMaxHeight())
                            QuickModuleCard("À propos &\nOrganisation", Icons.Outlined.Description, onOpenAbout, Modifier.weight(1f).fillMaxHeight())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickModuleCard("Mes cotisations\n(200 FCFA / mois)", Icons.Outlined.Payments, onOpenDues, Modifier.weight(1f).fillMaxHeight())
                            QuickModuleCard("Mon profil &\nCarte membre", Icons.Outlined.VerifiedUser, onOpenProfile, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }

            // --- AGENDA COMPACT ---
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
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        ) {
                            Text(
                                text = "Aucune activité enregistrée pour le moment.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        displayedActivities.take(2).forEach { act ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    .clickable(onClick = if (canAccessFullPortal) onOpenHub else onOpenAbout)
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
                                    isSignedIn && canAccessFullPortal -> "Soumettez un projet communautaire suivi par le bureau exécutif."
                                    isSignedIn -> "Consultez votre calendrier de cotisations mensuelles (200 FCFA) et votre carte numérique."
                                    else -> "Créez votre compte membre pour suivre vos cotisations et recevoir les communications officielles."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("footer_cta_button")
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
                                OutlinedButton(
                                    onClick = onOpenAbout,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("footer_about_button")
                                ) {
                                    Text("À propos & Bureau", style = MaterialTheme.typography.labelLarge)
                                }
                            }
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
private fun PresidentMessageHomeCard(
    presidentMessage: PresidentMessage?,
    modifier: Modifier = Modifier
) {
    val ext = JcbThemeTokens.extended
    val titleText = presidentMessage?.title?.takeIf { it.isNotBlank() }
        ?: "« La maturité d'une jeunesse se mesure à sa capacité à s'organiser. »"
    val bodyText = presidentMessage?.message?.takeIf { it.isNotBlank() }
        ?: "Chers membres et sympathisants de la JCB, cette plateforme numérique incarne notre engagement pour une gouvernance claire, solidaire et orientée vers des actions concrètes au service de Bondoukou et de l'ensemble du Gontougo."
    val signatureText = presidentMessage?.signature?.takeIf { it.isNotBlank() }
        ?: "— Le Président • JCB Bondoukou"
    val customPhoto = presidentMessage?.photoDataUrl?.trim().takeIf { !it.isNullOrBlank() }

    var isExpanded by remember(presidentMessage?.version, bodyText) { mutableStateOf(false) }
    var hasTextOverflow by remember(presidentMessage?.version, bodyText) { mutableStateOf(false) }
    val showToggle = hasTextOverflow || isExpanded || bodyText.length > 170 || bodyText.count { it == '\n' } >= 3

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        Column {
            PresidentPhotoBanner(
                photoUrl = customPhoto,
                contentDescription = titleText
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
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ext.headingColor
                )
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { layoutResult ->
                        if (layoutResult.hasVisualOverflow) {
                            hasTextOverflow = true
                        }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = signatureText,
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.accentIcon,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (showToggle) {
                        TextButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("president_see_more_button")
                        ) {
                            Text(if (isExpanded) "Voir moins" else "Voir plus")
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresidentPhotoBanner(
    photoUrl: String?,
    contentDescription: String
) {
    val clean = photoUrl?.trim().orEmpty()
    val decodedBitmap = remember(clean) {
        if (clean.startsWith("data:image/")) LogoImageEncoder.decodeDataUrl(clean) else null
    }
    val isLandscape = remember(decodedBitmap) {
        decodedBitmap == null || decodedBitmap.width >= (decodedBitmap.height * 1.12f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedBitmap != null -> {
                if (!isLandscape) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(18.dp)
                    )
                }
                Image(
                    bitmap = decodedBitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = if (isLandscape) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            clean.startsWith("https://") -> {
                AsyncImage(
                    model = clean,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                JcbDrawableImage(
                    drawableRes = R.drawable.img_jcb_community,
                    contentDescription = stringResource(R.string.cd_jcb_community),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun LiveMetricTile(
    value: String,
    label: String,
    icon: ImageVector,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JcbThemeTokens.extended
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var appeared by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        appeared = true
    }

    val entryScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tile_entry_$index"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tile_press_$index"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        modifier = modifier
            .graphicsLayer {
                val combined = entryScale * pressScale
                scaleX = combined
                scaleY = combined
            }
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    fadeIn(tween(220)).togetherWith(fadeOut(tween(180)))
                },
                label = "metric_value_$label"
            ) { animatedVal ->
                Text(
                    text = animatedVal,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = ext.headingColor,
                    maxLines = 1
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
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
