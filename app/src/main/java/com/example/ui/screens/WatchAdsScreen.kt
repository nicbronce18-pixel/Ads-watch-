package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AccountStatus
import com.example.data.AppSettings
import com.example.data.CurrencyFormatter
import com.example.data.UserProfile
import com.example.ui.theme.AzureDeep
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.AzureVibrant
import com.example.ui.theme.CoinGoldBright
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassDisclosureBanner
import com.example.ui.theme.InkNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.viewmodel.AdRewardCelebration
import kotlinx.coroutines.delay

private data class RewardedAdCampaign(
    val unitId: String,
    val title: String,
    val sponsor: String,
    val category: String,
    val tagline: String
)

private val EligibleCampaigns = listOf(
    RewardedAdCampaign(
        unitId = "rewarded_fintech_01",
        title = "CloudVault Digital Banking",
        sponsor = "Authorized Rewarded Partner",
        category = "Fintech Spotlight",
        tagline = "Zero-fee digital savings accounts with instant UPI transfers."
    ),
    RewardedAdCampaign(
        unitId = "rewarded_learn_02",
        title = "SkillSpark Micro-Courses",
        sponsor = "Authorized Rewarded Partner",
        category = "Education",
        tagline = "Master coding, finance, and design in 10 minutes a day."
    ),
    RewardedAdCampaign(
        unitId = "rewarded_wellness_03",
        title = "AquaPulse Smart Hydration",
        sponsor = "Authorized Rewarded Partner",
        category = "Lifestyle",
        tagline = "Track daily hydration habits with personalized wellness goals."
    ),
    RewardedAdCampaign(
        unitId = "rewarded_cloud_04",
        title = "Nimbus Secure Drive",
        sponsor = "Authorized Rewarded Partner",
        category = "Productivity",
        tagline = "End-to-end encrypted cloud backup for photos and documents."
    )
)

@Composable
fun WatchAdsScreen(
    profile: UserProfile?,
    settings: AppSettings,
    todayDateKey: String,
    isBusy: Boolean,
    celebration: AdRewardCelebration?,
    onCompleteRewardedAd: (adUnitId: String, durationSeconds: Long) -> Unit,
    onDismissCelebration: () -> Unit,
    onAbortedMessage: (String) -> Unit
) {
    var activeCampaign by remember { mutableStateOf<RewardedAdCampaign?>(null) }

    val watchedToday = if (profile?.dailyDateKey == todayDateKey) profile.adsWatchedToday else 0L
    val remainingToday = (settings.dailyAdLimit - watchedToday).coerceAtLeast(0L)
    val canWatch = settings.adsEnabled &&
        !settings.maintenanceMode &&
        remainingToday > 0L &&
        (profile?.parsedStatus() == AccountStatus.ACTIVE) &&
        !isBusy
    val rupeePerAd = settings.coinsPerAd.toDouble() / settings.coinsPerRupee.coerceAtLeast(1L).toDouble()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Watch Ads & Earn",
                style = MaterialTheme.typography.headlineMedium,
                color = InkNavy
            )
            Text(
                text = "Earn ${settings.coinsPerAd} coins (${CurrencyFormatter.formatRupees(rupeePerAd)}) per completed eligible ad",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
        }

        // Coin Wallet & Total Earned Summary Glass Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TOTAL EARNED COINS",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Total earned coins",
                                tint = CoinGoldBright,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = CurrencyFormatter.formatCoins(profile?.totalEarnedCoins ?: 0L),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                                color = AzureDeep
                            )
                        }
                        Text(
                            text = "Equivalent: ${CurrencyFormatter.formatRupees(profile?.totalEarnedRupees(settings.coinsPerRupee) ?: 0.0)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            color = AzureIce,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "REMAINING TODAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                                Text(
                                    text = "$remainingToday / ${settings.dailyAdLimit}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = AzurePrimary
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AzureIce)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conversion Rate",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Text(
                        text = "${settings.coinsPerRupee} Coins = ₹1.00  •  +${settings.coinsPerAd} Coins / Ad",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AzureDeep
                    )
                }
            }
        }

        // Account / Availability Warning if blocked
        if (!canWatch && !isBusy) {
            item {
                val reason = when {
                    settings.maintenanceMode -> "Rewarded ads are paused during scheduled maintenance."
                    !settings.adsEnabled -> "Rewarded ads are currently disabled by the administrator."
                    profile?.parsedStatus() != AccountStatus.ACTIVE -> "Your account status (${profile?.accountStatus}) is restricted from ad rewards."
                    remainingToday <= 0L -> "You have completed all ${settings.dailyAdLimit} eligible ads for today. Come back tomorrow!"
                    else -> "Preparing rewarded ad session..."
                }
                GlassDisclosureBanner(text = reason)
            }
        }

        // Eligible Ad Slots
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available Rewarded Sessions",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkNavy
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Verified callback",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Anti-Duplicate Verified",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
            }
        }

        items(EligibleCampaigns, key = { it.unitId }) { campaign ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = AzureIce,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = campaign.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AzurePrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Ad duration",
                            tint = SlateMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${settings.adDurationSeconds}s",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            color = SlateMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = campaign.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkNavy
                )
                Text(
                    text = campaign.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Provider: ${settings.adProviderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                        Text(
                            text = "+${settings.coinsPerAd} Coins (${CurrencyFormatter.formatRupees(rupeePerAd)})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldSuccess
                        )
                    }
                    Button(
                        onClick = { activeCampaign = campaign },
                        enabled = canWatch,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AzurePrimary,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.testTag("watch_ad_slot_${campaign.unitId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Watch ad",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Watch Ad")
                    }
                }
            }
        }

        item {
            GlassDisclosureBanner(text = settings.adDisclosureText)
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // Full-screen Rewarded Ad Countdown Modal
    activeCampaign?.let { campaign ->
        RewardedAdPlayerDialog(
            campaign = campaign,
            providerName = settings.adProviderName,
            durationSeconds = settings.adDurationSeconds.toInt().coerceIn(5, 60),
            rewardCoins = settings.coinsPerAd,
            isSubmitting = isBusy,
            onCompleted = {
                val unitId = campaign.unitId
                val duration = settings.adDurationSeconds
                activeCampaign = null
                onCompleteRewardedAd(unitId, duration)
            },
            onCancelledEarly = {
                activeCampaign = null
                onAbortedMessage("Ad closed before completion. No coins were awarded.")
            }
        )
    }

    // Animated Coin Reward Celebration Dialog
    celebration?.let { reward ->
        CoinRewardCelebrationDialog(
            celebration = reward,
            onDismiss = onDismissCelebration
        )
    }
}

@Composable
private fun RewardedAdPlayerDialog(
    campaign: RewardedAdCampaign,
    providerName: String,
    durationSeconds: Int,
    rewardCoins: Long,
    isSubmitting: Boolean,
    onCompleted: () -> Unit,
    onCancelledEarly: () -> Unit
) {
    var secondsLeft by remember(campaign.unitId) { mutableIntStateOf(durationSeconds) }
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(campaign.unitId) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    val progress = ((durationSeconds - secondsLeft).toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "ad_timer_progress"
    )
    val isComplete = secondsLeft <= 0

    Dialog(
        onDismissRequest = {
            if (isComplete) onCompleted() else showExitConfirm = true
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(AzureDeep, Color(0xFF0E3A75), AzurePrimary)
                    )
                )
                .padding(22.dp)
        ) {
            // Top bar with Ad Label + Countdown / Close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0x33FFFFFF),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0x66FFFFFF))
                ) {
                    Text(
                        text = "SPONSORED REWARDED AD",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = {
                        if (isComplete) onCompleted() else showExitConfirm = true
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .testTag("ad_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close ad",
                        tint = PureWhite
                    )
                }
            }

            // Center Ad Showcase + Circular Countdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier.size(136.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = if (isComplete) Color(0xFF34D399) else CyanGlow,
                        trackColor = Color(0x33FFFFFF),
                        strokeWidth = 8.dp,
                        strokeCap = StrokeCap.Round
                    )
                    if (isComplete) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Ad completed",
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(64.dp)
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${secondsLeft}s",
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                                color = PureWhite
                            )
                            Text(
                                text = "remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xCCDBEAFE)
                            )
                        }
                    }
                }

                Surface(
                    color = Color(0x26FFFFFF),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.2.dp, Color(0x55FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = campaign.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanGlow
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = campaign.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = campaign.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xE6EFF6FF),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Verified Provider: $providerName",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xAADBEAFE)
                        )
                    }
                }
            }

            // Bottom Progress & Claim Action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (isComplete) Color(0xFF34D399) else PureWhite,
                    trackColor = Color(0x33FFFFFF),
                    strokeCap = StrokeCap.Round
                )

                Button(
                    onClick = onCompleted,
                    enabled = isComplete && !isSubmitting,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isComplete) PureWhite else Color(0x44FFFFFF),
                        contentColor = AzurePrimary,
                        disabledContainerColor = Color(0x33FFFFFF),
                        disabledContentColor = Color(0xBBFFFFFF)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("claim_ad_reward_button")
                ) {
                    if (isComplete) {
                        Icon(Icons.Rounded.Verified, contentDescription = "Claim reward")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Verify & Claim +$rewardCoins Coins",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    } else {
                        Text(
                            text = "Watch full ad to unlock +$rewardCoins Coins (${secondsLeft}s)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave Rewarded Ad?") },
            text = {
                Text("If you close this ad before the countdown finishes, your session will not be verified and 0 coins will be credited.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onCancelledEarly()
                    }
                ) {
                    Text("Close (0 Coins)", color = CoralDanger)
                }
            },
            dismissButton = {
                Button(onClick = { showExitConfirm = false }) {
                    Text("Keep Watching")
                }
            }
        )
    }
}

@Composable
private fun CoinRewardCelebrationDialog(
    celebration: AdRewardCelebration,
    onDismiss: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "coin_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coin_scale"
    )
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val popScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.7f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
        label = "pop_scale"
    )

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .scale(popScale),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFEF08A), CoinGoldBright)
                            )
                        )
                        .border(3.dp, PureWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "Coins credited",
                        tint = PureWhite,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AzurePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "REWARD VERIFIED",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = AzurePrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "+${celebration.coinsEarned} Coins",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AzureDeep
                )
                Text(
                    text = "Cash Value: ${CurrencyFormatter.formatRupees(celebration.rupeeValue)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldSuccess
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = EmeraldSoftBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Total Earned Coins: ${CurrencyFormatter.formatCoins(celebration.newTotalCoins)} pts",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                        color = EmeraldSuccess,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("celebration_continue_button")
                ) {
                    Text(
                        text = "Awesome, Continue",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
