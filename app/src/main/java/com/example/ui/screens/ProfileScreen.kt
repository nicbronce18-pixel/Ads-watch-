package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppSettings
import com.example.data.CurrencyFormatter
import com.example.data.UserProfile
import com.example.ui.theme.AzureDeep
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.AzureVibrant
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CoralSoftBg
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InkNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutlineMist
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusBadge

private enum class PolicyModalType {
    PRIVACY, TERMS, HELP
}

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    settings: AppSettings,
    isAdmin: Boolean,
    isBusy: Boolean,
    onUpdateProfile: (displayName: String, phone: String?, bio: String?, defaultUpiId: String?) -> Unit,
    onSubmitSupportTicket: (subject: String, message: String, onDone: () -> Unit) -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onLogout: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var activePolicyModal by remember { mutableStateOf<PolicyModalType?>(null) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Profile & Account",
                style = MaterialTheme.typography.headlineMedium,
                color = InkNavy
            )
        }

        // Main Profile Identity Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(AzureIce)
                            .border(2.5.dp, AzurePrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.photoUrl,
                                contentDescription = "User profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Default profile avatar",
                                tint = AzurePrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName?.ifBlank { "AzureMint Member" } ?: "Loading...",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkNavy
                        )
                        Text(
                            text = profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusBadge(label = profile?.accountStatus ?: "ACTIVE")
                            if (isAdmin) {
                                StatusBadge(label = "ADMIN")
                            }
                        }
                    }

                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AzureIce)
                            .testTag("profile_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit profile details",
                            tint = AzurePrimary
                        )
                    }
                }

                if (!profile?.bio.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = profile!!.bio!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = OutlineMist)
                Spacer(modifier = Modifier.height(12.dp))

                // User ID + Copy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("USER ID", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(
                            text = profile?.userId ?: "—",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = AzureDeep
                        )
                    }
                    IconButton(
                        onClick = {
                            val uid = profile?.userId.orEmpty()
                            if (uid.isNotBlank()) {
                                copyToClipboard(context, "User ID", uid)
                                onFeedback("User ID copied!")
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy User ID", tint = AzurePrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Account Information Grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AzureIce)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("TOTAL EARNED", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(
                            text = "${CurrencyFormatter.formatCoins(profile?.totalEarnedCoins ?: 0L)} pts",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AzureDeep
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ADS WATCHED", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(
                            text = "${profile?.totalAdsWatched ?: 0L}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AzureDeep
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("SAVED UPI", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(
                            text = profile?.defaultUpiId?.ifBlank { "Not set" } ?: "Not set",
                            style = MaterialTheme.typography.bodySmall,
                            color = AzurePrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_edit_name_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Details")
                    }
                    OutlinedButton(
                        onClick = onOpenTransactions,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_transactions_button")
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ledger")
                    }
                }
            }
        }

        // Secure Admin Dashboard Entry (only visible for verified Admins)
        if (isAdmin) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.horizontalGradient(listOf(AzureDeep, AzurePrimary, AzureVibrant)))
                        .border(1.2.dp, Color(0x99FFFFFF), RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenAdminDashboard)
                        .padding(18.dp)
                        .testTag("profile_admin_dashboard_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x33FFFFFF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin Dashboard",
                                    tint = PureWhite,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Admin Dashboard",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                                Text(
                                    text = "Manage users, ads, withdrawals, referrals & fraud checks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xE6EFF6FF)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Admin Dashboard",
                            tint = PureWhite
                        )
                    }
                }
            }
        }

        // Account, Legal & Support Options BELOW Main Profile Information
        item {
            Text(
                text = "Policies, Support & Account",
                style = MaterialTheme.typography.titleMedium,
                color = InkNavy
            )
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                ProfileOptionRow(
                    icon = Icons.Rounded.Policy,
                    title = "Privacy Policy",
                    subtitle = "How we safeguard your identity & payout data",
                    onClick = { activePolicyModal = PolicyModalType.PRIVACY },
                    testTag = "profile_privacy_policy"
                )
                HorizontalDivider(color = OutlineMist, modifier = Modifier.padding(horizontal = 16.dp))
                ProfileOptionRow(
                    icon = Icons.Rounded.Description,
                    title = "Terms and Conditions",
                    subtitle = "Rewarded ad rules, coin conversion & fee disclosures",
                    onClick = { activePolicyModal = PolicyModalType.TERMS },
                    testTag = "profile_terms_conditions"
                )
                HorizontalDivider(color = OutlineMist, modifier = Modifier.padding(horizontal = 16.dp))
                ProfileOptionRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = "Help and Support",
                    subtitle = "FAQs on coin conversion, referrals & payouts",
                    onClick = { activePolicyModal = PolicyModalType.HELP },
                    testTag = "profile_help_support"
                )
                HorizontalDivider(color = OutlineMist, modifier = Modifier.padding(horizontal = 16.dp))
                ProfileOptionRow(
                    icon = Icons.Rounded.SupportAgent,
                    title = "Contact Us",
                    subtitle = settings.supportEmail,
                    onClick = { showContactDialog = true },
                    testTag = "profile_contact_us"
                )
                HorizontalDivider(color = OutlineMist, modifier = Modifier.padding(horizontal = 16.dp))
                ProfileOptionRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = "Logout",
                    subtitle = "Sign out securely from this device",
                    tint = CoralDanger,
                    iconBg = CoralSoftBg,
                    onClick = { showLogoutConfirm = true },
                    testTag = "profile_logout_button"
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // Edit Profile Modal
    if (showEditDialog) {
        var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
        var phoneInput by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
        var bioInput by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
        var upiInput by remember(profile?.defaultUpiId) { mutableStateOf(profile?.defaultUpiId.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 80) nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { if (it.length <= 24) phoneInput = it },
                        label = { Text("Phone Number (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = { if (it.length <= 100) upiInput = it },
                        label = { Text("Default UPI ID (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { if (it.length <= 200) bioInput = it },
                        label = { Text("Short Bio (Optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        onUpdateProfile(nameInput, phoneInput, bioInput, upiInput)
                    },
                    enabled = nameInput.trim().isNotEmpty() && !isBusy,
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Policy & Help Modals
    activePolicyModal?.let { modal ->
        val (title, body) = when (modal) {
            PolicyModalType.PRIVACY -> "Privacy Policy" to """
                AzureMint protects your account data and payment credentials using Google Sign-In and strict zero-trust Cloud Firestore security rules.

                1. Data We Collect: Google profile name, email address, unique account ID, coin ledger, referral records, and payout details you submit for withdrawals.
                2. Strict Isolation: Personal profile details and withdrawal credentials (UPI ID / Bank Account) are accessible exclusively by you and authorized payout administrators.
                3. No Selling of PII: We never sell your personal contact or banking information to third parties.
                4. Auditable Security: Every rewarded ad completion and payout transaction is logged immutably to prevent duplicate credits and fraud.
            """.trimIndent()

            PolicyModalType.TERMS -> "Terms and Conditions" to """
                By using AzureMint, you agree to the following transparent business rules:

                1. No Guaranteed Income: AzureMint is a loyalty and rewarded engagement application. We do not promise guaranteed earnings or full-time income.
                2. Eligible Rewarded Ads: Coins (${settings.coinsPerAd} coins per completed ad) are credited strictly after a valid, uninterrupted, completed eligible advertisement from authorized providers that permit rewarded implementations.
                3. Conversion & Revenue Dependency: Current conversion is ${settings.coinsPerRupee} coins = ₹1. Rewards remain subject to actual advertising provider revenue and applicable platform policies.
                4. Withdrawals & Fees: Minimum withdrawal is ${CurrencyFormatter.formatRupees(settings.minWithdrawalRupees)}. A ${settings.withdrawalFeePercent.toInt()}% processing fee applies and is displayed clearly before confirmation. Rejected withdrawals are refunded to your coin wallet.
                5. Anti-Fraud Policy: Self-referrals, automated scripts, emulators, or duplicate accounts result in account flagging or suspension.
            """.trimIndent()

            PolicyModalType.HELP -> "Help and Support" to """
                Frequently Asked Questions:

                • How do coins convert to rupees?
                  ${settings.coinsPerRupee} coins equal ₹1.00. Each completed eligible rewarded ad awards ${settings.coinsPerAd} coins (₹${String.format("%.2f", settings.coinsPerAd.toDouble() / settings.coinsPerRupee)}).

                • What is the minimum withdrawal and fee?
                  Minimum withdrawal is ${CurrencyFormatter.formatRupees(settings.minWithdrawalRupees)} (${CurrencyFormatter.formatCoins(settings.minWithdrawalCoins())} coins). A ${settings.withdrawalFeePercent.toInt()}% fee is deducted transparently before confirmation.

                • How do referrals work?
                  Share your unique referral code from the Invite tab. When a friend applies your code and passes verification, you receive ${CurrencyFormatter.formatRupees(settings.referralRewardRupees())} (${CurrencyFormatter.formatCoins(settings.referralRewardCoins)} coins).

                • Need direct assistance?
                  Use 'Contact Us' in Profile or email ${settings.supportEmail}.
            """.trimIndent()
        }

        AlertDialog(
            onDismissRequest = { activePolicyModal = null },
            title = { Text(title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(text = body, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                }
            },
            confirmButton = {
                Button(onClick = { activePolicyModal = null }) { Text("Close") }
            }
        )
    }

    // Contact Us Dialog (Submits real support ticket to Firestore)
    if (showContactDialog) {
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            title = { Text("Contact Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = AzurePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(settings.supportEmail, style = MaterialTheme.typography.labelLarge, color = AzurePrimary)
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { if (it.length <= 120) subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { if (it.length <= 1000) message = it },
                        label = { Text("How can we help?") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitSupportTicket(subject, message) {
                            showContactDialog = false
                        }
                    },
                    enabled = subject.trim().length >= 2 && message.trim().length >= 5 && !isBusy
                ) {
                    Text("Send Ticket")
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Logout Confirmation
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Log Out of AzureMint?") },
            text = { Text("Your coin balance and transaction history remain safely stored in your cloud account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralDanger),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    tint: Color = AzurePrimary,
    iconBg: Color = AzureIce
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = if (tint == CoralDanger) CoralDanger else InkNavy)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = SlateMuted
        )
    }
}
