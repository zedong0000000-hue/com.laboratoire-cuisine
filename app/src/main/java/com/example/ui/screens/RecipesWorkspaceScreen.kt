package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HealthCanadaCatalog
import com.example.model.ApprovalStatus
import com.example.model.RecipeMode
import com.example.model.UserRecipe
import com.example.ui.HealthCanadaCheckUiState
import com.example.ui.RecipesFeedState
import com.example.ui.auth.GoogleSignInInlineCard
import com.example.ui.components.WorkshopMetaPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesWorkspaceScreen(
    selectedMode: RecipeMode,
    recipesState: RecipesFeedState,
    auditState: HealthCanadaCheckUiState,
    isSaving: Boolean,
    bannerMessage: String?,
    generatedDraft: UserRecipe?,
    onSelectMode: (RecipeMode) -> Unit,
    onSaveRecipe: (UserRecipe, Boolean) -> Unit,
    onDeleteRecipe: (UserRecipe) -> Unit,
    onAuditForHealthCanada: (UserRecipe, RecipeMode) -> Unit,
    onOpenChefAi: () -> Unit,
    onDismissBanner: () -> Unit,
    onConsumeGeneratedDraft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingRecipe by remember { mutableStateOf<UserRecipe?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }

    LaunchedEffect(generatedDraft) {
        if (generatedDraft != null) {
            editingRecipe = generatedDraft
            showEditorSheet = true
            onConsumeGeneratedDraft()
        }
    }

    val allRecipes = (recipesState as? RecipesFeedState.Success)?.recipes.orEmpty()
    val filteredRecipes = remember(allRecipes, selectedMode) {
        allRecipes.filter { it.resolvedMode() == selectedMode }
    }
    val personalCount = remember(allRecipes) { allRecipes.count { it.resolvedMode() == RecipeMode.PERSONAL } }
    val commercialCount = remember(allRecipes) { allRecipes.count { it.resolvedMode() == RecipeMode.COMMERCIAL } }
    val approvedCount = remember(allRecipes) {
        allRecipes.count { it.resolvedMode() == RecipeMode.COMMERCIAL && it.resolvedApprovalStatus() == ApprovalStatus.APPROVED }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("recipes_workspace_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "MES ESPACES RECETTES",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Personnel & Commercial",
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = if (selectedMode == RecipeMode.PERSONAL) {
                        "Espace libre pour vos recettes maison, essais et variantes personnelles."
                    } else {
                        "Fiches commerciales vérifiées et approuvées selon les normes Santé Canada / ACIA ($approvedCount/$commercialCount approuvées)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recipe_mode_segmented"),
            ) {
                SegmentedButton(
                    selected = selectedMode == RecipeMode.PERSONAL,
                    onClick = { onSelectMode(RecipeMode.PERSONAL) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("mode_personal_button"),
                ) {
                    Text("Personnel ($personalCount)")
                }
                SegmentedButton(
                    selected = selectedMode == RecipeMode.COMMERCIAL,
                    onClick = { onSelectMode(RecipeMode.COMMERCIAL) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("mode_commercial_button"),
                ) {
                    Text("Commercial ($commercialCount)")
                }
            }
        }

        if (bannerMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = bannerMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissBanner,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Fermer le message",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        editingRecipe = UserRecipe(mode = selectedMode.wireValue)
                        showEditorSheet = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("new_recipe_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nouvelle recette")
                }

                FilledTonalButton(
                    onClick = onOpenChefAi,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("recipes_open_chef_ai_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chef IA")
                }
            }
        }

        when (recipesState) {
            is RecipesFeedState.SignedOut -> {
                item {
                    GoogleSignInInlineCard(
                        title = "Connectez Google pour sauvegarder",
                        subtitle = "Explorez librement les espaces Personnel et Commercial, ou connectez votre compte Google pour enregistrer et approuver vos fiches dans le cloud.",
                        buttonTestTag = "recipes_google_sign_in_button",
                        onAuthSuccess = {},
                    )
                }
            }

            is RecipesFeedState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is RecipesFeedState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = recipesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is RecipesFeedState.Success -> {
                if (filteredRecipes.isEmpty()) {
                    item {
                        EmptyModeCard(
                            mode = selectedMode,
                            onCreateClick = {
                                editingRecipe = UserRecipe(mode = selectedMode.wireValue)
                                showEditorSheet = true
                            },
                            onChefAiClick = onOpenChefAi,
                        )
                    }
                } else {
                    items(filteredRecipes, key = { it.id }) { recipe ->
                        UserRecipeCard(
                            recipe = recipe,
                            isAuditing = auditState.auditingRecipeId == recipe.id,
                            onEdit = {
                                editingRecipe = recipe
                                showEditorSheet = true
                            },
                            onDelete = { onDeleteRecipe(recipe) },
                            onApproveHealthCanada = {
                                onAuditForHealthCanada(recipe, RecipeMode.COMMERCIAL)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet && editingRecipe != null) {
        RecipeEditorSheet(
            initialRecipe = editingRecipe!!,
            isSaving = isSaving,
            onDismiss = { showEditorSheet = false },
            onSave = { updated, auditImmediately ->
                onSaveRecipe(updated, auditImmediately)
                showEditorSheet = false
            },
        )
    }
}

@Composable
private fun EmptyModeCard(
    mode: RecipeMode,
    onCreateClick: () -> Unit,
    onChefAiClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (mode == RecipeMode.PERSONAL) Icons.Filled.Person else Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = if (mode == RecipeMode.PERSONAL) {
                    "Aucune recette personnelle"
                } else {
                    "Aucune recette commerciale"
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (mode == RecipeMode.PERSONAL) {
                    "Créez vos recettes maison ou dictez une idée au Chef IA pour la retrouver ici."
                } else {
                    "Ajoutez une recette commerciale ou basculez une recette personnelle pour l'approuver immédiatement selon Santé Canada."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCreateClick) {
                    Text("Créer")
                }
                OutlinedButton(onClick = onChefAiClick) {
                    Text("Dicter au Chef IA")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserRecipeCard(
    recipe: UserRecipe,
    isAuditing: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onApproveHealthCanada: () -> Unit,
) {
    val mode = recipe.resolvedMode()
    val status = recipe.resolvedApprovalStatus()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_recipe_card_${recipe.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when (status) {
                        ApprovalStatus.APPROVED -> MaterialTheme.colorScheme.secondaryContainer
                        ApprovalStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.errorContainer
                        ApprovalStatus.DRAFT -> MaterialTheme.colorScheme.surfaceContainer
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = when (status) {
                                ApprovalStatus.APPROVED -> Icons.Filled.CheckCircle
                                ApprovalStatus.NEEDS_REVISION -> Icons.Filled.WarningAmber
                                ApprovalStatus.DRAFT -> Icons.Filled.VerifiedUser
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = when (status) {
                                ApprovalStatus.APPROVED -> MaterialTheme.colorScheme.onSecondaryContainer
                                ApprovalStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.onErrorContainer
                                ApprovalStatus.DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Text(
                            text = if (status == ApprovalStatus.APPROVED) {
                                "${status.label} (${recipe.complianceScore}%)"
                            } else {
                                status.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (status) {
                                ApprovalStatus.APPROVED -> MaterialTheme.colorScheme.onSecondaryContainer
                                ApprovalStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.onErrorContainer
                                ApprovalStatus.DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Modifier la recette")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Supprimer la recette",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleLarge,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkshopMetaPill(icon = Icons.Filled.Schedule, text = "${recipe.prepMinutes} min • ${recipe.servings} p.")
                WorkshopMetaPill(icon = Icons.Filled.Thermostat, text = "${recipe.targetTempC} °C")
            }

            Text(
                text = "Ingrédients : ${recipe.ingredientsSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (recipe.allergens.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    recipe.allergens.forEach { allergen ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = allergen,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            if (recipe.labelPreview.isNotBlank() && mode == RecipeMode.COMMERCIAL) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = recipe.labelPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Button(
                onClick = onApproveHealthCanada,
                enabled = !isAuditing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("approve_hc_button_${recipe.id}"),
                shape = RoundedCornerShape(14.dp),
            ) {
                if (isAuditing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Audit Santé Canada en cours…")
                } else {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (mode == RecipeMode.PERSONAL) {
                            "Passer en Commercial & Approuver"
                        } else {
                            "Vérifier & Approuver Santé Canada"
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecipeEditorSheet(
    initialRecipe: UserRecipe,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserRecipe, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialRecipe.title) }
    var mode by remember { mutableStateOf(initialRecipe.resolvedMode()) }
    var category by remember { mutableStateOf(initialRecipe.category) }
    var servingsText by remember { mutableStateOf(initialRecipe.servings.toString()) }
    var prepMinutesText by remember { mutableStateOf(initialRecipe.prepMinutes.toString()) }
    var targetTempText by remember { mutableStateOf(initialRecipe.targetTempC.toString()) }
    var shelfLifeText by remember { mutableStateOf(initialRecipe.shelfLifeDays.toString()) }
    var storageCondition by remember { mutableStateOf(initialRecipe.storageCondition) }
    var ingredientsText by remember { mutableStateOf(initialRecipe.ingredientsSummary) }
    var stepsText by remember { mutableStateOf(initialRecipe.stepsSummary) }
    var selectedAllergens by remember { mutableStateOf(initialRecipe.allergens.toSet()) }
    var chefNotes by remember { mutableStateOf(initialRecipe.chefNotes) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initialRecipe.id.isBlank()) "Nouvelle fiche recette" else "Modifier la fiche",
                style = MaterialTheme.typography.headlineSmall,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == RecipeMode.PERSONAL,
                    onClick = { mode = RecipeMode.PERSONAL },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("Personnel") }
                SegmentedButton(
                    selected = mode == RecipeMode.COMMERCIAL,
                    onClick = { mode = RecipeMode.COMMERCIAL },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("Commercial") }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nom de la recette *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recipe_title_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Catégorie") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { servingsText = it.filter(Char::isDigit) },
                    label = { Text("Portions") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.8f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = prepMinutesText,
                    onValueChange = { prepMinutesText = it.filter(Char::isDigit) },
                    label = { Text("Durée (min)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = targetTempText,
                    onValueChange = { targetTempText = it },
                    label = { Text("Temp. cible (°C)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = shelfLifeText,
                    onValueChange = { shelfLifeText = it.filter(Char::isDigit) },
                    label = { Text("Conserv. (j)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(text = "Entreposage Santé Canada", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HealthCanadaCatalog.storagePresets.forEach { preset ->
                    FilterChip(
                        selected = storageCondition == preset,
                        onClick = { storageCondition = preset },
                        label = { Text(preset) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = ingredientsText,
                onValueChange = { ingredientsText = it },
                label = { Text("Ingrédients avec poids (g / ml) *") },
                placeholder = { Text("Ex: Poulet fermier 600 g, Crème 35% 150 ml, Ail 15 g…") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recipe_ingredients_input"),
            )

            OutlinedTextField(
                value = stepsText,
                onValueChange = { stepsText = it },
                label = { Text("Étapes & points critiques (cuisson / refroidissement) *") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recipe_steps_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Allergènes prioritaires Canada", style = MaterialTheme.typography.labelLarge)
                TextButton(
                    onClick = {
                        val detected = HealthCanadaCatalog.detectPotentialAllergens(
                            "$title $ingredientsText $stepsText".lowercase(),
                        )
                        selectedAllergens = selectedAllergens + detected
                    },
                ) {
                    Text("Auto-détecter")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HealthCanadaCatalog.priorityAllergens.forEach { allergen ->
                    val checked = allergen in selectedAllergens
                    FilterChip(
                        selected = checked,
                        onClick = {
                            selectedAllergens = if (checked) selectedAllergens - allergen else selectedAllergens + allergen
                        },
                        label = { Text(allergen) },
                    )
                }
            }

            OutlinedTextField(
                value = chefNotes,
                onValueChange = { chefNotes = it },
                label = { Text("Notes chef / traçabilité") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            fun buildRecipe(): UserRecipe? {
                if (title.trim().length < 2) {
                    validationError = "Indiquez un nom de recette (2 caractères min)."
                    return null
                }
                if (ingredientsText.trim().length < 2) {
                    validationError = "Ajoutez les ingrédients."
                    return null
                }
                if (stepsText.trim().length < 2) {
                    validationError = "Ajoutez les étapes de préparation."
                    return null
                }
                return initialRecipe.copy(
                    title = title.trim(),
                    mode = mode.wireValue,
                    category = category.trim().ifBlank { "Bistro" },
                    servings = (servingsText.toLongOrNull() ?: 4L).coerceIn(1L, 500L),
                    prepMinutes = (prepMinutesText.toLongOrNull() ?: 35L).coerceIn(1L, 1440L),
                    targetTempC = (targetTempText.toLongOrNull() ?: 74L).coerceIn(-25L, 300L),
                    shelfLifeDays = (shelfLifeText.toLongOrNull() ?: 3L).coerceIn(0L, 730L),
                    storageCondition = storageCondition,
                    ingredientsSummary = ingredientsText.trim(),
                    stepsSummary = stepsText.trim(),
                    allergens = selectedAllergens.toList(),
                    chefNotes = chefNotes.trim(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { buildRecipe()?.let { onSave(it, false) } },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_recipe_draft_button"),
                ) {
                    Text("Enregistrer")
                }
                Button(
                    onClick = {
                        buildRecipe()?.let { rec ->
                            onSave(rec.copy(mode = RecipeMode.COMMERCIAL.wireValue), true)
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("save_and_approve_hc_button"),
                ) {
                    Text("Approuver Santé Canada")
                }
            }
        }
    }
}
