package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val verified: Boolean = false,
    val liveEligible: Boolean = false,
    val monetizationStatus: String = "ineligible",
    val suspended: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val totalViews: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val coinBalance: Long = 0L,
    val earningsPendingUsd: Double = 0.0,
    val earningsAvailableUsd: Double = 0.0,
    val totalEarningsUsd: Double = 0.0,
    val accountRole: String = "user",
    val monetizationStatus: String = "ineligible",
    val payoutMethod: String = "none",
    val payoutAccountLabel: String = "",
    val payoutVerified: Boolean = false,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val creatorAvatar: String = "",
    val creatorVerified: Boolean = false,
    val videoUri: String = "",
    val thumbnailUri: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val visibility: String = "public",
    val status: String = "active",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatar: String = "",
    val authorVerified: Boolean = false,
    val text: String = "",
    val parentCommentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetUserId: String = "",
    val followerName: String = "",
    val followerHandle: String = "",
    val targetName: String = "",
    val targetHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val type: String = "announcement",
    val title: String = "",
    val body: String = "",
    val readFlag: Boolean = false,
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveSession(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostHandle: String = "",
    val hostAvatar: String = "",
    val hostVerified: Boolean = false,
    val title: String = "",
    val category: String = "Music",
    val status: String = "live",
    val viewerCount: Long = 0L,
    val giftsCoinsTotal: Long = 0L,
    val providerName: String = "External RTMP/WebRTC",
    val streamChannelId: String = "",
    val playbackUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveMessage(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val messageType: String = "chat",
    val text: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val giftCoins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VirtualGift(
    @DocumentId val id: String = "",
    val name: String = "",
    val iconKey: String = "star",
    val coinPrice: Long = 10L,
    val active: Boolean = true,
    val accentHex: String = "#9B4DFF",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val sessionId: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val quantity: Long = 1L,
    val totalCoins: Long = 0L,
    val status: String = "pending_verification",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FinancialTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "coin_purchase",
    val amountCoins: Long = 0L,
    val amountUsd: Double = 0.0,
    val direction: String = "credit",
    val status: String = "pending_verification",
    val reference: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CreatorEarning(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val sourceType: String = "live_gift",
    val sourceId: String = "",
    val grossCoins: Long = 0L,
    val sharePercent: Long = 50L,
    val creatorUsd: Double = 0.0,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val amountUsd: Double = 0.0,
    val method: String = "paypal",
    val accountLabel: String = "",
    val accountRef: String = "",
    val status: String = "pending",
    val paymentReference: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "video",
    val targetId: String = "",
    val targetOwnerId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "open",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "global",
    val minWithdrawalUsd: Double = 20.0,
    val creatorRevenueSharePercent: Long = 50L,
    val coinUsdRate: Double = TIKTOK_DEFAULT_COIN_USD_RATE,
    val minFollowersForLive: Long = 100L,
    val minViewsForMonetization: Long = 1000L,
    val maintenanceMode: Boolean = false,
    val streamingProvider: String = "Not configured (Agora / LiveKit / Mux)",
    val announcementText: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

const val TIKTOK_DEFAULT_COIN_USD_RATE: Double = 0.0143

data class CoinPack(
    val coins: Long,
    val mobileUsd: Double,
    val webUsd: Double,
    val badge: String? = null,
) {
    fun priceUsd(coinUsdRate: Double, useWebRate: Boolean): Double {
        val isDefaultRate = kotlin.math.abs(coinUsdRate - TIKTOK_DEFAULT_COIN_USD_RATE) < 0.0005
        return if (isDefaultRate) {
            if (useWebRate) webUsd else mobileUsd
        } else {
            val base = coins * coinUsdRate
            val factor = if (useWebRate && mobileUsd > 0.0) (webUsd / mobileUsd) else 1.0
            kotlin.math.round(base * factor * 100.0) / 100.0
        }
    }
}

val TIKTOK_COIN_PACKS: List<CoinPack> = listOf(
    CoinPack(coins = 70L, mobileUsd = 0.99, webUsd = 0.74),
    CoinPack(coins = 350L, mobileUsd = 4.99, webUsd = 3.70),
    CoinPack(coins = 700L, mobileUsd = 9.99, webUsd = 7.40, badge = "Popular"),
    CoinPack(coins = 1_400L, mobileUsd = 19.99, webUsd = 14.80),
    CoinPack(coins = 3_500L, mobileUsd = 49.99, webUsd = 37.00),
    CoinPack(coins = 7_000L, mobileUsd = 99.99, webUsd = 74.00, badge = "Best"),
    CoinPack(coins = 17_500L, mobileUsd = 219.99, webUsd = 185.00, badge = "Bulk"),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
