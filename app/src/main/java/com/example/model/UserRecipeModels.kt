package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RecipeMode(val wireValue: String, val label: String, val subtitle: String) {
    PERSONAL(
        wireValue = "PERSONAL",
        label = "Personnel",
        subtitle = "Recettes maison, tests culinaires & carnet privé",
    ),
    COMMERCIAL(
        wireValue = "COMMERCIAL",
        label = "Commercial",
        subtitle = "Prêtes pour validation & conformité Santé Canada",
    ),
    ;

    companion object {
        fun fromWire(value: String?): RecipeMode =
            entries.firstOrNull { it.wireValue == value } ?: PERSONAL
    }
}

enum class ApprovalStatus(val wireValue: String, val label: String) {
    DRAFT("DRAFT", "Non vérifiée"),
    APPROVED("APPROVED", "Approuvée Santé Canada"),
    NEEDS_REVISION("NEEDS_REVISION", "Corrections requises"),
    ;

    companion object {
        fun fromWire(value: String?): ApprovalStatus =
            entries.firstOrNull { it.wireValue == value } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class UserRecipe(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = RecipeMode.PERSONAL.wireValue,
    val category: String = "Bistro",
    val servings: Long = 4L,
    val prepMinutes: Long = 35L,
    val targetTempC: Long = 74L,
    val shelfLifeDays: Long = 3L,
    val storageCondition: String = "Réfrigéré ≤ 4 °C",
    val ingredientsSummary: String = "",
    val stepsSummary: String = "",
    val allergens: List<String> = emptyList(),
    val approvalStatus: String = ApprovalStatus.DRAFT.wireValue,
    val complianceScore: Long = 0L,
    val complianceSummary: String = "",
    val requiredFixes: List<String> = emptyList(),
    val labelPreview: String = "",
    val chefNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedMode(): RecipeMode = RecipeMode.fromWire(mode)
    fun resolvedApprovalStatus(): ApprovalStatus = ApprovalStatus.fromWire(approvalStatus)
}

data class HealthCanadaLaw(
    val id: String,
    val title: String,
    val domain: String,
    val referenceCode: String,
    val summary: String,
    val mandatoryThreshold: String,
    val requirements: List<String>,
    val commercialTip: String,
)

data class HealthCanadaAuditResult(
    val approved: Boolean,
    val score: Int,
    val summary: String,
    val compliantPoints: List<String>,
    val requiredFixes: List<String>,
    val recommendedLabelText: String,
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isVoiceInput: Boolean = false,
)
