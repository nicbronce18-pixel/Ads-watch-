package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.CurrencyFormatter
import com.example.data.LedgerTransaction
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.AzureDeep
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InkNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted

private enum class TxFilter(val label: String) {
    ALL("All"),
    ADS("Ad Rewards"),
    REFERRALS("Referrals"),
    WITHDRAWALS("Withdrawals")
}

@Composable
fun TransactionsScreen(
    profile: UserProfile?,
    settings: AppSettings,
    transactionsState: UiState<List<LedgerTransaction>>,
    onBack: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(TxFilter.ALL) }
    val allTransactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    val filtered = remember(allTransactions, selectedFilter) {
        when (selectedFilter) {
            TxFilter.ALL -> allTransactions
            TxFilter.ADS -> allTransactions.filter { it.parsedType() == TransactionType.AD_REWARD }
            TxFilter.REFERRALS -> allTransactions.filter { it.parsedType() == TransactionType.REFERRAL_REWARD }
            TxFilter.WITHDRAWALS -> allTransactions.filter {
                it.parsedType() == TransactionType.WITHDRAWAL || it.parsedType() == TransactionType.WITHDRAWAL_REFUND
            }
        }
    }

    val totalFees = remember(allTransactions) { allTransactions.sumOf { it.feeRupees } }
    val totalAdCoins = remember(allTransactions) {
        allTransactions.filter { it.parsedType() == TransactionType.AD_REWARD }.sumOf { it.coinsDelta }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = InkNavy
                    )
                }
                Column {
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkNavy
                    )
                    Text(
                        text = "Auditable ledger of ads, referrals, payouts & fees",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        }

        // Summary Metrics Glass Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("TOTAL COINS EARNED", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(
                            text = CurrencyFormatter.formatCoins(profile?.totalEarnedCoins ?: totalAdCoins),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AzureDeep
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("LIFETIME VALUE", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(
                            text = CurrencyFormatter.formatRupees(profile?.totalEarnedRupees(settings.coinsPerRupee) ?: 0.0),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldSuccess
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ad Coins: ${CurrencyFormatter.formatCoins(totalAdCoins)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Text(
                        text = "Total Fees: ${CurrencyFormatter.formatRupees(totalFees)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralDanger
                    )
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TxFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AzurePrimary,
                            selectedLabelColor = PureWhite,
                            containerColor = AzureIce,
                            labelColor = AzureDeep
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No matching transactions found.",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkNavy
                    )
                    Text(
                        text = "All ad completions, verified referral rewards, withdrawals, and fees appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                TransactionRowCard(transaction = tx)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
