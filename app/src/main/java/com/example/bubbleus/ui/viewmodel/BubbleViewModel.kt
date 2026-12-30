package com.example.bubbleus.ui.viewmodel

import com.example.bubbleus.data.model.Bubble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bubbleus.data.model.User
import com.example.bubbleus.data.repository.BubbleRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BubbleUiState(
    val bubbles: List<Bubble> = emptyList(),
    val currentBubbleId: String? = null,
    val isLoading: Boolean = true,
    val isActionInProgress: Boolean = false,
    val error: String? = null,
    val membersofBubble: List<User> = emptyList()
)


class BubbleViewModel(
    private val repository: BubbleRepository = BubbleRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BubbleUiState())
    val uiState = _uiState.asStateFlow()

    private var bubblesJob: Job? = null
    private var currentBubbleJob: Job? = null

    private var membersJob: Job? = null

    fun startObserving() {
        bubblesJob?.cancel()
        currentBubbleJob?.cancel()

        observeBubbles()
        observeCurrentBubble()
    }

    fun stopObserving() {
        bubblesJob?.cancel()
        currentBubbleJob?.cancel()

        bubblesJob = null
        currentBubbleJob = null
    }

    private fun observeBubbles() {

         bubblesJob = viewModelScope.launch {

            repository.observeBubbles()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message
                        )
                    }
                }
                .collect { bubbles ->

                    _uiState.update {
                        it.copy(
                            bubbles = bubbles,
                            isLoading = false
                        )
                    }
                }
        }
    }

    private fun observeCurrentBubble() {

        currentBubbleJob = viewModelScope.launch {

            repository.observeCurrentBubbleId()
                .catch { error ->
                    _uiState.update {
                        it.copy(error = error.message)
                    }
                }
                .collect { bubbleId ->

                    _uiState.update {
                        it.copy(currentBubbleId = bubbleId)
                    }
                }
        }
    }

    fun joinBubble(bubbleId: String) {

        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isActionInProgress = true,
                    error = null
                )
            }

            try {
                repository.joinBubble(bubbleId)

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(error = e.message)
                }

            } finally {

                _uiState.update {
                    it.copy(isActionInProgress = false)
                }
            }
        }
    }

    fun leaveBubble() {

        val bubbleId = _uiState.value.currentBubbleId
            ?: return

        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isActionInProgress = true,
                    error = null
                )
            }

            try {
                repository.leaveBubble(bubbleId)

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(error = e.message)
                }

            } finally {

                _uiState.update {
                    it.copy(isActionInProgress = false)
                }
            }
        }
    }

    fun observeMembers(bubbleId: String) {
        membersJob?.cancel()

        membersJob = viewModelScope.launch {

            repository.observeMembersofBubble(bubbleId)
                .catch { error ->
                    _uiState.update {
                        it.copy(error = error.message)
                    }
                }
                .collect { membersofBubble ->

                    _uiState.update {
                        it.copy(membersofBubble = membersofBubble)
                    }
                }
        }
    }

    fun stopObservingMembers() {
        membersJob?.cancel()
        membersJob = null

        _uiState.update { it.copy(membersofBubble = emptyList()) }
    }
}