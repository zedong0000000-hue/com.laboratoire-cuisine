package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AtelierCatalog
import com.example.data.ChefAiRepository
import com.example.data.UserRecipeRepository
import com.example.firebase.configureAppCheck
import com.example.model.RecipeMode
import com.example.model.UserRecipe
import com.example.ui.AtelierProViewModel
import com.example.ui.AtelierViewModel
import com.example.ui.ChefAiViewModel
import com.example.ui.RecipesFeedState
import com.example.ui.auth.GoogleSignInModalSheet
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutFromAtelier
import com.example.ui.components.FloatingActiveTimerBar
import com.example.ui.components.HealthCanadaAuditDialog
import com.example.ui.screens.AteliersHomeScreen
import com.example.ui.screens.CarnetScreen
import com.example.ui.screens.CatalogueHubScreen
import com.example.ui.screens.ChefAiScreen
import com.example.ui.screens.GuidedCookingScreen
import com.example.ui.screens.HealthCanadaScreen
import com.example.ui.screens.RecipesWorkspaceScreen
import com.example.ui.screens.WorkshopDetailScreen
import com.example.ui.theme.AtelierCuisineTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object Routes {
    const val CATALOGUE = "catalogue"
    const val ATELIER = "atelier"
    const val CARNET = "carnet"
    const val RECIPES = "recipes"
    const val HEALTH_CANADA = "health_canada"
    const val CHEF_AI = "chef_ai"
    const val DETAIL = "detail/{workshopId}"
    const val GUIDED = "guided/{workshopId}"

    fun detail(workshopId: String) = "detail/$workshopId"
    fun guided(workshopId: String) = "guided/$workshopId"
}

private enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    CATALOGUE(
        route = Routes.CATALOGUE,
        label = "Catalogue",
        selectedIcon = Icons.Filled.RestaurantMenu,
        unselectedIcon = Icons.Outlined.RestaurantMenu,
        testTag = "nav_tab_catalogue",
    ),
    ATELIER(
        route = Routes.ATELIER,
        label = "Atelier",
        selectedIcon = Icons.Filled.SoupKitchen,
        unselectedIcon = Icons.Outlined.SoupKitchen,
        testTag = "nav_tab_atelier",
    ),
    CARNET(
        route = Routes.CARNET,
        label = "Carnet",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_tab_carnet",
    ),
    RECIPES(
        route = Routes.RECIPES,
        label = "Recettes",
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_tab_recipes",
    ),
    HEALTH_CANADA(
        route = Routes.HEALTH_CANADA,
        label = "Santé CA",
        selectedIcon = Icons.Filled.VerifiedUser,
        unselectedIcon = Icons.Outlined.VerifiedUser,
        testTag = "nav_tab_health_canada",
    ),
    CHEF_AI(
        route = Routes.CHEF_AI,
        label = "Chef IA",
        selectedIcon = Icons.Filled.Mic,
        unselectedIcon = Icons.Outlined.MicNone,
        testTag = "nav_tab_chef_ai",
    ),
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AtelierCuisineTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    AtelierMainApp(
        currentUserId = currentUser?.uid,
        userDisplayName = currentUser?.displayName ?: currentUser?.email ?: "Chef",
    )
}

@Composable
fun AtelierMainApp(
    currentUserId: String?,
    userDisplayName: String,
    atelierViewModel: AtelierViewModel = viewModel(),
    chefAiViewModel: ChefAiViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val proViewModel: AtelierProViewModel = viewModel(
        key = currentUserId ?: "guest",
        factory = viewModelFactory {
            initializer {
                val repo = if (!currentUserId.isNullOrBlank()) {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    UserRecipeRepository(db)
                } else {
                    null
                }
                AtelierProViewModel(
                    recipeRepository = repo,
                    chefAiRepository = ChefAiRepository(),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    var showSignInSheet by remember { mutableStateOf(false) }
    var pendingRecipeSave by remember { mutableStateOf<Pair<UserRecipe, Boolean>?>(null) }

    LaunchedEffect(currentUserId, pendingRecipeSave) {
        val pending = pendingRecipeSave
        if (!currentUserId.isNullOrBlank() && pending != null) {
            pendingRecipeSave = null
            showSignInSheet = false
            proViewModel.saveRecipe(pending.first, pending.second)
        }
    }

    val uiState by atelierViewModel.uiState.collectAsStateWithLifecycle()
    val recipesState by proViewModel.recipesState.collectAsStateWithLifecycle()
    val selectedMode by proViewModel.selectedMode.collectAsStateWithLifecycle()
    val mutationBanner by proViewModel.mutationBanner.collectAsStateWithLifecycle()
    val isSavingRecipe by proViewModel.isSavingRecipe.collectAsStateWithLifecycle()
    val chatState by chefAiViewModel.chatState.collectAsStateWithLifecycle()
    val auditState by proViewModel.auditState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showTopLevelNav = currentRoute in setOf(
        Routes.CATALOGUE,
        Routes.ATELIER,
        Routes.CARNET,
        Routes.RECIPES,
        Routes.HEALTH_CANADA,
        Routes.CHEF_AI,
    )
    val isInGuidedMode = currentRoute?.startsWith("guided/") == true

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(chatState.generatedDraftRecipe) {
        if (chatState.generatedDraftRecipe != null && currentRoute != Routes.RECIPES) {
            navigateTopTab(Routes.RECIPES)
        }
    }

    val userRecipes = (recipesState as? RecipesFeedState.Success)?.recipes.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp && showTopLevelNav

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    TopTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (showTopLevelNav) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 1.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.atelier_icon_fg),
                                        contentDescription = "Atelier Cuisine",
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Atelier Cuisine",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (currentUserId != null) userDisplayName else "Mode exploration",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (currentUserId == null) {
                                    FilledTonalButton(
                                        onClick = { showSignInSheet = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("top_bar_sign_in_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Connexion")
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            signOutFromAtelier(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("sign_out_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = "Déconnexion",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (showTopLevelNav && !useNavRail) {
                        Column {
                            FloatingActiveTimerBar(
                                timerState = uiState.timerState,
                                onTogglePause = atelierViewModel::toggleTimerRunning,
                                onOpenWorkshop = { workshopId ->
                                    navController.navigate(Routes.guided(workshopId))
                                },
                                onDismiss = atelierViewModel::dismissTimer,
                            )
                            AtelierBottomBar(
                                currentRoute = currentRoute,
                                onSelectTab = { navigateTopTab(it.route) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.CATALOGUE,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(Routes.CATALOGUE) {
                            CatalogueHubScreen(
                                uiState = uiState,
                                onSearchQueryChange = atelierViewModel::onSearchQueryChange,
                                onCategorySelected = atelierViewModel::onCategorySelected,
                                onDifficultySelected = atelierViewModel::onDifficultySelected,
                                onTechniqueCategorySelected = atelierViewModel::onTechniqueCategorySelected,
                                onToggleFavorite = atelierViewModel::toggleFavorite,
                                onOpenWorkshop = { id ->
                                    navController.navigate(Routes.detail(id))
                                },
                            )
                        }

                        composable(Routes.ATELIER) {
                            AteliersHomeScreen(
                                uiState = uiState,
                                onSearchQueryChange = atelierViewModel::onSearchQueryChange,
                                onCategorySelected = atelierViewModel::onCategorySelected,
                                onDifficultySelected = atelierViewModel::onDifficultySelected,
                                onToggleFavorite = atelierViewModel::toggleFavorite,
                                onOpenWorkshop = { id ->
                                    navController.navigate(Routes.detail(id))
                                },
                            )
                        }

                        composable(Routes.CARNET) {
                            CarnetScreen(
                                uiState = uiState,
                                onOpenWorkshop = { id ->
                                    navController.navigate(Routes.detail(id))
                                },
                                onToggleFavorite = atelierViewModel::toggleFavorite,
                                onExploreAteliers = { navigateTopTab(Routes.ATELIER) },
                            )
                        }

                        composable(Routes.RECIPES) {
                            RecipesWorkspaceScreen(
                                selectedMode = selectedMode,
                                recipesState = recipesState,
                                auditState = auditState,
                                isSaving = isSavingRecipe,
                                bannerMessage = mutationBanner,
                                generatedDraft = chatState.generatedDraftRecipe,
                                onSelectMode = proViewModel::setMode,
                                onSaveRecipe = { recipe, autoAudit ->
                                    if (currentUserId.isNullOrBlank()) {
                                        pendingRecipeSave = recipe to autoAudit
                                        showSignInSheet = true
                                    } else {
                                        proViewModel.saveRecipe(recipe, autoAudit)
                                    }
                                },
                                onDeleteRecipe = proViewModel::deleteRecipe,
                                onAuditForHealthCanada = { recipe, targetMode ->
                                    if (currentUserId.isNullOrBlank()) {
                                        showSignInSheet = true
                                    } else {
                                        proViewModel.auditRecipeForHealthCanada(recipe, targetMode)
                                    }
                                },
                                onOpenChefAi = { navigateTopTab(Routes.CHEF_AI) },
                                onDismissBanner = proViewModel::clearBanner,
                                onConsumeGeneratedDraft = chefAiViewModel::clearGeneratedDraft,
                            )
                        }

                        composable(Routes.HEALTH_CANADA) {
                            HealthCanadaScreen(
                                recipesState = recipesState,
                                auditState = auditState,
                                onAuditRecipe = { recipe ->
                                    if (currentUserId.isNullOrBlank()) {
                                        showSignInSheet = true
                                    } else {
                                        proViewModel.auditRecipeForHealthCanada(recipe, RecipeMode.COMMERCIAL)
                                    }
                                },
                                onGoToRecipes = { navigateTopTab(Routes.RECIPES) },
                                onRequestGoogleSignIn = { showSignInSheet = true },
                            )
                        }

                        composable(Routes.CHEF_AI) {
                            ChefAiScreen(
                                chatState = chatState,
                                activeMode = selectedMode,
                                userRecipes = userRecipes,
                                onSendMessage = { prompt, isVoice, focus ->
                                    chefAiViewModel.sendChatMessage(
                                        prompt = prompt,
                                        activeMode = selectedMode,
                                        isVoiceInput = isVoice,
                                        focusRecipe = focus,
                                    )
                                },
                                onGenerateRecipeDraft = chefAiViewModel::generateRecipeDraftWithAi,
                                onToggleAutoSpeak = chefAiViewModel::toggleAutoSpeak,
                                onMarkMessageSpoken = chefAiViewModel::markMessageSpoken,
                            )
                        }

                        composable(
                            route = Routes.DETAIL,
                            arguments = listOf(navArgument("workshopId") { type = NavType.StringType }),
                        ) { entry ->
                            val workshopId = entry.arguments?.getString("workshopId") ?: ""
                            val workshop = AtelierCatalog.findWorkshop(workshopId)
                            if (workshop != null) {
                                WorkshopDetailScreen(
                                    workshop = workshop,
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { atelierViewModel.toggleFavorite(workshop.id) },
                                    onAdjustServings = { delta ->
                                        atelierViewModel.adjustServings(
                                            workshopId = workshop.id,
                                            delta = delta,
                                            defaultServings = workshop.defaultServings,
                                        )
                                    },
                                    onToggleIngredient = { ingredientId ->
                                        atelierViewModel.toggleIngredient(workshop.id, ingredientId)
                                    },
                                    onToggleEquipment = { index ->
                                        atelierViewModel.toggleEquipment(workshop.id, index)
                                    },
                                    onResetChecks = { atelierViewModel.resetChecks(workshop.id) },
                                    onStartGuidedMode = {
                                        navController.navigate(Routes.guided(workshop.id))
                                    },
                                )
                            }
                        }

                        composable(
                            route = Routes.GUIDED,
                            arguments = listOf(navArgument("workshopId") { type = NavType.StringType }),
                        ) { entry ->
                            val workshopId = entry.arguments?.getString("workshopId") ?: ""
                            val workshop = AtelierCatalog.findWorkshop(workshopId)
                            if (workshop != null) {
                                GuidedCookingScreen(
                                    workshop = workshop,
                                    uiState = uiState,
                                    onSelectStep = { stepIndex ->
                                        atelierViewModel.setWorkshopStep(workshop.id, stepIndex)
                                    },
                                    onLoadOrToggleStepTimer = { step ->
                                        val mins = step.durationMinutes ?: return@GuidedCookingScreen
                                        atelierViewModel.loadOrToggleStepTimer(
                                            workshop = workshop,
                                            stepNumber = step.stepNumber,
                                            stepTitle = step.title,
                                            durationMinutes = mins,
                                        )
                                    },
                                    onAddOneMinute = atelierViewModel::addOneMinuteToTimer,
                                    onResetTimer = atelierViewModel::resetTimer,
                                    onMarkCompleted = { atelierViewModel.markWorkshopCompleted(workshop.id) },
                                    onExit = { navController.popBackStack() },
                                )
                            }
                        }
                    }

                    if (!isInGuidedMode && (!showTopLevelNav || useNavRail)) {
                        FloatingActiveTimerBar(
                            timerState = uiState.timerState,
                            onTogglePause = atelierViewModel::toggleTimerRunning,
                            onOpenWorkshop = { workshopId ->
                                navController.navigate(Routes.guided(workshopId))
                            },
                            onDismiss = atelierViewModel::dismissTimer,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 84.dp),
                        )
                    }
                }
            }
        }
    }

    val latestAudit = auditState.latestAuditResult
    if (latestAudit != null) {
        HealthCanadaAuditDialog(
            recipeTitle = auditState.latestAuditRecipeTitle ?: "Recette",
            audit = latestAudit,
            onDismiss = proViewModel::clearAuditDialog,
        )
    }

    if (showSignInSheet) {
        GoogleSignInModalSheet(
            onDismiss = {
                showSignInSheet = false
                pendingRecipeSave = null
            },
            onAuthSuccess = {
                showSignInSheet = false
            },
        )
    }
}

@Composable
private fun AtelierBottomBar(
    currentRoute: String?,
    onSelectTab: (TopTab) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            val fitsEvenly = maxWidth >= 350.dp
            val rowModifier = if (fitsEvenly) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            }

            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    AtelierBottomBarItem(
                        tab = tab,
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        modifier = if (fitsEvenly) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.widthIn(min = 60.dp)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AtelierBottomBarItem(
    tab: TopTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
            )
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .testTag(tab.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else contentColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = tab.label,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            letterSpacing = (-0.2).sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

