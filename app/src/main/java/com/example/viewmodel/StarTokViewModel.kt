package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminSettings
import com.example.data.CreatorEarning
import com.example.data.FinancialTransaction
import com.example.data.FollowEdge
import com.example.data.GiftTransaction
import com.example.data.LiveMessage
import com.example.data.LiveSession
import com.example.data.ModerationReport
import com.example.data.NotificationItem
import com.example.data.PublicProfile
import com.example.data.StarTokRepository
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.VideoComment
import com.example.data.VideoPost
import com.example.data.VirtualGift
import com.example.data.WithdrawalRequest
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StarTokViewModel(
    private val repository: StarTokRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val currentUserPhotoUrl: String,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

    private val _selectedVideoForComments = MutableStateFlow<String?>(null)
    private val _selectedLiveSessionId = MutableStateFlow<String?>(null)

    private fun <T> Flow<T>.toUiState(tag: String, fallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("StarTokVM", "Error in $tag", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, fallback)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val myProfile: StateFlow<UiState<PublicProfile?>> =
        repository.observeMyPublicProfile(currentUserId).toUiState("myProfile", "Unable to load profile.")

    val myAccount: StateFlow<UiState<UserAccount?>> =
        repository.observeMyAccount(currentUserId).toUiState("myAccount", "Unable to load account.")

    val publicProfiles: StateFlow<UiState<List<PublicProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeAllPublicProfiles(currentUserId, includeSuspended = admin)
        }.toUiState("publicProfiles", "Unable to load creators.")

    val publicVideos: StateFlow<UiState<List<VideoPost>>> =
        repository.observePublicVideos(currentUserId).toUiState("publicVideos", "Unable to load feed.")

    val myVideos: StateFlow<UiState<List<VideoPost>>> =
        repository.observeMyVideos(currentUserId).toUiState("myVideos", "Unable to load your videos.")

    val following: StateFlow<UiState<List<FollowEdge>>> =
        repository.observeFollowing(currentUserId).toUiState("following", "Unable to load following.")

    val followers: StateFlow<UiState<List<FollowEdge>>> =
        repository.observeFollowers(currentUserId).toUiState("followers", "Unable to load followers.")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).toUiState("notifications", "Unable to load notifications.")

    val liveSessions: StateFlow<UiState<List<LiveSession>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeLiveSessions(currentUserId, includeEnded = admin)
        }.toUiState("liveSessions", "Unable to load LIVE streams.")

    val gifts: StateFlow<UiState<List<VirtualGift>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeGifts(currentUserId, includeInactive = admin)
        }.toUiState("gifts", "Unable to load gift store.")

    val mySentGifts: StateFlow<UiState<List<GiftTransaction>>> =
        repository.observeMySentGifts(currentUserId).toUiState("sentGifts", "Unable to load sent gifts.")

    val myReceivedGifts: StateFlow<UiState<List<GiftTransaction>>> =
        repository.observeMyReceivedGifts(currentUserId).toUiState("receivedGifts", "Unable to load received gifts.")

    val myTransactions: StateFlow<UiState<List<FinancialTransaction>>> =
        repository.observeMyTransactions(currentUserId).toUiState("myTransactions", "Unable to load transactions.")

    val myEarnings: StateFlow<UiState<List<CreatorEarning>>> =
        repository.observeMyEarnings(currentUserId).toUiState("myEarnings", "Unable to load earnings.")

    val myWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeMyWithdrawals(currentUserId).toUiState("myWithdrawals", "Unable to load withdrawals.")

    val adminSettings: StateFlow<UiState<AdminSettings>> =
        repository.observeAdminSettings(currentUserId).toUiState("adminSettings", "Unable to load settings.")

    val activeComments: StateFlow<UiState<List<VideoComment>>> =
        _selectedVideoForComments.flatMapLatest { videoId ->
            if (videoId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(videoId, currentUserId)
        }.toUiState("activeComments", "Unable to load comments.")

    val activeLiveMessages: StateFlow<UiState<List<LiveMessage>>> =
        _selectedLiveSessionId.flatMapLatest { sessionId ->
            if (sessionId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeLiveMessages(sessionId, currentUserId)
        }.toUiState("activeLiveMessages", "Unable to load LIVE chat.")

    // Admin-only streams
    val adminAllVideos: StateFlow<UiState<List<VideoPost>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllVideosAdmin(currentUserId)
        }.toUiState("adminVideos", "Unable to load videos for moderation.")

    val adminAllReports: StateFlow<UiState<List<ModerationReport>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllReportsAdmin(currentUserId)
        }.toUiState("adminReports", "Unable to load reports.")

    val adminAllWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllWithdrawalsAdmin(currentUserId)
        }.toUiState("adminWithdrawals", "Unable to load withdrawals.")

    val adminAllTransactions: StateFlow<UiState<List<FinancialTransaction>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else repository.observeAllTransactionsAdmin(currentUserId)
        }.toUiState("adminTransactions", "Unable to load transactions.")

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val result = repository.ensureUserBootstrapped(
                uid = currentUserId,
                email = currentUserEmail,
                displayName = currentUserDisplayName,
                photoUrl = currentUserPhotoUrl,
            )
            result.onSuccess { admin ->
                _isAdmin.value = admin
            }.onFailure { err ->
                _bannerMessage.value = friendlyFirestoreMessage(err, "Failed to initialize account.")
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showMessage(message: String) {
        _bannerMessage.value = message
    }

    fun selectVideoForComments(videoId: String?) {
        _selectedVideoForComments.value = videoId
    }

    fun selectLiveSession(sessionId: String?) {
        _selectedLiveSessionId.value = sessionId
    }

    fun checkVideoLiked(videoId: String) {
        if (videoId.isBlank() || _likedVideoIds.value.contains(videoId)) return
        viewModelScope.launch {
            if (repository.isVideoLiked(videoId, currentUserId)) {
                _likedVideoIds.value = _likedVideoIds.value + videoId
            }
        }
    }

    fun currentProfileOrDefault(): PublicProfile {
        val loaded = (myProfile.value as? UiState.Success)?.data
        return loaded ?: PublicProfile(
            userId = currentUserId,
            handle = currentUserEmail.substringBefore("@").ifBlank { "creator" },
            displayName = currentUserDisplayName.ifBlank { "StarTok Creator" },
            photoUrl = currentUserPhotoUrl,
        )
    }

    private fun runAction(successMessage: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    if (!successMessage.isNullOrBlank()) _bannerMessage.value = successMessage
                }.onFailure { err ->
                    _bannerMessage.value = friendlyFirestoreMessage(err, "Action failed. Please try again.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, photoUrl: String?) {
        runAction("Profile updated.") {
            repository.updateProfile(displayName, handle, bio, photoUrl)
        }
    }

    fun publishVideo(
        videoUri: String,
        thumbnailUri: String?,
        caption: String,
        hashtagsRaw: String,
        visibility: String,
        onPublished: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.publishVideo(
                    profile = currentProfileOrDefault(),
                    videoUri = videoUri,
                    thumbnailUri = thumbnailUri,
                    caption = caption,
                    hashtagsRaw = hashtagsRaw,
                    visibility = visibility,
                )
                res.onSuccess {
                    _bannerMessage.value = "Video published to StarTok."
                    onPublished()
                }.onFailure { err ->
                    _bannerMessage.value = friendlyFirestoreMessage(err, "Could not publish video.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateVideoDetails(videoId: String, caption: String, hashtagsRaw: String, visibility: String) {
        runAction("Video details updated.") {
            repository.updateVideoDetails(videoId, caption, hashtagsRaw, visibility)
        }
    }

    fun deleteVideo(videoId: String) {
        runAction("Video deleted.") {
            repository.deleteVideo(videoId)
        }
    }

    fun toggleLike(video: VideoPost) {
        viewModelScope.launch {
            val res = repository.toggleLike(video, currentProfileOrDefault().displayName)
            res.onSuccess { liked ->
                _likedVideoIds.value = if (liked) {
                    _likedVideoIds.value + video.id
                } else {
                    _likedVideoIds.value - video.id
                }
            }.onFailure { err ->
                _bannerMessage.value = friendlyFirestoreMessage(err, "Could not update like.")
            }
        }
    }

    fun recordShare(video: VideoPost) {
        runAction {
            repository.recordShare(video)
        }
    }

    fun recordView(video: VideoPost) {
        viewModelScope.launch {
            repository.recordView(video)
        }
    }

    fun postComment(video: VideoPost, text: String, parentCommentId: String? = null) {
        runAction("Comment posted.") {
            repository.postComment(video, currentProfileOrDefault(), text, parentCommentId)
        }
    }

    fun toggleFollow(target: PublicProfile, isCurrentlyFollowing: Boolean) {
        runAction(if (isCurrentlyFollowing) "Unfollowed @${target.handle}" else "Following @${target.handle}") {
            repository.toggleFollow(currentProfileOrDefault(), target, isCurrentlyFollowing)
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun submitReport(targetType: String, targetId: String, targetOwnerId: String?, reason: String, details: String) {
        runAction("Report submitted for moderation review.") {
            repository.submitReport(targetType, targetId, targetOwnerId, reason, details)
        }
    }

    fun startLive(title: String, category: String, playbackUrl: String?, providerName: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.startLiveSession(currentProfileOrDefault(), title, category, playbackUrl, providerName)
                res.onSuccess { id ->
                    _bannerMessage.value = "LIVE room created."
                    onCreated(id)
                }.onFailure { err ->
                    _bannerMessage.value = friendlyFirestoreMessage(err, "Only eligible creators or admins can start LIVE.")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun endLive(sessionId: String) {
        runAction("LIVE session ended.") {
            repository.endLiveSession(sessionId)
        }
    }

    fun sendLiveChat(sessionId: String, text: String, type: String = "chat") {
        runAction {
            repository.sendLiveMessage(sessionId, currentProfileOrDefault(), text, type)
        }
    }

    fun sendGift(recipientId: String, recipientName: String, sessionId: String?, gift: VirtualGift, quantity: Long) {
        runAction("Gift submitted (awaiting server verification).") {
            repository.submitGiftIntent(currentProfileOrDefault(), recipientId, recipientName, sessionId, gift, quantity)
        }
    }

    fun createCoinPurchaseIntent(coins: Long, amountUsd: Double) {
        val ref = "ORD-${System.currentTimeMillis()}"
        runAction("Coin order recorded as pending verification. Connect billing backend to settle.") {
            repository.createCoinPurchaseIntent(coins, amountUsd, ref)
        }
    }

    fun savePayoutPreference(method: String, accountLabel: String) {
        runAction("Payout preference saved.") {
            repository.savePayoutPreference(method, accountLabel)
        }
    }

    fun applyForMonetization() {
        runAction("Monetization application submitted for admin review.") {
            repository.applyForMonetization()
        }
    }

    fun requestWithdrawal(amountUsd: Double, method: String, accountLabel: String, accountRef: String, minUsd: Double) {
        runAction("Withdrawal request submitted as Pending.") {
            repository.requestWithdrawal(currentProfileOrDefault(), amountUsd, method, accountLabel, accountRef, minUsd)
        }
    }

    // --- ADMIN ---
    fun adminUpdateUserFlags(
        targetUserId: String,
        verified: Boolean,
        liveEligible: Boolean,
        monetizationStatus: String,
        suspended: Boolean,
    ) {
        runAction("Creator flags updated.") {
            repository.adminUpdateUserFlags(targetUserId, verified, liveEligible, monetizationStatus, suspended)
        }
    }

    fun adminModerateVideo(videoId: String, status: String) {
        runAction("Video marked $status.") {
            repository.adminModerateVideo(videoId, status)
        }
    }

    fun adminReviewReport(reportId: String, status: String, note: String) {
        runAction("Report updated to $status.") {
            repository.adminReviewReport(reportId, status, note)
        }
    }

    fun adminSaveGift(
        giftId: String?,
        name: String,
        iconKey: String,
        coinPrice: Long,
        accentHex: String,
        description: String,
        active: Boolean,
    ) {
        runAction("Virtual gift saved.") {
            repository.adminSaveGift(giftId, name, iconKey, coinPrice, accentHex, description, active)
        }
    }

    fun adminUpdateWithdrawal(
        withdrawal: WithdrawalRequest,
        newStatus: String,
        paymentReference: String,
        adminNote: String,
    ) {
        runAction("Withdrawal updated to $newStatus.") {
            repository.adminUpdateWithdrawal(withdrawal, newStatus, paymentReference, adminNote)
        }
    }

    fun adminSaveSettings(settings: AdminSettings) {
        runAction("Platform settings saved.") {
            repository.adminSaveSettings(settings)
        }
    }

    fun adminSendGlobalAnnouncement(title: String, body: String, allUserIds: List<String>) {
        runAction("Global announcement sent.") {
            repository.adminSendGlobalAnnouncement(title, body, allUserIds)
        }
    }
}
