package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AccountStatus {
    ACTIVE,
    FLAGGED,
    SUSPENDED;

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class TransactionType {
    AD_REWARD,
    REFERRAL_REWARD,
    WITHDRAWAL,
    WITHDRAWAL_REFUND,
    ADMIN_ADJUSTMENT;

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: AD_REWARD
    }
}

enum class RecordStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): RecordStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ReferralStatus {
    PENDING,
    VERIFIED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): ReferralStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PayoutMethod {
    UPI,
    BANK;

    companion object {
        fun fromRaw(raw: String?): PayoutMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class NotificationCategory {
    EARNING,
    REFERRAL,
    WITHDRAWAL,
    ANNOUNCEMENT;

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val defaultUpiId: String? = null,
    val referralCode: String = "",
    val referredByCode: String? = null,
    val referredByUserId: String? = null,
    val coinBalance: Long = 0L,
    val totalEarnedCoins: Long = 0L,
    val totalWithdrawnCoins: Long = 0L,
    val adsWatchedToday: Long = 0L,
    val totalAdsWatched: Long = 0L,
    val dailyDateKey: String = "",
    val referralCount: Long = 0L,
    val referralEarnedCoins: Long = 0L,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val suspiciousReason: String? = null,
    @ServerTimestamp val lastAdWatchedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): AccountStatus = AccountStatus.fromRaw(accountStatus)

    fun cashBalanceRupees(coinsPerRupee: Long = 100L): Double =
        coinBalance.toDouble() / coinsPerRupee.coerceAtLeast(1L).toDouble()

    fun totalEarnedRupees(coinsPerRupee: Long = 100L): Double =
        totalEarnedCoins.toDouble() / coinsPerRupee.coerceAtLeast(1L).toDouble()
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "global",
    val adsEnabled: Boolean = true,
    val coinsPerAd: Long = 10L,
    val dailyAdLimit: Long = 20L,
    val adDurationSeconds: Long = 15L,
    val adProviderName: String = "Authorized Rewarded Ads Network",
    val adDisclosureText: String = "Rewards are subject to valid completed eligible advertisements, actual provider revenue, and applicable policies. Earnings are not guaranteed income.",
    val coinsPerRupee: Long = 100L,
    val referralRewardCoins: Long = 1000L,
    val minWithdrawalRupees: Double = 100.0,
    val withdrawalFeePercent: Double = 5.0,
    val maintenanceMode: Boolean = false,
    val supportEmail: String = "support@azuremint.app",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun referralRewardRupees(): Double =
        referralRewardCoins.toDouble() / coinsPerRupee.coerceAtLeast(1L).toDouble()

    fun minWithdrawalCoins(): Long =
        (minWithdrawalRupees * coinsPerRupee.coerceAtLeast(1L)).toLong()
}

@Keep
@IgnoreExtraProperties
data class ReferralCodeLookup(
    @DocumentId val id: String = "",
    val code: String = "",
    val ownerUserId: String = "",
    val ownerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerName: String = "",
    val adUnitId: String = "",
    val coinsAwarded: Long = 10L,
    val rupeeValue: Double = 0.10,
    val durationSeconds: Long = 15L,
    val verificationToken: String = "",
    val status: String = "VERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.AD_REWARD.name,
    val title: String = "",
    val description: String = "",
    val coinsDelta: Long = 0L,
    val rupeeAmount: Double = 0.0,
    val feeRupees: Double = 0.0,
    val netRupees: Double = 0.0,
    val status: String = RecordStatus.COMPLETED.name,
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): TransactionType = TransactionType.fromRaw(type)
    fun parsedStatus(): RecordStatus = RecordStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val method: String = PayoutMethod.UPI.name,
    val upiId: String? = null,
    val accountHolderName: String? = null,
    val accountNumber: String? = null,
    val ifscCode: String? = null,
    val bankName: String? = null,
    val coinsRedeemed: Long = 0L,
    val grossAmountRupees: Double = 0.0,
    val feePercent: Double = 5.0,
    val feeAmountRupees: Double = 0.0,
    val netPayableRupees: Double = 0.0,
    val status: String = RecordStatus.PENDING.name,
    val adminNote: String? = null,
    val transactionId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMethod(): PayoutMethod = PayoutMethod.fromRaw(method)
    fun parsedStatus(): RecordStatus = RecordStatus.fromRaw(status)

    fun maskedDestination(): String {
        return if (parsedMethod() == PayoutMethod.UPI) {
            upiId?.takeIf { it.isNotBlank() } ?: "UPI"
        } else {
            val acc = accountNumber.orEmpty()
            val last4 = if (acc.length >= 4) acc.takeLast(4) else acc
            "${bankName?.takeIf { it.isNotBlank() } ?: "Bank"} •••• $last4"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUserId: String = "",
    val referrerName: String = "",
    val referredUserId: String = "",
    val referredUserName: String = "",
    val referralCode: String = "",
    val rewardCoins: Long = 1000L,
    val rewardRupees: Double = 10.0,
    val status: String = ReferralStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedStatus(): ReferralStatus = ReferralStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.EARNING.name,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun parsedCategory(): NotificationCategory = NotificationCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = "NORMAL",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object CurrencyFormatter {
    fun formatRupees(amount: Double): String =
        String.format(Locale.US, "₹%.2f", amount)

    fun formatCoins(coins: Long): String =
        String.format(Locale.US, "%,d", coins)
}
