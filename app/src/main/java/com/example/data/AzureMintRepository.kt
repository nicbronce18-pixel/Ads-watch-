package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

class AzureMintRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun todayDateKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date())
    }

    private fun generateReferralCode(uid: String): String {
        val clean = uid.uppercase(Locale.US).filter { it.isLetterOrDigit() }
        val suffix = (clean + "AZM9X7Q2").take(6)
        return "AZM$suffix"
    }

    private fun safeId(prefix: String): String {
        val uuid = UUID.randomUUID().toString().replace("-", "").take(16)
        return "${prefix}_$uuid"
    }

    private fun roundCurrency(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0

    // --- Initialization & Admin Check ---

    suspend fun ensureUserInitialized(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        val userPath = "users/$uid"
        return try {
            require(uid == requireUserId()) { "Session mismatch" }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val referralCode = generateReferralCode(uid)
                val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.email?.substringBefore("@")?.take(40)
                    ?: "AzureMint Member"
                val email = firebaseUser.email?.takeIf { it.isNotBlank() }
                    ?: "$uid@users.azuremint.app"

                val userMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName.take(80),
                    "email" to email.take(160),
                    "photoUrl" to firebaseUser.photoUrl?.toString()?.take(500),
                    "referralCode" to referralCode,
                    "coinBalance" to 0L,
                    "totalEarnedCoins" to 0L,
                    "totalWithdrawnCoins" to 0L,
                    "adsWatchedToday" to 0L,
                    "totalAdsWatched" to 0L,
                    "dailyDateKey" to todayDateKey(),
                    "referralCount" to 0L,
                    "referralEarnedCoins" to 0L,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                val codeRef = db.collection("referral_codes").document(referralCode)
                val codeMap = mapOf(
                    "code" to referralCode,
                    "ownerUserId" to uid,
                    "ownerName" to displayName.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )

                val welcomeNotifId = safeId("notif")
                val welcomeNotifRef = userRef.collection("notifications").document(welcomeNotifId)
                val welcomeNotifMap = mapOf(
                    "title" to "Welcome to AzureMint!",
                    "message" to "Watch eligible rewarded ads to earn coins (100 coins = ₹1) or invite friends for ₹10 verified referral bonuses.",
                    "category" to NotificationCategory.ANNOUNCEMENT.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )

                val batch = db.batch()
                batch.set(userRef, userMap)
                batch.set(codeRef, codeMap)
                batch.set(welcomeNotifRef, welcomeNotifMap)
                batch.commit().await()
            }

            // If user is bootstrapped admin, ensure global settings doc exists
            if (firebaseUser.isBootstrappedAdmin()) {
                val settingsRef = db.collection("app_settings").document("global")
                val settingsSnap = settingsRef.get().await()
                if (!settingsSnap.exists()) {
                    val defaults = AppSettings()
                    val settingsMap = mapOf(
                        "adsEnabled" to defaults.adsEnabled,
                        "coinsPerAd" to defaults.coinsPerAd,
                        "dailyAdLimit" to defaults.dailyAdLimit,
                        "adDurationSeconds" to defaults.adDurationSeconds,
                        "adProviderName" to defaults.adProviderName,
                        "adDisclosureText" to defaults.adDisclosureText,
                        "coinsPerRupee" to defaults.coinsPerRupee,
                        "referralRewardCoins" to defaults.referralRewardCoins,
                        "minWithdrawalRupees" to defaults.minWithdrawalRupees,
                        "withdrawalFeePercent" to defaults.withdrawalFeePercent,
                        "maintenanceMode" to defaults.maintenanceMode,
                        "supportEmail" to defaults.supportEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    settingsRef.set(settingsMap).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(firebaseUser: FirebaseUser?): Boolean {
        if (firebaseUser == null) return false
        if (firebaseUser.isBootstrappedAdmin()) return true
        return try {
            val doc = db.collection("admins").document(firebaseUser.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${firebaseUser.uid}")
            false
        }
    }

    // --- Real-Time User Observers ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user profile observation blocked." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        val path = "app_settings/global"
        emitAll(
            db.collection("app_settings").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppSettings()
                    } else AppSettings()
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeUserTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user transaction query blocked." }
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user withdrawal query blocked." }
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeUserReferrals(userId: String): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user referral query blocked." }
        val path = "referrals"
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeUserNotifications(userId: String): Flow<List<UserNotification>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user notification query blocked." }
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeActiveAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- User Actions (Crash-Safe Result<T> Mutations) ---

    suspend fun updateUserProfile(
        displayName: String,
        phone: String?,
        bio: String?,
        defaultUpiId: String?
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = displayName.trim()
            require(trimmedName.length in 1..80) { "Display name must be between 1 and 80 characters." }
            val trimmedPhone = phone?.trim()?.take(24) ?: ""
            val trimmedBio = bio?.trim()?.take(200) ?: ""
            val trimmedUpi = defaultUpiId?.trim()?.take(100) ?: ""

            val updates = mapOf(
                "displayName" to trimmedName,
                "phone" to trimmedPhone,
                "bio" to trimmedBio,
                "defaultUpiId" to trimmedUpi,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeRewardedAd(
        settings: AppSettings,
        adUnitId: String,
        durationSeconds: Long
    ): Result<Long> {
        var path = "ad_completions"
        return try {
            val uid = requireUserId()
            require(settings.adsEnabled && !settings.maintenanceMode) {
                "Rewarded ads are currently paused by administrator."
            }
            val rewardCoins = settings.coinsPerAd.coerceIn(1L, 100L)
            val rupeeVal = roundCurrency(rewardCoins.toDouble() / settings.coinsPerRupee.coerceAtLeast(1L).toDouble())
            val sessionId = safeId("ad")
            val txId = safeId("txad")
            val notifId = safeId("notif")
            val token = "vrf_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            val today = todayDateKey()

            val userRef = db.collection("users").document(uid)
            val adRef = db.collection("ad_completions").document(sessionId)
            val txRef = db.collection("transactions").document(txId)
            val notifRef = userRef.collection("notifications").document(notifId)
            path = adRef.path

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("User profile not found.")
                }
                val status = AccountStatus.fromRaw(userSnap.getString("accountStatus"))
                if (status != AccountStatus.ACTIVE) {
                    throw IllegalStateException("Your account is currently ${status.name.lowercase()} and cannot earn rewards.")
                }
                val currentBalance = userSnap.getLong("coinBalance") ?: 0L
                val totalEarned = userSnap.getLong("totalEarnedCoins") ?: 0L
                val totalAds = userSnap.getLong("totalAdsWatched") ?: 0L
                val storedDateKey = userSnap.getString("dailyDateKey") ?: ""
                val watchedToday = if (storedDateKey == today) {
                    userSnap.getLong("adsWatchedToday") ?: 0L
                } else 0L

                if (watchedToday >= settings.dailyAdLimit) {
                    throw IllegalStateException("Daily rewarded ad limit (${settings.dailyAdLimit}) reached. Please return tomorrow.")
                }

                // Atomic update of user coin wallet + daily counter
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentBalance + rewardCoins),
                        "totalEarnedCoins" to (totalEarned + rewardCoins),
                        "adsWatchedToday" to (watchedToday + 1L),
                        "totalAdsWatched" to (totalAds + 1L),
                        "dailyDateKey" to today,
                        "lastAdWatchedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // Immutable ad completion anti-replay record
                tx.set(
                    adRef,
                    mapOf(
                        "userId" to uid,
                        "providerName" to settings.adProviderName.take(80),
                        "adUnitId" to adUnitId.take(120),
                        "coinsAwarded" to rewardCoins,
                        "rupeeValue" to rupeeVal,
                        "durationSeconds" to durationSeconds.coerceIn(5L, 120L),
                        "verificationToken" to token,
                        "status" to "VERIFIED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                // Auditable transaction entry
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.AD_REWARD.name,
                        "title" to "Rewarded Ad Completed",
                        "description" to "Verified ad session ($adUnitId) • +$rewardCoins coins",
                        "coinsDelta" to rewardCoins,
                        "rupeeAmount" to rupeeVal,
                        "feeRupees" to 0.0,
                        "netRupees" to rupeeVal,
                        "status" to RecordStatus.COMPLETED.name,
                        "referenceId" to sessionId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // Personal earning notification
                tx.set(
                    notifRef,
                    mapOf(
                        "title" to "+$rewardCoins Coins Earned!",
                        "message" to "Rewarded ad verified (${CurrencyFormatter.formatRupees(rupeeVal)}). Available balance: ${CurrencyFormatter.formatCoins(currentBalance + rewardCoins)} coins.",
                        "category" to NotificationCategory.EARNING.name,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(rewardCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawal(
        settings: AppSettings,
        method: PayoutMethod,
        upiId: String?,
        accountHolderName: String?,
        accountNumber: String?,
        ifscCode: String?,
        bankName: String?,
        grossAmountRupees: Double
    ): Result<WithdrawalRequest> {
        var path = "withdrawals"
        return try {
            val uid = requireUserId()
            require(!settings.maintenanceMode) { "Withdrawals are temporarily paused during maintenance." }
            require(grossAmountRupees >= settings.minWithdrawalRupees) {
                "Minimum withdrawal amount is ${CurrencyFormatter.formatRupees(settings.minWithdrawalRupees)}."
            }

            val coinsPerRupee = settings.coinsPerRupee.coerceAtLeast(1L)
            val coinsRequired = (grossAmountRupees * coinsPerRupee).roundToLong()
            val feePercent = settings.withdrawalFeePercent.coerceIn(0.0, 50.0)
            val feeAmount = roundCurrency(grossAmountRupees * (feePercent / 100.0))
            val netPayable = roundCurrency(grossAmountRupees - feeAmount)
            require(netPayable > 0.0) { "Final payable amount must be positive." }

            val cleanUpi = upiId?.trim()
            val cleanHolder = accountHolderName?.trim()
            val cleanAccount = accountNumber?.trim()
            val cleanIfsc = ifscCode?.trim()?.uppercase(Locale.US)
            val cleanBank = bankName?.trim()

            if (method == PayoutMethod.UPI) {
                require(!cleanUpi.isNullOrBlank() && Regex("^[a-zA-Z0-9._\\-]{2,64}@[a-zA-Z0-9]{2,32}$").matches(cleanUpi)) {
                    "Please enter a valid UPI ID (e.g., name@okaxis)."
                }
            } else {
                require(!cleanHolder.isNullOrBlank() && cleanHolder.length >= 2) {
                    "Please enter account holder name."
                }
                require(!cleanAccount.isNullOrBlank() && cleanAccount.length in 9..18 && cleanAccount.all { it.isDigit() }) {
                    "Bank account number must be 9 to 18 digits."
                }
                require(!cleanIfsc.isNullOrBlank() && Regex("^[A-Z]{4}0[A-Z0-9]{6}$").matches(cleanIfsc)) {
                    "Please enter a valid 11-character IFSC code (e.g., HDFC0001234)."
                }
            }

            val wdId = safeId("wd")
            val txId = safeId("txwd")
            val notifId = safeId("notif")
            val userRef = db.collection("users").document(uid)
            val wdRef = db.collection("withdrawals").document(wdId)
            val txRef = db.collection("transactions").document(txId)
            val notifRef = userRef.collection("notifications").document(notifId)
            path = wdRef.path

            val created = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("Account not found.")
                val status = AccountStatus.fromRaw(userSnap.getString("accountStatus"))
                if (status != AccountStatus.ACTIVE) {
                    throw IllegalStateException("Account status is ${status.name}. Withdrawals require an active account.")
                }
                val currentBalance = userSnap.getLong("coinBalance") ?: 0L
                val totalWithdrawn = userSnap.getLong("totalWithdrawnCoins") ?: 0L
                if (currentBalance < coinsRequired) {
                    throw IllegalStateException(
                        "Insufficient balance. Need ${CurrencyFormatter.formatCoins(coinsRequired)} coins."
                    )
                }

                val userName = userSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Member"
                val userEmail = userSnap.getString("email")?.takeIf { it.isNotBlank() } ?: ""

                // Escrow hold on user wallet
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentBalance - coinsRequired),
                        "totalWithdrawnCoins" to (totalWithdrawn + coinsRequired),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val wdMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "userName" to userName.take(80),
                    "userEmail" to userEmail.take(160),
                    "method" to method.name,
                    "upiId" to if (method == PayoutMethod.UPI) cleanUpi?.take(100) else null,
                    "accountHolderName" to if (method == PayoutMethod.BANK) cleanHolder?.take(100) else null,
                    "accountNumber" to if (method == PayoutMethod.BANK) cleanAccount?.take(32) else null,
                    "ifscCode" to if (method == PayoutMethod.BANK) cleanIfsc?.take(20) else null,
                    "bankName" to if (method == PayoutMethod.BANK) cleanBank?.take(100) else null,
                    "coinsRedeemed" to coinsRequired,
                    "grossAmountRupees" to grossAmountRupees,
                    "feePercent" to feePercent,
                    "feeAmountRupees" to feeAmount,
                    "netPayableRupees" to netPayable,
                    "status" to RecordStatus.PENDING.name,
                    "transactionId" to txId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                tx.set(wdRef, wdMap)

                val destSummary = if (method == PayoutMethod.UPI) {
                    "UPI ($cleanUpi)"
                } else {
                    "Bank ••••${cleanAccount?.takeLast(4).orEmpty()}"
                }

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.WITHDRAWAL.name,
                        "title" to "Withdrawal Request ($destSummary)",
                        "description" to "Gross ${CurrencyFormatter.formatRupees(grossAmountRupees)} • Fee ${CurrencyFormatter.formatRupees(feeAmount)} • Payable ${CurrencyFormatter.formatRupees(netPayable)}",
                        "coinsDelta" to -coinsRequired,
                        "rupeeAmount" to grossAmountRupees,
                        "feeRupees" to feeAmount,
                        "netRupees" to netPayable,
                        "status" to RecordStatus.PENDING.name,
                        "referenceId" to wdId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    notifRef,
                    mapOf(
                        "title" to "Withdrawal Request Submitted",
                        "message" to "Your ${CurrencyFormatter.formatRupees(netPayable)} net payout via $destSummary is pending verification.",
                        "category" to NotificationCategory.WITHDRAWAL.name,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                WithdrawalRequest(
                    id = wdId,
                    userId = uid,
                    userName = userName,
                    userEmail = userEmail,
                    method = method.name,
                    upiId = if (method == PayoutMethod.UPI) cleanUpi else null,
                    accountHolderName = if (method == PayoutMethod.BANK) cleanHolder else null,
                    accountNumber = if (method == PayoutMethod.BANK) cleanAccount else null,
                    ifscCode = if (method == PayoutMethod.BANK) cleanIfsc else null,
                    bankName = if (method == PayoutMethod.BANK) cleanBank else null,
                    coinsRedeemed = coinsRequired,
                    grossAmountRupees = grossAmountRupees,
                    feePercent = feePercent,
                    feeAmountRupees = feeAmount,
                    netPayableRupees = netPayable,
                    status = RecordStatus.PENDING.name,
                    transactionId = txId
                )
            }.await()

            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(rawCode: String, settings: AppSettings): Result<String> {
        var path = "referrals"
        return try {
            val uid = requireUserId()
            val code = rawCode.trim().uppercase(Locale.US)
            require(code.length in 4..20 && code.all { it.isLetterOrDigit() }) {
                "Please enter a valid alphanumeric referral code."
            }

            // Lookup referral code (PII-free)
            val codeSnap = db.collection("referral_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code '$code' was not found."))
            }
            val referrerUid = codeSnap.getString("ownerUserId") ?: ""
            val referrerName = codeSnap.getString("ownerName") ?: "Friend"
            if (referrerUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot apply your own referral code."))
            }

            val userRef = db.collection("users").document(uid)
            val referralRef = db.collection("referrals").document(uid)
            val notifRef = userRef.collection("notifications").document(safeId("notif"))
            path = referralRef.path

            val rewardCoins = settings.referralRewardCoins.coerceIn(0L, 50000L)
            val rewardRupees = roundCurrency(rewardCoins.toDouble() / settings.coinsPerRupee.coerceAtLeast(1L).toDouble())

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("User profile not found.")
                val existingRefCode = userSnap.getString("referredByCode")
                if (!existingRefCode.isNullOrBlank()) {
                    throw IllegalStateException("You have already applied a referral code ($existingRefCode).")
                }
                val existingReferralDoc = tx.get(referralRef)
                if (existingReferralDoc.exists()) {
                    throw IllegalStateException("Duplicate referral detected. Only one referral per account is allowed.")
                }

                val myName = userSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Member"

                tx.update(
                    userRef,
                    mapOf(
                        "referredByCode" to code,
                        "referredByUserId" to referrerUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    referralRef,
                    mapOf(
                        "referrerUserId" to referrerUid,
                        "referrerName" to referrerName.take(80),
                        "referredUserId" to uid,
                        "referredUserName" to myName.take(80),
                        "referralCode" to code,
                        "rewardCoins" to rewardCoins,
                        "rewardRupees" to rewardRupees,
                        "status" to ReferralStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    notifRef,
                    mapOf(
                        "title" to "Referral Code Applied",
                        "message" to "Linked to $referrerName's invite ($code). Once verified, the referrer earns ${CurrencyFormatter.formatRupees(rewardRupees)}.",
                        "category" to NotificationCategory.REFERRAL.name,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success("Referral code applied! Pending verification for $referrerName.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            require(notificationId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("notifications").document(notificationId)
            path = ref.path
            ref.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<UserNotification>): Result<Unit> {
        var path = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notifications"
            val unread = notifications.filter { !it.read && it.id.isNotBlank() }
            if (unread.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unread.take(100).forEach { notif ->
                val ref = db.collection("users").document(uid).collection("notifications").document(notif.id)
                batch.update(ref, mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(email: String, subject: String, message: String): Result<Unit> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            val cleanSub = subject.trim()
            val cleanMsg = message.trim()
            require(cleanSub.length in 2..120) { "Subject must be 2 to 120 characters." }
            require(cleanMsg.length in 5..1000) { "Message must be at least 5 characters." }
            val ticketId = safeId("tkt")
            val ref = db.collection("support_tickets").document(ticketId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to email.take(160),
                    "subject" to cleanSub,
                    "message" to cleanMsg,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Observers & Operations ---

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, "users", uid)
                    throw error
                }
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, "withdrawals", uid)
                    throw error
                }
        )
    }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referrals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, "referrals", uid)
                    throw error
                }
        )
    }

    fun observeAllTransactions(): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, "transactions", uid)
                    throw error
                }
        )
    }

    fun observeAllAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, "announcements", uid)
                    throw error
                }
        )
    }

    suspend fun adminUpdateWithdrawalStatus(
        withdrawal: WithdrawalRequest,
        newStatus: RecordStatus,
        adminNote: String
    ): Result<Unit> {
        val wdPath = "withdrawals/${withdrawal.id}"
        return try {
            requireUserId()
            require(withdrawal.id.isNotBlank())
            val wdRef = db.collection("withdrawals").document(withdrawal.id)
            val userRef = db.collection("users").document(withdrawal.userId)
            val origTxRef = db.collection("transactions").document(withdrawal.transactionId)
            val refundTxRef = db.collection("transactions").document(safeId("txref"))
            val notifRef = userRef.collection("notifications").document(safeId("notif"))
            val cleanNote = adminNote.trim().take(300)

            db.runTransaction { tx ->
                val wdSnap = tx.get(wdRef)
                if (!wdSnap.exists()) throw IllegalStateException("Withdrawal not found.")
                val currentStatus = RecordStatus.fromRaw(wdSnap.getString("status"))
                if (currentStatus == RecordStatus.COMPLETED || currentStatus == RecordStatus.REJECTED) {
                    throw IllegalStateException("Withdrawal is already finalized (${currentStatus.name}).")
                }

                val userSnap = tx.get(userRef)

                tx.update(
                    wdRef,
                    mapOf(
                        "status" to newStatus.name,
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    origTxRef,
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (newStatus == RecordStatus.REJECTED && userSnap.exists()) {
                    val curBalance = userSnap.getLong("coinBalance") ?: 0L
                    val curWithdrawn = userSnap.getLong("totalWithdrawnCoins") ?: 0L
                    val refundCoins = withdrawal.coinsRedeemed
                    tx.update(
                        userRef,
                        mapOf(
                            "coinBalance" to (curBalance + refundCoins),
                            "totalWithdrawnCoins" to (curWithdrawn - refundCoins).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        refundTxRef,
                        mapOf(
                            "userId" to withdrawal.userId,
                            "type" to TransactionType.WITHDRAWAL_REFUND.name,
                            "title" to "Withdrawal Refunded",
                            "description" to if (cleanNote.isNotBlank()) "Refunded: $cleanNote" else "Withdrawal rejected; coins returned to wallet",
                            "coinsDelta" to refundCoins,
                            "rupeeAmount" to withdrawal.grossAmountRupees,
                            "feeRupees" to 0.0,
                            "netRupees" to withdrawal.grossAmountRupees,
                            "status" to RecordStatus.COMPLETED.name,
                            "referenceId" to withdrawal.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val notifTitle = when (newStatus) {
                    RecordStatus.PROCESSING -> "Withdrawal Processing"
                    RecordStatus.COMPLETED -> "Withdrawal Completed!"
                    RecordStatus.REJECTED -> "Withdrawal Rejected & Refunded"
                    RecordStatus.PENDING -> "Withdrawal Updated"
                }
                val notifMsg = when (newStatus) {
                    RecordStatus.COMPLETED -> "Your payout of ${CurrencyFormatter.formatRupees(withdrawal.netPayableRupees)} has been completed. ${cleanNote}"
                    RecordStatus.REJECTED -> "Your request was rejected and ${CurrencyFormatter.formatCoins(withdrawal.coinsRedeemed)} coins were refunded. ${cleanNote}"
                    else -> "Status updated to ${newStatus.name}. ${cleanNote}"
                }.trim().take(400)

                tx.set(
                    notifRef,
                    mapOf(
                        "title" to notifTitle,
                        "message" to notifMsg,
                        "category" to NotificationCategory.WITHDRAWAL.name,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, wdPath)
            Result.failure(e)
        }
    }

    suspend fun adminProcessReferral(
        referral: ReferralRecord,
        approve: Boolean,
        settings: AppSettings
    ): Result<Unit> {
        val refPath = "referrals/${referral.id}"
        return try {
            requireUserId()
            require(referral.id.isNotBlank())
            val referralRef = db.collection("referrals").document(referral.id)
            val referrerUserRef = db.collection("users").document(referral.referrerUserId)
            val txRef = db.collection("transactions").document(safeId("txrfr"))
            val notifRef = referrerUserRef.collection("notifications").document(safeId("notif"))

            val rewardCoins = settings.referralRewardCoins.coerceIn(0L, 50000L)
            val rewardRupees = roundCurrency(rewardCoins.toDouble() / settings.coinsPerRupee.coerceAtLeast(1L).toDouble())

            db.runTransaction { tx ->
                val refSnap = tx.get(referralRef)
                if (!refSnap.exists()) throw IllegalStateException("Referral record not found.")
                val currentStatus = ReferralStatus.fromRaw(refSnap.getString("status"))
                if (currentStatus != ReferralStatus.PENDING) {
                    throw IllegalStateException("Referral is already ${currentStatus.name}.")
                }

                if (approve) {
                    val userSnap = tx.get(referrerUserRef)
                    if (!userSnap.exists()) throw IllegalStateException("Referrer account not found.")
                    val curBalance = userSnap.getLong("coinBalance") ?: 0L
                    val curEarned = userSnap.getLong("totalEarnedCoins") ?: 0L
                    val curCount = userSnap.getLong("referralCount") ?: 0L
                    val curRefCoins = userSnap.getLong("referralEarnedCoins") ?: 0L

                    tx.update(
                        referralRef,
                        mapOf(
                            "status" to ReferralStatus.VERIFIED.name,
                            "rewardCoins" to rewardCoins,
                            "rewardRupees" to rewardRupees,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        referrerUserRef,
                        mapOf(
                            "coinBalance" to (curBalance + rewardCoins),
                            "totalEarnedCoins" to (curEarned + rewardCoins),
                            "referralCount" to (curCount + 1L),
                            "referralEarnedCoins" to (curRefCoins + rewardCoins),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to referral.referrerUserId,
                            "type" to TransactionType.REFERRAL_REWARD.name,
                            "title" to "Verified Referral Bonus",
                            "description" to "Friend ${referral.referredUserName} verified • +${CurrencyFormatter.formatCoins(rewardCoins)} coins",
                            "coinsDelta" to rewardCoins,
                            "rupeeAmount" to rewardRupees,
                            "feeRupees" to 0.0,
                            "netRupees" to rewardRupees,
                            "status" to RecordStatus.COMPLETED.name,
                            "referenceId" to referral.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        notifRef,
                        mapOf(
                            "title" to "Referral Reward Credited!",
                            "message" to "${referral.referredUserName} was verified! You earned ${CurrencyFormatter.formatRupees(rewardRupees)} (${CurrencyFormatter.formatCoins(rewardCoins)} coins).",
                            "category" to NotificationCategory.REFERRAL.name,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        referralRef,
                        mapOf(
                            "status" to ReferralStatus.REJECTED.name,
                            "rewardCoins" to 0L,
                            "rewardRupees" to 0.0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        notifRef,
                        mapOf(
                            "title" to "Referral Not Eligible",
                            "message" to "Referral for ${referral.referredUserName} did not pass eligibility verification.",
                            "category" to NotificationCategory.REFERRAL.name,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, refPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserStatus(
        targetUserId: String,
        status: AccountStatus,
        reason: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank())
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "accountStatus" to status.name,
                    "suspiciousReason" to reason.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveAppSettings(settings: AppSettings): Result<Unit> {
        val path = "app_settings/global"
        return try {
            requireUserId()
            val payload = mapOf(
                "adsEnabled" to settings.adsEnabled,
                "coinsPerAd" to settings.coinsPerAd.coerceIn(1L, 100L),
                "dailyAdLimit" to settings.dailyAdLimit.coerceIn(1L, 200L),
                "adDurationSeconds" to settings.adDurationSeconds.coerceIn(5L, 120L),
                "adProviderName" to settings.adProviderName.trim().ifBlank { "Authorized Rewarded Ads Network" }.take(80),
                "adDisclosureText" to settings.adDisclosureText.trim().ifBlank { AppSettings().adDisclosureText }.take(500),
                "coinsPerRupee" to settings.coinsPerRupee.coerceIn(1L, 10000L),
                "referralRewardCoins" to settings.referralRewardCoins.coerceIn(0L, 50000L),
                "minWithdrawalRupees" to settings.minWithdrawalRupees.coerceIn(10.0, 100000.0),
                "withdrawalFeePercent" to settings.withdrawalFeePercent.coerceIn(0.0, 50.0),
                "maintenanceMode" to settings.maintenanceMode,
                "supportEmail" to settings.supportEmail.trim().ifBlank { "support@azuremint.app" }.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_settings").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(
        title: String,
        message: String,
        highPriority: Boolean
    ): Result<Unit> {
        var path = "announcements"
        return try {
            val adminUid = requireUserId()
            val cleanTitle = title.trim()
            val cleanMessage = message.trim()
            require(cleanTitle.length in 1..100) { "Title is required (max 100 chars)." }
            require(cleanMessage.length in 1..600) { "Message is required (max 600 chars)." }
            val annId = safeId("ann")
            val ref = db.collection("announcements").document(annId)
            path = ref.path
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "priority" to if (highPriority) "HIGH" else "NORMAL",
                    "active" to true,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleAnnouncement(announcementId: String, active: Boolean): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
