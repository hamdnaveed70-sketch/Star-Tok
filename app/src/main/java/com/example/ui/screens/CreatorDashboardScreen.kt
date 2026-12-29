package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminSettings
import com.example.data.UiState
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatUsd
import com.example.ui.components.statusColor
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlumSurface
import com.example.ui.theme.PlumSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StarTokViewModel

@Composable
fun CreatorDashboardScreen(
    viewModel: StarTokViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val profileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val accountState by viewModel.myAccount.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideos.collectAsStateWithLifecycle()
    val followersState by viewModel.followers.collectAsStateWithLifecycle()
    val earningsState by viewModel.myEarnings.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.myWithdrawals.collectAsStateWithLifecycle()
    val receivedGiftsState by viewModel.myReceivedGifts.collectAsStateWithLifecycle()
    val settingsState by viewModel.adminSettings.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val account = (accountState as? UiState.Success)?.data
    val myVideos = (myVideosState as? UiState.Success)?.data ?: emptyList()
    val followers = (followersState as? UiState.Success)?.data ?: emptyList()
    val earnings = (earningsState as? UiState.Success)?.data ?: emptyList()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
    val receivedGifts = (receivedGiftsState as? UiState.Success)?.data ?: emptyList()
    val settings = (settingsState as? UiState.Success)?.data ?: AdminSettings()

    val totalViews = myVideos.sumOf { it.viewsCount }
    val totalGiftCoins = receivedGifts.filter { it.status == "verified" }.sumOf { it.totalCoins }

    var method by remember { mutableStateOf("paypal") }
    var amountText by remember { mutableStateOf("") }
    var accountLabel by remember { mutableStateOf("") }
    var accountRef by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Creator Dashboard", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("Live analytics, monetization & payouts", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // KPI Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardKpiCard("Video Views", formatCompactCount(totalViews), NeonCyan, Modifier.weight(1f))
                DashboardKpiCard("Followers", formatCompactCount(followers.size.toLong()), ElectricPurple, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardKpiCard("Verified Gift Coins", formatCompactCount(totalGiftCoins), NeonGold, Modifier.weight(1f))
                DashboardKpiCard("Revenue Share", "${settings.creatorRevenueSharePercent}%", NeonGreen, Modifier.weight(1f))
            }
        }

        // Monetization & Balances Card
        item {
            Surface(
                color = PlumSurface,
                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Monetization Status", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        StatusPill(
                            text = account?.monetizationStatus ?: profile?.monetizationStatus ?: "ineligible",
                            color = statusColor(account?.monetizationStatus ?: "ineligible"),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BalanceColumn("Total Earnings", formatUsd(account?.totalEarningsUsd ?: 0.0), TextPrimary)
                        BalanceColumn("Pending", formatUsd(account?.earningsPendingUsd ?: 0.0), NeonGold)
                        BalanceColumn("Available", formatUsd(account?.earningsAvailableUsd ?: 0.0), NeonGreen)
                    }
                    Text(
                        text = "Eligibility threshold: ${settings.minViewsForMonetization} views & admin approval.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                    if ((account?.monetizationStatus ?: "ineligible") == "ineligible") {
                        OutlinedButton(
                            onClick = { viewModel.applyForMonetization() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_monetization_button"),
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Apply for Monetization")
                        }
                    }
                }
            }
        }

        // Withdrawal request form
        item {
            Surface(
                color = PlumSurface,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = NeonCyan)
                        Text("Request Withdrawal", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Minimum payout: ${formatUsd(settings.minWithdrawalUsd)} (admin-controlled). Payouts start as Pending and are only marked Paid after verified provider confirmation.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("paypal" to "PayPal", "bank_transfer" to "Bank").forEach { (key, label) ->
                            FilterChip(
                                selected = method == key,
                                onClick = { method = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricPurple.copy(alpha = 0.35f)),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("jazzcash" to "JazzCash", "easypaisa" to "Easypaisa").forEach { (key, label) ->
                            FilterChip(
                                selected = method == key,
                                onClick = { method = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonMagenta.copy(alpha = 0.3f)),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (USD)") },
                        placeholder = { Text("e.g. ${settings.minWithdrawalUsd}") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdrawal_amount_input"),
                    )
                    OutlinedTextField(
                        value = accountLabel,
                        onValueChange = { accountLabel = it },
                        label = { Text("Account Holder / Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = accountRef,
                        onValueChange = { accountRef = it },
                        label = { Text("PayPal Email / IBAN / Mobile Wallet #") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdrawal_account_input"),
                    )

                    Surface(
                        color = PlumSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "External payment gateway API keys are kept strictly server-side. No payouts are auto-marked Paid in this app.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.savePayoutPreference(method, accountRef) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save Method")
                        }
                        NeonGradientButton(
                            text = "Submit Request",
                            loading = isBusy,
                            testTag = "submit_withdrawal_button",
                            onClick = {
                                val parsed = amountText.toDoubleOrNull()
                                if (parsed == null || parsed <= 0.0) {
                                    viewModel.showMessage("Enter a valid USD withdrawal amount.")
                                } else {
                                    viewModel.requestWithdrawal(
                                        amountUsd = parsed,
                                        method = method,
                                        accountLabel = accountLabel.ifBlank { method },
                                        accountRef = accountRef,
                                        minUsd = settings.minWithdrawalUsd,
                                    )
                                    amountText = ""
                                }
                            },
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                }
            }
        }

        // Withdrawal history
        item {
            Text("Withdrawal History (${withdrawals.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        if (withdrawals.isEmpty()) {
            item {
                Text("No withdrawal requests submitted yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
        } else {
            items(withdrawals, key = { it.id }) { w ->
                Surface(
                    color = PlumSurface,
                    border = BorderStroke(1.dp, statusColor(w.status).copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${formatUsd(w.amountUsd)} · ${w.method.replace('_', ' ')}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            StatusPill(w.status, statusColor(w.status))
                        }
                        Text("${w.accountLabel}: ${w.accountRef}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        if (w.paymentReference.isNotBlank()) {
                            Text("Provider Ref: ${w.paymentReference}", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                        }
                        if (w.adminNote.isNotBlank()) {
                            Text("Note: ${w.adminNote}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }

        // Verified earnings history
        item {
            Text("Verified Earnings History (${earnings.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        if (earnings.isEmpty()) {
            item {
                Text("No server-verified creator earnings yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
        } else {
            items(earnings, key = { it.id }) { e ->
                Surface(color = PlumSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("${e.sourceType.replace('_', ' ')} (${e.grossCoins} coins)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("${e.sharePercent}% share · ${formatUsd(e.creatorUsd)}", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                        }
                        StatusPill(e.status, statusColor(e.status))
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PlumSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BalanceColumn(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
    }
}
