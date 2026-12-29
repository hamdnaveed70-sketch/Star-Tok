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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AdminSettings
import com.example.data.LiveSession
import com.example.data.UiState
import com.example.data.VirtualGift
import com.example.ui.components.CoinBadge
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StarTokEmptyState
import com.example.ui.components.StarTokVideoPlayer
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(
    viewModel: StarTokViewModel,
) {
    val sessionsState by viewModel.liveSessions.collectAsStateWithLifecycle()
    val profileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val accountState by viewModel.myAccount.collectAsStateWithLifecycle()
    val settingsState by viewModel.adminSettings.collectAsStateWithLifecycle()
    val giftsState by viewModel.gifts.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeLiveMessages.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val myProfile = (profileState as? UiState.Success)?.data
    val myAccount = (accountState as? UiState.Success)?.data
    val settings = (settingsState as? UiState.Success)?.data ?: AdminSettings()
    val canGoLive = isAdmin || (myProfile?.liveEligible == true)

    var activeSession by remember { mutableStateOf<LiveSession?>(null) }
    var showGoLiveDialog by remember { mutableStateOf(false) }
    var showGiftSheet by remember { mutableStateOf(false) }

    val selected = activeSession
    if (selected != null) {
        DisposableEffect(selected.id) {
            viewModel.selectLiveSession(selected.id)
            onDispose { viewModel.selectLiveSession(null) }
        }

        val freshSession = (sessionsState as? UiState.Success)?.data?.firstOrNull { it.id == selected.id } ?: selected
        var chatInput by remember { mutableStateOf("") }
        val isHostOrAdmin = freshSession.hostId == viewModel.currentUserId || isAdmin

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // Stream viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.1f)
                    .background(PlumSurface),
            ) {
                if (freshSession.playbackUrl.isNotBlank()) {
                    StarTokVideoPlayer(
                        videoUri = freshSession.playbackUrl,
                        thumbnailUri = "",
                        isActive = freshSession.status == "live",
                        isMuted = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val previewBg = if (LocalInspectionMode.current) painterResource(R.drawable.img_startok_auth_bg) else null
                    AsyncImage(
                        model = R.drawable.img_startok_auth_bg,
                        contentDescription = null,
                        placeholder = previewBg,
                        error = previewBg,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(48.dp))
                        Text(
                            text = "External Stream Provider Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Provider: ${freshSession.providerName}. Attach an HLS/RTMP playback URL or connect Agora/LiveKit/Mux.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }

                // Top overlay bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ObsidianBlack.copy(alpha = 0.72f))
                            .padding(end = 12.dp, top = 4.dp, bottom = 4.dp, start = 4.dp),
                    ) {
                        IconButton(
                            onClick = { activeSession = null },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        CreatorAvatar(
                            photoUrl = freshSession.hostAvatar,
                            displayName = freshSession.hostName,
                            size = 34.dp,
                            borderColor = NeonMagenta,
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = freshSession.hostName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (freshSession.hostVerified) VerifiedBadge(size = 13.dp)
                            }
                            Text(
                                text = "@${freshSession.hostHandle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(text = freshSession.status, color = statusColor(freshSession.status))
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.People, contentDescription = "Viewers", tint = NeonCyan, modifier = Modifier.size(14.dp))
                                Text(formatCompactCount(freshSession.viewerCount), style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }

                if (isHostOrAdmin && freshSession.status == "live") {
                    Button(
                        onClick = { viewModel.endLive(freshSession.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .testTag("end_live_button"),
                    ) {
                        Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("End LIVE")
                    }
                }
            }

            // Live chat + gifts panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.9f)
                    .background(PlumSurface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = freshSession.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    CoinBadge(coins = myAccount?.coinBalance ?: 0L)
                }
                Spacer(Modifier.height(6.dp))

                when (val msgState = messagesState) {
                    is UiState.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricPurple)
                    }
                    is UiState.Error -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(msgState.message, color = TextSecondary)
                    }
                    is UiState.Success -> {
                        if (msgState.data.isEmpty()) {
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("LIVE chat is quiet. Say hello!", color = TextMuted)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(msgState.data, key = { it.id }) { msg ->
                                    val isGift = msg.messageType == "gift"
                                    Surface(
                                        color = if (isGift) NeonGold.copy(alpha = 0.14f) else PlumSurfaceElevated,
                                        border = if (isGift) BorderStroke(1.dp, NeonGold.copy(alpha = 0.4f)) else null,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "@${msg.senderHandle}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isGift) NeonGold else NeonCyan,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { if (it.length <= 240) chatInput = it },
                        placeholder = { Text("Send LIVE message…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_chat_input"),
                    )
                    IconButton(
                        onClick = { showGiftSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NeonGold.copy(alpha = 0.22f))
                            .testTag("open_gift_sheet_button"),
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = "Send gift", tint = NeonGold)
                    }
                    IconButton(
                        onClick = {
                            if (chatInput.isNotBlank()) {
                                viewModel.sendLiveChat(freshSession.id, chatInput)
                                chatInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElectricPurple)
                            .testTag("send_live_chat_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = Color.White)
                    }
                }
            }
        }

        if (showGiftSheet) {
            LiveGiftSheet(
                giftsState = giftsState,
                onDismiss = { showGiftSheet = false },
                onSendGift = { gift, qty ->
                    viewModel.sendGift(
                        recipientId = freshSession.hostId,
                        recipientName = freshSession.hostName,
                        sessionId = freshSession.id,
                        gift = gift,
                        quantity = qty,
                    )
                    showGiftSheet = false
                },
            )
        }
        return
    }

    // LIVE Lobby
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("LIVE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                CoinBadge(coins = myAccount?.coinBalance ?: 0L)
            }
        }

        item {
            Surface(
                color = PlumSurface,
                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.RadioButtonChecked, contentDescription = null, tint = NeonMagenta)
                        Text(
                            text = if (canGoLive) "You are eligible to host LIVE" else "LIVE hosting requires approval",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = "Streaming provider: ${settings.streamingProvider}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    if (canGoLive) {
                        NeonGradientButton(
                            text = "Start LIVE Session",
                            icon = Icons.Filled.LiveTv,
                            testTag = "start_live_button",
                            onClick = { showGoLiveDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Everyone can watch LIVE. An admin must grant LIVE access to your creator account (or reach ${settings.minFollowersForLive} followers) before hosting.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                    }
                }
            }
        }

        when (val state = sessionsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricPurple)
                }
            }
            is UiState.Error -> item {
                StarTokEmptyState(
                    icon = Icons.Filled.LiveTv,
                    title = "Could not load LIVE rooms",
                    message = state.message,
                )
            }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        StarTokEmptyState(
                            icon = Icons.Filled.LiveTv,
                            title = "No active LIVE streams",
                            message = "When eligible creators start a LIVE room, it will appear here in real time.",
                        )
                    }
                } else {
                    items(state.data, key = { it.id }) { session ->
                        Surface(
                            color = PlumSurface,
                            border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.28f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeSession = session },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CreatorAvatar(
                                    photoUrl = session.hostAvatar,
                                    displayName = session.hostName,
                                    size = 52.dp,
                                    borderColor = NeonMagenta,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        StatusPill(text = session.status, color = statusColor(session.status))
                                        Text(session.category, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    }
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text("@${session.hostHandle}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        if (session.hostVerified) VerifiedBadge(size = 13.dp)
                                    }
                                }
                                Text(
                                    text = "${formatCompactCount(session.viewerCount)} watching",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoLiveDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Music") }
        var playbackUrl by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showGoLiveDialog = false },
            containerColor = PlumSurface,
            title = { Text("Go LIVE", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 100) title = it },
                        label = { Text("Stream title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { if (it.length <= 40) category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = playbackUrl,
                        onValueChange = { playbackUrl = it },
                        label = { Text("HLS/MP4 Playback URL (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Connect Agora, LiveKit, or Mux backend tokens to broadcast live camera video.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startLive(
                            title = title.ifBlank { "StarTok LIVE" },
                            category = category,
                            playbackUrl = playbackUrl.ifBlank { null },
                            providerName = settings.streamingProvider,
                            onCreated = { showGoLiveDialog = false },
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                ) {
                    Text("Go LIVE")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showGoLiveDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveGiftSheet(
    giftsState: UiState<List<VirtualGift>>,
    onDismiss: () -> Unit,
    onSendGift: (VirtualGift, Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quantity by remember { mutableLongStateOf(1L) }

    val previewGift = if (LocalInspectionMode.current) painterResource(R.drawable.img_gift_showcase) else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlumSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Virtual Gift Store", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1L, 5L, 10L).forEach { q ->
                        Surface(
                            color = if (quantity == q) ElectricPurple else PlumSurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { quantity = q },
                        ) {
                            Text(
                                text = "×$q",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            Text(
                text = "Gifts are recorded as pending_verification so coin debits and creator earnings are settled only by your secure backend.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            when (giftsState) {
                is UiState.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricPurple)
                }
                is UiState.Error -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(giftsState.message, color = TextSecondary)
                }
                is UiState.Success -> {
                    if (giftsState.data.isEmpty()) {
                        StarTokEmptyState(
                            icon = Icons.Filled.CardGiftcard,
                            title = "Gift catalog is empty",
                            message = "Admins can create and price virtual gifts from the Admin Panel.",
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(120.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(giftsState.data, key = { it.id }) { gift ->
                                Surface(
                                    color = PlumSurfaceElevated,
                                    border = BorderStroke(1.dp, NeonGold.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.clickable { onSendGift(gift, quantity) },
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AsyncImage(
                                            model = R.drawable.img_gift_showcase,
                                            contentDescription = gift.name,
                                            placeholder = previewGift,
                                            error = previewGift,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(14.dp)),
                                        )
                                        Text(
                                            text = gift.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${gift.coinPrice * quantity} coins",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonGold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
