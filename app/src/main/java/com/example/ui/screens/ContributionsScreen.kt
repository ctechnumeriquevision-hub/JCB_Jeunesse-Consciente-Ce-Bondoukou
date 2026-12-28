package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Contribution
import com.example.data.ContributionStatus
import com.example.data.JcbReferenceData
import com.example.data.PaymentMethod
import com.example.ui.components.JcbEmptyState
import com.example.ui.components.JcbReceiptCard
import com.example.ui.components.JcbSectionHeader
import com.example.ui.components.JcbStatusBadge
import com.example.ui.theme.JcbForestDark
import com.example.ui.theme.JcbGold
import com.example.ui.theme.JcbThemeTokens
import java.util.Calendar

@Composable
fun ContributionsScreen(
    isSignedIn: Boolean,
    isAdmin: Boolean,
    currentUserId: String?,
    contributions: List<Contribution>,
    onSubmitPayment: (year: Long, month: Long, amount: Long, method: PaymentMethod, ref: String?) -> Unit,
    onConfirmPayment: (Contribution, Boolean) -> Unit,
    onSignInPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JcbThemeTokens.extended
    val cal = remember { Calendar.getInstance() }
    val activeYear = remember(cal) { cal.get(Calendar.YEAR).toLong() }
    val defaultMonth = remember(cal) { cal.get(Calendar.MONTH) + 1 }
    var showPayDialog by remember { mutableStateOf(false) }
    var receiptContribution by remember { mutableStateOf<Contribution?>(null) }

    val myContribs = remember(contributions, currentUserId) {
        contributions.filter { it.userId == currentUserId && it.year == activeYear }
    }
    val confirmedTotal = remember(contributions) {
        contributions.filter { it.statusEnum == ContributionStatus.CONFIRMED }.sumOf { it.amountFcfa }
    }
    val pendingCount = remember(contributions) {
        contributions.count { it.statusEnum == ContributionStatus.PENDING }
    }
    val confirmedCount = remember(contributions) {
        contributions.count { it.statusEnum == ContributionStatus.CONFIRMED }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = JcbForestDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JcbStatusBadge("COTISATION MENSUELLE OFFICIELLE", JcbGold, JcbForestDark)
                        Text(
                            text = "200 FCFA / mois",
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Les versements ne sont jamais marqués comme payés automatiquement : chaque paiement doit être confirmé par la Trésorerie Générale.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        if (isSignedIn) {
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                DuesStatPill(
                                    label = "Confirmés",
                                    value = "$confirmedTotal F",
                                    modifier = Modifier.weight(1f)
                                )
                                DuesStatPill(
                                    label = "En attente",
                                    value = "$pendingCount",
                                    modifier = Modifier.weight(1f)
                                )
                                DuesStatPill(
                                    label = "Reçus",
                                    value = "$confirmedCount",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (!isSignedIn) {
                item {
                    JcbEmptyState(
                        "Suivi individuel sécurisé",
                        "Connectez-vous pour consulter votre calendrier de cotisations $activeYear, déclarer un versement et télécharger vos reçus officiels."
                    )
                }
                item {
                    Button(
                        onClick = onSignInPrompt,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Accéder à mes cotisations")
                    }
                }
            } else {
                // 12-month visual grid for current member
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            JcbSectionHeader(
                                eyebrow = "Calendrier personnel",
                                title = "Situation $activeYear"
                            )
                            val chunked = JcbReferenceData.MONTHS_FR.withIndex().chunked(4)
                            chunked.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    row.forEach { (idx, name) ->
                                        val m = (idx + 1).toLong()
                                        val record = myContribs.firstOrNull { it.month == m }
                                        val (bg, fg, tag) = when (record?.statusEnum) {
                                            ContributionStatus.CONFIRMED -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, "Payé")
                                            ContributionStatus.PENDING -> Triple(ext.warningContainer, ext.onWarningContainer, "Attente")
                                            ContributionStatus.REJECTED -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, "Refusé")
                                            null -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "Dû")
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bg)
                                                .clickable {
                                                    if (record != null) receiptContribution = record
                                                    else showPayDialog = true
                                                }
                                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                        ) {
                                            Text(name.take(3), style = MaterialTheme.typography.labelLarge, color = fg)
                                            Text(tag, style = MaterialTheme.typography.bodySmall, color = fg)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Admin/Treasurer monthly chart
                if (isAdmin && contributions.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Encaissements mensuels confirmés (FCFA)", style = MaterialTheme.typography.titleMedium, color = ext.headingColor)
                                val monthlySums = (1..12).map { m ->
                                    contributions.filter { it.month == m.toLong() && it.statusEnum == ContributionStatus.CONFIRMED }
                                        .sumOf { it.amountFcfa }.toFloat()
                                }
                                val maxVal = (monthlySums.maxOrNull() ?: 200f).coerceAtLeast(200f)
                                val barColor = MaterialTheme.colorScheme.primary
                                val trackColor = ext.chartTrack
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                ) {
                                    val barW = size.width / (monthlySums.size * 1.6f)
                                    val gap = (size.width - barW * monthlySums.size) / (monthlySums.size + 1)
                                    monthlySums.forEachIndexed { idx, v ->
                                        val h = (v / maxVal) * (size.height - 16f)
                                        val x = gap + idx * (barW + gap)
                                        drawRoundRect(
                                            color = if (v > 0f) barColor else trackColor,
                                            topLeft = Offset(x, size.height - h.coerceAtLeast(6f)),
                                            size = Size(barW, h.coerceAtLeast(6f)),
                                            cornerRadius = CornerRadius(6f, 6f)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Jan", style = MaterialTheme.typography.labelSmall)
                                    Text("Avr", style = MaterialTheme.typography.labelSmall)
                                    Text("Juil", style = MaterialTheme.typography.labelSmall)
                                    Text("Oct", style = MaterialTheme.typography.labelSmall)
                                    Text("Déc", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                item {
                    JcbSectionHeader(
                        eyebrow = if (isAdmin) "Trésorerie Générale" else "Historique",
                        title = if (isAdmin) "Tous les versements (${contributions.size})" else "Mes versements"
                    )
                }

                if (contributions.isEmpty()) {
                    item {
                        JcbEmptyState(
                            "Aucun versement enregistré",
                            "Déclarez votre cotisation mensuelle de 200 FCFA avec le bouton +."
                        )
                    }
                } else {
                    items(contributions, key = { it.id }) { c ->
                        val monthName = JcbReferenceData.MONTHS_FR.getOrElse((c.month.toInt() - 1).coerceIn(0, 11)) { "Mois" }
                        val (bg, fg, icon) = when (c.statusEnum) {
                            ContributionStatus.CONFIRMED -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Icons.Outlined.CheckCircle)
                            ContributionStatus.PENDING -> Triple(ext.warningContainer, ext.onWarningContainer, Icons.Outlined.HourglassTop)
                            ContributionStatus.REJECTED -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Outlined.Close)
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .clickable { receiptContribution = c }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = fg)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("$monthName ${c.year} • ${c.amountFcfa} FCFA", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${c.memberName} • ${c.methodEnum.label}" + (c.paymentReference?.let { " ($it)" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    JcbStatusBadge(c.statusEnum.label, bg, fg)
                                }
                                if (isAdmin && c.statusEnum == ContributionStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { onConfirmPayment(c, false) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Refuser") }
                                        Button(
                                            onClick = { onConfirmPayment(c, true) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.weight(1f).testTag("confirm_contrib_${c.id}")
                                        ) { Text("Confirmer") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isSignedIn) {
            FloatingActionButton(
                onClick = { showPayDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_contribution_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Déclarer une cotisation")
            }
        }
    }

    if (showPayDialog) {
        SubmitContributionDialog(
            year = activeYear,
            defaultMonth = defaultMonth,
            onDismiss = { showPayDialog = false },
            onSubmit = { month, amount, method, ref ->
                onSubmitPayment(activeYear, month, amount, method, ref)
                showPayDialog = false
            }
        )
    }

    receiptContribution?.let { rec ->
        AlertDialog(
            onDismissRequest = { receiptContribution = null },
            icon = { Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = ext.accentIcon) },
            title = { Text(if (rec.statusEnum == ContributionStatus.CONFIRMED) "Reçu vérifié" else "Détail du versement") },
            text = { JcbReceiptCard(rec) },
            confirmButton = {
                TextButton(onClick = { receiptContribution = null }) { Text("Fermer") }
            }
        )
    }
}

@Composable
private fun DuesStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = JcbGold, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun SubmitContributionDialog(
    year: Long,
    defaultMonth: Int,
    onDismiss: () -> Unit,
    onSubmit: (Long, Long, PaymentMethod, String?) -> Unit
) {
    var selectedMonth by remember { mutableIntStateOf(defaultMonth.coerceIn(1, 12)) }
    var amountText by remember { mutableStateOf("200") }
    var reference by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.ORANGE_MONEY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Payments, contentDescription = null, tint = JcbThemeTokens.extended.accentIcon) },
        title = { Text("Déclarer un versement ($year)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Votre versement restera « En attente » jusqu'à confirmation de la Trésorerie Générale.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JcbReferenceData.MONTHS_FR.forEachIndexed { idx, m ->
                        val num = idx + 1
                        FilterChip(
                            selected = selectedMonth == num,
                            onClick = { selectedMonth = num },
                            label = { Text(m.take(4)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Montant (FCFA, min 200)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Référence de transaction (facultatif)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 200L
                    onSubmit(selectedMonth.toLong(), amt.coerceAtLeast(200L), method, reference.ifBlank { null })
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
