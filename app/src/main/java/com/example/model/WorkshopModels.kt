package com.example.model

import androidx.annotation.DrawableRes

enum class WorkshopCategory(val label: String) {
    TOUS("Tous"),
    PATISSERIE("Pâtisserie"),
    BOULANGERIE("Boulangerie"),
    BISTRO("Bistro"),
    BASES("Sauces & Bases"),
}

enum class DifficultyLevel(val label: String) {
    DEBUTANT("Accessible"),
    INTERMEDIAIRE("Intermédiaire"),
    CHEF("Maîtrise"),
}

data class Ingredient(
    val id: String,
    val name: String,
    val baseQuantity: Double,
    val unit: String,
    val note: String? = null,
)

data class WorkshopStep(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val durationMinutes: Int? = null,
    val chefTip: String? = null,
    val temperatureCue: String? = null,
)

data class CulinaryWorkshop(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WorkshopCategory,
    val difficulty: DifficultyLevel,
    val durationMinutes: Int,
    val defaultServings: Int,
    val chefName: String,
    val chefTitle: String,
    @param:DrawableRes val imageRes: Int,
    val description: String,
    val keyTakeaway: String,
    val equipment: List<String>,
    val ingredients: List<Ingredient>,
    val steps: List<WorkshopStep>,
)

data class CulinaryTechnique(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: DifficultyLevel,
    val durationLabel: String,
    val summary: String,
    val keySteps: List<String>,
    val commonMistake: String,
    val chefSecret: String,
)
