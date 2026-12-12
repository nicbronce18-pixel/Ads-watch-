package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Announcement
import com.example.data.AppSettings
import com.example.data.AzureMintRepository
import com.example.data.LedgerTransaction
import com.example.data.PayoutMethod
import com.example.data.ReferralRecord
import com.example.data.UiState
import com.example.data.UserNotification
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

data class AdRewardCelebration(
    val coinsEarned: Long,
    val rupeeValue: Double,
    val newTotalCoins: Long
)

class MainViewModel(
    private val repository: AzureMintRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _celebration = MutableStateFlow<AdRewardCelebration?>(null)
    val celebration: StateFlow<AdRewardCelebration?> = _celebration.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .toUiStateFlow("Failed to load account")

    val appSettingsState: StateFlow<AppSettings> = repository.observeAppSettings()
        .catch { error ->
            val fsErr = extractFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Falling back to default app settings", fsErr ?: error)
            emit(AppSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppSettings())

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> = repository.observeUserTransactions(currentUserId)
        .toUiStateFlow("Failed to load transactions")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> = repository.observeUserWithdrawals(currentUserId)
        .toUiStateFlow("Failed to load withdrawals")

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> = repository.observeUserReferrals(currentUserId)
        .toUiStateFlow("Failed to load referrals")

    val notificationsState: StateFlow<UiState<List<UserNotification>>> = repository.observeUserNotifications(currentUserId)
        .toUiStateFlow("Failed to load notifications")

    val announcementsState: StateFlow<UiState<List<Announcement>>> = repository.observeActiveAnnouncements()
        .toUiStateFlow("Failed to load announcements")

    init {
        initializeSession()
    }

    private fun initializeSession() {
        val firebaseUser = Firebase.auth.currentUser ?: return
        if (firebaseUser.uid != currentUserId) return
        viewModelScope.launch {
            repository.ensureUserInitialized(firebaseUser)
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Account setup error"
                }
            _isAdmin.value = repository.checkIsAdmin(firebaseUser)
        }
    }

    fun todayDateKey(): String = repository.todayDateKey()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun updateProfile(displayName: String, phone: String?, bio: String?, defaultUpiId: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserProfile(displayName, phone, bio, defaultUpiId)
                .onSuccess { _feedbackMessage.value = "Profile updated successfully." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Could not update profile." }
            _isBusy.value = false
        }
    }

    fun completeRewardedAd(adUnitId: String, durationSeconds: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val settings = appSettingsState.value
            val currentProfile = (userProfileState.value as? UiState.Success)?.data
            repository.completeRewardedAd(settings, adUnitId, durationSeconds)
                .onSuccess { earnedCoins ->
                    val rupeeVal = earnedCoins.toDouble() / settings.coinsPerRupee.coerceAtLeast(1L).toDouble()
                    val estimatedNewTotal = (currentProfile?.totalEarnedCoins ?: 0L) + earnedCoins
                    _celebration.value = AdRewardCelebration(
                        coinsEarned = earnedCoins,
                        rupeeValue = rupeeVal,
                        newTotalCoins = estimatedNewTotal
                    )
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Unable to verify ad reward."
                }
            _isBusy.value = false
        }
    }

    fun submitWithdrawal(
        method: PayoutMethod,
        upiId: String?,
        accountHolderName: String?,
        accountNumber: String?,
        ifscCode: String?,
        bankName: String?,
        grossAmountRupees: Double,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val settings = appSettingsState.value
            repository.submitWithdrawal(
                settings = settings,
                method = method,
                upiId = upiId,
                accountHolderName = accountHolderName,
                accountNumber = accountNumber,
                ifscCode = ifscCode,
                bankName = bankName,
                grossAmountRupees = grossAmountRupees
            ).onSuccess {
                _feedbackMessage.value = "Withdrawal request submitted for verification!"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Withdrawal request failed."
            }
            _isBusy.value = false
        }
    }

    fun applyReferralCode(code: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val settings = appSettingsState.value
            repository.applyReferralCode(code, settings)
                .onSuccess { msg ->
                    _feedbackMessage.value = msg
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Could not apply referral code."
                }
            _isBusy.value = false
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val list = (notificationsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            repository.markAllNotificationsRead(list)
                .onSuccess { _feedbackMessage.value = "All notifications marked as read." }
        }
    }

    fun submitSupportTicket(subject: String, message: String, onSuccess: () -> Unit = {}) {
        val email = (userProfileState.value as? UiState.Success)?.data?.email
            ?: Firebase.auth.currentUser?.email
            ?: "member@azuremint.app"
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitSupportTicket(email, subject, message)
                .onSuccess {
                    _feedbackMessage.value = "Support request sent. Our team will respond shortly."
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Could not send support request."
                }
            _isBusy.value = false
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
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
