package com.example.data.repository

import com.example.data.local.LoopDao
import com.example.data.model.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.UUID

class LoopRepository(private val dao: LoopDao) {

    // --- Manual Mappers for Firestore Documents ---
    private fun mapDocToUser(doc: DocumentSnapshot): UserEntity {
        return UserEntity(
            id = doc.id,
            username = doc.getString("username") ?: "",
            fullName = doc.getString("fullName") ?: "",
            avatarUrl = doc.getString("avatarUrl"),
            bio = doc.getString("bio") ?: "",
            website = doc.getString("website") ?: "",
            isVerified = doc.getBoolean("isVerified") ?: false,
            isBlocked = doc.getBoolean("isBlocked") ?: false,
            bannerUrl = doc.getString("bannerUrl")
        )
    }

    private fun mapDocToReel(doc: DocumentSnapshot): ReelEntity {
        return ReelEntity(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            videoUrl = doc.getString("videoUrl") ?: "",
            caption = doc.getString("caption") ?: "",
            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    private fun mapDocToComment(doc: DocumentSnapshot): ReelCommentEntity {
        return ReelCommentEntity(
            id = doc.id,
            reelId = doc.getString("reelId") ?: "",
            userId = doc.getString("userId") ?: "",
            comment = doc.getString("comment") ?: "",
            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    private fun mapDocToStory(doc: DocumentSnapshot): StoryEntity {
        return StoryEntity(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            mediaUrl = doc.getString("mediaUrl") ?: "",
            mediaType = doc.getString("mediaType") ?: "image",
            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    private fun mapDocToMessage(doc: DocumentSnapshot): MessageEntity {
        return MessageEntity(
            id = doc.id,
            senderId = doc.getString("senderId") ?: "",
            receiverId = doc.getString("receiverId") ?: "",
            content = doc.getString("content") ?: "",
            mediaUrl = doc.getString("mediaUrl"),
            mediaType = doc.getString("mediaType"),
            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    private fun mapDocToFollower(doc: DocumentSnapshot): FollowerEntity {
        return FollowerEntity(
            followerId = doc.getString("followerId") ?: "",
            followingId = doc.getString("followingId") ?: ""
        )
    }

    private fun mapDocToBlock(doc: DocumentSnapshot): BlockEntity {
        return BlockEntity(
            blockerId = doc.getString("blockerId") ?: "",
            blockedId = doc.getString("blockedId") ?: ""
        )
    }

    private fun mapDocToNotification(doc: DocumentSnapshot): NotificationEntity {
        return NotificationEntity(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            type = doc.getString("type") ?: "like",
            fromUserId = doc.getString("fromUserId") ?: "",
            reelId = doc.getString("reelId"),
            commentId = doc.getString("commentId"),
            isRead = doc.getBoolean("isRead") ?: false,
            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    private fun mapDocToReaction(doc: DocumentSnapshot): MessageReactionEntity {
        return MessageReactionEntity(
            id = doc.id,
            messageId = doc.getString("messageId") ?: "",
            userId = doc.getString("userId") ?: "",
            reaction = doc.getString("reaction") ?: ""
        )
    }

    // --- Users ---
    fun getUserById(id: String): Flow<UserEntity?> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("users").document(id)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getUserById(id).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null && snapshot.exists()) {
                        val user = mapDocToUser(snapshot)
                        launch { dao.insertUser(user) }
                        trySend(user)
                    } else {
                        launch {
                            dao.getUserById(id).collect { trySend(it) }
                        }
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getUserById(id).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun getUserByIdSync(id: String): UserEntity? = withContext(Dispatchers.IO) {
        try {
            val snapshot = com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("users").document(id).get()
            )
            if (snapshot.exists()) {
                val user = mapDocToUser(snapshot)
                dao.insertUser(user)
                user
            } else {
                dao.getUserByIdSync(id)
            }
        } catch (e: Exception) {
            dao.getUserByIdSync(id)
        }
    }

    suspend fun insertUser(user: UserEntity) = withContext(Dispatchers.IO) {
        try {
            dao.insertUser(user)
        } catch (e: Exception) {
            // ignore local error
        }
        try {
            val map = hashMapOf(
                "username" to user.username,
                "fullName" to user.fullName,
                "avatarUrl" to user.avatarUrl,
                "bio" to user.bio,
                "website" to user.website,
                "isVerified" to user.isVerified,
                "isBlocked" to user.isBlocked,
                "bannerUrl" to user.bannerUrl
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("users").document(user.id).set(map)
            )
        } catch (e: Exception) {
            // ignore Firebase error
        }
    }

    fun searchUsers(query: String): Flow<List<UserEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.searchUsers(query).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToUser(it) }
                        launch {
                            list.forEach { dao.insertUser(it) }
                        }
                        val filtered = if (query.isBlank()) {
                            list
                        } else {
                            list.filter {
                                it.username.contains(query, ignoreCase = true) ||
                                it.fullName.contains(query, ignoreCase = true)
                            }
                        }
                        trySend(filtered)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.searchUsers(query).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun isUsernameTaken(username: String, currentUserId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val snapshot = com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("users")
                    .whereEqualTo("username", username.trim().lowercase())
                    .get()
            )
            snapshot.documents.any { it.id != currentUserId }
        } catch (e: Exception) {
            dao.isUsernameTaken(username.trim().lowercase(), currentUserId)
        }
    }

    fun getAllUsers(): Flow<List<UserEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getAllUsers().collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val users = snapshot.documents.map { mapDocToUser(it) }
                        launch {
                            users.forEach { dao.insertUser(it) }
                        }
                        trySend(users)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getAllUsers().collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun getAllUsersLocalSync(): List<UserEntity> = withContext(Dispatchers.IO) {
        try {
            dao.getAllUsers().firstOrNull() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- Reels ---
    fun getAllReels(): Flow<List<ReelEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reels")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getAllReels().collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToReel(it) }
                            .sortedByDescending { it.createdAt }
                        launch {
                            list.forEach { dao.insertReel(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getAllReels().collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    fun getReelsByUserId(userId: String): Flow<List<ReelEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reels")
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getReelsByUserId(userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToReel(it) }
                            .sortedByDescending { it.createdAt }
                        launch {
                            list.forEach { dao.insertReel(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getReelsByUserId(userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun insertReel(reel: ReelEntity) = withContext(Dispatchers.IO) {
        try {
            dao.insertReel(reel)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "userId" to reel.userId,
                "videoUrl" to reel.videoUrl,
                "caption" to reel.caption,
                "createdAt" to reel.createdAt
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("reels").document(reel.id).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    suspend fun deleteReel(id: String) = withContext(Dispatchers.IO) {
        try {
            dao.deleteReel(id)
        } catch (e: Exception) {
            // ignore
        }
        try {
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("reels").document(id).delete()
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    fun searchReelsByCaption(query: String): Flow<List<ReelEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reels")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.searchReelsByCaption(query).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToReel(it) }
                        launch {
                            list.forEach { dao.insertReel(it) }
                        }
                        val filtered = if (query.isBlank()) {
                            list
                        } else {
                            list.filter { it.caption.contains(query, ignoreCase = true) }
                        }
                        trySend(filtered.sortedByDescending { it.createdAt })
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.searchReelsByCaption(query).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    // --- Reel Likes ---
    suspend fun toggleLike(reelId: String, userId: String) = withContext(Dispatchers.IO) {
        val docId = "${reelId}_${userId}"
        try {
            val isCurrentlyLiked = dao.isReelLikedByUser(reelId, userId).firstOrNull() ?: false
            if (isCurrentlyLiked) {
                dao.deleteLike(reelId, userId)
            } else {
                dao.insertLike(ReelLikeEntity(reelId = reelId, userId = userId))
            }
        } catch (e: Exception) {
            // ignore
        }
        try {
            val docRef = FirebaseFirestore.getInstance().collection("reel_likes").document(docId)
            val snapshot = com.google.android.gms.tasks.Tasks.await(docRef.get())
            if (snapshot.exists()) {
                com.google.android.gms.tasks.Tasks.await(docRef.delete())
            } else {
                val map = hashMapOf(
                    "reelId" to reelId,
                    "userId" to userId
                )
                com.google.android.gms.tasks.Tasks.await(docRef.set(map))
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    fun getLikeCount(reelId: String): Flow<Int> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reel_likes")
                .whereEqualTo("reelId", reelId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getLikeCount(reelId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    trySend(snapshot?.size() ?: 0)
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getLikeCount(reelId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    fun isReelLikedByUser(reelId: String, userId: String): Flow<Boolean> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reel_likes")
                .document("${reelId}_${userId}")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.isReelLikedByUser(reelId, userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    trySend(snapshot != null && snapshot.exists())
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.isReelLikedByUser(reelId, userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    // --- Reel Comments ---
    fun getCommentsForReel(reelId: String): Flow<List<ReelCommentEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reel_comments")
                .whereEqualTo("reelId", reelId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getCommentsForReel(reelId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToComment(it) }
                            .sortedByDescending { it.createdAt }
                        launch {
                            list.forEach { dao.insertComment(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getCommentsForReel(reelId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun insertComment(comment: ReelCommentEntity) = withContext(Dispatchers.IO) {
        try {
            dao.insertComment(comment)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "reelId" to comment.reelId,
                "userId" to comment.userId,
                "comment" to comment.comment,
                "createdAt" to comment.createdAt
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("reel_comments").document(comment.id).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    suspend fun deleteComment(id: String) = withContext(Dispatchers.IO) {
        try {
            dao.deleteComment(id)
        } catch (e: Exception) {
            // ignore
        }
        try {
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("reel_comments").document(id).delete()
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    fun getCommentCount(reelId: String): Flow<Int> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reel_comments")
                .whereEqualTo("reelId", reelId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getCommentCount(reelId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    trySend(snapshot?.size() ?: 0)
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getCommentCount(reelId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    // --- Reel Views ---
    suspend fun insertView(reelId: String, userId: String) = withContext(Dispatchers.IO) {
        val docId = "${reelId}_${userId}"
        try {
            dao.insertView(ReelViewEntity(reelId = reelId, userId = userId, viewedAt = System.currentTimeMillis()))
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "reelId" to reelId,
                "userId" to userId,
                "viewedAt" to System.currentTimeMillis()
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("reel_views").document(docId).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    fun getViewCount(reelId: String): Flow<Int> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("reel_views")
                .whereEqualTo("reelId", reelId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getViewCount(reelId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    trySend(snapshot?.size() ?: 0)
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getViewCount(reelId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    // --- Stories ---
    fun getAllStories(): Flow<List<StoryEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("stories")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getAllStories().collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToStory(it) }
                            .sortedByDescending { it.createdAt }
                        launch {
                            list.forEach { dao.insertStory(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getAllStories().collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun insertStory(story: StoryEntity) = withContext(Dispatchers.IO) {
        try {
            dao.insertStory(story)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "userId" to story.userId,
                "mediaUrl" to story.mediaUrl,
                "mediaType" to story.mediaType,
                "createdAt" to story.createdAt
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("stories").document(story.id).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    // --- Messages ---
    fun getMessagesForChat(user1: String, user2: String): Flow<List<MessageEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("messages")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getMessagesForChat(user1, user2).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToMessage(it) }.filter { msg ->
                            (msg.senderId == user1 && msg.receiverId == user2) ||
                            (msg.senderId == user2 && msg.receiverId == user1)
                        }.sortedBy { it.createdAt }
                        launch {
                            list.forEach { dao.insertMessage(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getMessagesForChat(user1, user2).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun insertMessage(message: MessageEntity) = withContext(Dispatchers.IO) {
        try {
            dao.insertMessage(message)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "senderId" to message.senderId,
                "receiverId" to message.receiverId,
                "content" to message.content,
                "mediaUrl" to message.mediaUrl,
                "mediaType" to message.mediaType,
                "createdAt" to message.createdAt
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("messages").document(message.id).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    suspend fun deleteMessage(id: String) = withContext(Dispatchers.IO) {
        try {
            dao.deleteMessage(id)
        } catch (e: Exception) {
            // ignore
        }
        try {
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("messages").document(id).delete()
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    suspend fun deleteConversation(userId: String, otherId: String) = withContext(Dispatchers.IO) {
        try {
            dao.deleteConversation(userId, otherId)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val db = FirebaseFirestore.getInstance()
            val snapshot = com.google.android.gms.tasks.Tasks.await(
                db.collection("messages").get()
            )
            snapshot.documents.forEach { doc ->
                val msg = mapDocToMessage(doc)
                if ((msg.senderId == userId && msg.receiverId == otherId) ||
                    (msg.senderId == otherId && msg.receiverId == userId)) {
                    com.google.android.gms.tasks.Tasks.await(doc.reference.delete())
                }
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    fun getAllMessagesForUser(userId: String): Flow<List<MessageEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("messages")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getAllMessagesForUser(userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToMessage(it) }.filter { msg ->
                            msg.senderId == userId || msg.receiverId == userId
                        }.sortedByDescending { it.createdAt }
                        launch {
                            list.forEach { dao.insertMessage(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getAllMessagesForUser(userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    // --- Message Reactions ---
    fun getReactionsForMessage(messageId: String): Flow<List<MessageReactionEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("message_reactions")
                .whereEqualTo("messageId", messageId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getReactionsForMessage(messageId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToReaction(it) }
                        launch {
                            list.forEach { dao.insertReaction(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getReactionsForMessage(messageId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun toggleReaction(messageId: String, userId: String, emoji: String) = withContext(Dispatchers.IO) {
        val docId = "${messageId}_${userId}"
        try {
            val list = dao.getReactionsForMessage(messageId).firstOrNull() ?: emptyList()
            val existing = list.find { it.userId == userId }
            if (existing != null) {
                dao.deleteReaction(messageId, userId, existing.reaction)
                if (existing.reaction != emoji) {
                    dao.insertReaction(MessageReactionEntity(id = docId, messageId = messageId, userId = userId, reaction = emoji))
                }
            } else {
                dao.insertReaction(MessageReactionEntity(id = docId, messageId = messageId, userId = userId, reaction = emoji))
            }
        } catch (e: Exception) {
            // ignore
        }
        try {
            val docRef = FirebaseFirestore.getInstance().collection("message_reactions").document(docId)
            val snapshot = com.google.android.gms.tasks.Tasks.await(docRef.get())
            if (snapshot.exists()) {
                com.google.android.gms.tasks.Tasks.await(docRef.delete())
            } else {
                val map = hashMapOf(
                    "messageId" to messageId,
                    "userId" to userId,
                    "reaction" to emoji
                )
                com.google.android.gms.tasks.Tasks.await(docRef.set(map))
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    // --- Notifications ---
    fun getNotificationsForUser(userId: String): Flow<List<NotificationEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("notifications")
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getNotificationsForUser(userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToNotification(it) }.sortedByDescending { it.createdAt }
                        launch {
                            list.forEach { dao.insertNotification(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getNotificationsForUser(userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun insertNotification(notification: NotificationEntity) = withContext(Dispatchers.IO) {
        try {
            dao.insertNotification(notification)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "userId" to notification.userId,
                "type" to notification.type,
                "fromUserId" to notification.fromUserId,
                "reelId" to notification.reelId,
                "commentId" to notification.commentId,
                "isRead" to notification.isRead,
                "createdAt" to notification.createdAt
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("notifications").document(notification.id).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    suspend fun markNotificationsAsRead(userId: String) = withContext(Dispatchers.IO) {
        try {
            dao.markNotificationsAsRead(userId)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val db = FirebaseFirestore.getInstance()
            val snapshot = com.google.android.gms.tasks.Tasks.await(
                db.collection("notifications").whereEqualTo("userId", userId).get()
            )
            snapshot.documents.forEach { doc ->
                com.google.android.gms.tasks.Tasks.await(
                    doc.reference.update("isRead", true)
                )
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    fun getUnreadNotificationCount(userId: String): Flow<Int> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("notifications")
                .whereEqualTo("userId", userId)
                .whereEqualTo("isRead", false)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getUnreadNotificationCount(userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    trySend(snapshot?.size() ?: 0)
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getUnreadNotificationCount(userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    // --- Followers ---
    fun getFollowers(userId: String): Flow<List<FollowerEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("followers")
                .whereEqualTo("followingId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getFollowers(userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToFollower(it) }
                        launch {
                            list.forEach { dao.insertFollower(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getFollowers(userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    fun getFollowing(userId: String): Flow<List<FollowerEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("followers")
                .whereEqualTo("followerId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getFollowing(userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToFollower(it) }
                        launch {
                            list.forEach { dao.insertFollower(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getFollowing(userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun followUser(followerId: String, followingId: String) = withContext(Dispatchers.IO) {
        val docId = "${followerId}_${followingId}"
        try {
            dao.insertFollower(FollowerEntity(followerId = followerId, followingId = followingId))
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "followerId" to followerId,
                "followingId" to followingId
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("followers").document(docId).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    suspend fun unfollowUser(followerId: String, followingId: String) = withContext(Dispatchers.IO) {
        val docId = "${followerId}_${followingId}"
        try {
            dao.deleteFollower(followerId, followingId)
        } catch (e: Exception) {
            // ignore
        }
        try {
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("followers").document(docId).delete()
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    // --- Blocks ---
    fun getBlockedUsers(userId: String): Flow<List<BlockEntity>> = callbackFlow {
        try {
            val listener = FirebaseFirestore.getInstance().collection("blocks")
                .whereEqualTo("blockerId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        launch {
                            dao.getBlockedUsers(userId).collect { trySend(it) }
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val list = snapshot.documents.map { mapDocToBlock(it) }
                        launch {
                            list.forEach { dao.insertBlock(it) }
                        }
                        trySend(list)
                    }
                }
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            val job = launch {
                dao.getBlockedUsers(userId).collect { trySend(it) }
            }
            awaitClose { job.cancel() }
        }
    }

    suspend fun blockUser(blockerId: String, blockedId: String) = withContext(Dispatchers.IO) {
        val docId = "${blockerId}_${blockedId}"
        try {
            dao.insertBlock(BlockEntity(blockerId = blockerId, blockedId = blockedId))
        } catch (e: Exception) {
            // ignore
        }
        try {
            val map = hashMapOf(
                "blockerId" to blockerId,
                "blockedId" to blockedId
            )
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("blocks").document(docId).set(map)
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    suspend fun unblockUser(blockerId: String, blockedId: String) = withContext(Dispatchers.IO) {
        val docId = "${blockerId}_${blockedId}"
        try {
            dao.deleteBlock(blockerId, blockedId)
        } catch (e: Exception) {
            // ignore
        }
        try {
            com.google.android.gms.tasks.Tasks.await(
                FirebaseFirestore.getInstance().collection("blocks").document(docId).delete()
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    // --- Seeding Real System Setup ---
    suspend fun seedInitialData(currentUserId: String) {
        // Do nothing to keep the application strictly real, authentic, and without fake accounts/messages.
    }
}
