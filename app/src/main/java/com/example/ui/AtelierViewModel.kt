package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AtelierCatalog
import com.example.data.AtelierPreferencesRepository
import com.example.model.CulinaryTechnique
import com.example.model.CulinaryWorkshop
import com.example.model.DifficultyLevel
import com.example.model.WorkshopCategory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StepTimerState(
    val workshopId: String = "",
    val workshopTitle: String = "",
    val stepNumber: Int = 0,
    val stepTitle: String = "",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
) {
    val isActive: Boolean get() = totalSeconds > 0
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()
}

data class AtelierUiState(
    val searchQuery: String = "",
    val selectedCategory: WorkshopCategory = WorkshopCategory.TOUS,
    val selectedDifficulty: DifficultyLevel? = null,
    val allWorkshops: List<CulinaryWorkshop> = AtelierCatalog.workshops,
    val filteredWorkshops: List<CulinaryWorkshop> = AtelierCatalog.workshops,
    val techniques: List<CulinaryTechnique> = AtelierCatalog.techniques,
    val selectedTechniqueCategory: String = "Toutes",
    val favoriteIds: Set<String> = emptySet(),
    val completedIds: Set<String> = emptySet(),
    val checkedIngredients: Set<String> = emptySet(),
    val checkedEquipment: Set<String> = emptySet(),
    val servingsByWorkshop: Map<String, Int> = emptyMap(),
    val activeStepByWorkshop: Map<String, Int> = emptyMap(),
    val timerState: StepTimerState = StepTimerState(),
)

private data class FilterInputs(
    val searchQuery: String,
    val category: WorkshopCategory,
    val difficulty: DifficultyLevel?,
    val techniqueCategory: String,
    val servingsByWorkshop: Map<String, Int>,
    val activeStepByWorkshop: Map<String, Int>,
)

class AtelierViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = AtelierPreferencesRepository(application.applicationContext)

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(WorkshopCategory.TOUS)
    private val _selectedDifficulty = MutableStateFlow<DifficultyLevel?>(null)
    private val _selectedTechniqueCategory = MutableStateFlow("Toutes")
    private val _servingsByWorkshop = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _activeStepByWorkshop = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _timerState = MutableStateFlow(StepTimerState())

    private var timerJob: Job? = null

    private val filterFlow = combine(
        _searchQuery,
        _selectedCategory,
        _selectedDifficulty,
        _selectedTechniqueCategory,
        _servingsByWorkshop,
        _activeStepByWorkshop,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        FilterInputs(
            searchQuery = values[0] as String,
            category = values[1] as WorkshopCategory,
            difficulty = values[2] as DifficultyLevel?,
            techniqueCategory = values[3] as String,
            servingsByWorkshop = values[4] as Map<String, Int>,
            activeStepByWorkshop = values[5] as Map<String, Int>,
        )
    }

    private val prefsFlow = combine(
        prefsRepo.favoriteWorkshopIds,
        prefsRepo.completedWorkshopIds,
        prefsRepo.checkedIngredients,
        prefsRepo.checkedEquipment,
    ) { favs, completed, ingredients, equipment ->
        arrayOf(favs, completed, ingredients, equipment)
    }

    val uiState: StateFlow<AtelierUiState> = combine(
        filterFlow,
        prefsFlow,
        _timerState,
    ) { filters, prefs, timer ->
        val favs = prefs[0]
        val completed = prefs[1]
        val checkedIng = prefs[2]
        val checkedEq = prefs[3]

        val query = filters.searchQuery.trim().lowercase()
        val filtered = AtelierCatalog.workshops.filter { workshop ->
            val matchesCat = filters.category == WorkshopCategory.TOUS || workshop.category == filters.category
            val matchesDiff = filters.difficulty == null || workshop.difficulty == filters.difficulty
            val matchesQuery = query.isEmpty() ||
                workshop.title.lowercase().contains(query) ||
                workshop.subtitle.lowercase().contains(query) ||
                workshop.chefName.lowercase().contains(query) ||
                workshop.ingredients.any { it.name.lowercase().contains(query) }
            matchesCat && matchesDiff && matchesQuery
        }

        AtelierUiState(
            searchQuery = filters.searchQuery,
            selectedCategory = filters.category,
            selectedDifficulty = filters.difficulty,
            allWorkshops = AtelierCatalog.workshops,
            filteredWorkshops = filtered,
            techniques = AtelierCatalog.techniques,
            selectedTechniqueCategory = filters.techniqueCategory,
            favoriteIds = favs,
            completedIds = completed,
            checkedIngredients = checkedIng,
            checkedEquipment = checkedEq,
            servingsByWorkshop = filters.servingsByWorkshop,
            activeStepByWorkshop = filters.activeStepByWorkshop,
            timerState = timer,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AtelierUiState(),
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: WorkshopCategory) {
        _selectedCategory.value = category
    }

    fun onDifficultySelected(difficulty: DifficultyLevel?) {
        _selectedDifficulty.value = if (_selectedDifficulty.value == difficulty) null else difficulty
    }

    fun onTechniqueCategorySelected(category: String) {
        _selectedTechniqueCategory.value = category
    }

    fun toggleFavorite(workshopId: String) {
        viewModelScope.launch {
            prefsRepo.toggleFavorite(workshopId)
        }
    }

    fun markWorkshopCompleted(workshopId: String) {
        viewModelScope.launch {
            prefsRepo.markWorkshopCompleted(workshopId)
        }
    }

    fun toggleIngredient(workshopId: String, ingredientId: String) {
        viewModelScope.launch {
            prefsRepo.toggleIngredientCheck(workshopId, ingredientId)
        }
    }

    fun toggleEquipment(workshopId: String, index: Int) {
        viewModelScope.launch {
            prefsRepo.toggleEquipmentCheck(workshopId, index)
        }
    }

    fun resetChecks(workshopId: String) {
        viewModelScope.launch {
            prefsRepo.clearWorkshopChecks(workshopId)
        }
    }

    fun adjustServings(workshopId: String, delta: Int, defaultServings: Int) {
        _servingsByWorkshop.update { map ->
            val current = map[workshopId] ?: defaultServings
            val next = (current + delta).coerceIn(1, 24)
            map + (workshopId to next)
        }
    }

    fun setWorkshopStep(workshopId: String, stepIndex: Int) {
        _activeStepByWorkshop.update { it + (workshopId to stepIndex) }
    }

    fun loadOrToggleStepTimer(
        workshop: CulinaryWorkshop,
        stepNumber: Int,
        stepTitle: String,
        durationMinutes: Int,
    ) {
        val current = _timerState.value
        if (current.workshopId == workshop.id && current.stepNumber == stepNumber && current.isActive) {
            if (current.isFinished) {
                startNewTimer(workshop, stepNumber, stepTitle, durationMinutes)
            } else {
                toggleTimerRunning()
            }
        } else {
            startNewTimer(workshop, stepNumber, stepTitle, durationMinutes)
        }
    }

    private fun startNewTimer(
        workshop: CulinaryWorkshop,
        stepNumber: Int,
        stepTitle: String,
        durationMinutes: Int,
    ) {
        timerJob?.cancel()
        val seconds = (durationMinutes * 60).coerceAtLeast(10)
        _timerState.value = StepTimerState(
            workshopId = workshop.id,
            workshopTitle = workshop.title,
            stepNumber = stepNumber,
            stepTitle = stepTitle,
            totalSeconds = seconds,
            remainingSeconds = seconds,
            isRunning = true,
            isFinished = false,
        )
        runTimerTicker()
    }

    fun toggleTimerRunning() {
        val current = _timerState.value
        if (!current.isActive || current.isFinished) return
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.update { it.copy(isRunning = false) }
        } else {
            _timerState.update { it.copy(isRunning = true) }
            runTimerTicker()
        }
    }

    fun addOneMinuteToTimer() {
        _timerState.update { state ->
            if (!state.isActive) state
            else state.copy(
                totalSeconds = state.totalSeconds + 60,
                remainingSeconds = state.remainingSeconds + 60,
                isFinished = false,
            )
        }
        if (!_timerState.value.isRunning && _timerState.value.remainingSeconds > 0) {
            toggleTimerRunning()
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.update { state ->
            if (!state.isActive) state
            else state.copy(
                remainingSeconds = state.totalSeconds,
                isRunning = false,
                isFinished = false,
            )
        }
    }

    fun dismissTimer() {
        timerJob?.cancel()
        _timerState.value = StepTimerState()
    }

    private fun runTimerTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                var finishedNow = false
                _timerState.update { state ->
                    if (!state.isRunning) {
                        state
                    } else if (state.remainingSeconds <= 1) {
                        finishedNow = true
                        state.copy(
                            remainingSeconds = 0,
                            isRunning = false,
                            isFinished = true,
                        )
                    } else {
                        state.copy(remainingSeconds = state.remainingSeconds - 1)
                    }
                }
                if (finishedNow) {
                    notifyTimerFinished()
                    break
                }
            }
        }
    }

    private fun notifyTimerFinished() {
        val app = getApplication<Application>()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = app.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 280, 140, 280), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = app.getSystemService(Vibrator::class.java)
                vibrator?.let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        it.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 280, 140, 280), -1))
                    } else {
                        @Suppress("DEPRECATION")
                        it.vibrate(400)
                    }
                }
            }
        } catch (_: Exception) {
        }

        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
