package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.YaqeenViewModel
import com.example.ui.components.YaqeenDrawerContent
import com.example.ui.components.YaqeenTopBar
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import kotlinx.coroutines.launch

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
        kotlinx.coroutines.delay(2300)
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
                onUnauthenticated = {
                    // Keep auth screen ready
                },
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
            language == AppLanguage.AR || language == AppLanguage.UR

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
                            animationSpec = tween(600)
                        )
                    ) {
                        YaqeenSplashScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun YaqeenSplashScreen() {
    val transition = rememberInfiniteTransition(
        label = "yaqeen_logo_animation"
    )

    val logoScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1100,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF202E26)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(
                id = R.drawable.yaqeen_logo
            ),
            contentDescription = "شعار يقين",
            modifier = Modifier
                .size(260.dp)
                .scale(logoScale)
        )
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
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )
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
        scope.launch {
            drawerState.close()
        }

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
        scope.launch {
            drawerState.close()
        }

        navController.navigate(AppSection.HOME.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    if (drawerState.isOpen) {
        BackHandler {
            scope.launch {
                drawerState.close()
            }
        }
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

    val isDrawerShowing =
        drawerState.isOpen ||
            drawerState.targetValue == DrawerValue.Open

    val contentBlurModifier =
        if (
            isDrawerShowing &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ) {
            Modifier.blur(12.dp)
        } else {
            Modifier
        }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        drawerContent = {
            YaqeenDrawerContent(
                currentSection = currentSection,
                displayName = userProfile?.displayName
                    ?.ifBlank { fallbackName }
                    ?: fallbackName,
                isGuest = vm.isGuest,
                isOwner = isOwner,
                onNavigate = ::navigateToSection,
                onSignInClick = {
                    scope.launch {
                        drawerState.close()
                    }
                    onRequireSignIn()
                },
                onSignOutClick = {
                    scope.launch {
                        drawerState.close()
                    }
                    onSignOut()
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .then(contentBlurModifier),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState
                    )
                },
                topBar = {
                    YaqeenTopBar(
                        title = sectionTitle,
                        onOpenDrawer = {
                            scope.launch {
                                drawerState.open()
                            }
                        },
                        trailingAction =
                            if (
                                isOwner &&
                                currentSection != AppSection.OWNER_STUDIO
                            ) {
                                {
                                    IconButton(
                                        onClick = {
                                            navigateToSection(
                                                AppSection.OWNER_STUDIO
                                            )
                                        },
                                        modifier = Modifier.testTag(
                                            "topbar_owner_studio"
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = strings.navOwnerStudio,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else null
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

            if (isDrawerShowing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                        .pointerInput(Unit) {
                            detectTapGestures {
                                scope.launch {
                                    drawerState.close()
                                }
                            }
                        }
                )
            }
        }
    }
} 
