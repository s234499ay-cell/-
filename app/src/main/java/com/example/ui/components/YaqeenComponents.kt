package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.model.AppSection
import com.example.model.BreadcrumbNode
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LocalYaqeenColors

@Composable
fun YaqeenTopBar(
    title: String,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: @Composable (() -> Unit)? = null
) {
    val yaqeenColors = LocalYaqeenColors.current
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("drawer_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = strings.navHome,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (trailingAction != null) {
                    trailingAction()
                }
            }
            HorizontalDivider(color = yaqeenColors.border, thickness = 1.dp)
        }
    }
}

/**
 * Breadcrumbs (§14):
 * - Home icon at start
 * - Clickable previous items, highlighted current item
 * - RTL/LTR auto-mirrored separators
 * - Ellipsis (...) menu ONLY when path overflows (>3 items on compact widths)
 * - NEVER used in Quran section (§13)
 */
@Composable
fun YaqeenBreadcrumbs(
    nodes: List<BreadcrumbNode>,
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (nodes.isEmpty()) return
    val yaqeenColors = LocalYaqeenColors.current
    val strings = LocalAppStrings.current
    var showOverflowMenu by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        val needsCollapse = nodes.size > 3 || (maxWidth < 380.dp && nodes.size > 2)
        val hiddenMiddleNodes = if (needsCollapse && nodes.size > 2) {
            nodes.subList(0, nodes.size - 2)
        } else {
            emptyList()
        }
        val visibleNodes = if (needsCollapse && nodes.size > 2) {
            nodes.takeLast(2)
        } else {
            nodes
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Home Icon
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onHomeClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("breadcrumb_home"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = strings.navHome,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Ellipsis overflow ONLY when path doesn't fit
            if (hiddenMiddleNodes.isNotEmpty()) {
                BreadcrumbSeparator()
                Box {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { showOverflowMenu = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("breadcrumb_ellipsis"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "...",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        hiddenMiddleNodes.forEach { node ->
                            DropdownMenuItem(
                                text = { Text(node.label) },
                                onClick = {
                                    showOverflowMenu = false
                                    node.onClick?.invoke()
                                }
                            )
                        }
                    }
                }
            }

            visibleNodes.forEachIndexed { index, node ->
                val isLast = index == visibleNodes.lastIndex
                BreadcrumbSeparator()
                if (isLast || node.onClick == null) {
                    Text(
                        text = node.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = yaqeenColors.gold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                } else {
                    Text(
                        text = node.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { node.onClick.invoke() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbSeparator() {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = LocalYaqeenColors.current.secondaryText,
        modifier = Modifier.size(16.dp)
    )
}

/**
 * Unified Dropdown Component (§15):
 * - Main button showing current choice + distinct dropdown arrow
 * - Highlights currently selected option
 * - Closes on select or outside tap, smooth arrow rotation
 */
@Composable
fun <T> YaqeenDropdown(
    selectedItem: T,
    items: List<T>,
    itemLabel: (T) -> String,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "yaqeen_dropdown"
) {
    val yaqeenColors = LocalYaqeenColors.current
    val reduceMotion = LocalReduceMotion.current
    var expanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200),
        label = "dropdownArrow"
    )

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(14.dp),
            color = yaqeenColors.cardSurface,
            border = BorderStroke(1.dp, if (expanded) MaterialTheme.colorScheme.primary else yaqeenColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = itemLabel(selectedItem),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(arrowRotation)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(yaqeenColors.cardSurface)
                .widthIn(min = 200.dp)
        ) {
            items.forEach { item ->
                val isSelected = item == selectedItem
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = itemLabel(item),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onItemSelected(item)
                    },
                    modifier = Modifier.background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else Color.Transparent
                    )
                )
            }
        }
    }
}

/**
 * Unified Toggle Switch (§18):
 * Never uses Checkbox for On/Off settings.
 */
@Composable
fun YaqeenSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    testTag: String = "yaqeen_switch"
) {
    val yaqeenColors = LocalYaqeenColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = yaqeenColors.secondaryText
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = yaqeenColors.secondaryText,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = yaqeenColors.border
            )
        )
    }
}

/**
 * Side Drawer (§8):
 * - ~75% width
 * - Exact 9 items in exact order:
 *   1. Profile
 *   2. Edit Profile
 *   3. Home
 *   4. Quran
 *   5. Adhkar
 *   6. Prayer Rulings
 *   7. Qibla
 *   8. Settings (near bottom)
 *   9. About (last item)
 * - Shows Sign In for guest / Sign Out for signed-in user
 */
@Composable
fun YaqeenDrawerContent(
    currentSection: AppSection,
    displayName: String,
    isGuest: Boolean,
    isOwner: Boolean,
    onNavigate: (AppSection) -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val yaqeenColors = LocalYaqeenColors.current

    ModalDrawerSheet(
        modifier = Modifier
            .fillMaxWidth(0.75f)
            .widthIn(max = 330.dp)
            .fillMaxHeight(),
        drawerContainerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp)
        ) {
            // Drawer Header with Yaqeen emblem & verified bilingual title
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = yaqeenColors.cardSurface,
                border = BorderStroke(1.dp, yaqeenColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = yaqeenLogoRes()),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isGuest) strings.guestModeLabel else displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = yaqeenColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isOwner) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.ownerBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = yaqeenColors.gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 1. Profile
            DrawerNavItem(
                label = strings.navProfile,
                icon = Icons.Rounded.AccountCircle,
                selected = currentSection == AppSection.PROFILE,
                onClick = { onNavigate(AppSection.PROFILE) },
                testTag = "drawer_profile"
            )
            // 2. Edit Profile
            DrawerNavItem(
                label = strings.navEditProfile,
                icon = Icons.Rounded.Edit,
                selected = currentSection == AppSection.EDIT_PROFILE,
                onClick = { onNavigate(AppSection.EDIT_PROFILE) },
                testTag = "drawer_edit_profile"
            )

            HorizontalDivider(
                color = yaqeenColors.border,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // 3. Home
            DrawerNavItem(
                label = strings.navHome,
                icon = Icons.Rounded.Home,
                selected = currentSection == AppSection.HOME,
                onClick = { onNavigate(AppSection.HOME) },
                testTag = "drawer_home"
            )
            // 4. Quran
            DrawerNavItem(
                label = strings.navQuran,
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                selected = currentSection == AppSection.QURAN,
                onClick = { onNavigate(AppSection.QURAN) },
                testTag = "drawer_quran"
            )
            // 5. Adhkar (custom Tasbih icon - §21)
            DrawerNavItemPainter(
                label = strings.navAdhkar,
                painter = painterResource(id = R.drawable.ic_tasbih),
                selected = currentSection == AppSection.ADHKAR,
                onClick = { onNavigate(AppSection.ADHKAR) },
                testTag = "drawer_adhkar"
            )
            // 6. Prayer Rulings
            DrawerNavItem(
                label = strings.navPrayerRulings,
                icon = Icons.Rounded.Mosque,
                selected = currentSection == AppSection.PRAYER_RULINGS,
                onClick = { onNavigate(AppSection.PRAYER_RULINGS) },
                testTag = "drawer_prayer_rulings"
            )
            // 7. Qibla
            DrawerNavItem(
                label = strings.navQibla,
                icon = Icons.Rounded.Explore,
                selected = currentSection == AppSection.QIBLA,
                onClick = { onNavigate(AppSection.QIBLA) },
                testTag = "drawer_qibla"
            )

            if (isOwner) {
                Spacer(Modifier.height(4.dp))
                DrawerNavItem(
                    label = strings.navOwnerStudio,
                    icon = Icons.Rounded.AdminPanelSettings,
                    selected = currentSection == AppSection.OWNER_STUDIO,
                    onClick = { onNavigate(AppSection.OWNER_STUDIO) },
                    testTag = "drawer_owner_studio"
                )
            }

            Spacer(Modifier.weight(1f, fill = true))
            HorizontalDivider(
                color = yaqeenColors.border,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Sign In (Guest) or Sign Out (Signed-in)
            if (isGuest) {
                DrawerNavItem(
                    label = strings.signIn,
                    icon = Icons.AutoMirrored.Rounded.Login,
                    selected = false,
                    onClick = onSignInClick,
                    testTag = "drawer_sign_in"
                )
            } else {
                DrawerNavItem(
                    label = strings.signOut,
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    selected = false,
                    onClick = onSignOutClick,
                    testTag = "drawer_sign_out"
                )
            }

            // 8. Settings (bottom area)
            DrawerNavItem(
                label = strings.navSettings,
                icon = Icons.Rounded.Settings,
                selected = currentSection == AppSection.SETTINGS,
                onClick = { onNavigate(AppSection.SETTINGS) },
                testTag = "drawer_settings"
            )
            // 9. About (LAST item - §8, §20)
            DrawerNavItem(
                label = strings.navAbout,
                icon = Icons.Rounded.Info,
                selected = currentSection == AppSection.ABOUT,
                onClick = { onNavigate(AppSection.ABOUT) },
                testTag = "drawer_about"
            )
        }
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1) },
        icon = { Icon(imageVector = icon, contentDescription = null) },
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .padding(vertical = 2.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun DrawerNavItemPainter(
    label: String,
    painter: Painter,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1) },
        icon = {
            Icon(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .padding(vertical = 2.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
fun YaqeenSectionCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val champagne = androidx.compose.ui.graphics.Color(0xFFB49A78)
    val navy = androidx.compose.ui.graphics.Color(0xFF263044)
    val white = androidx.compose.ui.graphics.Color.White
    val inner: @Composable () -> Unit = {
        androidx.compose.material3.MaterialTheme(
            colorScheme = androidx.compose.material3.MaterialTheme.colorScheme.copy(
                onSurface = white, onSurfaceVariant = white, onBackground = white,
                primary = champagne, onPrimary = navy),
            typography = androidx.compose.material3.MaterialTheme.typography
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalYaqeenColors provides LocalYaqeenColors.current.copy(
                    gold = androidx.compose.ui.graphics.Color(0xFFDCCBA8),
                    secondaryText = androidx.compose.ui.graphics.Color(0xFFDCE0EA)),
                androidx.compose.material3.LocalContentColor provides white
            ) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(androidx.compose.ui.graphics.Color(0xFF46516B), navy))),
                    propagateMinConstraints = true
                ) { content() }
            }
        }
    }
    val border = BorderStroke(1.dp, champagne.copy(alpha = 0.6f))
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = navy, border = border, modifier = modifier) { inner() }
    } else {
        Surface(shape = shape, color = navy, border = border, modifier = modifier) { inner() }
    }
}

@Composable
fun YaqeenManagedImage(
    imageRef: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    fallbackDrawableRes: Int = R.drawable.img_home_banner_1797701625708
) {
    when {
        imageRef.startsWith("https://") -> {
            AsyncImage(
                model = imageRef,
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = alpha,
                placeholder = painterResource(id = fallbackDrawableRes),
                error = painterResource(id = fallbackDrawableRes),
                modifier = modifier
            )
        }
        imageRef == "asset://img_yaqeen_icon" -> {
            Image(
                painter = painterResource(id = yaqeenLogoRes()),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = alpha,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = painterResource(id = fallbackDrawableRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = alpha,
                modifier = modifier
            )
        }
    }
}


// الشعار المناسب للوضع الحالي (فاتح أو داكن)
@Composable
fun yaqeenLogoRes(): Int =
    if (com.example.ui.theme.LocalYaqeenColors.current.isDark) R.drawable.logo_yaqeen_dark
    else R.drawable.logo_yaqeen_light
