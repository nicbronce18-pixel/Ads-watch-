package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppSettings
import com.example.data.CurrencyFormatter
import com.example.data.LedgerTransaction
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.AzureDeep
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.AzureVibrant
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CoralSoftBg
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InkNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrimaryWatchAdsButton
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusBadge
import com.example.ui.theme.MastercardGlassBalanceCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    profileState: UiState<UserProfile?>,
    settings: AppSettings,
    transactionsState: UiState<List<LedgerTransaction>>,
    unreadNotificationsCount: Int,
    todayDateKey: String,
    isAdmin: Boolean,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onWatchAdsClick: () -> Unit,
    onInviteFriendsClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onViewAllTransactionsClick: () -> Unit,
    onAdminDashboardClick: () -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    val watchedToday = if (profile?.dailyDateKey == todayDateKey) {
        profile.adsWatchedToday
    } else 0L
    val dailyLimit = settings.dailyAdLimit.coerceAtLeast(1L)
    val dailyProgress by animateFloatAsState(
        targetValue = (watchedToday.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "daily_progress"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header: Profile Icon (Top-Left), Greeting, Admin Badge (if admin), Notification Icon (Top-Right)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onProfileClick)
                        .padding(end = 10.dp)
                        .testTag("home_profile_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PureWhite)
                            .border(2.dp, AzurePrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.photoUrl,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profile",
                                tint = AzurePrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Welcome back,",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                        Text(
                            text = profile?.displayName?.ifBlank { "AzureMint Member" } ?: "Loading...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isAdmin) {
                        Surface(
                            onClick = onAdminDashboardClick,
                            color = Color(0xE8FFFFFF),
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0x99155EEF)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_admin_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Open Admin Dashboard",
                                    tint = AzurePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onNotificationsClick,
                        color = Color(0xE8FFFFFF),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, PureWhite),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_notifications_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge(containerColor = CoralDanger, contentColor = PureWhite) {
                                            Text(
                                                text = if (unreadNotificationsCount > 9) "9+" else "$unreadNotificationsCount",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = AzureDeep,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Large Mastercard-Inspired Glass Balance Card
        item {
            if (profileState is UiState.Loading) {
                GlassCard(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AzurePrimary)
                    }
                }
            } else {
                MastercardGlassBalanceCard(
                    availableCashRupees = profile?.cashBalanceRupees(settings.coinsPerRupee) ?: 0.0,
                    availableCoins = profile?.coinBalance ?: 0L,
                    totalEarnedCoins = profile?.totalEarnedCoins ?: 0L,
                    coinsPerRupee = settings.coinsPerRupee,
                    holderName = profile?.displayName?.ifBlank { "AZUREMINT MEMBER" } ?: "AZUREMINT MEMBER",
                    userIdShort = profile?.userId ?: "0000"
                )
            }
        }

        // Large Rounded WATCH ADS & EARN Button
        item {
            PrimaryWatchAdsButton(
                coinsPerAd = settings.coinsPerAd,
                enabled = settings.adsEnabled && !settings.maintenanceMode,
                onClick = onWatchAdsClick
            )
        }

        // Daily Earning Progress Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AzureIce),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = "Daily earning progress",
                                tint = AzurePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Daily Earning Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkNavy
                            )
                            Text(
                                text = "Today's eligible ads: $watchedToday of $dailyLimit",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                    }
                    Surface(
                        color = AzureIce,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "+${watchedToday * settings.coinsPerAd} pts",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AzurePrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { dailyProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = AzurePrimary,
                    trackColor = Color(0xFFDCEBFF),
                    strokeCap = StrokeCap.Round
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Today's Value: ${CurrencyFormatter.formatRupees((watchedToday * settings.coinsPerAd).toDouble() / settings.coinsPerRupee.coerceAtLeast(1L))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Text(
                        text = "Min Payout: ${CurrencyFormatter.formatRupees(settings.minWithdrawalRupees)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AzurePrimary,
                        modifier = Modifier.clickable(onClick = onWithdrawClick)
                    )
                }
            }
        }

        // Invite Friends Glass Banner Section
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_invite_friends_card"),
                onClick = onInviteFriendsClick
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(AzurePrimary, AzureVibrant)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Invite Friends",
                                tint = PureWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Invite Friends & Earn ${CurrencyFormatter.formatRupees(settings.referralRewardRupees())}",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkNavy
                            )
                            Text(
                                text = "For each verified friend who joins with your code",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Invite Friends",
                        tint = AzurePrimary
                    )
                }
                if (!profile?.referralCode.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AzureIce)
                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "YOUR REFERRAL CODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                            Text(
                                text = profile!!.referralCode,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = AzureDeep
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Referral Code", profile.referralCode))
                                onCopyMessage("Referral code ${profile.referralCode} copied!")
                            },
                            modifier = Modifier.testTag("home_copy_referral_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy referral code",
                                tint = AzurePrimary
                            )
                        }
                    }
                }
            }
        }

        // Recent Earning Transactions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Earning Transactions",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkNavy
                )
                TextButton(
                    onClick = onViewAllTransactionsClick,
                    modifier = Modifier.testTag("home_view_all_transactions_button")
                ) {
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge,
                        color = AzurePrimary
                    )
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = "No transactions yet",
                            tint = AzurePrimary.copy(alpha = 0.55f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No transactions yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkNavy
                        )
                        Text(
                            text = "Watch your first eligible rewarded ad to start earning coins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }
            }
        } else {
            items(transactions.take(5), key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                TransactionRowCard(transaction = tx)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun TransactionRowCard(
    transaction: LedgerTransaction,
    modifier: Modifier = Modifier
) {
    val isCredit = transaction.coinsDelta >= 0
    val txType = transaction.parsedType()
    val icon = when (txType) {
        TransactionType.AD_REWARD -> Icons.Rounded.PlayCircle
        TransactionType.REFERRAL_REWARD -> Icons.Rounded.CardGiftcard
        TransactionType.WITHDRAWAL -> Icons.Rounded.AccountBalanceWallet
        TransactionType.WITHDRAWAL_REFUND -> Icons.Rounded.MonetizationOn
        TransactionType.ADMIN_ADJUSTMENT -> Icons.Rounded.MonetizationOn
    }
    val iconBg = if (isCredit) EmeraldSoftBg else CoralSoftBg
    val iconTint = if (isCredit) EmeraldSuccess else CoralDanger
    val dateStr = rememberFormattedTimestamp(transaction.createdAt?.toDate())

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = transaction.title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = transaction.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                    StatusBadge(label = transaction.status)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                val sign = if (isCredit) "+" else ""
                Text(
                    text = "$sign${CurrencyFormatter.formatCoins(transaction.coinsDelta)} pts",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isCredit) EmeraldSuccess else CoralDanger
                )
                Text(
                    text = CurrencyFormatter.formatRupees(transaction.rupeeAmount),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = SlateMuted
                )
            }
        }
    }
}

fun rememberFormattedTimestamp(date: Date?): String {
    if (date == null) return "Just now"
    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    return fmt.format(date)
}
