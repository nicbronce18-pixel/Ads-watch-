package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.CurrencyFormatter
import com.example.data.ReferralRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.AzureDeep
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassDisclosureBanner
import com.example.ui.theme.InkNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusBadge

@Composable
fun InviteFriendsScreen(
    profile: UserProfile?,
    settings: AppSettings,
    referralsState: UiState<List<ReferralRecord>>,
    isBusy: Boolean,
    onApplyReferralCode: (String, () -> Unit) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var friendCodeInput by remember { mutableStateOf("") }

    val myCode = profile?.referralCode.orEmpty()
    val shareLink = "https://azuremint.app/invite?code=$myCode"
    val rewardRupees = settings.referralRewardRupees()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Invite Friends",
                style = MaterialTheme.typography.headlineMedium,
                color = InkNavy
            )
            Text(
                text = "Earn ${CurrencyFormatter.formatRupees(rewardRupees)} (${CurrencyFormatter.formatCoins(settings.referralRewardCoins)} coins) for each verified referral",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
        }

        // Visual Gift Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.5.dp, Color(0xCCFFFFFF), RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_referral_gift_1797041897261),
                    contentDescription = "Referral reward gift illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xD90A2E5C), Color(0x66155EEF), Color(0x11155EEF))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(20.dp)
                        .fillMaxWidth(0.75f)
                ) {
                    Surface(
                        color = Color(0x38FFFFFF),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "VERIFIED BONUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${CurrencyFormatter.formatRupees(rewardRupees)} / Friend",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                        color = PureWhite
                    )
                    Text(
                        text = "Invite real friends with your unique link. Anti-fraud verification keeps rewards fair.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xE6EFF6FF)
                    )
                }
            }
        }

        // Unique Referral Code & Share Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Your Unique Referral Code",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkNavy
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AzureIce)
                        .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = myCode.ifBlank { "GENERATING..." },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AzureDeep
                    )
                    Button(
                        onClick = {
                            if (myCode.isNotBlank()) {
                                copyToClipboard(context, "Referral Code", myCode)
                                onFeedback("Referral code $myCode copied!")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary),
                        modifier = Modifier.testTag("invite_copy_code_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = shareLink,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = SlateMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (myCode.isNotBlank()) {
                                copyToClipboard(context, "Referral Link", shareLink)
                                onFeedback("Referral link copied!")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("invite_copy_link_button")
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = "Copy link", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Link")
                    }

                    Button(
                        onClick = {
                            if (myCode.isNotBlank()) {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join me on AzureMint! Use my referral code $myCode or link: $shareLink"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share AzureMint Invite"))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("invite_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share invite", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Invite")
                    }
                }
            }
        }

        // Referral Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                    Text("VERIFIED FRIENDS", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${profile?.referralCount ?: 0L}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                        color = AzureDeep
                    )
                }
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                    Text("REFERRAL EARNED", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    val earnedRupees = (profile?.referralEarnedCoins ?: 0L).toDouble() / settings.coinsPerRupee.coerceAtLeast(1L)
                    Text(
                        text = CurrencyFormatter.formatRupees(earnedRupees),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                        color = EmeraldSuccess
                    )
                }
            }
        }

        // Apply Friend's Referral Code (One-Time, Anti-Fraud Protected)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Have a Friend's Referral Code?",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkNavy
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (!profile?.referredByCode.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(EmeraldSoftBg)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Referral linked",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Linked with referral code: ${profile?.referredByCode}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldSuccess
                        )
                    }
                } else {
                    Text(
                        text = "Enter a valid invite code once. Self-referrals and duplicate accounts are automatically blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { if (it.length <= 20) friendCodeInput = it.uppercase() },
                            label = { Text("Enter Code") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = glassOutlinedTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apply_referral_code_input")
                        )
                        Button(
                            onClick = {
                                onApplyReferralCode(friendCodeInput) { friendCodeInput = "" }
                            },
                            enabled = friendCodeInput.trim().length >= 4 && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("apply_referral_code_button")
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }

        // Invited Friends & Referral Reward History
        item {
            Text(
                text = "Invited Friends & Reward History",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavy
            )
        }

        if (referrals.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = "No invited friends yet",
                            tint = AzurePrimary.copy(alpha = 0.55f),
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No referrals yet", style = MaterialTheme.typography.titleSmall, color = InkNavy)
                        Text(
                            "Share your unique code above to invite friends and track verification status here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }
            }
        } else {
            items(referrals, key = { it.id.ifBlank { it.referredUserId } }) { ref ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(AzureIce),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Invited friend",
                                tint = AzurePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ref.referredUserName,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkNavy
                            )
                            Text(
                                text = rememberFormattedTimestamp(ref.createdAt?.toDate()),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.formatRupees(ref.rewardRupees),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldSuccess
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusBadge(label = ref.status)
                        }
                    }
                }
            }
        }

        item {
            GlassDisclosureBanner(
                text = "Referral bonuses (${CurrencyFormatter.formatRupees(rewardRupees)}) are credited once the invited account passes anti-fraud verification. Duplicate devices, self-referrals, or automated accounts are ineligible."
            )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
