package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.JcbReferenceData
import com.example.data.Section
import com.example.ui.components.JcbSectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    sections: List<Section>,
    isBusy: Boolean,
    defaultEmail: String?,
    onSubmit: (nom: String, prenoms: String, telephone: String, commune: String, sectionId: String, consent: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val availableSections = sections.ifEmpty { JcbReferenceData.DEFAULT_SECTIONS }
    var nom by remember { mutableStateOf("") }
    var prenoms by remember { mutableStateOf("") }
    var telephone by remember { mutableStateOf("+225 ") }
    var selectedCommune by remember { mutableStateOf(JcbReferenceData.COMMUNES.first()) }
    var selectedSection by remember(availableSections) { mutableStateOf(availableSections.first()) }
    var communeExpanded by remember { mutableStateOf(false) }
    var sectionExpanded by remember { mutableStateOf(false) }
    var consentAccepted by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            JcbSectionHeader(
                eyebrow = "Étape 2 • Inscription JCB",
                title = "Demande d'adhésion",
                subtitle = "Votre compte sera examiné par le Secrétariat Général avant l'attribution de votre numéro officiel JCB."
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!defaultEmail.isNullOrBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text("Compte authentifié", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(defaultEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }

                    OutlinedTextField(
                        value = nom,
                        onValueChange = { nom = it; validationError = null },
                        label = { Text("Nom de famille *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboard_nom_input")
                    )

                    OutlinedTextField(
                        value = prenoms,
                        onValueChange = { prenoms = it; validationError = null },
                        label = { Text("Prénoms *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboard_prenoms_input")
                    )

                    OutlinedTextField(
                        value = telephone,
                        onValueChange = { telephone = it; validationError = null },
                        label = { Text("Téléphone avec indicatif *") },
                        placeholder = { Text("+225 07 00 00 00 00") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboard_phone_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = communeExpanded,
                        onExpandedChange = { communeExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedCommune,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Commune ou localité *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = communeExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = communeExpanded,
                            onDismissRequest = { communeExpanded = false }
                        ) {
                            JcbReferenceData.COMMUNES.forEach { commune ->
                                DropdownMenuItem(
                                    text = { Text(commune) },
                                    onClick = {
                                        selectedCommune = commune
                                        communeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = sectionExpanded,
                        onExpandedChange = { sectionExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = "${selectedSection.name} (${selectedSection.code})",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Section souhaitée *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = sectionExpanded,
                            onDismissRequest = { sectionExpanded = false }
                        ) {
                            availableSections.forEach { sec ->
                                DropdownMenuItem(
                                    text = { Text("${sec.name} — ${sec.commune}") },
                                    onClick = {
                                        selectedSection = sec
                                        sectionExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = "Minimisation des données : aucune pièce d'identité n'est demandée à cette étape.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { consentAccepted = !consentAccepted }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = consentAccepted,
                            onCheckedChange = { consentAccepted = it; validationError = null },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("onboard_consent_checkbox")
                        )
                        Text(
                            text = "J'accepte les statuts, le règlement intérieur et le traitement strictement administratif de mes données par la JCB.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }

                    if (!validationError.isNullOrBlank()) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            when {
                                nom.trim().isEmpty() -> validationError = "Veuillez renseigner votre nom."
                                prenoms.trim().isEmpty() -> validationError = "Veuillez renseigner vos prénoms."
                                telephone.trim().length < 8 -> validationError = "Veuillez indiquer un numéro valide."
                                !consentAccepted -> validationError = "Veuillez accepter les conditions d'adhésion."
                                else -> onSubmit(nom, prenoms, telephone, selectedCommune, selectedSection.id, true)
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("onboard_submit_button")
                    ) {
                        Text(
                            if (isBusy) "Envoi en cours…" else "Soumettre ma demande d'adhésion",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
