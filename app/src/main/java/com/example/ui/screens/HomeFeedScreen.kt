package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.VideoComment
import com.example.data.VideoPost
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.ReportDialog
import com.example.ui.components.StarTokEmptyState
import com.example.ui.components.StarTokLogoWordmark
import com.example.ui.components.StarTokVideoPlayer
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeFeedScreen(
    viewModel: StarTokViewModel,
    onNavigateToUpload: () -> Unit,
    onNavigateToLive: () -> Unit,
) {
    val context = LocalContext.current
    val videosState by viewModel.publicVideos.collectAsStateWithLifecycle()
    val followingState by viewModel.following.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val commentsState by viewModel.activeComments.collectAsStateWithLifecycle()

    val followingIds = remember(followingState) {
        (followingState as? UiState.Success)?.data?.map { it.targetUserId }?.toSet() ?: emptySet()
    }
    val profilesMap = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }

    var feedTab by remember { mutableStateOf("for_you") }
    var isMuted by remember { mutableStateOf(false) }
    var commentTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var reportTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var viewedVideoIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        when (val state = videosState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricPurple)
                }
            }
            is UiState.Error -> {
                StarTokEmptyState(
                    icon = Icons.Filled.PlayCircle,
                    title = "Could not load feed",
                    message = state.message,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            is UiState.Success -> {
                val filteredVideos = remember(state.data, feedTab, followingIds) {
                    if (feedTab == "following") {
                        state.data.filter { followingIds.contains(it.userId) }
                    } else {
                        state.data
                    }
                }

                if (filteredVideos.isEmpty()) {
                    StarTokEmptyState(
                        icon = Icons.Filled.PlayCircle,
                        title = if (feedTab == "following") "No videos from creators you follow" else "No StarTok videos yet",
                        message = if (feedTab == "following") {
                            "Follow creators in Discover to build your personal feed."
                        } else {
                            "Be the first creator to publish a real vertical video to StarTok."
                        },
                        actionLabel = "Upload Video",
                        onAction = onNavigateToUpload,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { filteredVideos.size })
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_video_pager"),
                    ) { page ->
                        val video = filteredVideos[page]
                        val isActive = pagerState.currentPage == page
                        val isLiked = likedIds.contains(video.id)
                        val isMine = video.userId == viewModel.currentUserId
                        val isFollowing = followingIds.contains(video.userId)

                        LaunchedEffect(video.id, isActive) {
                            if (isActive) {
                                viewModel.checkVideoLiked(video.id)
                                if (!viewedVideoIds.contains(video.id)) {
                                    viewedVideoIds = viewedVideoIds + video.id
                                    viewModel.recordView(video)
                                }
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            StarTokVideoPlayer(
                                videoUri = video.videoUri,
                                thumbnailUri = video.thumbnailUri,
                                isActive = isActive,
                                isMuted = isMuted,
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Bottom gradient for legible captions
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                ObsidianBlack.copy(alpha = 0.72f),
                                                ObsidianBlack.copy(alpha = 0.94f),
                                            )
                                        )
                                    ),
                            )

                            // Right action rail
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(contentAlignment = Alignment.BottomCenter) {
                                    CreatorAvatar(
                                        photoUrl = video.creatorAvatar,
                                        displayName = video.creatorName,
                                        size = 48.dp,
                                        borderColor = if (video.creatorVerified) NeonCyan else ElectricPurple,
                                    )
                                    if (!isMine && !isFollowing) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(NeonMagenta)
                                                .border(1.5.dp, Color.White, CircleShape)
                                                .clickable {
                                                    val target = profilesMap[video.userId] ?: PublicProfile(
                                                        userId = video.userId,
                                                        handle = video.creatorHandle,
                                                        displayName = video.creatorName,
                                                        photoUrl = video.creatorAvatar,
                                                    )
                                                    viewModel.toggleFollow(target, false)
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Follow creator",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }

                                FeedRailAction(
                                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    tint = if (isLiked) NeonMagenta else Color.White,
                                    countText = formatCompactCount(video.likesCount),
                                    contentDescription = "Like video",
                                    testTag = "like_button_${video.id}",
                                    onClick = { viewModel.toggleLike(video) },
                                )
                                FeedRailAction(
                                    icon = Icons.Filled.ChatBubble,
                                    tint = Color.White,
                                    countText = formatCompactCount(video.commentsCount),
                                    contentDescription = "Comments",
                                    testTag = "comment_button_${video.id}",
                                    onClick = {
                                        viewModel.selectVideoForComments(video.id)
                                        commentTargetVideo = video
                                    },
                                )
                                FeedRailAction(
                                    icon = Icons.Filled.Share,
                                    tint = Color.White,
                                    countText = formatCompactCount(video.sharesCount),
                                    contentDescription = "Share video",
                                    testTag = "share_button_${video.id}",
                                    onClick = {
                                        viewModel.recordShare(video)
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Watch @${video.creatorHandle} on StarTok: ${video.caption} ${video.videoUri}"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share StarTok Video"))
                                    },
                                )
                                FeedRailAction(
                                    icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    tint = Color.White,
                                    countText = if (isMuted) "Muted" else "Sound",
                                    contentDescription = "Toggle audio",
                                    testTag = "mute_button",
                                    onClick = { isMuted = !isMuted },
                                )
                                IconButton(
                                    onClick = { reportTargetVideo = video },
                                    modifier = Modifier.testTag("report_video_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flag,
                                        contentDescription = "Report video",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            // Bottom-left caption & creator info
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth(0.78f)
                                    .padding(start = 16.dp, bottom = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "@${video.creatorHandle}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (video.creatorVerified) VerifiedBadge(size = 16.dp)
                                    if (!isMine && isFollowing) {
                                        Surface(
                                            color = PlumSurfaceElevated.copy(alpha = 0.8f),
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.4f)),
                                            modifier = Modifier.clickable {
                                                val target = profilesMap[video.userId] ?: PublicProfile(
                                                    userId = video.userId,
                                                    handle = video.creatorHandle,
                                                    displayName = video.creatorName,
                                                )
                                                viewModel.toggleFollow(target, true)
                                            },
                                        ) {
                                            Text(
                                                text = "Following",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                if (video.caption.isNotBlank()) {
                                    Text(
                                        text = video.caption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                if (video.hashtags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        video.hashtags.take(5).forEach { tag ->
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonCyan,
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RemoveRedEye,
                                        contentDescription = "Views",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${formatCompactCount(video.viewsCount)} views",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top overlay header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StarTokLogoWordmark(compact = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FeedTabChip(
                    label = "Following",
                    selected = feedTab == "following",
                    onClick = { feedTab = "following" },
                )
                FeedTabChip(
                    label = "For You",
                    selected = feedTab == "for_you",
                    onClick = { feedTab = "for_you" },
                )
            }
            Surface(
                color = NeonMagenta.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, NeonMagenta),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .clickable(onClick = onNavigateToLive)
                    .testTag("home_live_chip"),
            ) {
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonMagenta,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }

    // Comments modal bottom sheet
    commentTargetVideo?.let { video ->
        CommentsBottomSheet(
            video = video,
            commentsState = commentsState,
            onDismiss = {
                commentTargetVideo = null
                viewModel.selectVideoForComments(null)
            },
            onSendComment = { text, parentId ->
                viewModel.postComment(video, text, parentId)
            },
        )
    }

    // Report dialog
    reportTargetVideo?.let { video ->
        ReportDialog(
            targetType = "video",
            targetLabel = "@${video.creatorHandle}: ${video.caption.ifBlank { "Video" }}",
            onDismiss = { reportTargetVideo = null },
            onSubmit = { reason, details ->
                viewModel.submitReport(
                    targetType = "video",
                    targetId = video.id,
                    targetOwnerId = video.userId,
                    reason = reason,
                    details = details,
                )
            },
        )
    }
}

@Composable
private fun FeedTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (selected) NeonCyan else Color.Transparent),
            )
        }
    }
}

@Composable
private fun FeedRailAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    countText: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.38f))
                .testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = countText,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    video: VideoPost,
    commentsState: UiState<List<VideoComment>>,
    onDismiss: () -> Unit,
    onSendComment: (String, String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<VideoComment?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlumSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "Comments (${video.commentsCount})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(Modifier.height(10.dp))

            when (commentsState) {
                is UiState.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricPurple)
                }
                is UiState.Error -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(commentsState.message, color = TextSecondary)
                }
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No comments yet. Start the conversation!", color = TextMuted)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(commentsState.data, key = { it.id }) { comment ->
                                Surface(
                                    color = if (comment.parentCommentId.isNotBlank()) PlumSurfaceElevated.copy(alpha = 0.65f) else PlumSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = if (comment.parentCommentId.isNotBlank()) 24.dp else 0.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CreatorAvatar(
                                            photoUrl = comment.authorAvatar,
                                            displayName = comment.authorName,
                                            size = 34.dp,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = "@${comment.authorHandle}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                )
                                                if (comment.authorVerified) VerifiedBadge(size = 13.dp)
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary,
                                            )
                                            TextButton(
                                                onClick = { replyingTo = comment },
                                                contentPadding = PaddingValues(0.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Reply,
                                                    contentDescription = "Reply",
                                                    tint = NeonCyan,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Reply", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            replyingTo?.let { parent ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Replying to @${parent.authorHandle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                    )
                    TextButton(onClick = { replyingTo = null }) {
                        Text("Cancel", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 400) text = it },
                    placeholder = { Text("Write a comment…") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input"),
                )
                IconButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onSendComment(text, replyingTo?.id)
                            text = ""
                            replyingTo = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElectricPurple)
                        .testTag("send_comment_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = Color.White)
                }
            }
        }
    }
}
