package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.PublicProfile
import com.example.data.TIKTOK_COIN_PACKS
import com.example.data.TIKTOK_DEFAULT_COIN_USD_RATE
import com.example.data.UiState
import com.example.data.VideoPost
import java.text.NumberFormat
import java.util.Locale
import com.example.ui.components.CoinBadge
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.StarTokEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatUsd
import com.example.ui.components.statusColor
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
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
fun ProfileScreen(
    viewModel: StarTokViewModel,
    onOpenCreatorDashboard: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
) {
    val profileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val accountState by viewModel.myAccount.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideos.collectAsStateWithLifecycle()
    val followersState by viewModel.followers.collectAsStateWithLifecycle()
    val followingState by viewModel.following.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val transactionsState by viewModel.myTransactions.collectAsStateWithLifecycle()
    val adminSettingsState by viewModel.adminSettings.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: viewModel.currentProfileOrDefault()
    val account = (accountState as? UiState.Success)?.data
    val myVideos = (myVideosState as? UiState.Success)?.data ?: emptyList()
    val followers = (followersState as? UiState.Success)?.data ?: emptyList()
    val following = (followingState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val unreadCount = notifications.count { !it.readFlag }
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val coinUsdRate = (adminSettingsState as? UiState.Success)?.data?.coinUsdRate ?: TIKTOK_DEFAULT_COIN_USD_RATE

    var showEditProfile by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showWallet by remember { mutableStateOf(false) }
    var showFollowList by remember { mutableStateOf<String?>(null) }
    var editingVideo by remember { mutableStateOf<VideoPost?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Profile", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showNotifications = true },
                        modifier = Modifier.testTag("open_notifications_button"),
                    ) {
                        Box {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = TextPrimary)
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(NeonMagenta),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = NeonRed)
                    }
                }
            }
        }

        // Profile hero card
        item {
            Surface(
                color = PlumSurface,
                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CreatorAvatar(
                        photoUrl = profile.photoUrl,
                        displayName = profile.displayName,
                        size = 82.dp,
                        borderColor = if (profile.verified) NeonCyan else ElectricPurple,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        if (profile.verified) VerifiedBadge(size = 18.dp)
                    }
                    Text("@${profile.handle}", style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                    if (profile.bio.isNotBlank()) {
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isAdmin) StatusPill("Admin", NeonMagenta)
                        if (profile.liveEligible) StatusPill("LIVE Enabled", NeonCyan)
                        StatusPill(profile.monetizationStatus, statusColor(profile.monetizationStatus))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ProfileStat("Following", following.size.toLong()) { showFollowList = "following" }
                        ProfileStat("Followers", followers.size.toLong()) { showFollowList = "followers" }
                        ProfileStat("Videos", myVideos.size.toLong()) {}
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showEditProfile = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_button"),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Profile")
                        }
                        CoinBadge(
                            coins = account?.coinBalance ?: 0L,
                            onClick = { showWallet = true },
                        )
                    }
                }
            }
        }

        // Action entries: Wallet, Creator Dashboard, Admin Panel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionMenuCard(
                    icon = Icons.Filled.AccountBalanceWallet,
                    tint = NeonGold,
                    title = "Coin Wallet & Orders",
                    subtitle = "Balance: ${account?.coinBalance ?: 0L} coins · Verified ledger",
                    testTag = "open_wallet_button",
                    onClick = { showWallet = true },
                )
                ActionMenuCard(
                    icon = Icons.Filled.Analytics,
                    tint = NeonCyan,
                    title = "Creator Dashboard & Withdrawals",
                    subtitle = "Available: ${formatUsd(account?.earningsAvailableUsd ?: 0.0)} · Monetization & payouts",
                    testTag = "open_creator_dashboard_button",
                    onClick = onOpenCreatorDashboard,
                )
                if (isAdmin) {
                    ActionMenuCard(
                        icon = Icons.Filled.AdminPanelSettings,
                        tint = NeonMagenta,
                        title = "Admin Control Panel",
                        subtitle = "Users, moderation, gifts, withdrawals & global rules",
                        testTag = "open_admin_panel_button",
                        onClick = onOpenAdminPanel,
                    )
                }
            }
        }

        item {
            Text(
                text = "My Videos (${myVideos.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        }

        if (myVideos.isEmpty()) {
            item {
                StarTokEmptyState(
                    icon = Icons.Filled.PlayArrow,
                    title = "No uploaded videos yet",
                    message = "Use the Upload tab to share your first vertical reel on StarTok.",
                )
            }
        } else {
            items(myVideos, key = { it.id }) { video ->
                Surface(
                    color = PlumSurface,
                    border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(60.dp)
                                .height(78.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PlumSurfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (video.thumbnailUri.isNotBlank()) {
                                AsyncImage(
                                    model = video.thumbnailUri,
                                    contentDescription = video.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = ElectricPurple)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = video.caption.ifBlank { "Untitled Video" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${formatCompactCount(video.viewsCount)} views · ${formatCompactCount(video.likesCount)} likes · ${video.visibility}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            StatusPill(video.status, statusColor(video.status))
                        }
                        Column {
                            IconButton(onClick = { editingVideo = video }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit video", tint = NeonCyan)
                            }
                            IconButton(onClick = { viewModel.deleteVideo(video.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete video", tint = NeonRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfile = false },
            onSave = { name, handle, bio, photoUrl ->
                viewModel.updateProfile(name, handle, bio, photoUrl)
                showEditProfile = false
            },
        )
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = PlumSurface,
            title = { Text("Notifications", color = TextPrimary) },
            text = {
                if (notifications.isEmpty()) {
                    Text("No notifications yet.", color = TextSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(notifications, key = { it.id }) { note ->
                            Surface(
                                color = if (note.readFlag) PlumSurfaceElevated.copy(alpha = 0.55f) else PlumSurfaceElevated,
                                border = if (!note.readFlag) BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.5f)) else null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.markNotificationRead(note.id) },
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(note.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text(note.body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotifications = false }) { Text("Close") }
            },
        )
    }

    if (showWallet) {
        var useWebRate by remember { mutableStateOf(false) }
        val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
        val currentCoins = account?.coinBalance ?: 0L
        val effectiveUnitRate = if (useWebRate && kotlin.math.abs(coinUsdRate - TIKTOK_DEFAULT_COIN_USD_RATE) < 0.0005) {
            0.74 / 70.0
        } else {
            coinUsdRate
        }

        AlertDialog(
            onDismissRequest = { showWallet = false },
            containerColor = PlumSurface,
            title = { Text("Coin Wallet", color = TextPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 430.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Surface(
                            color = PlumSurfaceElevated,
                            border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = NeonGold)
                                    Column {
                                        Text("Verified Coins", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            text = "Est. ${formatUsd(currentCoins * effectiveUnitRate)}",
                                            color = TextMuted,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                Text(
                                    text = numberFmt.format(currentCoins),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NeonGold,
                                )
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "TikTok-style USD rates · 70 coins ≈ ${formatUsd(70 * effectiveUnitRate)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(false to "App Rate", true to "Web Rate (~25% off)").forEach { (isWeb, label) ->
                                    val selected = useWebRate == isWeb
                                    Surface(
                                        color = if (selected) ElectricPurple else PlumSurfaceElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) ElectricPurple else TextMuted.copy(alpha = 0.35f),
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .clickable { useWebRate = isWeb }
                                            .testTag(if (isWeb) "wallet_web_rate_tab" else "wallet_app_rate_tab"),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "Orders require Google Play Billing or server-verified payment confirmation. Tapping a pack logs a pending_verification ledger record.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                    }
                    items(TIKTOK_COIN_PACKS, key = { it.coins }) { pack ->
                        val usdPrice = pack.priceUsd(coinUsdRate, useWebRate)
                        Surface(
                            color = PlumSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (pack.badge != null) NeonGold.copy(alpha = 0.45f) else ElectricPurple.copy(alpha = 0.25f),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 52.dp)
                                .clickable { viewModel.createCoinPurchaseIntent(pack.coins, usdPrice) }
                                .testTag("coin_pack_${pack.coins}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        Icons.Filled.MonetizationOn,
                                        contentDescription = null,
                                        tint = NeonGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "${numberFmt.format(pack.coins)} coins",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                    )
                                    pack.badge?.let { badge ->
                                        StatusPill(badge, NeonGold)
                                    }
                                }
                                Text(
                                    text = formatUsd(usdPrice),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = "Recent Ledger (${transactions.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    if (transactions.isEmpty()) {
                        item {
                            Text(
                                "No transactions recorded yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                            )
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            Surface(
                                color = PlumSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            tx.type.replace('_', ' '),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                        )
                                        Text(
                                            "${numberFmt.format(tx.amountCoins)} coins · ${formatUsd(tx.amountUsd)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    StatusPill(tx.status, statusColor(tx.status))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallet = false }) { Text("Done") }
            },
        )
    }

    showFollowList?.let { mode ->
        val list = if (mode == "followers") followers else following
        AlertDialog(
            onDismissRequest = { showFollowList = null },
            containerColor = PlumSurface,
            title = { Text(if (mode == "followers") "Followers (${list.size})" else "Following (${list.size})", color = TextPrimary) },
            text = {
                if (list.isEmpty()) {
                    Text("No users in this list yet.", color = TextSecondary)
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list, key = { it.id }) { edge ->
                            val name = if (mode == "followers") edge.followerName else edge.targetName
                            val handle = if (mode == "followers") edge.followerHandle else edge.targetHandle
                            Surface(color = PlumSurfaceElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CreatorAvatar(photoUrl = "", displayName = name, size = 34.dp)
                                    Column {
                                        Text(name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        Text("@$handle", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFollowList = null }) { Text("Close") } },
        )
    }

    editingVideo?.let { video ->
        var cap by remember(video.id) { mutableStateOf(video.caption) }
        var tags by remember(video.id) { mutableStateOf(video.hashtags.joinToString(" ")) }
        var vis by remember(video.id) { mutableStateOf(video.visibility) }

        AlertDialog(
            onDismissRequest = { editingVideo = null },
            containerColor = PlumSurface,
            title = { Text("Edit Video", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = cap, onValueChange = { cap = it }, label = { Text("Caption") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Hashtags") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vis = "public" }) { Text(if (vis == "public") "✓ Public" else "Public") }
                        OutlinedButton(onClick = { vis = "private" }) { Text(if (vis == "private") "✓ Private" else "Private") }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateVideoDetails(video.id, cap, tags, vis)
                        editingVideo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                ) { Text("Save") }
            },
            dismissButton = { OutlinedButton(onClick = { editingVideo = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: Long, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(formatCompactCount(value), style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun ActionMenuCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = PlumSurface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = tint)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: PublicProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit,
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }
    var photoUrl by remember { mutableStateOf(profile.photoUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PlumSurface,
        title = { Text("Edit Profile", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle (no @)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { if (it.length <= 240) bio = it }, label = { Text("Bio") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = photoUrl, onValueChange = { photoUrl = it }, label = { Text("Avatar HTTPS URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, handle, bio, photoUrl.ifBlank { null }) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
            ) { Text("Save") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
