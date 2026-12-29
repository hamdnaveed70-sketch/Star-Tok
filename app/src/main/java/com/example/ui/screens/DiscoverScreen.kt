package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.VideoPost
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.StarTokEmptyState
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlumSurface
import com.example.ui.theme.PlumSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StarTokViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    viewModel: StarTokViewModel,
    onOpenFeed: () -> Unit,
) {
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val followingState by viewModel.following.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("all") }

    val followingIds = remember(followingState) {
        (followingState as? UiState.Success)?.data?.map { it.targetUserId }?.toSet() ?: emptySet()
    }
    val allVideos = (videosState as? UiState.Success)?.data ?: emptyList()
    val allProfiles = (profilesState as? UiState.Success)?.data ?: emptyList()

    val trendingTags = remember(allVideos) {
        allVideos
            .flatMap { it.hashtags }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
    }

    val matchedVideos = remember(allVideos, query) {
        val q = query.trim().lowercase().removePrefix("#")
        if (q.isEmpty()) allVideos
        else allVideos.filter {
            it.caption.lowercase().contains(q) ||
                it.creatorHandle.lowercase().contains(q) ||
                it.creatorName.lowercase().contains(q) ||
                it.hashtags.any { tag -> tag.lowercase().contains(q) }
        }
    }

    val matchedCreators = remember(allProfiles, query) {
        val q = query.trim().lowercase().removePrefix("@")
        if (q.isEmpty()) allProfiles
        else allProfiles.filter {
            it.displayName.lowercase().contains(q) ||
                it.handle.lowercase().contains(q) ||
                it.bio.lowercase().contains(q)
        }
    }

    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_startok_discover_banner) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Discover",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search creators, captions, or #hashtags") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search", tint = NeonCyan)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input"),
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.2f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(PlumSurface),
            ) {
                AsyncImage(
                    model = R.drawable.img_startok_discover_banner,
                    contentDescription = "Discover spotlight",
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ObsidianBlack.copy(alpha = 0.88f),
                                    ObsidianBlack.copy(alpha = 0.25f),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "STARTOK SPOTLIGHT",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${allVideos.size} live reels · ${allProfiles.size} creators",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Every search result pulls directly from Cloud Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All", "creators" to "Creators", "videos" to "Videos").forEach { (key, label) ->
                    FilterChip(
                        selected = activeFilter == key,
                        onClick = { activeFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple.copy(alpha = 0.35f),
                            selectedLabelColor = TextPrimary,
                        ),
                    )
                }
            }
        }

        if (trendingTags.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Trending Hashtags",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        trendingTags.forEach { (tag, count) ->
                            Surface(
                                color = PlumSurfaceElevated,
                                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable { query = "#$tag" },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.Tag, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                    Text(tag, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    Text("($count)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (videosState is UiState.Loading || profilesState is UiState.Loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricPurple)
                }
            }
        }

        if (activeFilter == "all" || activeFilter == "creators") {
            item {
                Text(
                    text = "Creators (${matchedCreators.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            if (matchedCreators.isEmpty()) {
                item {
                    StarTokEmptyState(
                        icon = Icons.Filled.Search,
                        title = "No matching creators",
                        message = "Try a different handle or display name.",
                    )
                }
            } else {
                items(matchedCreators, key = { "creator_${it.userId}" }) { profile ->
                    DiscoverCreatorRow(
                        profile = profile,
                        isMine = profile.userId == viewModel.currentUserId,
                        isFollowing = followingIds.contains(profile.userId),
                        onToggleFollow = {
                            viewModel.toggleFollow(profile, followingIds.contains(profile.userId))
                        },
                    )
                }
            }
        }

        if (activeFilter == "all" || activeFilter == "videos") {
            item {
                Text(
                    text = "Videos (${matchedVideos.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            if (matchedVideos.isEmpty()) {
                item {
                    StarTokEmptyState(
                        icon = Icons.Filled.PlayArrow,
                        title = "No matching videos",
                        message = "Publish a video or adjust your search query.",
                    )
                }
            } else {
                items(matchedVideos, key = { "vid_${it.id}" }) { video ->
                    DiscoverVideoCard(video = video, onClick = onOpenFeed)
                }
            }
        }
    }
}

@Composable
private fun DiscoverCreatorRow(
    profile: PublicProfile,
    isMine: Boolean,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
) {
    Surface(
        color = PlumSurface,
        border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CreatorAvatar(
                photoUrl = profile.photoUrl,
                displayName = profile.displayName,
                size = 48.dp,
                borderColor = if (profile.verified) NeonCyan else ElectricPurple,
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (profile.verified) VerifiedBadge(size = 15.dp)
                }
                Text(
                    text = "@${profile.handle} · ${formatCompactCount(profile.followersCount)} followers",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            if (!isMine) {
                if (isFollowing) {
                    OutlinedButton(onClick = onToggleFollow) {
                        Text("Following")
                    }
                } else {
                    Button(
                        onClick = onToggleFollow,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                    ) {
                        Text("Follow")
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverVideoCard(
    video: VideoPost,
    onClick: () -> Unit,
) {
    Surface(
        color = PlumSurface,
        border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.18f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(96.dp)
                    .clip(RoundedCornerShape(12.dp))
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
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(32.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "@${video.creatorHandle}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                    )
                    if (video.creatorVerified) VerifiedBadge(size = 14.dp)
                }
                Text(
                    text = video.caption.ifBlank { "Untitled StarTok video" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (video.hashtags.isNotEmpty()) {
                    Text(
                        text = video.hashtags.take(4).joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${formatCompactCount(video.viewsCount)} views · ${formatCompactCount(video.likesCount)} likes",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}
