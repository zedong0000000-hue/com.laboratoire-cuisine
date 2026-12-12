package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChefAiRepository
import com.example.model.ChatMessage
import com.example.model.RecipeMode
import com.example.model.UserRecipe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val CHEF_VM_TAG = "ChefAiVM"

data class ChefChatUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "welcome",
            isUser = false,
            text = "Bonjour ! Je suis votre Chef IA. Parlez-moi au micro ou écrivez-moi pour créer une recette personnelle, préparer une fiche commerciale ou vérifier les exigences de Santé Canada.",
        ),
    ),
    val streamingReply: String = "",
    val isGenerating: Boolean = false,
    val isGeneratingRecipeDraft: Boolean = false,
    val errorMessage: String? = null,
    val generatedDraftRecipe: UserRecipe? = null,
    val autoSpeakReply: Boolean = true,
    val lastSpokenMessageId: String? = null,
)

class ChefAiViewModel @JvmOverloads constructor(
    private val chefAiRepository: ChefAiRepository = ChefAiRepository(),
) : ViewModel() {

    private val _chatState = MutableStateFlow(ChefChatUiState())
    val chatState: StateFlow<ChefChatUiState> = _chatState.asStateFlow()

    private var chatJob: Job? = null

    fun clearGeneratedDraft() {
        _chatState.update { it.copy(generatedDraftRecipe = null) }
    }

    fun toggleAutoSpeak() {
        _chatState.update { it.copy(autoSpeakReply = !it.autoSpeakReply) }
    }

    fun markMessageSpoken(messageId: String) {
        _chatState.update { it.copy(lastSpokenMessageId = messageId) }
    }

    fun sendChatMessage(
        prompt: String,
        activeMode: RecipeMode,
        isVoiceInput: Boolean = false,
        focusRecipe: UserRecipe? = null,
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _chatState.value.isGenerating) return

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
            isVoiceInput = isVoiceInput,
        )
        val historySnapshot = _chatState.value.messages
        _chatState.update {
            it.copy(
                messages = it.messages + userMsg,
                streamingReply = "",
                isGenerating = true,
                errorMessage = null,
            )
        }

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            try {
                var latestText = ""
                chefAiRepository.streamChefChat(
                    history = historySnapshot,
                    userPrompt = trimmed,
                    activeMode = activeMode,
                    focusRecipe = focusRecipe,
                ).collect { accumulated ->
                    latestText = accumulated
                    _chatState.update { it.copy(streamingReply = accumulated) }
                }

                val assistantMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = latestText,
                )
                _chatState.update {
                    it.copy(
                        messages = it.messages + assistantMsg,
                        streamingReply = "",
                        isGenerating = false,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(CHEF_VM_TAG, "Chef chat timed out", e)
                _chatState.update {
                    it.copy(
                        streamingReply = "",
                        isGenerating = false,
                        errorMessage = "Le Chef IA a mis trop de temps à répondre. Réessayez.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(CHEF_VM_TAG, "Chef chat failed", e)
                _chatState.update {
                    it.copy(
                        streamingReply = "",
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Erreur Chef IA.",
                    )
                }
            }
        }
    }

    fun generateRecipeDraftWithAi(
        ideaPrompt: String,
        targetMode: RecipeMode,
    ) {
        val trimmed = ideaPrompt.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            _chatState.update { it.copy(isGeneratingRecipeDraft = true, errorMessage = null) }
            try {
                val draft = chefAiRepository.generateRecipeFromPrompt(trimmed, targetMode)
                _chatState.update {
                    it.copy(
                        isGeneratingRecipeDraft = false,
                        generatedDraftRecipe = draft,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(CHEF_VM_TAG, "Recipe generation timed out", e)
                _chatState.update {
                    it.copy(
                        isGeneratingRecipeDraft = false,
                        errorMessage = "Délai dépassé lors de la création de la recette.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(CHEF_VM_TAG, "Recipe generation failed", e)
                _chatState.update {
                    it.copy(
                        isGeneratingRecipeDraft = false,
                        errorMessage = e.localizedMessage ?: "Impossible de générer la recette.",
                    )
                }
            }
        }
    }
}
