package com.example

import com.example.ui.screens.PrayerSiteScreen
import com.example.ui.theme.yaqeenOrnament
import com.example.ui.screens.AdhkarSiteScreen
import androidx.compose.material.icons.rounded.Menu
import com.example.ui.screens.MoreScreen
import androidx.compose.foundation.layout.navigationBarsPadding
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutFromGoogle
import com.example.data.PreferencesRepository
import com.example.data.YaqeenFirestoreRepository
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.localization.getStrings
import com.example.model.AppLanguage
import com.example.model.AppSection
import com.example.model.ThemeMode
import com.example.ui.YaqeenViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PrayerRulingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranHubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.YaqeenTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private val YaqeenGold = Color(0xFFB49A78)

class MainActivity : ComponentActivity() {
    // يُطلب مرة واحدة حتى لا يوقف الجوال الإشعار الدائم
    private fun askBatteryExemption() {
        val prefs = getSharedPreferences("yaqeen_alarm_state", MODE_PRIVATE)
        val power = getSystemService(POWER_SERVICE) as android.os.PowerManager
        if (prefs.getBoolean("asked_battery", false) ||
            power.isIgnoringBatteryOptimizations(packageName)
        ) return
        prefs.edit().putBoolean("asked_battery", true).apply()
        runCatching {
            startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    android.net.Uri.parse("package:$packageName")
                )
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        askBatteryExemption()
        // إذن الإشعارات عند أول تشغيل
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 33)
        }
        enableEdgeToEdge()

        setContent {
            YaqeenAppRoot()
        }
    }
}

@Composable
private fun YaqeenAppRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val credentialManager = remember(context) {
        CredentialManager.create(context)
    }

    val authUserFlow = remember {
        Firebase.auth.authStateFlow()
    }

    val currentUser by authUserFlow.collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )

    var isGuestMode by rememberSaveable {
        mutableStateOf(false)
    }

    var showSplash by rememberSaveable {
        mutableStateOf(true)
    }

    LaunchedEffect(Unit) {
        delay(2600)
        showSplash = false
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isGuestMode = false
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val currentUserId = currentUser?.uid.orEmpty()

    val prefsRepo = remember(appContext) {
        PreferencesRepository(appContext)
    }

    val firestoreRepo = remember(appContext) {
        val dbId = appContext.getString(
            R.string.firestore_database_id
        )

        YaqeenFirestoreRepository(
            FirebaseFirestore.getInstance(dbId),
            Firebase.auth
        )
    }

    key(currentUserId) {
        val vm: YaqeenViewModel = viewModel(
            key = currentUserId,
            factory = viewModelFactory {
                initializer {
                    YaqeenViewModel(
                        appContext = appContext,
                        prefsRepo = prefsRepo,
                        firestoreRepo = firestoreRepo,
                        currentUserId = currentUserId
                    )
                }
            }
        )

        val language by vm.language.collectAsStateWithLifecycle()
        val themeMode by vm.themeMode.collectAsStateWithLifecycle()
        val translationOverrides by vm.translations.collectAsStateWithLifecycle()

        val strings = remember(language, translationOverrides) {
            getStrings(language, translationOverrides)
        }

        val layoutDirection = if (language.isRtl) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }

        val isArabicOrUrdu =
            language == AppLanguage.AR ||
                language == AppLanguage.UR

        val systemDarkMode = isSystemInDarkTheme()

        val isDarkSplash = when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.AUTO -> systemDarkMode
        }

        YaqeenTheme(
            themeMode = themeMode,
            isArabicOrUrdu = isArabicOrUrdu
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalAppStrings provides strings,
                LocalAppLanguage provides language
            ) {
                Box(modifier = Modifier.fillMaxSize()) {

                    if (currentUser == null && !isGuestMode) {
                        AuthScreen(
                            onAuthSuccess = {
                                isGuestMode = false
                            },
                            onContinueAsGuest = {
                                isGuestMode = true
                            },
                            onLanguageSelected = vm::setLanguage
                        )
                    } else {
                        YaqeenMainShell(
                            vm = vm,
                            fallbackName = currentUser?.displayName
                                ?: strings.guestModeLabel,
                            fallbackEmail = currentUser?.email.orEmpty(),
                            onRequireSignIn = {
                                isGuestMode = false
                            },
                            onSignOut = {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = {
                                        isGuestMode = false
                                    }
                                )
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        modifier = Modifier.fillMaxSize(),
                        enter = fadeIn(
                            animationSpec = tween(350)
                        ),
                        exit = fadeOut(
                            animationSpec = tween(650)
                        )
                    ) {
                        YaqeenSplashScreen(
                            isDarkMode = isDarkSplash
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YaqeenSplashScreen(
    isDarkMode: Boolean
) {
    val logoOffset = remember {
        Animatable(0f)
    }

    LaunchedEffect(Unit) {
        logoOffset.animateTo(
            targetValue = -14f,
            animationSpec = tween(
                durationMillis = 950,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            )
        )

        logoOffset.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 950,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            )
        )
    }

    val backgroundColor = if (isDarkMode) {
        Color(0xFF171E2B)
    } else {
        Color(0xFFF4F0E9)
    }

    val titleColor = if (isDarkMode) {
        Color(0xFFF4F0E9)
    } else {
        Color(0xFF263044)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(
                    id = if (isDarkMode) R.drawable.logo_yaqeen_dark else R.drawable.logo_yaqeen_light
                ),
                contentDescription = "شعار يقين",
                modifier = Modifier
                    .size(210.dp)
                    .offset(y = logoOffset.value.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.yaqeen_word),
                contentDescription = "يقين",
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(titleColor),
                modifier = Modifier.height(110.dp)
            )

            Text(
                text = "YAQEEN",
                color = titleColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "طمأنينةٌ ترافق يومك",
                color = YaqeenGold,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun YaqeenMainShell(
    vm: YaqeenViewModel,
    fallbackName: String,
    fallbackEmail: String,
    onRequireSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val reduceMotion = LocalReduceMotion.current
    val navController = rememberNavController()

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    val isOwner by vm.isOwner.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val selectedCity by vm.selectedCity.collectAsStateWithLifecycle()
    val notificationPrefs by vm.notificationPrefs.collectAsStateWithLifecycle()
    val homeConfig by vm.homeConfig.collectAsStateWithLifecycle()
    val aboutConfig by vm.aboutConfig.collectAsStateWithLifecycle()
    val featuredItems by vm.featuredItems.collectAsStateWithLifecycle()
    val dhikrCategories by vm.dhikrCategories.collectAsStateWithLifecycle()
    val dhikrSubcategories by vm.dhikrSubcategories.collectAsStateWithLifecycle()
    val dhikrItems by vm.dhikrItems.collectAsStateWithLifecycle()
    val dhikrCounts by vm.dhikrCounts.collectAsStateWithLifecycle()
    val prayerRulings by vm.prayerRulings.collectAsStateWithLifecycle()
    val quranCatalog by vm.quranCatalog.collectAsStateWithLifecycle()
    val translations by vm.translations.collectAsStateWithLifecycle()
    val mediaItems by vm.mediaItems.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        val msg = statusMessage

        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()

    val currentRoute = navBackStackEntry?.destination?.route
        ?: AppSection.HOME.route

    val currentSection = remember(currentRoute) {
        AppSection.entries.firstOrNull {
            it.route == currentRoute
        } ?: AppSection.HOME
    }

    fun navigateToSection(section: AppSection) {
        if (currentRoute == section.route) return

        navController.navigate(section.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateHome() {
        navController.navigate(AppSection.HOME.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    var mushafOpen by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState
            )
        },
        bottomBar = { if (!mushafOpen) {
            YaqeenBottomBar(
                currentSection = currentSection,
                onNavigate = { section ->
                    // زر الرئيسية يرجع للرئيسية مباشرة دون استرجاع شاشة محفوظة
                    if (section == AppSection.HOME) {
                        if (!navController.popBackStack(AppSection.HOME.route, false)) {
                            navigateHome()
                        }
                    } else if (section != AppSection.MORE ||
                        !navController.popBackStack(AppSection.MORE.route, false)
                    ) {
                        navigateToSection(section)
                    }
                }
            )
        }
            }
    ) { innerPadding ->

        val screenInsets = if (currentSection == AppSection.HOME) {
            Modifier
        } else {
            Modifier.statusBarsPadding()
        }

        NavHost(
            navController = navController,
            startDestination = AppSection.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .then(screenInsets)
                .padding(innerPadding)
                .yaqeenOrnament(com.example.ui.theme.LocalYaqeenColors.current.gold.copy(alpha = 0.09f)),
            enterTransition = {
                if (reduceMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(
                        animationSpec = tween(220)
                    )
                }
            },
            exitTransition = {
                if (reduceMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(
                        animationSpec = tween(180)
                    )
                }
            }
        ) {
            composable(AppSection.HOME.route) {
                HomeScreen(
                    homeConfig = homeConfig,
                    featuredItems = featuredItems,
                    selectedCity = selectedCity,
                    isOwner = isOwner,
                    onNavigateSection = ::navigateToSection,
                    onSaveHomeConfig = vm::saveHomeConfig,
                    onSaveFeaturedItem = vm::saveFeaturedItem,
                    onDeleteFeaturedItem = vm::deleteFeaturedItem
                )
            }

            composable(AppSection.QURAN.route) {
                QuranHubScreen()
            }

            composable(AppSection.ADHKAR.route) {
                AdhkarSiteScreen(onNavigateHome = ::navigateHome)
            }

            composable(AppSection.PRAYER_RULINGS.route) {
                PrayerSiteScreen(onNavigateHome = ::navigateHome)
            }

            composable(AppSection.QIBLA.route) {
                QiblaScreen(
                    selectedCity = selectedCity,
                    onSelectCity = vm::selectCity,
                    onCustomCoordinates = vm::setCustomCoordinates
                )
            }

            composable(AppSection.SETTINGS.route) {
                SettingsScreen(
                    themeMode = themeMode,
                    selectedCity = selectedCity,
                    onNavigateHome = ::navigateHome,
                    onLanguageSelected = vm::setLanguage,
                    onThemeModeSelected = vm::setThemeMode,
                    onOpen = ::navigateToSection
                )
            }

            composable(AppSection.NOTIFICATIONS.route) {
                NotificationsScreen(
                    notificationPrefs = notificationPrefs,
                    onBack = { navController.popBackStack() },
                    onUpdateNotificationPrefs = vm::updateNotificationPrefs
                )
            }

            composable(AppSection.PROFILE.route) {
                ProfileScreen(
                    userProfile = userProfile,
                    fallbackName = fallbackName,
                    fallbackEmail = fallbackEmail,
                    isGuest = vm.isGuest,
                    isOwner = isOwner,
                    onNavigateHome = ::navigateHome,
                    onEditProfile = {
                        navigateToSection(AppSection.EDIT_PROFILE)
                    },
                    onOpenOwnerStudio = {},
                    onSignInClick = onRequireSignIn,
                    onSignOutClick = onSignOut
                )
            }

            composable(AppSection.EDIT_PROFILE.route) {
                EditProfileScreen(
                    userProfile = userProfile,
                    fallbackName = fallbackName,
                    isGuest = vm.isGuest,
                    onNavigateHome = ::navigateHome,
                    onNavigateProfile = {
                        navigateToSection(AppSection.PROFILE)
                    },
                    onSaveProfile = { displayName, bio, city ->
                        vm.saveProfile(
                            displayName,
                            bio,
                            city,
                            strings.savedSuccess
                        )
                    },
                    onSignInClick = onRequireSignIn
                )
            }

            composable(AppSection.MORE.route) {
                MoreScreen(
                    title = when (LocalAppLanguage.current) {
                        AppLanguage.AR -> "المزيد"
                        AppLanguage.UR -> "مزید"
                        else -> "More"
                    },
                    onOpen = { section ->
                        navController.navigate(section.route) { launchSingleTop = true }
                    }
                )
            }

            composable(AppSection.ABOUT.route) {
                AboutScreen(
                    aboutConfig = aboutConfig,
                    isOwner = isOwner,
                    onNavigateHome = ::navigateHome,
                    onSaveAboutConfig = vm::saveAboutConfig
                )
            }

        }
    }
}

@Composable
private fun YaqeenBottomBar(
    currentSection: AppSection,
    onNavigate: (AppSection) -> Unit
) {
    val strings = LocalAppStrings.current
    val yaqeenGold = Color(0xFFB49A78)
    val moreTitle = when (LocalAppLanguage.current) {
        AppLanguage.AR -> "المزيد"
        AppLanguage.UR -> "مزید"
        else -> "More"
    }

    val items = listOf(
        BottomNavigationItem(
            section = AppSection.HOME,
            label = strings.navHome,
            icon = Icons.Rounded.Home
        ),
        BottomNavigationItem(
            section = AppSection.QURAN,
            label = strings.navQuran,
            icon = Icons.AutoMirrored.Rounded.MenuBook
        ),
        BottomNavigationItem(
            section = AppSection.ADHKAR,
            label = strings.navAdhkar,
            icon = Icons.Rounded.WbSunny
        ),
        BottomNavigationItem(
            section = AppSection.QIBLA,
            label = strings.navQibla,
            icon = Icons.Rounded.Explore
        ),
        BottomNavigationItem(
            section = AppSection.MORE,
            label = moreTitle,
            icon = Icons.Rounded.Menu
        )
    )

    Surface(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            items.forEach { item ->
                NavigationBarItem(
                    selected = currentSection == item.section ||
                        (item.section == AppSection.MORE && currentSection in listOf(
                            AppSection.PRAYER_RULINGS, AppSection.SETTINGS,
                            AppSection.PROFILE, AppSection.EDIT_PROFILE, AppSection.ABOUT
                        )),
                    onClick = {
                        onNavigate(item.section)
                    },
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = yaqeenGold.copy(alpha = 0.14f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

private data class BottomNavigationItem(
    val section: AppSection,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
