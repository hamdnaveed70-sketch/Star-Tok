package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

private const val ADMIN_BOOTSTRAPPED_EMAIL = "hamdnaveed70@gmail.com"

class StarTokRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun cleanHandle(raw: String, fallbackUid: String): String {
        val cleaned = raw.lowercase().replace(Regex("[^a-z0-9_]"), "")
        return when {
            cleaned.length >= 2 -> cleaned.take(32)
            else -> "star_${fallbackUid.take(6).lowercase()}"
        }
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- BOOTSTRAP PROFILE & ADMIN CHECK ---
    suspend fun ensureUserBootstrapped(
        uid: String,
        email: String,
        displayName: String,
        photoUrl: String,
    ): Result<Boolean> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Active user mismatch." }

            val pubRef = db.collection("public_profiles").document(uid)
            val pubSnap = pubRef.get().await()
            val safeName = displayName.trim().ifBlank { "StarTok Creator" }.take(60)
            val safeHandle = cleanHandle(email.substringBefore("@").ifBlank { safeName }, uid)

            if (!pubSnap.exists()) {
                val pubMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "handle" to safeHandle,
                    "displayName" to safeName,
                    "bio" to "",
                    "verified" to false,
                    "liveEligible" to false,
                    "monetizationStatus" to "ineligible",
                    "suspended" to false,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "totalViews" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (photoUrl.isNotBlank() && photoUrl.length <= 500) {
                    pubMap["photoUrl"] = photoUrl
                }
                pubRef.set(pubMap).await()
            }

            val privRef = db.collection("users").document(uid)
            val privSnap = privRef.get().await()
            if (!privSnap.exists()) {
                val privMap = mapOf(
                    "userId" to uid,
                    "email" to email.take(160),
                    "coinBalance" to 0L,
                    "earningsPendingUsd" to 0.0,
                    "earningsAvailableUsd" to 0.0,
                    "totalEarningsUsd" to 0.0,
                    "accountRole" to "user",
                    "monetizationStatus" to "ineligible",
                    "payoutVerified" to false,
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                privRef.set(privMap).await()
            }

            val verifiedAdminByEmail = auth.currentUser?.let {
                it.email.equals(ADMIN_BOOTSTRAPPED_EMAIL, ignoreCase = true) && it.isEmailVerified
            } == true
            val adminDocExists = try {
                db.collection("admins").document(uid).get().await().exists()
            } catch (_: Exception) {
                false
            }
            Result.success(verifiedAdminByEmail || adminDocExists)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- STREAMS ---
    fun observeMyPublicProfile(uid: String): Flow<PublicProfile?> =
        db.collection("public_profiles").document(uid)
            .snapshots()
            .map { it.toObject(PublicProfile::class.java, estimate) }
            .logFirestoreErrors(OperationType.GET, "public_profiles/$uid", uid)

    fun observeMyAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserAccount::class.java, estimate) }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeAllPublicProfiles(uid: String, includeSuspended: Boolean): Flow<List<PublicProfile>> {
        val query: Query = if (includeSuspended) {
            db.collection("public_profiles")
        } else {
            db.collection("public_profiles").whereEqualTo("suspended", false)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(PublicProfile::class.java, estimate)
                    .sortedByDescending { it.followersCount }
            }
            .logFirestoreErrors(OperationType.LIST, "public_profiles", uid)
    }

    fun observePublicVideos(uid: String): Flow<List<VideoPost>> =
        db.collection("videos")
            .whereEqualTo("visibility", "public")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoPost::class.java, estimate)
                    .filter { it.status == "active" }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "videos", uid)

    fun observeMyVideos(uid: String): Flow<List<VideoPost>> =
        db.collection("videos")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoPost::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "videos", uid)

    fun observeAllVideosAdmin(uid: String): Flow<List<VideoPost>> =
        db.collection("videos")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoPost::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "videos", uid)

    fun observeComments(videoId: String, uid: String): Flow<List<VideoComment>> =
        db.collection("videos").document(videoId).collection("comments")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoComment::class.java, estimate)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "videos/$videoId/comments", uid)

    fun observeFollowing(uid: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("followerId", uid)
            .snapshots()
            .map { it.toObjects(FollowEdge::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "follows", uid)

    fun observeFollowers(uid: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("targetUserId", uid)
            .snapshots()
            .map { it.toObjects(FollowEdge::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "follows", uid)

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications", uid)

    fun observeLiveSessions(uid: String, includeEnded: Boolean): Flow<List<LiveSession>> {
        val query = if (includeEnded) {
            db.collection("live_sessions")
        } else {
            db.collection("live_sessions").whereEqualTo("status", "live")
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(LiveSession::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "live_sessions", uid)
    }

    fun observeLiveMessages(sessionId: String, uid: String): Flow<List<LiveMessage>> =
        db.collection("live_sessions").document(sessionId).collection("messages")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveMessage::class.java, estimate)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "live_sessions/$sessionId/messages", uid)

    fun observeGifts(uid: String, includeInactive: Boolean): Flow<List<VirtualGift>> {
        val query = if (includeInactive) {
            db.collection("gifts")
        } else {
            db.collection("gifts").whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(VirtualGift::class.java, estimate)
                    .sortedBy { it.coinPrice }
            }
            .logFirestoreErrors(OperationType.LIST, "gifts", uid)
    }

    fun observeMySentGifts(uid: String): Flow<List<GiftTransaction>> =
        db.collection("gift_transactions")
            .whereEqualTo("senderId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "gift_transactions", uid)

    fun observeMyReceivedGifts(uid: String): Flow<List<GiftTransaction>> =
        db.collection("gift_transactions")
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GiftTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "gift_transactions", uid)

    fun observeMyTransactions(uid: String): Flow<List<FinancialTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FinancialTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "transactions", uid)

    fun observeAllTransactionsAdmin(uid: String): Flow<List<FinancialTransaction>> =
        db.collection("transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(FinancialTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "transactions", uid)

    fun observeMyEarnings(uid: String): Flow<List<CreatorEarning>> =
        db.collection("creator_earnings")
            .whereEqualTo("creatorId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CreatorEarning::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "creator_earnings", uid)

    fun observeMyWithdrawals(uid: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "withdrawals", uid)

    fun observeAllWithdrawalsAdmin(uid: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "withdrawals", uid)

    fun observeAllReportsAdmin(uid: String): Flow<List<ModerationReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationReport::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "reports", uid)

    fun observeAdminSettings(uid: String): Flow<AdminSettings> =
        db.collection("admin_settings").document("global")
            .snapshots()
            .map { it.toObject(AdminSettings::class.java, estimate) ?: AdminSettings() }
            .logFirestoreErrors(OperationType.GET, "admin_settings/global", uid)

    // --- PROFILE MUTATIONS ---
    suspend fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        photoUrl: String?,
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "public_profiles") {
        val uid = requireUserId()
        val safeName = displayName.trim().take(60)
        val safeHandle = cleanHandle(handle, uid)
        require(safeName.isNotEmpty()) { "Display name cannot be empty." }
        val payload = mutableMapOf<String, Any>(
            "displayName" to safeName,
            "handle" to safeHandle,
            "bio" to bio.trim().take(240),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!photoUrl.isNullOrBlank()) {
            payload["photoUrl"] = photoUrl.trim().take(500)
        }
        db.collection("public_profiles").document(uid).update(payload).await()
    }

    suspend fun savePayoutPreference(method: String, accountLabel: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users") {
            val uid = requireUserId()
            require(method in setOf("none", "paypal", "bank_transfer", "jazzcash", "easypaisa")) {
                "Unsupported payout method."
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "payoutMethod" to method,
                    "payoutAccountLabel" to accountLabel.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun applyForMonetization(): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "monetizationStatus" to "pending",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- VIDEO CRUD & INTERACTIONS ---
    suspend fun publishVideo(
        profile: PublicProfile,
        videoUri: String,
        thumbnailUri: String?,
        caption: String,
        hashtagsRaw: String,
        visibility: String,
    ): Result<String> = runCatchingValue(OperationType.CREATE, "videos") {
        val uid = requireUserId()
        val trimmedUri = videoUri.trim()
        require(trimmedUri.isNotEmpty() && trimmedUri.length <= 1000) { "Please select a video or enter a valid video URL." }
        val tags = hashtagsRaw
            .split(Regex("[\\s,]+"))
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(10)
            .map { it.take(40) }
        val docRef = db.collection("videos").document()
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "creatorName" to profile.displayName.ifBlank { "Creator" }.take(60),
            "creatorHandle" to profile.handle.ifBlank { cleanHandle("", uid) }.take(40),
            "creatorVerified" to profile.verified,
            "videoUri" to trimmedUri,
            "caption" to caption.trim().take(500),
            "hashtags" to tags,
            "visibility" to if (visibility == "private") "private" else "public",
            "status" to "active",
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "sharesCount" to 0L,
            "viewsCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (profile.photoUrl.isNotBlank()) payload["creatorAvatar"] = profile.photoUrl.take(500)
        if (!thumbnailUri.isNullOrBlank()) payload["thumbnailUri"] = thumbnailUri.trim().take(1000)
        docRef.set(payload).await()
        docRef.id
    }

    suspend fun updateVideoDetails(
        videoId: String,
        caption: String,
        hashtagsRaw: String,
        visibility: String,
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "videos/$videoId") {
        requireUserId()
        val tags = hashtagsRaw
            .split(Regex("[\\s,]+"))
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(10)
            .map { it.take(40) }
        db.collection("videos").document(videoId).update(
            mapOf(
                "caption" to caption.trim().take(500),
                "hashtags" to tags,
                "visibility" to if (visibility == "private") "private" else "public",
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "videos/$videoId") {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
        }

    suspend fun toggleLike(video: VideoPost, actorName: String): Result<Boolean> =
        runCatchingValue(OperationType.WRITE, "videos/${video.id}/likes") {
            val uid = requireUserId()
            val likeRef = db.collection("videos").document(video.id).collection("likes").document(uid)
            val videoRef = db.collection("videos").document(video.id)
            val existing = likeRef.get().await()
            if (existing.exists()) {
                likeRef.delete().await()
                if (video.likesCount > 0L) {
                    videoRef.update(
                        mapOf(
                            "likesCount" to max(0L, video.likesCount - 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
                false
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "videoId" to video.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                videoRef.update(
                    mapOf(
                        "likesCount" to video.likesCount + 1L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                if (video.userId != uid) {
                    sendNotification(
                        recipientUid = video.userId,
                        actorId = uid,
                        actorName = actorName,
                        type = "like",
                        title = "New like",
                        body = "$actorName liked your video.",
                        targetId = video.id,
                    )
                }
                true
            }
        }

    suspend fun isVideoLiked(videoId: String, uid: String): Boolean {
        return try {
            db.collection("videos").document(videoId).collection("likes").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun recordShare(video: VideoPost): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "videos/${video.id}") {
            requireUserId()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "sharesCount" to video.sharesCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun recordView(video: VideoPost): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "videos/${video.id}") {
            requireUserId()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "viewsCount" to video.viewsCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun postComment(
        video: VideoPost,
        profile: PublicProfile,
        text: String,
        parentCommentId: String? = null,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "videos/${video.id}/comments") {
        val uid = requireUserId()
        val trimmed = text.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= 400) { "Comment must be 1–400 characters." }
        val commentRef = db.collection("videos").document(video.id).collection("comments").document()
        val payload = mutableMapOf<String, Any>(
            "videoId" to video.id,
            "userId" to uid,
            "authorName" to profile.displayName.ifBlank { "Creator" }.take(60),
            "authorHandle" to profile.handle.ifBlank { cleanHandle("", uid) }.take(40),
            "authorVerified" to profile.verified,
            "text" to trimmed,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (profile.photoUrl.isNotBlank()) payload["authorAvatar"] = profile.photoUrl.take(500)
        if (!parentCommentId.isNullOrBlank()) payload["parentCommentId"] = parentCommentId.take(128)
        commentRef.set(payload).await()

        db.collection("videos").document(video.id).update(
            mapOf(
                "commentsCount" to video.commentsCount + 1L,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()

        if (video.userId != uid) {
            sendNotification(
                recipientUid = video.userId,
                actorId = uid,
                actorName = profile.displayName.ifBlank { "Creator" },
                type = "comment",
                title = "New comment",
                body = "${profile.displayName}: ${trimmed.take(80)}",
                targetId = video.id,
            )
        }
    }

    // --- FOLLOWS ---
    suspend fun toggleFollow(me: PublicProfile, target: PublicProfile, currentlyFollowing: Boolean): Result<Boolean> =
        runCatchingValue(OperationType.WRITE, "follows") {
            val uid = requireUserId()
            require(target.userId != uid) { "You cannot follow yourself." }
            val edgeId = "${uid}_${target.userId}"
            val edgeRef = db.collection("follows").document(edgeId)
            if (currentlyFollowing) {
                edgeRef.delete().await()
                runCatching {
                    db.collection("public_profiles").document(target.userId).update(
                        mapOf(
                            "followersCount" to max(0L, target.followersCount - 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    db.collection("public_profiles").document(uid).update(
                        mapOf(
                            "followingCount" to max(0L, me.followingCount - 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
                false
            } else {
                edgeRef.set(
                    mapOf(
                        "followerId" to uid,
                        "targetUserId" to target.userId,
                        "followerName" to me.displayName.ifBlank { "Creator" }.take(60),
                        "followerHandle" to me.handle.ifBlank { cleanHandle("", uid) }.take(40),
                        "targetName" to target.displayName.ifBlank { "Creator" }.take(60),
                        "targetHandle" to target.handle.ifBlank { cleanHandle("", target.userId) }.take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                runCatching {
                    db.collection("public_profiles").document(target.userId).update(
                        mapOf(
                            "followersCount" to target.followersCount + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    db.collection("public_profiles").document(uid).update(
                        mapOf(
                            "followingCount" to me.followingCount + 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
                sendNotification(
                    recipientUid = target.userId,
                    actorId = uid,
                    actorName = me.displayName.ifBlank { "Creator" },
                    type = "follow",
                    title = "New follower",
                    body = "${me.displayName} started following you.",
                    targetId = uid,
                )
                true
            }
        }

    // --- NOTIFICATIONS ---
    private suspend fun sendNotification(
        recipientUid: String,
        actorId: String,
        actorName: String,
        type: String,
        title: String,
        body: String,
        targetId: String = "",
    ) {
        runCatching {
            val payload = mutableMapOf<String, Any>(
                "userId" to recipientUid,
                "actorId" to actorId,
                "actorName" to actorName.take(60),
                "type" to type,
                "title" to title.take(100),
                "body" to body.take(300),
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (targetId.isNotBlank()) payload["targetId"] = targetId.take(128)
            db.collection("notifications").document().set(payload).await()
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "notifications/$notificationId") {
            requireUserId()
            db.collection("notifications").document(notificationId).update("readFlag", true).await()
        }

    // --- REPORTS ---
    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetOwnerId: String?,
        reason: String,
        details: String,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "reports") {
        val uid = requireUserId()
        require(reason.trim().length >= 2) { "Please select or enter a report reason." }
        val payload = mutableMapOf<String, Any>(
            "reporterId" to uid,
            "targetType" to targetType,
            "targetId" to targetId.take(128),
            "reason" to reason.trim().take(80),
            "details" to details.trim().take(400),
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!targetOwnerId.isNullOrBlank()) payload["targetOwnerId"] = targetOwnerId.take(128)
        db.collection("reports").document().set(payload).await()
    }

    // --- LIVE ---
    suspend fun startLiveSession(
        profile: PublicProfile,
        title: String,
        category: String,
        playbackUrl: String?,
        providerName: String,
    ): Result<String> = runCatchingValue(OperationType.CREATE, "live_sessions") {
        val uid = requireUserId()
        val safeTitle = title.trim()
        require(safeTitle.length in 2..100) { "LIVE title must be 2–100 characters." }
        val docRef = db.collection("live_sessions").document()
        val payload = mutableMapOf<String, Any>(
            "hostId" to uid,
            "hostName" to profile.displayName.ifBlank { "Creator" }.take(60),
            "hostHandle" to profile.handle.ifBlank { cleanHandle("", uid) }.take(40),
            "hostVerified" to profile.verified,
            "title" to safeTitle,
            "category" to category.trim().ifBlank { "Music" }.take(40),
            "status" to "live",
            "viewerCount" to 0L,
            "giftsCoinsTotal" to 0L,
            "providerName" to providerName.ifBlank { "External RTMP/WebRTC" }.take(60),
            "streamChannelId" to docRef.id,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (profile.photoUrl.isNotBlank()) payload["hostAvatar"] = profile.photoUrl.take(500)
        if (!playbackUrl.isNullOrBlank()) payload["playbackUrl"] = playbackUrl.trim().take(1000)
        docRef.set(payload).await()
        docRef.id
    }

    suspend fun endLiveSession(sessionId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "live_sessions/$sessionId") {
            requireUserId()
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    "status" to "ended",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun sendLiveMessage(
        sessionId: String,
        profile: PublicProfile,
        text: String,
        messageType: String = "chat",
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "live_sessions/$sessionId/messages") {
        val uid = requireUserId()
        val trimmed = text.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= 240) { "Message must be 1–240 characters." }
        db.collection("live_sessions").document(sessionId).collection("messages").document().set(
            mapOf(
                "sessionId" to sessionId,
                "userId" to uid,
                "senderName" to profile.displayName.ifBlank { "Viewer" }.take(60),
                "senderHandle" to profile.handle.ifBlank { cleanHandle("", uid) }.take(40),
                "messageType" to messageType,
                "text" to trimmed,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- GIFTS, WALLET & WITHDRAWALS ---
    suspend fun submitGiftIntent(
        sender: PublicProfile,
        recipientId: String,
        recipientName: String,
        sessionId: String?,
        gift: VirtualGift,
        quantity: Long,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "gift_transactions") {
        val uid = requireUserId()
        require(quantity in 1L..100L) { "Quantity must be between 1 and 100." }
        val total = gift.coinPrice * quantity
        val payload = mutableMapOf<String, Any>(
            "senderId" to uid,
            "senderName" to sender.displayName.ifBlank { "User" }.take(60),
            "recipientId" to recipientId,
            "recipientName" to recipientName.ifBlank { "Creator" }.take(60),
            "giftId" to gift.id,
            "giftName" to gift.name.take(40),
            "quantity" to quantity,
            "totalCoins" to total,
            "status" to "pending_verification",
            "createdAt" to FieldValue.serverTimestamp(),
        )
        if (!sessionId.isNullOrBlank()) payload["sessionId"] = sessionId.take(128)
        db.collection("gift_transactions").document().set(payload).await()

        if (!sessionId.isNullOrBlank()) {
            db.collection("live_sessions").document(sessionId).collection("messages").document().set(
                mapOf(
                    "sessionId" to sessionId,
                    "userId" to uid,
                    "senderName" to sender.displayName.ifBlank { "User" }.take(60),
                    "senderHandle" to sender.handle.ifBlank { cleanHandle("", uid) }.take(40),
                    "messageType" to "gift",
                    "text" to "Sent $quantity× ${gift.name} (pending server verification)",
                    "giftId" to gift.id,
                    "giftName" to gift.name.take(60),
                    "giftCoins" to total,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun createCoinPurchaseIntent(coins: Long, amountUsd: Double, reference: String): Result<Unit> =
        runCatchingMutation(OperationType.CREATE, "transactions") {
            val uid = requireUserId()
            require(coins > 0L && amountUsd > 0.0) { "Select a valid coin pack." }
            db.collection("transactions").document().set(
                mapOf(
                    "userId" to uid,
                    "type" to "coin_purchase",
                    "amountCoins" to coins,
                    "amountUsd" to amountUsd,
                    "direction" to "credit",
                    "status" to "pending_verification",
                    "reference" to reference.take(120),
                    "note" to "Awaiting billing/payment provider confirmation",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun requestWithdrawal(
        profile: PublicProfile,
        amountUsd: Double,
        method: String,
        accountLabel: String,
        accountRef: String,
        minWithdrawalUsd: Double,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "withdrawals") {
        val uid = requireUserId()
        require(amountUsd >= minWithdrawalUsd) {
            "Minimum withdrawal amount is $${"%.2f".format(minWithdrawalUsd)}."
        }
        require(method in setOf("paypal", "bank_transfer", "jazzcash", "easypaisa")) {
            "Select a supported payment method."
        }
        require(accountRef.trim().length >= 3) { "Enter a valid payout account identifier." }
        db.collection("withdrawals").document().set(
            mapOf(
                "userId" to uid,
                "creatorName" to profile.displayName.ifBlank { "Creator" }.take(60),
                "creatorHandle" to profile.handle.ifBlank { cleanHandle("", uid) }.take(40),
                "amountUsd" to amountUsd,
                "method" to method,
                "accountLabel" to accountLabel.trim().ifBlank { method }.take(80),
                "accountRef" to accountRef.trim().take(120),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- ADMIN ACTIONS (Double-Enforced by firestore.rules) ---
    suspend fun adminUpdateUserFlags(
        targetUserId: String,
        verified: Boolean,
        liveEligible: Boolean,
        monetizationStatus: String,
        suspended: Boolean,
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "public_profiles/$targetUserId") {
        requireUserId()
        db.collection("public_profiles").document(targetUserId).update(
            mapOf(
                "verified" to verified,
                "liveEligible" to liveEligible,
                "monetizationStatus" to monetizationStatus,
                "suspended" to suspended,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        runCatching {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "monetizationStatus" to monetizationStatus,
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun adminModerateVideo(videoId: String, status: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "videos/$videoId") {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminReviewReport(reportId: String, status: String, note: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "reports/$reportId") {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status,
                    "adminNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminSaveGift(
        giftId: String?,
        name: String,
        iconKey: String,
        coinPrice: Long,
        accentHex: String,
        description: String,
        active: Boolean,
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "gifts") {
        requireUserId()
        require(name.trim().isNotEmpty() && coinPrice >= 1L) { "Gift name and positive coin price required." }
        val hex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(accentHex.trim())) accentHex.trim() else "#9B4DFF"
        if (giftId.isNullOrBlank()) {
            db.collection("gifts").document().set(
                mapOf(
                    "name" to name.trim().take(40),
                    "iconKey" to iconKey.trim().ifBlank { "star" }.take(40),
                    "coinPrice" to coinPrice,
                    "active" to active,
                    "accentHex" to hex,
                    "description" to description.trim().take(160),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            db.collection("gifts").document(giftId).update(
                mapOf(
                    "name" to name.trim().take(40),
                    "iconKey" to iconKey.trim().ifBlank { "star" }.take(40),
                    "coinPrice" to coinPrice,
                    "active" to active,
                    "accentHex" to hex,
                    "description" to description.trim().take(160),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun adminUpdateWithdrawal(
        withdrawal: WithdrawalRequest,
        newStatus: String,
        paymentReference: String,
        adminNote: String,
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "withdrawals/${withdrawal.id}") {
        val uid = requireUserId()
        if (newStatus == "paid") {
            require(paymentReference.trim().length >= 4) {
                "A verified payment-provider reference number is required to mark a withdrawal Paid."
            }
        }
        val payload = mutableMapOf<String, Any>(
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (paymentReference.isNotBlank()) payload["paymentReference"] = paymentReference.trim().take(120)
        if (adminNote.isNotBlank()) payload["adminNote"] = adminNote.trim().take(300)
        db.collection("withdrawals").document(withdrawal.id).update(payload).await()
        sendNotification(
            recipientUid = withdrawal.userId,
            actorId = uid,
            actorName = "StarTok Finance",
            type = "withdrawal",
            title = "Withdrawal ${newStatus.replaceFirstChar { it.uppercase() }}",
            body = "Request for $${"%.2f".format(withdrawal.amountUsd)} via ${withdrawal.method} is now $newStatus.",
            targetId = withdrawal.id,
        )
    }

    suspend fun adminSaveSettings(settings: AdminSettings): Result<Unit> =
        runCatchingMutation(OperationType.WRITE, "admin_settings/global") {
            requireUserId()
            db.collection("admin_settings").document("global").set(
                mapOf(
                    "minWithdrawalUsd" to max(0.0, settings.minWithdrawalUsd),
                    "creatorRevenueSharePercent" to settings.creatorRevenueSharePercent.coerceIn(0L, 100L),
                    "coinUsdRate" to max(0.0001, settings.coinUsdRate),
                    "minFollowersForLive" to max(0L, settings.minFollowersForLive),
                    "minViewsForMonetization" to max(0L, settings.minViewsForMonetization),
                    "maintenanceMode" to settings.maintenanceMode,
                    "streamingProvider" to settings.streamingProvider.trim().take(80),
                    "announcementText" to settings.announcementText.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun adminSendGlobalAnnouncement(title: String, body: String, allUserIds: List<String>): Result<Int> =
        runCatchingValue(OperationType.CREATE, "notifications") {
            val uid = requireUserId()
            val safeTitle = title.trim().take(100)
            val safeBody = body.trim().take(300)
            require(safeTitle.isNotEmpty() && safeBody.isNotEmpty()) { "Title and message required." }
            var sent = 0
            allUserIds.distinct().forEach { recipient ->
                db.collection("notifications").document().set(
                    mapOf(
                        "userId" to recipient,
                        "actorId" to uid,
                        "actorName" to "StarTok Admin",
                        "type" to "announcement",
                        "title" to safeTitle,
                        "body" to safeBody,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                sent++
            }
            sent
        }

    private suspend inline fun runCatchingMutation(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private suspend inline fun <T> runCatchingValue(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
