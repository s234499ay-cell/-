package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppConfig
import com.example.model.AppLanguage
import com.example.model.BreadcrumbNode
import com.example.ui.components.YaqeenBreadcrumbs
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors

/**
 * About Page (§20):
 * - Opened ONLY from Side Drawer last item
 * - NO persistent bottom bar showing version/About
 * - 4 sections: Intro, Goal, Basic Info, Copyright & Licenses
 * - Owner-editable
 */
@Composable
fun AboutScreen(
    aboutConfig: AppConfig,
    isOwner: Boolean,
    onNavigateHome: () -> Unit,
    onSaveAboutConfig: (AppConfig) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        YaqeenBreadcrumbs(
            nodes = listOf(BreadcrumbNode("about", strings.navAbout)),
            onHomeClick = onNavigateHome,
            modifier = Modifier.widthIn(max = 680.dp)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, yaqeenColors.gold.copy(alpha = 0.6f))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_yaqeen_logo_full),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = aboutConfig.localizedTitle(lang).ifBlank { strings.appName },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.appTagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = yaqeenColors.secondaryText
                        )
                    }
                    if (isOwner) {
                        Button(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("owner_edit_about_btn")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.editAction)
                        }
                    }
                }
            }

            // 1. Intro
            AboutSectionCard(
                title = strings.aboutIntroTitle,
                body = aboutConfig.localizedBody(lang)
            )

            // 2. Goal
            AboutSectionCard(
                title = strings.aboutGoalTitle,
                body = if (lang == AppLanguage.AR || lang == AppLanguage.UR) {
                    aboutConfig.goalAr
                } else {
                    aboutConfig.goalEn.ifBlank { aboutConfig.goalAr }
                }
            )

            // 3. Basic Info
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.aboutInfoTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${strings.appName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${strings.aboutVersionLabel}: ${aboutConfig.version.ifBlank { "1.0.0" }}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (aboutConfig.contactEmail.isNotBlank()) {
                        Text(
                            text = "${strings.aboutContactLabel}: ${aboutConfig.contactEmail}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yaqeenColors.secondaryText
                        )
                    }
                }
            }

            // 4. Copyright & Licenses
            AboutSectionCard(
                title = strings.aboutCopyrightTitle,
                body = if (lang == AppLanguage.AR || lang == AppLanguage.UR) {
                    aboutConfig.copyrightAr
                } else {
                    aboutConfig.copyrightEn.ifBlank { aboutConfig.copyrightAr }
                }
            )
        }
    }

    if (showEditDialog) {
        var bodyAr by remember(aboutConfig) { mutableStateOf(aboutConfig.bodyAr) }
        var bodyEn by remember(aboutConfig) { mutableStateOf(aboutConfig.bodyEn) }
        var goalAr by remember(aboutConfig) { mutableStateOf(aboutConfig.goalAr) }
        var copyrightAr by remember(aboutConfig) { mutableStateOf(aboutConfig.copyrightAr) }
        var version by remember(aboutConfig) { mutableStateOf(aboutConfig.version) }
        var contact by remember(aboutConfig) { mutableStateOf(aboutConfig.contactEmail) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(strings.navAbout) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = bodyAr, onValueChange = { bodyAr = it }, label = { Text(strings.bodyArLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bodyEn, onValueChange = { bodyEn = it }, label = { Text(strings.bodyEnLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = goalAr, onValueChange = { goalAr = it }, label = { Text(strings.aboutGoalTitle) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = copyrightAr, onValueChange = { copyrightAr = it }, label = { Text(strings.aboutCopyrightTitle) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text(strings.aboutVersionLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(strings.aboutContactLabel) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAboutConfig(
                        aboutConfig.copy(
                            bodyAr = bodyAr,
                            bodyEn = bodyEn,
                            goalAr = goalAr,
                            copyrightAr = copyrightAr,
                            version = version,
                            contactEmail = contact
                        )
                    )
                    showEditDialog = false
                }) { Text(strings.saveChanges) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text(strings.cancelAction) } }
        )
    }
}

@Composable
private fun AboutSectionCard(title: String, body: String) {
    YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
