package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.model.BreadcrumbNode
import com.example.model.UserProfile
import com.example.ui.components.YaqeenBreadcrumbs
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    isGuest: Boolean,
    isOwner: Boolean,
    onNavigateHome: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenOwnerStudio: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val yaqeenColors = LocalYaqeenColors.current

    val name = userProfile?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val email = userProfile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        YaqeenBreadcrumbs(
            nodes = listOf(BreadcrumbNode("profile", strings.navProfile)),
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
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, if (isOwner) yaqeenColors.gold else MaterialTheme.colorScheme.primary),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = strings.navProfile,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (isGuest) strings.guestModeLabel else name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isGuest && email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = yaqeenColors.secondaryText
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isOwner) yaqeenColors.goldContainer else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = when {
                                isOwner -> strings.ownerBadge
                                isGuest -> strings.guestModeLabel
                                else -> strings.userBadge
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOwner) yaqeenColors.gold else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    if (!isGuest && !userProfile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = userProfile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (isGuest) {
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.guestSignInPrompt,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = onSignInClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_sign_in_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signInWithGoogle)
                        }
                    }
                }
            } else {
                Button(
                    onClick = onEditProfile,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_edit_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.navEditProfile)
                }

                if (isOwner) {
                    Button(
                        onClick = onOpenOwnerStudio,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_owner_studio_btn")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.navOwnerStudio)
                    }
                }

                OutlinedButton(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, yaqeenColors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut)
                }
            }
        }
    }
}

@Composable
fun EditProfileScreen(
    userProfile: UserProfile?,
    fallbackName: String,
    isGuest: Boolean,
    onNavigateHome: () -> Unit,
    onNavigateProfile: () -> Unit,
    onSaveProfile: (displayName: String, bio: String, city: String) -> Unit,
    onSignInClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    var displayName by remember(userProfile, fallbackName) {
        mutableStateOf(userProfile?.displayName?.ifBlank { fallbackName } ?: fallbackName)
    }
    var bio by remember(userProfile) { mutableStateOf(userProfile?.bio.orEmpty()) }
    var city by remember(userProfile) { mutableStateOf(userProfile?.city.orEmpty()) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        YaqeenBreadcrumbs(
            nodes = listOf(
                BreadcrumbNode("profile", strings.navProfile, onClick = onNavigateProfile),
                BreadcrumbNode("edit_profile", strings.navEditProfile)
            ),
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
            if (isGuest) {
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.guestSignInPrompt, style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = onSignInClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(strings.signInWithGoogle)
                        }
                    }
                }
            } else {
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(strings.displayNameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text(strings.cityLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_profile_city")
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text(strings.bioLabel) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio")
                        )
                        Button(
                            enabled = displayName.isNotBlank(),
                            onClick = { onSaveProfile(displayName, bio, city) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("edit_profile_save_btn")
                        ) {
                            Text(strings.saveChanges)
                        }
                    }
                }
            }
        }
    }
}
