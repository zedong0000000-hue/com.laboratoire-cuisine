package com.example.data

import android.util.Log
import com.example.model.ApprovalStatus
import com.example.model.ChatMessage
import com.example.model.HealthCanadaAuditResult
import com.example.model.RecipeMode
import com.example.model.UserRecipe
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ChefAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class ChefAiRepository {

    private val chefSystemInstruction = content {
        text(
            """
            Tu es le Chef IA d'Atelier Cuisine, un chef exécutif français expert en gastronomie artisanale, en gestion de production (mode Personnel vs Commercial) et en réglementation alimentaire canadienne (Santé Canada et ACIA / CFIA).
            Réponds toujours en français clair, chaleureux, concis et directement exploitable en cuisine ou en laboratoire alimentaire.
            Lorsque l'utilisateur pose une question de salubrité ou de mise en marché au Canada, cite les seuils exacts de Santé Canada :
            - Volaille entière : 82 °C, morceaux de volaille / réchauffage : 74 °C, viandes hachées / porc : 71 °C, poissons : 70 °C.
            - Zone de danger : 4 °C à 60 °C (refroidissement rapide 60->20 °C en 2h puis <= 4 °C en 4h).
            - Les 11 allergènes prioritaires au Canada : arachides, noix, sésame, lait, œufs, poisson, crustacés et mollusques, soja, blé et triticale, moutarde, sulfites (>= 10 ppm).
            - Étiquetage ACIA : ingrédients par ordre décroissant de poids, mention « Contient : ... », conservation et date « Meilleur avant » si <= 90 jours, symbole nutritionnel devant l'emballage.
            """.trimIndent(),
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chefSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "approved" to Schema.boolean(description = "true uniquement si la recette satisfait tous les critères critiques Santé Canada et ACIA pour vente commerciale immédiate."),
            "score" to Schema.integer(description = "Score de conformité sur 100."),
            "summary" to Schema.string(description = "Résumé concis en français de la décision d'approbation ou de révision."),
            "compliantPoints" to Schema.array(
                items = Schema.string(),
                description = "Liste des points conformes aux normes Santé Canada.",
            ),
            "requiredFixes" to Schema.array(
                items = Schema.string(),
                description = "Liste des correctifs obligatoires avant approbation (vide si approved=true).",
            ),
            "recommendedLabelText" to Schema.string(description = "Aperçu d'étiquette conforme ACIA : Ingrédients par ordre décroissant de poids + mention Contient : ... + Entreposage."),
        ),
    )

    private fun createAuditModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chefSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = auditSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryAuditModel by lazy {
        createAuditModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackAuditModel by lazy {
        createAuditModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val recipeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Titre court et appétissant de la recette"),
            "category" to Schema.string(description = "Catégorie (ex: Bistro, Pâtisserie, Boulangerie, Sauces & Bases)"),
            "servings" to Schema.integer(description = "Nombre de portions"),
            "prepMinutes" to Schema.integer(description = "Durée totale en minutes"),
            "targetTempC" to Schema.integer(description = "Température interne cible sécuritaire en °C"),
            "shelfLifeDays" to Schema.integer(description = "Durée de conservation en jours"),
            "storageCondition" to Schema.string(description = "Condition d'entreposage (ex: Réfrigéré <= 4 °C)"),
            "ingredientsSummary" to Schema.string(description = "Liste des ingrédients avec grammages exacts en g ou ml, séparés par des virgules ou sauts de ligne"),
            "stepsSummary" to Schema.string(description = "Étapes numérotées claires incluant cuissons et refroidissement"),
            "allergens" to Schema.array(
                items = Schema.string(),
                description = "Allergènes prioritaires canadiens présents parmi : Arachides, Noix, Sésame, Lait, Œufs, Poisson, Crustacés & mollusques, Soja, Blé & triticale, Moutarde, Sulfites",
            ),
            "chefNotes" to Schema.string(description = "Conseil du chef et note de contrôle qualité"),
        ),
    )

    private fun createRecipeGenModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chefSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recipeSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryRecipeGenModel by lazy {
        createRecipeGenModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackRecipeGenModel by lazy {
        createRecipeGenModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamChefChat(
        history: List<ChatMessage>,
        userPrompt: String,
        activeMode: RecipeMode,
        focusRecipe: UserRecipe?,
    ): Flow<String> = flow {
        val chatHistory: List<Content> = history.takeLast(10).map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }
        val contextualPrompt = buildString {
            append("[Contexte actif : Mode ${activeMode.label}] ")
            if (focusRecipe != null) {
                append("[Recette sélectionnée : ${focusRecipe.title} | Temp cible: ${focusRecipe.targetTempC} °C | Ingrédients: ${focusRecipe.ingredientsSummary.take(300)}] ")
            }
            append(userPrompt)
        }

        val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullReply.isBlank()) {
            throw IllegalStateException("Le Chef IA a renvoyé une réponse vide.")
        }
    }

    suspend fun auditRecipeForHealthCanada(recipe: UserRecipe): HealthCanadaAuditResult {
        val (deterministicOk, deterministicFixes) = HealthCanadaCatalog.quickDeterministicPreCheck(recipe)
        val prompt = """
            Effectue un audit réglementaire complet Santé Canada & ACIA pour approbation commerciale immédiate de cette recette :
            Titre : ${recipe.title}
            Catégorie : ${recipe.category}
            Portions : ${recipe.servings}
            Durée de préparation : ${recipe.prepMinutes} min
            Température interne cible : ${recipe.targetTempC} °C
            Conservation : ${recipe.storageCondition} (${recipe.shelfLifeDays} jours)
            Ingrédients (avec quantités) : ${recipe.ingredientsSummary}
            Étapes : ${recipe.stepsSummary}
            Allergènes déclarés par l'utilisateur : ${if (recipe.allergens.isEmpty()) "Aucun" else recipe.allergens.joinToString(", ")}
            Pré-contrôle automatique :
            - Points validés : ${deterministicOk.joinToString(" | ")}
            - Alertes préliminaires : ${if (deterministicFixes.isEmpty()) "Aucune" else deterministicFixes.joinToString(" | ")}

            Règles d'approbation immédiate :
            1. Approuve (`approved = true`) seulement si les ingrédients sont suffisamment précis/quantifiés, les températures de cuisson/conservation respectent Santé Canada (volaille >=74/82 °C, porc/haché >=71 °C, poisson >=70 °C, froid <=4 °C), et tous les allergènes prioritaires canadiens déductibles des ingrédients sont déclarés.
            2. Si `approved = false`, liste des correctifs concrets et actionnables dans `requiredFixes`.
            3. Génère `recommendedLabelText` avec la liste des ingrédients triée par ordre décroissant de poids estimé, suivie de `Contient : ...` (si allergènes) et des consignes d'entreposage.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("L'audit Santé Canada a renvoyé un résultat vide.")
        }

        val json = JSONObject(jsonStr)
        val aiApproved = json.optBoolean("approved", false)
        val aiFixes = json.optJSONArray("requiredFixes")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
        } ?: emptyList()
        val compliant = json.optJSONArray("compliantPoints")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
        } ?: emptyList()

        val mergedFixes = (deterministicFixes + aiFixes).distinct()
        val finalApproved = aiApproved && deterministicFixes.isEmpty()
        val rawScore = json.optInt("score", if (finalApproved) 92 else 64)
        val finalScore = if (deterministicFixes.isNotEmpty()) rawScore.coerceAtMost(74) else rawScore.coerceIn(0, 100)

        return HealthCanadaAuditResult(
            approved = finalApproved,
            score = finalScore,
            summary = json.optString("summary", if (finalApproved) "Recette conforme aux exigences Santé Canada." else "Des ajustements sont nécessaires avant approbation commerciale."),
            compliantPoints = (deterministicOk + compliant).distinct(),
            requiredFixes = mergedFixes,
            recommendedLabelText = json.optString("recommendedLabelText", ""),
        )
    }

    suspend fun generateRecipeFromPrompt(
        userIdea: String,
        targetMode: RecipeMode,
    ): UserRecipe {
        val modeDirective = if (targetMode == RecipeMode.COMMERCIAL) {
            "Mode COMMERCIAL (Santé Canada) : utilise impérativement des poids en g ou ml pour chaque ingrédient, une température interne cible conforme Santé Canada, une conservation claire (ex: Réfrigéré ≤ 4 °C) et des étapes avec refroidissement rapide / contrôle thermique."
        } else {
            "Mode PERSONNEL : recette gourmande, claire et précise avec quantités en g/ml et conseils du chef."
        }

        val prompt = """
            Crée une fiche recette complète à partir de cette demande :
            "$userIdea"
            $modeDirective
        """.trimIndent()

        val jsonStr = runWithFallback(primaryRecipeGenModel, fallbackRecipeGenModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) {
            throw IllegalStateException("Impossible de générer la recette.")
        }

        val json = JSONObject(jsonStr)
        val allergens = json.optJSONArray("allergens")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
        } ?: emptyList()

        return UserRecipe(
            title = json.optString("title", "Recette du Chef"),
            mode = targetMode.wireValue,
            category = json.optString("category", "Bistro"),
            servings = json.optLong("servings", 4L).coerceIn(1L, 500L),
            prepMinutes = json.optLong("prepMinutes", 40L).coerceIn(1L, 1440L),
            targetTempC = json.optLong("targetTempC", 74L).coerceIn(-25L, 300L),
            shelfLifeDays = json.optLong("shelfLifeDays", 4L).coerceIn(0L, 730L),
            storageCondition = json.optString("storageCondition", "Réfrigéré ≤ 4 °C"),
            ingredientsSummary = json.optString("ingredientsSummary", ""),
            stepsSummary = json.optString("stepsSummary", ""),
            allergens = allergens,
            approvalStatus = ApprovalStatus.DRAFT.wireValue,
            chefNotes = json.optString("chefNotes", ""),
        )
    }
}
