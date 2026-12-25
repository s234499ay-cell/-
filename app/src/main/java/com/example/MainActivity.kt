package com.example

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.screens.OwnerStudioScreen
import com.example.ui.screens.PrayerRulingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.YaqeenTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private val YaqeenGold = Color(0xFFB49A78)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

    val secondaryColor = if (isDarkMode) {
        Color(0xFFDDD2C0)
    } else {
        Color(0xFF46516B)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(
                    id = R.drawable.yaqeen_logo
                ),
                contentDescription = "شعار يقين",
                modifier = Modifier
                    .size(210.dp)
                    .offset(y = logoOffset.value.dp)
            )

            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier.height(20.dp)
            )

            Text(
                text = "يقين",
                color = titleColor,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "YAQEEN",
                color = titleColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier.height(14.dp)
            )

            Text(
                text = "نور يهدي به الله يومك",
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

    fun toggleTheme() {
        val nextMode = if (themeMode == ThemeMode.DARK) {
            ThemeMode.LIGHT
        } else {
            ThemeMode.DARK
        }

        vm.setThemeMode(nextMode)
    }

    val sectionTitle = when (currentSection) {
        AppSection.HOME -> strings.navHome
        AppSection.QURAN -> strings.navQuran
        AppSection.ADHKAR -> strings.navAdhkar
        AppSection.PRAYER_RULINGS -> strings.navPrayerRulings
        AppSection.QIBLA -> strings.navQibla
        AppSection.SETTINGS -> strings.navSettings
        AppSection.PROFILE -> strings.navProfile
        AppSection.EDIT_PROFILE -> strings.navEditProfile
        AppSection.ABOUT -> strings.navAbout
        AppSection.OWNER_STUDIO -> strings.navOwnerStudio
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState
            )
        },
        topBar = {
            YaqeenAppTopBar(
                title = sectionTitle,
                isHome = currentSection == AppSection.HOME,
                isSettings = currentSection == AppSection.SETTINGS,
                isOwner = isOwner,
                isOwnerStudio = currentSection == AppSection.OWNER_STUDIO,
                isDarkMode = themeMode == ThemeMode.DARK,
                onBack = {
                    if (!navController.popBackStack()) {
                        navigateHome()
                    }
                },
                onOpenSettings = {
                    navigateToSection(AppSection.SETTINGS)
                },
                onToggleTheme = ::toggleTheme,
                onOpenOwnerStudio = {
                    navigateToSection(AppSection.OWNER_STUDIO)
                }
            )
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = AppSection.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                QuranScreen(
                    quranCatalog = quranCatalog,
                    isOwner = isOwner,
                    onSaveQuranItem = vm::saveQuranItem,
                    onDeleteQuranItem = vm::deleteQuranItem
                )
            }

            composable(AppSection.ADHKAR.route) {
                AdhkarScreen(
                    categories = dhikrCategories,
                    subcategories = dhikrSubcategories,
                    items = dhikrItems,
                    counts = dhikrCounts,
                    isOwner = isOwner,
                    onNavigateHome = ::navigateHome,
                    onIncrementCount = vm::incrementDhikrCount,
                    onResetCount = vm::resetDhikrCount,
                    onSaveCategory = vm::saveDhikrCategory,
                    onDeleteCategory = vm::deleteDhikrCategory,
                    onSaveSubcategory = vm::saveDhikrSubcategory,
                    onDeleteSubcategory = vm::deleteDhikrSubcategory,
                    onSaveDhikr = vm::saveDhikrItem,
                    onDeleteDhikr = vm::deleteDhikrItem
                )
            }

            composable(AppSection.PRAYER_RULINGS.route) {
                PrayerRulingsScreen(
                    rulings = prayerRulings,
                    isOwner = isOwner,
                    onNavigateHome = ::navigateHome,
                    onSaveRuling = vm::savePrayerRuling,
                    onDeleteRuling = vm::deletePrayerRuling
                )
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
                    notificationPrefs = notificationPrefs,
                    selectedCity = selectedCity,
                    onNavigateHome = ::navigateHome,
                    onLanguageSelected = vm::setLanguage,
                    onThemeModeSelected = vm::setThemeMode,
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
                    onOpenOwnerStudio = {
                        navigateToSection(AppSection.OWNER_STUDIO)
                    },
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

            composable(AppSection.ABOUT.route) {
                AboutScreen(
                    aboutConfig = aboutConfig,
                    isOwner = isOwner,
                    onNavigateHome = ::navigateHome,
                    onSaveAboutConfig = vm::saveAboutConfig
                )
            }

            composable(AppSection.OWNER_STUDIO.route) {
                OwnerStudioScreen(
                    isOwner = isOwner,
                    homeConfig = homeConfig,
                    translations = translations,
                    mediaItems = mediaItems,
                    onNavigateHome = ::navigateHome,
                    onNavigateSection = ::navigateToSection,
                    onSaveHomeConfig = vm::saveHomeConfig,
                    onSaveTranslation = vm::saveTranslation,
                    onDeleteTranslation = vm::deleteTranslation,
                    onSaveMediaItem = vm::saveMediaItem,
                    onDeleteMediaItem = vm::deleteMediaItem
                )
            }
        }
    }
}

@Composable
private fun YaqeenAppTopBar(
    title: String,
    isHome: Boolean,
    isSettings: Boolean,
    isOwner: Boolean,
    isOwnerStudio: Boolean,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenOwnerStudio: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = title,
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!isHome) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            androidx.compose.foundation.layout.Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isSettings) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("topbar_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "الإعدادات",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("topbar_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDarkMode) {
                            Icons.Rounded.LightMode
                        } else {
                            Icons.Rounded.DarkMode
                        },
                        contentDescription = if (isDarkMode) {
                            "تفعيل الوضع الفاتح"
                        } else {
                            "تفعيل الوضع الداكن"
                        },
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                if (isOwner && !isOwnerStudio) {
                    IconButton(
                        onClick = onOpenOwnerStudio,
                        modifier = Modifier.testTag("topbar_owner_studio")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "استوديو المالك",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
