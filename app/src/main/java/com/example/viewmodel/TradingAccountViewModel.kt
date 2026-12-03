package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountRiskSettings
import com.example.data.Mt5AccountMetadata
import com.example.data.TradingFirestoreRepository
import com.example.data.UserProfileDoc
import com.example.data.VerificationRun
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface FirestoreUiState<out T> {
    data object Loading : FirestoreUiState<Nothing>
    data class Success<T>(val data: T) : FirestoreUiState<T>
    data class Error(val message: String) : FirestoreUiState<Nothing>
}

class TradingAccountViewModel(
    private val repository: TradingFirestoreRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _lastMutationError = MutableStateFlow<String?>(null)
    val lastMutationError: StateFlow<String?> = _lastMutationError.asStateFlow()

    val userProfileState: StateFlow<FirestoreUiState<UserProfileDoc?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfileDoc?, FirestoreUiState<UserProfileDoc?>> { FirestoreUiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing user profile", root)
                emit(FirestoreUiState.Error(root.message ?: "Failed to load trader profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirestoreUiState.Loading,
            )

    val mt5AccountsState: StateFlow<FirestoreUiState<List<Mt5AccountMetadata>>> =
        repository.observeMt5Accounts(currentUserId)
            .map<List<Mt5AccountMetadata>, FirestoreUiState<List<Mt5AccountMetadata>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing MT5 accounts", root)
                emit(FirestoreUiState.Error(root.message ?: "Failed to load MT5 accounts"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirestoreUiState.Loading,
            )

    val riskSettingsState: StateFlow<FirestoreUiState<List<AccountRiskSettings>>> =
        repository.observeRiskSettings(currentUserId)
            .map<List<AccountRiskSettings>, FirestoreUiState<List<AccountRiskSettings>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing risk settings", root)
                emit(FirestoreUiState.Error(root.message ?: "Failed to load risk settings"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirestoreUiState.Loading,
            )

    val testRunsState: StateFlow<FirestoreUiState<List<VerificationRun>>> =
        repository.observeTestRuns(currentUserId)
            .map<List<VerificationRun>, FirestoreUiState<List<VerificationRun>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing verification runs", root)
                emit(FirestoreUiState.Error(root.message ?: "Failed to load verification runs"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = FirestoreUiState.Loading,
            )

    fun ensureProfile(displayName: String?, email: String?) {
        viewModelScope.launch {
            repository.ensureUserProfile(displayName, email)
                .onFailure { _lastMutationError.value = it.localizedMessage }
        }
    }

    fun updatePreferences(
        activeProvider: String? = null,
        activeMt5AccountId: String? = null,
        mt5BackendUrl: String? = null,
    ) {
        viewModelScope.launch {
            repository.updateProfilePreferences(activeProvider, activeMt5AccountId, mt5BackendUrl)
                .onFailure { _lastMutationError.value = it.localizedMessage }
        }
    }

    fun saveRiskSettings(settings: AccountRiskSettings) {
        viewModelScope.launch {
            repository.upsertRiskSettings(settings)
                .onFailure { _lastMutationError.value = it.localizedMessage }
        }
    }

    fun recordVerificationRun(run: VerificationRun) {
        viewModelScope.launch {
            repository.recordVerificationRun(run)
                .onFailure { _lastMutationError.value = it.localizedMessage }
        }
    }

    fun deleteMt5Account(accountId: String) {
        viewModelScope.launch {
            repository.deleteMt5AccountMetadata(accountId)
                .onFailure { _lastMutationError.value = it.localizedMessage }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "TradingAccountVM"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
