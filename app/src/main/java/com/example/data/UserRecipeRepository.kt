package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.awaitResult
import com.example.firebase.handleFirestoreError
import com.example.model.ApprovalStatus
import com.example.model.HealthCanadaAuditResult
import com.example.model.RecipeMode
import com.example.model.UserRecipe
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class UserRecipeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Connexion Google requise pour accéder à vos recettes.")
    }

    fun observeRecipes(userId: String): Flow<List<UserRecipe>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Utilisateur modifié pendant l'observation." }
        val path = "users/$userId/recipes"
        emitAll(
            db.collection("users").document(userId).collection("recipes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserRecipe::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun createRecipe(userId: String, recipe: UserRecipe): Result<String> {
        var docPath = "users/$userId/recipes"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Compte Google non concordant." }
            val normalized = normalizeAndValidate(recipe)
            val docRef = db.collection("users").document(uid).collection("recipes").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to normalized.title,
                "mode" to normalized.mode,
                "category" to normalized.category,
                "servings" to normalized.servings,
                "prepMinutes" to normalized.prepMinutes,
                "targetTempC" to normalized.targetTempC,
                "shelfLifeDays" to normalized.shelfLifeDays,
                "storageCondition" to normalized.storageCondition,
                "ingredientsSummary" to normalized.ingredientsSummary,
                "stepsSummary" to normalized.stepsSummary,
                "allergens" to normalized.allergens,
                "approvalStatus" to normalized.approvalStatus,
                "complianceScore" to normalized.complianceScore,
                "complianceSummary" to normalized.complianceSummary,
                "requiredFixes" to normalized.requiredFixes,
                "labelPreview" to normalized.labelPreview,
                "chefNotes" to normalized.chefNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).awaitResult()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRecipe(userId: String, recipe: UserRecipe): Result<Unit> {
        var docPath = "users/$userId/recipes/${recipe.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Compte Google non concordant." }
            require(recipe.id.isNotBlank()) { "Identifiant de recette manquant." }
            val normalized = normalizeAndValidate(recipe)
            val docRef = db.collection("users").document(uid).collection("recipes").document(recipe.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to normalized.title,
                    "mode" to normalized.mode,
                    "category" to normalized.category,
                    "servings" to normalized.servings,
                    "prepMinutes" to normalized.prepMinutes,
                    "targetTempC" to normalized.targetTempC,
                    "shelfLifeDays" to normalized.shelfLifeDays,
                    "storageCondition" to normalized.storageCondition,
                    "ingredientsSummary" to normalized.ingredientsSummary,
                    "stepsSummary" to normalized.stepsSummary,
                    "allergens" to normalized.allergens,
                    "approvalStatus" to normalized.approvalStatus,
                    "complianceScore" to normalized.complianceScore,
                    "complianceSummary" to normalized.complianceSummary,
                    "requiredFixes" to normalized.requiredFixes,
                    "labelPreview" to normalized.labelPreview,
                    "chefNotes" to normalized.chefNotes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateComplianceAudit(
        userId: String,
        recipeId: String,
        targetMode: RecipeMode,
        audit: HealthCanadaAuditResult,
    ): Result<Unit> {
        var docPath = "users/$userId/recipes/$recipeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Compte Google non concordant." }
            require(recipeId.isNotBlank()) { "Identifiant de recette manquant." }
            val docRef = db.collection("users").document(uid).collection("recipes").document(recipeId)
            docPath = docRef.path
            val status = if (audit.approved) ApprovalStatus.APPROVED else ApprovalStatus.NEEDS_REVISION
            docRef.update(
                mapOf(
                    "mode" to targetMode.wireValue,
                    "approvalStatus" to status.wireValue,
                    "complianceScore" to audit.score.coerceIn(0, 100).toLong(),
                    "complianceSummary" to audit.summary.take(1000),
                    "requiredFixes" to audit.requiredFixes.take(20),
                    "labelPreview" to audit.recommendedLabelText.take(1500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRecipe(userId: String, recipeId: String): Result<Unit> {
        var docPath = "users/$userId/recipes/$recipeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Compte Google non concordant." }
            require(recipeId.isNotBlank()) { "Identifiant de recette manquant." }
            val docRef = db.collection("users").document(uid).collection("recipes").document(recipeId)
            docPath = docRef.path
            docRef.delete().awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun normalizeAndValidate(recipe: UserRecipe): UserRecipe {
        val cleanTitle = recipe.title.trim().take(120)
        require(cleanTitle.length >= 2) { "Le titre de la recette doit contenir au moins 2 caractères." }

        val cleanCategory = recipe.category.trim().ifBlank { "Bistro" }.take(50).let {
            if (it.length < 2) "Bistro" else it
        }
        val cleanIngredients = recipe.ingredientsSummary.trim().take(2000)
        require(cleanIngredients.length >= 2) { "Veuillez indiquer au moins un ingrédient." }

        val cleanSteps = recipe.stepsSummary.trim().take(3000)
        require(cleanSteps.length >= 2) { "Veuillez indiquer les étapes de préparation." }

        return recipe.copy(
            title = cleanTitle,
            mode = RecipeMode.fromWire(recipe.mode).wireValue,
            category = cleanCategory,
            servings = recipe.servings.coerceIn(1L, 500L),
            prepMinutes = recipe.prepMinutes.coerceIn(1L, 1440L),
            targetTempC = recipe.targetTempC.coerceIn(-25L, 300L),
            shelfLifeDays = recipe.shelfLifeDays.coerceIn(0L, 730L),
            storageCondition = recipe.storageCondition.trim().take(120),
            ingredientsSummary = cleanIngredients,
            stepsSummary = cleanSteps,
            allergens = recipe.allergens.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15),
            approvalStatus = ApprovalStatus.fromWire(recipe.approvalStatus).wireValue,
            complianceScore = recipe.complianceScore.coerceIn(0L, 100L),
            complianceSummary = recipe.complianceSummary.trim().take(1000),
            requiredFixes = recipe.requiredFixes.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
            labelPreview = recipe.labelPreview.trim().take(1500),
            chefNotes = recipe.chefNotes.trim().take(1000),
        )
    }
}
