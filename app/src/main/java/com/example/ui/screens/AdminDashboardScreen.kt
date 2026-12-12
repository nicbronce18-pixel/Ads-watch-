package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AccountStatus
import com.example.data.AppSettings
import com.example.data.CurrencyFormatter
import com.example.data.PayoutMethod
import com.example.data.RecordStatus
import com.example.data.ReferralStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AzureDeep
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CoralSoftBg
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InkNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutlineMist
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusBadge
import com.example.viewmodel.AdminViewModel

private enum class AdminSection(val label: String) {
    OVERVIEW("Overview & Risk"),
    WITHDRAWALS("Withdrawals"),
    USERS("Users"),
    REFERRALS("Referrals"),
    TRANSACTIONS("Transactions"),
    SETTINGS("Ads & Settings")
}

@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val usersState by adminViewModel.usersState.collectAsStateWithLifecycle()
    val withdrawalsState by adminViewModel.withdrawalsState.collectAsStateWithLifecycle()
    val referralsState by adminViewModel.referralsState.collectAsStateWithLifecycle()
    val transactionsState by adminViewModel.transactionsState.collectAsStateWithLifecycle()
    val announcementsState by adminViewModel.announcementsState.collectAsStateWithLifecycle()
    val settings by adminViewModel.settingsState.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()

    var selectedSection by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var userSearch by remember { mutableStateOf("") }
    var wdActionTarget by remember { mutableStateOf<Pair<WithdrawalRequest, RecordStatus>?>(null) }
    var wdActionNote by remember { mutableStateOf("") }
    var statusActionTarget by remember { mutableStateOf<UserProfile?>(null) }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data.orEmpty()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()

    // Automated Suspicious Account Heuristics
    val suspiciousUsers = remember(users, settings.dailyAdLimit) {
        users.filter { u ->
            u.parsedStatus() != AccountStatus.ACTIVE ||
                u.adsWatchedToday >= settings.dailyAdLimit ||
                u.coinBalance > 500_000L
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = InkNavy)
                }
                Column {
                    Text(
                        text = "Admin Control Center",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkNavy
                    )
                    Text(
                        text = "Secure management • Firestore RBAC verified",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        }

        // Section Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminSection.entries) { section ->
                    FilterChip(
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                        label = { Text(section.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AzurePrimary,
                            selectedLabelColor = PureWhite,
                            containerColor = AzureIce,
                            labelColor = AzureDeep
                        ),
                        modifier = Modifier.testTag("admin_tab_${section.name.lowercase()}")
                    )
                }
            }
        }

        when (selectedSection) {
            AdminSection.OVERVIEW -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStatTile("TOTAL USERS", "${users.size}", AzureDeep, Modifier.weight(1f))
                        AdminStatTile(
                            "PENDING PAYOUTS",
                            "${withdrawals.count { it.parsedStatus() == RecordStatus.PENDING }}",
                            AmberGold,
                            Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStatTile(
                            "PENDING REFERRALS",
                            "${referrals.count { it.parsedStatus() == ReferralStatus.PENDING }}",
                            AzurePrimary,
                            Modifier.weight(1f)
                        )
                        AdminStatTile(
                            "RISK / FLAGGED",
                            "${suspiciousUsers.size}",
                            CoralDanger,
                            Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Text(
                        text = "Suspicious & High-Velocity Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavy
                    )
                }

                if (suspiciousUsers.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldSuccess)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "No suspicious or flagged accounts detected right now.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted
                                )
                            }
                        }
                    }
                } else {
                    items(suspiciousUsers, key = { "sus_${it.id}" }) { user ->
                        AdminUserCard(
                            user = user,
                            coinsPerRupee = settings.coinsPerRupee,
                            onManageClick = { statusActionTarget = user }
                        )
                    }
                }
            }

            AdminSection.WITHDRAWALS -> {
                if (withdrawals.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No withdrawal requests submitted yet.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        }
                    }
                } else {
                    items(withdrawals, key = { it.id.ifBlank { it.hashCode().toString() } }) { wd ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wd.userName, style = MaterialTheme.typography.titleSmall, color = InkNavy)
                                    Text(wd.userEmail, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                                StatusBadge(label = wd.status)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AzureIce)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (wd.parsedMethod() == PayoutMethod.UPI) {
                                    Text("Method: UPI • ${wd.upiId}", style = MaterialTheme.typography.bodySmall, color = AzureDeep)
                                } else {
                                    Text("Method: BANK • ${wd.bankName} (${wd.ifscCode})", style = MaterialTheme.typography.bodySmall, color = AzureDeep)
                                    Text("Holder: ${wd.accountHolderName} • Acct: ${wd.accountNumber}", style = MaterialTheme.typography.bodySmall, color = AzureDeep)
                                }
                                Text(
                                    "Gross: ${CurrencyFormatter.formatRupees(wd.grossAmountRupees)} | Fee: ${CurrencyFormatter.formatRupees(wd.feeAmountRupees)} | Payable: ${CurrencyFormatter.formatRupees(wd.netPayableRupees)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                    color = EmeraldSuccess
                                )
                            }

                            if (wd.parsedStatus() == RecordStatus.PENDING || wd.parsedStatus() == RecordStatus.PROCESSING) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (wd.parsedStatus() == RecordStatus.PENDING) {
                                        OutlinedButton(
                                            onClick = {
                                                wdActionNote = "Verification in progress"
                                                wdActionTarget = wd to RecordStatus.PROCESSING
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Process") }
                                    }
                                    Button(
                                        onClick = {
                                            wdActionNote = "Payout transferred"
                                            wdActionTarget = wd to RecordStatus.COMPLETED
                                        },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Approve") }
                                    Button(
                                        onClick = {
                                            wdActionNote = "Verification failed"
                                            wdActionTarget = wd to RecordStatus.REJECTED
                                        },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = CoralDanger),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }
                }
            }

            AdminSection.USERS -> {
                item {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        label = { Text("Search users by name, email, or code") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val filteredUsers = users.filter { u ->
                    val q = userSearch.trim()
                    q.isBlank() ||
                        u.displayName.contains(q, ignoreCase = true) ||
                        u.email.contains(q, ignoreCase = true) ||
                        u.referralCode.contains(q, ignoreCase = true)
                }
                items(filteredUsers, key = { it.id.ifBlank { it.userId } }) { user ->
                    AdminUserCard(
                        user = user,
                        coinsPerRupee = settings.coinsPerRupee,
                        onManageClick = { statusActionTarget = user }
                    )
                }
            }

            AdminSection.REFERRALS -> {
                if (referrals.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No referral records found yet.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        }
                    }
                } else {
                    items(referrals, key = { it.id.ifBlank { it.referredUserId } }) { ref ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${ref.referrerName} → ${ref.referredUserName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkNavy
                                    )
                                    Text(
                                        "Code: ${ref.referralCode} • Reward: ${CurrencyFormatter.formatRupees(ref.rewardRupees)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMuted
                                    )
                                }
                                StatusBadge(label = ref.status)
                            }
                            if (ref.parsedStatus() == ReferralStatus.PENDING) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { adminViewModel.processReferral(ref, approve = true) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Verify & Pay")
                                    }
                                    OutlinedButton(
                                        onClick = { adminViewModel.processReferral(ref, approve = false) },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reject", color = CoralDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminSection.TRANSACTIONS -> {
                if (transactions.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No platform transactions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        }
                    }
                } else {
                    items(transactions.take(50), key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                        TransactionRowCard(transaction = tx)
                    }
                }
            }

            AdminSection.SETTINGS -> {
                item {
                    AdminSettingsEditorCard(
                        settings = settings,
                        isBusy = isBusy,
                        onSave = { updated -> adminViewModel.saveAppSettings(updated) }
                    )
                }
                item {
                    AdminBroadcastAnnouncementCard(
                        isBusy = isBusy,
                        onPublish = { title, msg, high, done ->
                            adminViewModel.publishAnnouncement(title, msg, high, done)
                        }
                    )
                }
                if (announcements.isNotEmpty()) {
                    item {
                        Text("Published Announcements", style = MaterialTheme.typography.titleMedium, color = InkNavy)
                    }
                    items(announcements, key = { it.id.ifBlank { it.hashCode().toString() } }) { ann ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ann.title, style = MaterialTheme.typography.titleSmall, color = InkNavy)
                                    Text(ann.message, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                }
                                Switch(
                                    checked = ann.active,
                                    onCheckedChange = { adminViewModel.toggleAnnouncement(ann.id, it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // Withdrawal Action Confirmation Dialog
    wdActionTarget?.let { (wd, newStatus) ->
        AlertDialog(
            onDismissRequest = { wdActionTarget = null },
            title = { Text("Mark Withdrawal ${newStatus.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (newStatus == RecordStatus.REJECTED) {
                            "Rejecting this withdrawal will automatically refund ${CurrencyFormatter.formatCoins(wd.coinsRedeemed)} coins back to ${wd.userName}."
                        } else {
                            "Update payout of ${CurrencyFormatter.formatRupees(wd.netPayableRupees)} for ${wd.userName} to ${newStatus.name}."
                        }
                    )
                    OutlinedTextField(
                        value = wdActionNote,
                        onValueChange = { if (it.length <= 300) wdActionNote = it },
                        label = { Text("Admin Audit Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.updateWithdrawalStatus(wd, newStatus, wdActionNote)
                        wdActionTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (newStatus == RecordStatus.REJECTED) CoralDanger else AzurePrimary
                    )
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { wdActionTarget = null }) { Text("Cancel") }
            }
        )
    }

    // User Moderation Dialog
    statusActionTarget?.let { user ->
        var selectedStatus by remember(user.id) { mutableStateOf(user.parsedStatus()) }
        var reason by remember(user.id) { mutableStateOf(user.suspiciousReason.orEmpty()) }
        AlertDialog(
            onDismissRequest = { statusActionTarget = null },
            title = { Text("Manage ${user.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Current Balance: ${CurrencyFormatter.formatCoins(user.coinBalance)} pts • Ads Today: ${user.adsWatchedToday}")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccountStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.name) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { if (it.length <= 200) reason = it },
                        label = { Text("Moderation / Fraud Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.updateUserStatus(user.userId, selectedStatus, reason)
                        statusActionTarget = null
                    }
                ) { Text("Save Status") }
            },
            dismissButton = {
                TextButton(onClick = { statusActionTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
    }
}

@Composable
private fun AdminUserCard(
    user: UserProfile,
    coinsPerRupee: Long,
    onManageClick: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = InkNavy)
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
            }
            StatusBadge(label = user.accountStatus)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Balance: ${CurrencyFormatter.formatRupees(user.cashBalanceRupees(coinsPerRupee))} (${CurrencyFormatter.formatCoins(user.coinBalance)} pts) • Ads Today: ${user.adsWatchedToday} • Refs: ${user.referralCount}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
            color = AzureDeep
        )
        if (!user.suspiciousReason.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Flag note: ${user.suspiciousReason}", style = MaterialTheme.typography.bodySmall, color = CoralDanger)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onManageClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = if (user.parsedStatus() == AccountStatus.ACTIVE) Icons.Rounded.Flag else Icons.Rounded.GppBad,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Moderate Account Status")
        }
    }
}

@Composable
private fun AdminSettingsEditorCard(
    settings: AppSettings,
    isBusy: Boolean,
    onSave: (AppSettings) -> Unit
) {
    var adsEnabled by remember(settings) { mutableStateOf(settings.adsEnabled) }
    var maintenanceMode by remember(settings) { mutableStateOf(settings.maintenanceMode) }
    var coinsPerAd by remember(settings) { mutableStateOf(settings.coinsPerAd.toString()) }
    var dailyLimit by remember(settings) { mutableStateOf(settings.dailyAdLimit.toString()) }
    var adDuration by remember(settings) { mutableStateOf(settings.adDurationSeconds.toString()) }
    var referralCoins by remember(settings) { mutableStateOf(settings.referralRewardCoins.toString()) }
    var minWithdrawal by remember(settings) { mutableStateOf(settings.minWithdrawalRupees.toInt().toString()) }
    var feePercent by remember(settings) { mutableStateOf(settings.withdrawalFeePercent.toString()) }
    var providerName by remember(settings) { mutableStateOf(settings.adProviderName) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Ad & Reward Configuration", style = MaterialTheme.typography.titleMedium, color = InkNavy)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Rewarded Ads Enabled", style = MaterialTheme.typography.bodyMedium, color = InkNavy)
            Switch(
                checked = adsEnabled,
                onCheckedChange = { adsEnabled = it },
                colors = SwitchDefaults.colors(checkedTrackColor = AzurePrimary)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Maintenance Mode", style = MaterialTheme.typography.bodyMedium, color = InkNavy)
            Switch(
                checked = maintenanceMode,
                onCheckedChange = { maintenanceMode = it },
                colors = SwitchDefaults.colors(checkedTrackColor = CoralDanger)
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = OutlineMist)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = coinsPerAd,
                    onValueChange = { if (it.all { c -> c.isDigit() }) coinsPerAd = it },
                    label = { Text("Coins / Ad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dailyLimit,
                    onValueChange = { if (it.all { c -> c.isDigit() }) dailyLimit = it },
                    label = { Text("Daily Ad Limit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = adDuration,
                    onValueChange = { if (it.all { c -> c.isDigit() }) adDuration = it },
                    label = { Text("Ad Seconds") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = referralCoins,
                    onValueChange = { if (it.all { c -> c.isDigit() }) referralCoins = it },
                    label = { Text("Referral Coins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minWithdrawal,
                    onValueChange = { if (it.all { c -> c.isDigit() }) minWithdrawal = it },
                    label = { Text("Min Payout (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = feePercent,
                    onValueChange = { feePercent = it },
                    label = { Text("Fee (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = providerName,
                onValueChange = { providerName = it },
                label = { Text("Authorized Ad Provider Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                onSave(
                    settings.copy(
                        adsEnabled = adsEnabled,
                        maintenanceMode = maintenanceMode,
                        coinsPerAd = (coinsPerAd.toLongOrNull() ?: 10L).coerceIn(1L, 100L),
                        dailyAdLimit = (dailyLimit.toLongOrNull() ?: 20L).coerceIn(1L, 200L),
                        adDurationSeconds = (adDuration.toLongOrNull() ?: 15L).coerceIn(5L, 120L),
                        referralRewardCoins = (referralCoins.toLongOrNull() ?: 1000L).coerceIn(0L, 50000L),
                        minWithdrawalRupees = (minWithdrawal.toDoubleOrNull() ?: 100.0).coerceIn(10.0, 100000.0),
                        withdrawalFeePercent = (feePercent.toDoubleOrNull() ?: 5.0).coerceIn(0.0, 50.0),
                        adProviderName = providerName.ifBlank { settings.adProviderName }
                    )
                )
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_save_settings_button")
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Global Settings")
        }
    }
}

@Composable
private fun AdminBroadcastAnnouncementCard(
    isBusy: Boolean,
    onPublish: (title: String, message: String, highPriority: Boolean, onDone: () -> Unit) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var highPriority by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = AzurePrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Broadcast Announcement", style = MaterialTheme.typography.titleMedium, color = InkNavy)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 100) title = it },
            label = { Text("Announcement Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = message,
            onValueChange = { if (it.length <= 600) message = it },
            label = { Text("Message to all users") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("High Priority Banner", style = MaterialTheme.typography.bodyMedium, color = InkNavy)
            Switch(checked = highPriority, onCheckedChange = { highPriority = it })
        }
        Button(
            onClick = {
                onPublish(title, message, highPriority) {
                    title = ""
                    message = ""
                    highPriority = false
                }
            },
            enabled = title.trim().isNotEmpty() && message.trim().isNotEmpty() && !isBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Publish Announcement")
        }
    }
}
