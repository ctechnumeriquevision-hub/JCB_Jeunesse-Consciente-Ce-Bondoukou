package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExecutiveMember
import com.example.data.JcbOfficialTexts
import com.example.data.JcbReferenceData
import com.example.ui.components.JcbAnimatedLogo
import com.example.ui.components.JcbSectionHeader
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    executiveMembers: List<ExecutiveMember>,
    canAccessFullPortal: Boolean,
    onOpenStatutesHub: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val ext = JcbThemeTokens.extended
    val displayedBoard = if (executiveMembers.isNotEmpty()) executiveMembers else JcbReferenceData.PUBLIC_EXECUTIVE_ROLES

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("À propos de la JCB", color = ext.onHeaderSurface)
                    Text(
                        text = stringResource(R.string.jcb_motto),
                        style = MaterialTheme.typography.labelSmall,
                        color = JcbGold
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("about_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Retour à l'accueil",
                        tint = ext.onHeaderSurface
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ext.headerSurface)
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // --- INSTITUTIONAL IDENTITY HEADER CARD ---
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.headerSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, JcbGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier
                                    .size(56.dp)
                                    .border(2.dp, JcbGold, CircleShape)
                            ) {
                                JcbAnimatedLogo(
                                    contentDescription = stringResource(R.string.cd_jcb_emblem),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                JcbStatusBadge(
                                    label = "ASSOCIATION APOLITIQUE • 2019",
                                    containerColor = JcbGold,
                                    contentColor = ext.headerSurface
                                )
                                Text(
                                    text = JcbReferenceData.ASSOCIATION_NAME,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.onHeaderSurface
                                )
                                Text(
                                    text = "Organisation, solidarité et insertion des jeunes de Bondoukou et du Gontougo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onHeaderSurface.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // --- NOTRE IDENTITÉ : HISTOIRE, VISION & MISSION ---
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        JcbSectionHeader(
                            eyebrow = "Notre Identité",
                            title = "Histoire, Vision & Mission",
                            subtitle = "Née le ${JcbReferenceData.FOUNDED_DATE} de la volonté de rassembler les jeunes de Bondoukou autour de l'excellence citoyenne et de la solidarité."
                        )
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                // --- ORGANISATION OFFICIELLE : 4 ORGANES & BUREAU EXÉCUTIF ---
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        JcbSectionHeader(
                            eyebrow = "Organisation officielle • 4 organes",
                            title = "Organes & Bureau Exécutif",
                            subtitle = JcbReferenceData.MANDATE_PERIOD
                        )
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Les 4 organes statutaires (Art. 5)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ext.headingColor
                                )
                                JcbReferenceData.OFFICIAL_ORGANS.forEach { organ ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = ext.accentIcon,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = organ,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        displayedBoard.forEach { member ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.Top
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
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(member.position, style = MaterialTheme.typography.titleSmall, color = ext.headingColor)
                                        Text(member.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        if (member.commission.isNotBlank()) {
                                            Text(member.commission, style = MaterialTheme.typography.labelMedium, color = ext.accentIcon)
                                        }
                                        if (member.bio.isNotBlank()) {
                                            Text(member.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // --- RÉFÉRENCES OFFICIELLES : SIÈGE SOCIAL, CONTACTS & REPÈRES ---
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        JcbSectionHeader(
                            eyebrow = "Références officielles",
                            title = "Siège social, Contacts & Légalisation",
                            subtitle = JcbReferenceData.LEGAL_BASIS
                        )
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = ext.accentIcon,
                                        modifier = Modifier.padding(top = 2.dp).size(18.dp)
                                    )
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
                                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "${JcbReferenceData.LEGALIZATION_REF}\nSignataire : ${JcbReferenceData.STATUTES_SIGNATORY}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = ext.accentIcon, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Repères statutaires", style = MaterialTheme.typography.titleSmall, color = ext.headingColor)
                                        JcbOfficialTexts.KEY_FIGURES.forEach { (label, value) ->
                                            Text(
                                                text = "• $label : $value",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (canAccessFullPortal) {
                    item {
                        Button(
                            onClick = {
                                onBack()
                                onOpenStatutesHub()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("about_open_statutes_button")
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Consulter les Statuts & Règlement Intérieur complets")
                        }
                    }
                }
            }
        }
    }
}
