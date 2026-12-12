package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChefAiRepository
import com.example.data.UserRecipeRepository
import com.example.model.HealthCanadaAuditResult
import com.example.model.RecipeMode
import com.example.model.UserRecipe
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PRO_TAG = "AtelierProVM"

sealed interface RecipesFeedState {
    data object SignedOut : RecipesFeedState
    data object Loading : RecipesFeedState
    data class Success(val recipes: List<UserRecipe>) : RecipesFeedState
    data class Error(val message: String) : RecipesFeedState
}

data class HealthCanadaCheckUiState(
    val auditingRecipeId: String? = null,
    val latestAuditRecipeTitle: String? = null,
    val latestAuditResult: HealthCanadaAuditResult? = null,
    val errorMessage: String? = null,
)

class AtelierProViewModel(
    private val recipeRepository: UserRecipeRepository?,
    private val chefAiRepository: ChefAiRepository,
    private val currentUserId: String?,
) : ViewModel() {

    val recipesState: StateFlow<RecipesFeedState> = if (currentUserId.isNullOrBlank() || recipeRepository == null) {
        MutableStateFlow(RecipesFeedState.SignedOut)
    } else {
        recipeRepository.observeRecipes(currentUserId)
            .map<List<UserRecipe>, RecipesFeedState> { RecipesFeedState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(PRO_TAG, "Error observing user recipes", rootError)
                emit(RecipesFeedState.Error(rootError.message ?: "Impossible de charger vos recettes."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = RecipesFeedState.Loading,
            )
    }

    private val _selectedMode = MutableStateFlow(RecipeMode.PERSONAL)
    val selectedMode: StateFlow<RecipeMode> = _selectedMode.asStateFlow()

    private val _mutationBanner = MutableStateFlow<String?>(null)
    val mutationBanner: StateFlow<String?> = _mutationBanner.asStateFlow()

    private val _isSavingRecipe = MutableStateFlow(false)
    val isSavingRecipe: StateFlow<Boolean> = _isSavingRecipe.asStateFlow()

    private val _auditState = MutableStateFlow(HealthCanadaCheckUiState())
    val auditState: StateFlow<HealthCanadaCheckUiState> = _auditState.asStateFlow()

    fun setMode(mode: RecipeMode) {
        _selectedMode.value = mode
    }

    fun clearBanner() {
        _mutationBanner.value = null
    }

    fun clearAuditDialog() {
        _auditState.update { it.copy(latestAuditResult = null, latestAuditRecipeTitle = null, errorMessage = null) }
    }

    fun saveRecipe(
        recipe: UserRecipe,
        autoAuditIfCommercial: Boolean = false,
        onSaved: (() -> Unit)? = null,
    ) {
        val uid = currentUserId
        val repo = recipeRepository
        if (uid.isNullOrBlank() || repo == null) {
            _mutationBanner.value = "Connectez votre compte Google pour sauvegarder cette recette."
            return
        }
        viewModelScope.launch {
            _isSavingRecipe.value = true
            val isNew = recipe.id.isBlank()
            if (isNew) {
                val res = repo.createRecipe(uid, recipe)
                res.onSuccess { newId ->
                    _isSavingRecipe.value = false
                    _mutationBanner.value = "Recette « ${recipe.title} » enregistrée dans l'espace ${recipe.resolvedMode().label}."
                    onSaved?.invoke()
                    if (autoAuditIfCommercial && recipe.resolvedMode() == RecipeMode.COMMERCIAL) {
                        auditRecipeForHealthCanada(recipe.copy(id = newId, userId = uid), RecipeMode.COMMERCIAL)
                    }
                }.onFailure { err ->
                    _isSavingRecipe.value = false
                    _mutationBanner.value = "Erreur d'enregistrement : ${err.localizedMessage ?: "vérifiez vos champs"}"
                }
            } else {
                val res = repo.updateRecipe(uid, recipe)
                res.onSuccess {
                    _isSavingRecipe.value = false
                    _mutationBanner.value = "Recette « ${recipe.title} » mise à jour."
                    onSaved?.invoke()
                    if (autoAuditIfCommercial && recipe.resolvedMode() == RecipeMode.COMMERCIAL) {
                        auditRecipeForHealthCanada(recipe, RecipeMode.COMMERCIAL)
                    }
                }.onFailure { err ->
                    _isSavingRecipe.value = false
                    _mutationBanner.value = "Erreur de mise à jour : ${err.localizedMessage ?: "vérifiez vos champs"}"
                }
            }
        }
    }

    fun deleteRecipe(recipe: UserRecipe) {
        val uid = currentUserId
        val repo = recipeRepository
        if (uid.isNullOrBlank() || repo == null) {
            _mutationBanner.value = "Connectez votre compte Google pour supprimer une recette."
            return
        }
        viewModelScope.launch {
            repo.deleteRecipe(uid, recipe.id)
                .onSuccess {
                    _mutationBanner.value = "Recette « ${recipe.title} » supprimée."
                }
                .onFailure { err ->
                    _mutationBanner.value = "Suppression impossible : ${err.localizedMessage ?: "erreur réseau"}"
                }
        }
    }

    fun auditRecipeForHealthCanada(
        recipe: UserRecipe,
        targetMode: RecipeMode = RecipeMode.COMMERCIAL,
    ) {
        val uid = currentUserId
        val repo = recipeRepository
        if (uid.isNullOrBlank() || repo == null) {
            _auditState.value = HealthCanadaCheckUiState(
                errorMessage = "Connectez votre compte Google pour enregistrer une approbation Santé Canada.",
            )
            return
        }
        viewModelScope.launch {
            _auditState.value = HealthCanadaCheckUiState(auditingRecipeId = recipe.id)
            try {
                val audit = chefAiRepository.auditRecipeForHealthCanada(recipe)
                val updateResult = repo.updateComplianceAudit(
                    userId = uid,
                    recipeId = recipe.id,
                    targetMode = targetMode,
                    audit = audit,
                )
                updateResult.onFailure { err ->
                    Log.e(PRO_TAG, "Failed to persist compliance audit", err)
                }
                _auditState.value = HealthCanadaCheckUiState(
                    auditingRecipeId = null,
                    latestAuditRecipeTitle = recipe.title,
                    latestAuditResult = audit,
                )
                if (targetMode == RecipeMode.COMMERCIAL) {
                    _selectedMode.value = RecipeMode.COMMERCIAL
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(PRO_TAG, "Health Canada audit timed out", e)
                _auditState.value = HealthCanadaCheckUiState(
                    errorMessage = "Délai dépassé lors de la vérification Santé Canada. Réessayez.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PRO_TAG, "Health Canada audit failed", e)
                _auditState.value = HealthCanadaCheckUiState(
                    errorMessage = e.localizedMessage ?: "Erreur lors de l'audit Santé Canada.",
                )
            }
        }
    }
}
