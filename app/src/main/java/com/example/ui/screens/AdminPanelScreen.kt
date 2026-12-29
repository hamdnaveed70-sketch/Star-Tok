package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminSettings
import com.example.data.UiState
import com.example.data.WithdrawalRequest
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StarTokEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatUsd
import com.example.ui.components.statusColor
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlumSurface
import com.example.ui.theme.PlumSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StarTokViewModel

@Composable
fun AdminPanelScreen(
    viewModel: StarTokViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val videosState by viewModel.adminAllVideos.collectAsStateWithLifecycle()
    val livesState by viewModel.liveSessions.collectAsStateWithLifecycle()
    val reportsState by viewModel.adminAllReports.collectAsStateWithLifecycle()
    val giftsState by viewModel.gifts.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.adminAllWithdrawals.collectAsStateWithLifecycle()
    val transactionsState by viewModel.adminAllTransactions.collectAsStateWithLifecycle()
    val settingsState by viewModel.adminSettings.collectAsStateWithLifecycle()

    if (!isAdmin) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StarTokEmptyState(
                icon = Icons.Filled.Shield,
                title = "Admin Access Restricted",
                message = "Only authorized StarTok administrators verified by Firebase security rules can open this console.",
                actionLabel = "Go Back",
                onAction = onBack,
            )
        }
        return
    }

    val profiles = (profilesState as? UiState.Success)?.data ?: emptyList()
    val videos = (videosState as? UiState.Success)?.data ?: emptyList()
    val lives = (livesState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val gifts = (giftsState as? UiState.Success)?.data ?: emptyList()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val settings = (settingsState as? UiState.Success)?.data ?: AdminSettings()

    var tab by remember { mutableStateOf("overview") }
    var activeWithdrawal by remember { mutableStateOf<WithdrawalRequest?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Admin Control Panel", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("Protected by Firestore RBAC rules", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "overview" to "Overview",
                    "users" to "Users (${profiles.size})",
                    "videos" to "Videos (${videos.size})",
                    "reports" to "Reports (${reports.count { it.status == "open" }})",
                    "gifts" to "Gifts (${gifts.size})",
                    "payouts" to "Withdrawals (${withdrawals.size})",
                    "tx" to "Ledger (${transactions.size})",
                    "settings" to "Settings",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = tab == key,
                        onClick = { tab = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonMagenta.copy(alpha = 0.35f)),
                    )
                }
            }
        }

        when (tab) {
            "overview" -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatTile("Total Users", formatCompactCount(profiles.size.toLong()), NeonCyan, Modifier.weight(1f))
                        AdminStatTile("Active Users", formatCompactCount(profiles.count { !it.suspended }.toLong()), NeonGreen, Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatTile("Total Videos", formatCompactCount(videos.size.toLong()), ElectricPurple, Modifier.weight(1f))
                        AdminStatTile("LIVE Rooms", formatCompactCount(lives.size.toLong()), NeonMagenta, Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatTile("Open Reports", formatCompactCount(reports.count { it.status == "open" }.toLong()), NeonRed, Modifier.weight(1f))
                        AdminStatTile("Pending Payouts", formatCompactCount(withdrawals.count { it.status == "pending" }.toLong()), NeonGold, Modifier.weight(1f))
                    }
                }
            }

            "users" -> {
                items(profiles, key = { it.userId }) { u ->
                    Surface(
                        color = PlumSurface,
                        border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(u.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("@${u.handle} · ${u.followersCount} followers", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                StatusPill(
                                    text = if (u.suspended) "suspended" else u.monetizationStatus,
                                    color = if (u.suspended) NeonRed else statusColor(u.monetizationStatus),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                OutlinedButton(onClick = {
                                    viewModel.adminUpdateUserFlags(u.userId, !u.verified, u.liveEligible, u.monetizationStatus, u.suspended)
                                }) { Text(if (u.verified) "Remove Badge" else "Verify Badge") }
                                OutlinedButton(onClick = {
                                    viewModel.adminUpdateUserFlags(u.userId, u.verified, !u.liveEligible, u.monetizationStatus, u.suspended)
                                }) { Text(if (u.liveEligible) "Revoke LIVE" else "Allow LIVE") }
                                OutlinedButton(onClick = {
                                    val next = if (u.monetizationStatus == "approved") "ineligible" else "approved"
                                    viewModel.adminUpdateUserFlags(u.userId, u.verified, u.liveEligible, next, u.suspended)
                                }) { Text(if (u.monetizationStatus == "approved") "Disable Monetization" else "Approve Monetization") }
                                Button(
                                    onClick = {
                                        viewModel.adminUpdateUserFlags(u.userId, u.verified, u.liveEligible, u.monetizationStatus, !u.suspended)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (u.suspended) NeonGreen else NeonRed),
                                ) { Text(if (u.suspended) "Unban" else "Suspend") }
                            }
                        }
                    }
                }
            }

            "videos" -> {
                items(videos, key = { it.id }) { v ->
                    Surface(color = PlumSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("@${v.creatorHandle}", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                                StatusPill(v.status, statusColor(v.status))
                            }
                            Text(v.caption.ifBlank { "Untitled video" }, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.adminModerateVideo(v.id, "active") }) { Text("Restore") }
                                Button(
                                    onClick = { viewModel.adminModerateVideo(v.id, "removed") },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                                ) { Text("Remove") }
                            }
                        }
                    }
                }
            }

            "reports" -> {
                items(reports, key = { it.id }) { r ->
                    Surface(color = PlumSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${r.targetType.uppercase()} · ${r.reason}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusPill(r.status, statusColor(r.status))
                            }
                            if (r.details.isNotBlank()) Text(r.details, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.adminReviewReport(r.id, "dismissed", "Reviewed & dismissed") }) { Text("Dismiss") }
                                Button(
                                    onClick = { viewModel.adminReviewReport(r.id, "action_taken", "Action enforced by admin") },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                                ) { Text("Mark Actioned") }
                            }
                        }
                    }
                }
            }

            "gifts" -> {
                item {
                    var name by remember { mutableStateOf("") }
                    var price by remember { mutableStateOf("50") }
                    var desc by remember { mutableStateOf("") }
                    Surface(color = PlumSurface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Create Virtual Gift", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Gift name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Coin price") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            NeonGradientButton(
                                text = "Add Gift to Store",
                                onClick = {
                                    viewModel.adminSaveGift(
                                        giftId = null,
                                        name = name,
                                        iconKey = "star",
                                        coinPrice = price.toLongOrNull() ?: 10L,
                                        accentHex = "#9B4DFF",
                                        description = desc,
                                        active = true,
                                    )
                                    name = ""
                                    desc = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                items(gifts, key = { it.id }) { g ->
                    Surface(color = PlumSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(g.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${g.coinPrice} coins", style = MaterialTheme.typography.labelSmall, color = NeonGold)
                            }
                            Switch(
                                checked = g.active,
                                onCheckedChange = {
                                    viewModel.adminSaveGift(g.id, g.name, g.iconKey, g.coinPrice, g.accentHex, g.description, it)
                                },
                            )
                        }
                    }
                }
            }

            "payouts" -> {
                items(withdrawals, key = { it.id }) { w ->
                    Surface(color = PlumSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${formatUsd(w.amountUsd)} · @${w.creatorHandle}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusPill(w.status, statusColor(w.status))
                            }
                            Text("${w.method.replace('_', ' ')} — ${w.accountLabel}: ${w.accountRef}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            if (w.paymentReference.isNotBlank()) {
                                Text("Ref: ${w.paymentReference}", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                            }
                            Button(
                                onClick = { activeWithdrawal = w },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                            ) { Text("Review / Update Status") }
                        }
                    }
                }
            }

            "tx" -> {
                items(transactions, key = { it.id }) { tx ->
                    Surface(color = PlumSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tx.type.replace('_', ' ')} (${tx.direction})", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text("${tx.amountCoins} coins · ${formatUsd(tx.amountUsd)} · ${tx.reference}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            StatusPill(tx.status, statusColor(tx.status))
                        }
                    }
                }
            }

            "settings" -> {
                item {
                    var minWd by remember(settings) { mutableStateOf(settings.minWithdrawalUsd.toString()) }
                    var share by remember(settings) { mutableStateOf(settings.creatorRevenueSharePercent.toString()) }
                    var rate by remember(settings) { mutableStateOf(settings.coinUsdRate.toString()) }
                    var provider by remember(settings) { mutableStateOf(settings.streamingProvider) }
                    var maintenance by remember(settings) { mutableStateOf(settings.maintenanceMode) }
                    var announcementTitle by remember { mutableStateOf("") }
                    var announcementBody by remember { mutableStateOf("") }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(color = PlumSurface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Platform Monetization Rules", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                OutlinedTextField(value = minWd, onValueChange = { minWd = it }, label = { Text("Minimum Withdrawal (USD)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = share, onValueChange = { share = it }, label = { Text("Creator Revenue Share (%)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(
                                    value = rate,
                                    onValueChange = { rate = it },
                                    label = { Text("Coin to USD Rate (TikTok std: 0.0143)") },
                                    supportingText = {
                                        val parsedRate = rate.toDoubleOrNull() ?: settings.coinUsdRate
                                        Text(
                                            text = "70 coins ≈ ${formatUsd(70 * parsedRate)} · 700 coins ≈ ${formatUsd(700 * parsedRate)}",
                                            color = TextMuted,
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("LIVE Streaming Provider Name") }, modifier = Modifier.fillMaxWidth())
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Maintenance Mode", color = TextPrimary)
                                    Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                                }
                                NeonGradientButton(
                                    text = "Save Settings",
                                    onClick = {
                                        viewModel.adminSaveSettings(
                                            settings.copy(
                                                minWithdrawalUsd = minWd.toDoubleOrNull() ?: settings.minWithdrawalUsd,
                                                creatorRevenueSharePercent = share.toLongOrNull() ?: settings.creatorRevenueSharePercent,
                                                coinUsdRate = rate.toDoubleOrNull() ?: settings.coinUsdRate,
                                                streamingProvider = provider,
                                                maintenanceMode = maintenance,
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        Surface(color = PlumSurface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Global Notification Broadcast", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                OutlinedTextField(value = announcementTitle, onValueChange = { announcementTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = announcementBody, onValueChange = { announcementBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                                OutlinedButton(
                                    onClick = {
                                        viewModel.adminSendGlobalAnnouncement(announcementTitle, announcementBody, profiles.map { it.userId })
                                        announcementTitle = ""
                                        announcementBody = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Send to All Users (${profiles.size})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeWithdrawal?.let { w ->
        var status by remember(w.id) { mutableStateOf(w.status) }
        var ref by remember(w.id) { mutableStateOf(w.paymentReference) }
        var note by remember(w.id) { mutableStateOf(w.adminNote) }
        AlertDialog(
            onDismissRequest = { activeWithdrawal = null },
            containerColor = PlumSurface,
            title = { Text("Update Withdrawal", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${formatUsd(w.amountUsd)} via ${w.method}", color = TextSecondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("pending", "approved", "processing", "paid", "rejected").forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Payment Provider Reference #") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Admin Note") }, modifier = Modifier.fillMaxWidth())
                    Text("Marking 'paid' requires a verified payment-provider reference number.", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.adminUpdateWithdrawal(w, status, ref, note)
                        activeWithdrawal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                ) { Text("Update") }
            },
            dismissButton = { OutlinedButton(onClick = { activeWithdrawal = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PlumSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}
