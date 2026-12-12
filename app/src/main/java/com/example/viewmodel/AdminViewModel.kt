package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.Announcement
import com.example.data.AppSettings
import com.example.data.AzureMintRepository
import com.example.data.LedgerTransaction
import com.example.data.RecordStatus
import com.example.data.ReferralRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: AzureMintRepository,
    val adminUserId: String
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val usersState: StateFlow<UiState<List<UserProfile>>> = repository.observeAllUsers()
        .toUiStateFlow("Failed to load users")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> = repository.observeAllWithdrawals()
        .toUiStateFlow("Failed to load withdrawals")

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> = repository.observeAllReferrals()
        .toUiStateFlow("Failed to load referrals")

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> = repository.observeAllTransactions()
        .toUiStateFlow("Failed to load transactions")

    val announcementsState: StateFlow<UiState<List<Announcement>>> = repository.observeAllAnnouncements()
        .toUiStateFlow("Failed to load announcements")

    val settingsState: StateFlow<AppSettings> = repository.observeAppSettings()
        .catch { error ->
            val fsErr = extractFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(AppSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppSettings())

    fun clearFeedback() {
        _feedback.value = null
    }

    fun updateWithdrawalStatus(
        withdrawal: WithdrawalRequest,
        newStatus: RecordStatus,
        note: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminUpdateWithdrawalStatus(withdrawal, newStatus, note)
                .onSuccess {
                    _feedback.value = "Withdrawal marked as ${newStatus.name}."
                }
                .onFailure {
                    _feedback.value = it.localizedMessage ?: "Failed to update withdrawal."
                }
            _isBusy.value = false
        }
    }

    fun processReferral(referral: ReferralRecord, approve: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminProcessReferral(referral, approve, settingsState.value)
                .onSuccess {
                    _feedback.value = if (approve) {
                        "Referral verified and reward credited!"
                    } else {
                        "Referral rejected."
                    }
                }
                .onFailure {
                    _feedback.value = it.localizedMessage ?: "Failed to process referral."
                }
            _isBusy.value = false
        }
    }

    fun updateUserStatus(userId: String, status: AccountStatus, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminUpdateUserStatus(userId, status, reason)
                .onSuccess { _feedback.value = "Account updated to ${status.name}." }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to update user status." }
            _isBusy.value = false
        }
    }

    fun saveAppSettings(updated: AppSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveAppSettings(updated)
                .onSuccess { _feedback.value = "Global app & ad settings saved." }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to save settings." }
            _isBusy.value = false
        }
    }

    fun publishAnnouncement(title: String, message: String, highPriority: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminPublishAnnouncement(title, message, highPriority)
                .onSuccess {
                    _feedback.value = "Announcement published to all users."
                    onSuccess()
                }
                .onFailure { _feedback.value = it.localizedMessage ?: "Failed to publish announcement." }
            _isBusy.value = false
        }
    }

    fun toggleAnnouncement(id: String, active: Boolean) {
        viewModelScope.launch {
            repository.adminToggleAnnouncement(id, active)
                .onFailure { _feedback.value = it.localizedMessage ?: "Could not toggle announcement." }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = extractFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, fallbackError, root)
                emit(UiState.Error(root.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
