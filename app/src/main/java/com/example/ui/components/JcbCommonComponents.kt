package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Contribution
import com.example.data.JcbReferenceData
import com.example.ui.theme.JcbEmerald
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.AppBranding
import com.example.data.LogoImageEncoder
import com.example.data.NewsItem
import com.example.data.NotificationItem
import com.example.ui.theme.JcbThemeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay

val LocalJcbBranding = staticCompositionLocalOf<AppBranding?> { null }

@Composable
fun JcbDrawableImage(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun JcbAnimatedLogo(
    contentDescription: String,
    modifier: Modifier = Modifier,
    overrideLogoDataUrl: String? = null,
    useOverride: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit
) {
    val branding = LocalJcbBranding.current
    val activeLogoUrl = if (useOverride) overrideLogoDataUrl else branding?.logoDataUrl
    var pulsing by remember { mutableStateOf(false) }

    LaunchedEffect(activeLogoUrl, branding?.logoVersion) {
        pulsing = true
        delay(220)
        pulsing = false
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (pulsing) 1.07f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "jcb_logo_pulse"
    )

    AnimatedContent(
        targetState = activeLogoUrl?.trim().orEmpty(),
        transitionSpec = {
            (fadeIn(animationSpec = tween(420)) +
                scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )).togetherWith(
                fadeOut(animationSpec = tween(260)) +
                    scaleOut(targetScale = 0.88f, animationSpec = tween(260))
            )
        },
        modifier = modifier.graphicsLayer {
            scaleX = pulseScale
            scaleY = pulseScale
        },
        label = "jcb_logo_switch"
    ) { logoUrl ->
        val decodedBitmap = remember(logoUrl) {
            if (logoUrl.startsWith("data:image/")) LogoImageEncoder.decodeDataUrl(logoUrl) else null
        }
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize()
                )
            }
            logoUrl.startsWith("https://") -> {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = contentDescription,
                    placeholder = painterResource(R.drawable.img_jcb_emblem),
                    error = painterResource(R.drawable.img_jcb_emblem),
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                JcbDrawableImage(
                    drawableRes = R.drawable.img_jcb_emblem,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun JcbEditableBannerImage(
    imageDataUrl: String?,
    fallbackDrawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val clean = imageDataUrl?.trim().orEmpty()
    val decodedBitmap = remember(clean) {
        if (clean.startsWith("data:image/")) LogoImageEncoder.decodeDataUrl(clean) else null
    }
    when {
        decodedBitmap != null -> Image(
            bitmap = decodedBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        clean.startsWith("https://") -> AsyncImage(
            model = clean,
            contentDescription = contentDescription,
            contentScale = contentScale,
            placeholder = painterResource(fallbackDrawableRes),
            error = painterResource(fallbackDrawableRes),
            modifier = modifier
        )
        else -> JcbDrawableImage(
            drawableRes = fallbackDrawableRes,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun JcbNewsImage(
    imageDataUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    enableFullScreenPreview: Boolean = true
) {
    val clean = imageDataUrl?.trim().orEmpty()
    if (clean.isBlank()) return
    val decodedBitmap = remember(clean) {
        if (clean.startsWith("data:image/")) LogoImageEncoder.decodeDataUrl(clean) else null
    }
    if (decodedBitmap == null && !clean.startsWith("https://")) return

    var showFullScreen by remember(clean) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .heightIn(min = 140.dp, max = 360.dp)
            .then(
                if (enableFullScreenPreview) Modifier.clickable { showFullScreen = true }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 360.dp)
            )
        } else {
            AsyncImage(
                model = clean,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 360.dp)
            )
        }
    }

    if (showFullScreen) {
        Dialog(
            onDismissRequest = { showFullScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { showFullScreen = false }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = clean,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                IconButton(
                    onClick = { showFullScreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Fermer l'image",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun JcbAnnouncementCardImage(
    imageDataUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val clean = imageDataUrl?.trim().orEmpty()
    if (clean.isBlank()) return
    val decodedBitmap = remember(clean) {
        if (clean.startsWith("data:image/")) LogoImageEncoder.decodeDataUrl(clean) else null
    }
    if (decodedBitmap == null && !clean.startsWith("https://")) return

    val isLandscape = remember(decodedBitmap) {
        decodedBitmap != null && decodedBitmap.width >= (decodedBitmap.height * 1.15f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        // Blurred ambient layer fills the 16:9 frame seamlessly even for portrait flyers
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (isLandscape) 0f else 0.55f }
                    .blur(18.dp)
            )
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = if (isLandscape) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = clean,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.45f }
                    .blur(18.dp)
            )
            AsyncImage(
                model = clean,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun JcbNewsDetailDialog(
    title: String,
    categoryLabel: String,
    authorName: String,
    content: String,
    imageDataUrl: String?,
    isPinned: Boolean,
    onDismiss: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(240)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                ) + slideInVertically(initialOffsetY = { it / 12 }, animationSpec = tween(260)),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180))
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 680.dp)
                        .clickable(enabled = false) { }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (!imageDataUrl.isNullOrBlank()) {
                                JcbNewsImage(
                                    imageDataUrl = imageDataUrl,
                                    contentDescription = title,
                                    contentScale = ContentScale.Fit,
                                    enableFullScreenPreview = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Spacer(Modifier.height(12.dp))
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Fermer l'annonce",
                                    tint = Color.White
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                JcbStatusBadge(
                                    label = categoryLabel,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (isPinned) {
                                    JcbStatusBadge(
                                        label = "À la une",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = JcbThemeTokens.extended.headingColor
                            )
                            Text(
                                text = "Publié par $authorName",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Fermer")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JcbStatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun JcbSectionHeader(
    eyebrow: String? = null,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!eyebrow.isNullOrBlank()) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun JcbLoadingBox(message: String = "Chargement des données…") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun JcbErrorBox(message: String, onRetry: (() -> Unit)? = null) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry) {
                    Text(stringResource(R.string.action_retry))
                }
            }
        }
    }
}

@Composable
fun JcbEmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun JcbQrCodeImage(
    payload: String,
    sizeDp: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val qrBitmap = remember(payload) {
        try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 512, 512, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.rgb(7, 58, 35) else AndroidColor.WHITE
                }
            }
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        } catch (_: Exception) {
            null
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
            .size(sizeDp)
            .border(1.5.dp, JcbGold.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
    ) {
        if (qrBitmap != null) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_qr_code),
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text("QR", style = MaterialTheme.typography.labelLarge, color = JcbEmerald)
            }
        }
    }
}

@Composable
fun JcbDigitalMemberCard(
    fullName: String,
    memberNumber: String?,
    sectionName: String,
    roleLabel: String,
    statusLabel: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val verifyToken = remember(memberNumber) {
        if (!memberNumber.isNullOrBlank()) "JCB-VERIFY:$memberNumber"
        else "JCB-VERIFY:EN-ATTENTE"
    }

    // Carte membre institutionnelle vert foncé/or lisible en mode jour et mode nuit
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(JcbForestDark, JcbEmerald, Color(0xFF147448))
                )
            )
            .border(1.5.dp, JcbGold.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(44.dp)
                ) {
                    JcbAnimatedLogo(
                        contentDescription = stringResource(R.string.cd_jcb_emblem),
                        modifier = Modifier.padding(3.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JCB • BONDOUKOU",
                        style = MaterialTheme.typography.labelLarge,
                        color = JcbGold
                    )
                    Text(
                        text = "Carte Numérique de Membre",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                JcbStatusBadge(
                    label = statusLabel,
                    containerColor = if (isActive) JcbGold else Color.White.copy(alpha = 0.22f),
                    contentColor = if (isActive) JcbForestDark else Color.White
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = fullName.ifBlank { "Membre JCB" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = JcbGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "IDENTIFIANT OFFICIEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = memberNumber ?: "ATTRIBUTION EN COURS",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Section : $sectionName",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    JcbQrCodeImage(payload = verifyToken, sizeDp = 96.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Sans données PII",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
fun JcbReceiptCard(contribution: Contribution) {
    val monthName = JcbReferenceData.MONTHS_FR.getOrElse((contribution.month.toInt() - 1).coerceIn(0, 11)) { "Mois" }
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val accent = JcbThemeTokens.extended.accentIcon

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = primaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Verified, contentDescription = null, tint = accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Reçu officiel de cotisation",
                    style = MaterialTheme.typography.titleMedium,
                    color = onPrimaryContainer
                )
            }
            HorizontalDivider(color = accent.copy(alpha = 0.25f))
            ReceiptRow("Membre", contribution.memberName)
            ReceiptRow("Numéro JCB", contribution.memberNumber ?: "En attente")
            ReceiptRow("Période", "$monthName ${contribution.year}")
            ReceiptRow("Montant", "${contribution.amountFcfa} FCFA")
            ReceiptRow("Mode", contribution.methodEnum.label)
            if (!contribution.paymentReference.isNullOrBlank()) {
                ReceiptRow("Référence", contribution.paymentReference)
            }
            ReceiptRow("Confirmé par", contribution.confirmedBy ?: "Trésorerie Générale")
            ReceiptRow("Code reçu", contribution.receiptCode ?: "—")
            ReceiptRow("Date", contribution.paidDateLabel)
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun JcbAnnouncementSlideBar(
    items: List<NewsItem>,
    onSelectNews: (NewsItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    var currentIndex by remember(items.size) { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) } // 1 = forward, -1 = backward
    val safeIndex = currentIndex.coerceIn(0, items.lastIndex)

    LaunchedEffect(items.size, safeIndex) {
        if (items.size > 1) {
            delay(4500L)
            slideDirection = 1
            currentIndex = (safeIndex + 1) % items.size
        }
    }

    val currentItem = items[safeIndex]
    val badgeText = if (currentItem.pinned) "À LA UNE" else currentItem.categoryEnum.label.uppercase()

    Surface(
        color = Color(0xFF052C1A),
        contentColor = Color.White,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("announcement_slide_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onSelectNews(currentItem) }
                    .padding(start = 10.dp, end = if (items.size > 1) 0.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = JcbGold,
                    contentColor = JcbForestDark,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Campaign,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                AnimatedContent(
                    targetState = currentItem,
                    transitionSpec = {
                        val dir = if (slideDirection >= 0) 1 else -1
                        (slideInHorizontally(animationSpec = tween(380)) { fullWidth -> dir * fullWidth } + fadeIn(tween(260)))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = tween(380)) { fullWidth -> -dir * fullWidth } + fadeOut(tween(220))
                            )
                    },
                    label = "announcement_slide",
                    modifier = Modifier.weight(1f)
                ) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (items.size > 1) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${safeIndex + 1}/${items.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = JcbGold.copy(alpha = 0.92f)
                    )
                    IconButton(
                        onClick = {
                            slideDirection = -1
                            currentIndex = (safeIndex - 1 + items.size) % items.size
                        },
                        modifier = Modifier.testTag("announcement_slide_prev")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Annonce précédente",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            slideDirection = 1
                            currentIndex = (safeIndex + 1) % items.size
                        },
                        modifier = Modifier.testTag("announcement_slide_next")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Annonce suivante",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(JcbGold.copy(alpha = 0.45f))
            )
        }
    }
}

@Composable
fun JcbNotificationBellButton(
    unreadCount: Int,
    hasSystemPermission: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showNeedsPermissionDot = unreadCount <= 0 && !hasSystemPermission
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("home_notifications_button")
    ) {
        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (unreadCount > 0 || !hasSystemPermission) {
                    Icons.Outlined.NotificationsActive
                } else {
                    Icons.Outlined.Notifications
                },
                contentDescription = if (unreadCount > 0) {
                    "Notifications ($unreadCount non lues)"
                } else if (!hasSystemPermission) {
                    "Activer les notifications JCB"
                } else {
                    "Notifications JCB"
                },
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            if (unreadCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = JcbGold,
                    contentColor = JcbForestDark,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .border(1.dp, JcbForestDark, CircleShape)
                ) {
                    Text(
                        text = if (unreadCount > 9) "9+" else "$unreadCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            } else if (showNeedsPermissionDot) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(JcbGold)
                        .border(1.dp, JcbForestDark, CircleShape)
                )
            }
        }
    }
}

@Composable
fun JcbNotificationsDialog(
    unseenNews: List<NewsItem>,
    memberNotifications: List<NotificationItem>,
    readNotifIds: Set<String>,
    hasSystemPermission: Boolean,
    notificationsPaused: Boolean,
    onRequestPermission: () -> Unit,
    onTogglePaused: (Boolean) -> Unit,
    onOpenNews: (NewsItem) -> Unit,
    onMarkNewsSeen: (String) -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = JcbThemeTokens.extended
    val unreadMemberNotifs = remember(memberNotifications, readNotifIds) {
        memberNotifications.filter { it.id !in readNotifIds }
    }
    val totalPending = unseenNews.size + unreadMemberNotifs.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .widthIn(max = 520.dp)
                .border(1.2.dp, JcbGold.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                .testTag("notifications_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(JcbForestDark, JcbEmerald)
                            )
                        )
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier.size(38.dp)
                    ) {
                        JcbAnimatedLogo(
                            contentDescription = "Logo JCB",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.padding(2.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Notifications JCB",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (totalPending > 0) {
                                Surface(
                                    color = JcbGold,
                                    contentColor = JcbForestDark,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "$totalPending",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = JcbGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = when {
                                    !hasSystemPermission -> "Alertes désactivées"
                                    notificationsPaused -> "Rappels en pause"
                                    else -> "Rappel auto toutes les 20 min"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("notifications_dialog_close")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Fermer les notifications",
                            tint = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!hasSystemPermission) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Activez les alertes pour recevoir le logo JCB et le rappel toutes les 20 min.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = onRequestPermission,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("enable_notifications_button")
                                ) {
                                    Text("Activer")
                                }
                            }
                        }
                    }

                    if (totalPending == 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(14.dp)
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = ext.accentIcon
                            )
                            Text(
                                text = "Tout est à jour : vous avez consulté toutes les annonces et notifications JCB.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        unseenNews.forEach { news ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenNews(news)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        JcbAnimatedLogo(
                                            contentDescription = "JCB",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.padding(2.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "JCB • ${news.categoryEnum.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = ext.accentIcon
                                            )
                                            JcbStatusBadge(
                                                label = "Non lu",
                                                containerColor = JcbGold.copy(alpha = 0.25f),
                                                contentColor = JcbForestDark
                                            )
                                        }
                                        Text(
                                            text = news.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ext.headingColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = news.summary.ifBlank { news.content },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = { onMarkNewsSeen(news.id) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Vu", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        unreadMemberNotifs.forEach { notif ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMarkNotificationRead(notif.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        JcbAnimatedLogo(
                                            contentDescription = "JCB",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.padding(2.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "JCB • ${notif.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = notif.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = { onMarkNotificationRead(notif.id) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Lu", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { onTogglePaused(!notificationsPaused) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (notificationsPaused) "Réactiver (20 min)" else "Mettre en pause",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (unseenNews.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onMarkAllSeen,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("mark_all_news_seen_button")
                            ) {
                                Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tout marquer vu", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}


