package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.CurrencyFormatter
import com.example.data.PayoutMethod
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.theme.AzureDeep
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.AzureVibrant
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassDisclosureBanner
import com.example.ui.theme.InkNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutlineMist
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusBadge
import kotlin.math.roundToLong

@Composable
fun WithdrawScreen(
    profile: UserProfile?,
    settings: AppSettings,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    isBusy: Boolean,
    onSubmitWithdrawal: (
        method: PayoutMethod,
        upiId: String?,
        holderName: String?,
        accountNumber: String?,
        ifscCode: String?,
        bankName: String?,
        grossRupees: Double,
        onDone: () -> Unit
    ) -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PayoutMethod.UPI) }
    var amountInput by remember { mutableStateOf(settings.minWithdrawalRupees.toInt().toString()) }
    var upiId by remember(profile?.defaultUpiId) { mutableStateOf(profile?.defaultUpiId.orEmpty()) }
    var holderName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var accountNumber by remember { mutableStateOf("") }
    var ifscCode by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val availableCash = profile?.cashBalanceRupees(settings.coinsPerRupee) ?: 0.0
    val availableCoins = profile?.coinBalance ?: 0L
    val grossAmount = amountInput.toDoubleOrNull() ?: 0.0
    val coinsRequired = (grossAmount * settings.coinsPerRupee.coerceAtLeast(1L)).roundToLong()
    val feePercent = settings.withdrawalFeePercent.coerceIn(0.0, 50.0)
    val feeAmount = ((grossAmount * (feePercent / 100.0)) * 100.0).roundToLong() / 100.0
    val netPayable = ((grossAmount - feeAmount) * 100.0).roundToLong() / 100.0

    val hasEnoughBalance = grossAmount >= settings.minWithdrawalRupees && availableCoins >= coinsRequired
    val isPaymentValid = if (selectedMethod == PayoutMethod.UPI) {
        Regex("^[a-zA-Z0-9._\\-]{2,64}@[a-zA-Z0-9]{2,32}$").matches(upiId.trim())
    } else {
        holderName.trim().length >= 2 &&
            accountNumber.trim().length in 9..18 &&
            accountNumber.trim().all { it.isDigit() } &&
            Regex("^[A-Z]{4}0[A-Z0-9]{6}$").matches(ifscCode.trim().uppercase())
    }

    val withdrawals = (withdrawalsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Withdraw Earnings",
                style = MaterialTheme.typography.headlineMedium,
                color = InkNavy
            )
            Text(
                text = "Min ${CurrencyFormatter.formatRupees(settings.minWithdrawalRupees)} • ${feePercent.toInt()}% transparent processing fee",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
        }

        // Balance Hero Strip
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(colors = listOf(AzureDeep, AzurePrimary, AzureVibrant))
                    )
                    .border(1.2.dp, Color(0x88FFFFFF), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "WITHDRAWABLE BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xCCDBEAFE)
                        )
                        Text(
                            text = CurrencyFormatter.formatRupees(availableCash),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                            color = PureWhite
                        )
                        Text(
                            text = "${CurrencyFormatter.formatCoins(availableCoins)} Coins (${settings.coinsPerRupee} coins = ₹1)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xE6EFF6FF)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Wallet",
                        tint = Color(0xAAFFFFFF),
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }

        // Payout Method & Details Glass Form
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Select Payout Method",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkNavy
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MethodSelectorPill(
                        label = "UPI ID",
                        icon = Icons.Rounded.Payment,
                        selected = selectedMethod == PayoutMethod.UPI,
                        onClick = { selectedMethod = PayoutMethod.UPI },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("withdraw_method_upi")
                    )
                    MethodSelectorPill(
                        label = "Bank Account",
                        icon = Icons.Rounded.AccountBalance,
                        selected = selectedMethod == PayoutMethod.BANK,
                        onClick = { selectedMethod = PayoutMethod.BANK },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("withdraw_method_bank")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quick Amount Chips
                Text(
                    text = "Withdrawal Amount (₹)",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkNavy
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(100, 250, 500).forEach { preset ->
                        val isSelected = amountInput == preset.toString()
                        Surface(
                            onClick = { amountInput = preset.toString() },
                            color = if (isSelected) AzurePrimary else AzureIce,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "₹$preset",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                color = if (isSelected) PureWhite else AzureDeep,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            val maxWhole = availableCash.toInt().coerceAtLeast(settings.minWithdrawalRupees.toInt())
                            amountInput = maxWhole.toString()
                        },
                        color = AzureIce,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "MAX",
                            style = MaterialTheme.typography.labelLarge,
                            color = AzurePrimary,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' } && input.count { it == '.' } <= 1) {
                            amountInput = input
                        }
                    },
                    label = { Text("Amount in INR (Min ₹${settings.minWithdrawalRupees.toInt()})") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = glassOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedMethod == PayoutMethod.UPI) {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (e.g., name@okaxis)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_upi_input")
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = holderName,
                            onValueChange = { holderName = it },
                            label = { Text("Account Holder Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = { bankName = it },
                            label = { Text("Bank Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = accountNumber,
                            onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 18) accountNumber = it },
                            label = { Text("Account Number (9-18 digits)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ifscCode,
                            onValueChange = { if (it.length <= 11) ifscCode = it.uppercase() },
                            label = { Text("IFSC Code (11 chars, e.g. HDFC0001234)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Pre-Confirmation Breakdown Card (Gross, 5% Fee, Final Payable)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Payout Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkNavy
                )
                Spacer(modifier = Modifier.height(12.dp))
                BreakdownRow("Coins to Redeem", "${CurrencyFormatter.formatCoins(coinsRequired)} pts")
                BreakdownRow("Gross Withdrawal Amount", CurrencyFormatter.formatRupees(grossAmount))
                BreakdownRow(
                    "Withdrawal Fee (${String.format("%.1f", feePercent)}%)",
                    "-${CurrencyFormatter.formatRupees(feeAmount)}",
                    valueColor = CoralDanger
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = OutlineMist
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Final Payable Amount",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavy
                    )
                    Text(
                        text = CurrencyFormatter.formatRupees(netPayable.coerceAtLeast(0.0)),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldSuccess
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (grossAmount > 0 && grossAmount < settings.minWithdrawalRupees) {
                    Text(
                        text = "Minimum withdrawal is ${CurrencyFormatter.formatRupees(settings.minWithdrawalRupees)} (${CurrencyFormatter.formatCoins(settings.minWithdrawalCoins())} coins).",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralDanger,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                } else if (grossAmount >= settings.minWithdrawalRupees && availableCoins < coinsRequired) {
                    Text(
                        text = "You need ${CurrencyFormatter.formatCoins(coinsRequired - availableCoins)} more coins to reach ${CurrencyFormatter.formatRupees(grossAmount)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralDanger,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                Button(
                    onClick = { showConfirmDialog = true },
                    enabled = hasEnoughBalance && isPaymentValid && !isBusy && !settings.maintenanceMode,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("withdraw_review_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = PureWhite,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Review & Confirm Withdrawal",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        item {
            GlassDisclosureBanner(
                text = "Withdrawals require minimum ₹${settings.minWithdrawalRupees.toInt()} balance, incur a ${feePercent.toInt()}% processing fee, and undergo compliance verification before disbursement. Rejected requests automatically refund coins."
            )
        }

        // Withdrawal History Section
        item {
            Text(
                text = "Withdrawal History",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavy
            )
        }

        if (withdrawals.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No withdrawal requests yet.",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkNavy
                    )
                    Text(
                        text = "Once you accumulate at least ${CurrencyFormatter.formatCoins(settings.minWithdrawalCoins())} coins (₹${settings.minWithdrawalRupees.toInt()}), you can request a payout via UPI or Bank Account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        } else {
            items(withdrawals, key = { it.id.ifBlank { it.hashCode().toString() } }) { wd ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wd.maskedDestination(),
                                style = MaterialTheme.typography.titleSmall,
                                color = InkNavy
                            )
                            Text(
                                text = rememberFormattedTimestamp(wd.createdAt?.toDate()),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                        StatusBadge(label = wd.status)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AzureIce)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Gross", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(
                                CurrencyFormatter.formatRupees(wd.grossAmountRupees),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                color = InkNavy
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Fee (${wd.feePercent.toInt()}%)", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(
                                "-${CurrencyFormatter.formatRupees(wd.feeAmountRupees)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                color = CoralDanger
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Net Payable", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(
                                CurrencyFormatter.formatRupees(wd.netPayableRupees),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldSuccess
                            )
                        }
                    }
                    if (!wd.adminNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Note: ${wd.adminNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Withdrawal Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Method: ${selectedMethod.name}")
                    if (selectedMethod == PayoutMethod.UPI) {
                        Text("UPI ID: ${upiId.trim()}")
                    } else {
                        Text("Account: ${holderName.trim()} (••••${accountNumber.takeLast(4)})")
                        Text("IFSC: ${ifscCode.trim().uppercase()}")
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text("Gross Amount: ${CurrencyFormatter.formatRupees(grossAmount)}")
                    Text("Processing Fee (${feePercent.toInt()}%): -${CurrencyFormatter.formatRupees(feeAmount)}")
                    Text(
                        "Final Payable: ${CurrencyFormatter.formatRupees(netPayable)}",
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess
                    )
                    Text(
                        "Coins Deducted: ${CurrencyFormatter.formatCoins(coinsRequired)} pts",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onSubmitWithdrawal(
                            selectedMethod,
                            upiId,
                            holderName,
                            accountNumber,
                            ifscCode,
                            bankName,
                            grossAmount
                        ) {
                            amountInput = settings.minWithdrawalRupees.toInt().toString()
                        }
                    },
                    modifier = Modifier.testTag("confirm_withdraw_submit_button")
                ) {
                    Text("Confirm Payout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MethodSelectorPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) AzurePrimary else PureWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (selected) AzurePrimary else OutlineMist
        ),
        modifier = modifier.height(52.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) PureWhite else AzurePrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) PureWhite else InkNavy
            )
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
    valueColor: Color = InkNavy
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}

@Composable
fun glassOutlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AzurePrimary,
    unfocusedBorderColor = OutlineMist,
    focusedContainerColor = Color(0xCCFFFFFF),
    unfocusedContainerColor = Color(0x99FFFFFF),
    focusedLabelColor = AzurePrimary,
    unfocusedLabelColor = SlateMuted,
    focusedTextColor = InkNavy,
    unfocusedTextColor = InkNavy
)
