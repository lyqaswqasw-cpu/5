package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val fullName: String,
    val avatarUrl: String?,
    val bio: String,
    val website: String,
    val isVerified: Boolean = false,
    val isBlocked: Boolean = false,
    val bannerUrl: String? = null
)

@Entity(tableName = "reels")
data class ReelEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val videoUrl: String,
    val caption: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reel_likes", primaryKeys = ["reelId", "userId"])
data class ReelLikeEntity(
    val reelId: String,
    val userId: String
)

@Entity(tableName = "reel_comments")
data class ReelCommentEntity(
    @PrimaryKey val id: String,
    val reelId: String,
    val userId: String,
    val comment: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reel_views", primaryKeys = ["reelId", "userId"])
data class ReelViewEntity(
    val reelId: String,
    val userId: String,
    val viewedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val mediaUrl: String,
    val mediaType: String, // "image" or "video"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val senderId: String,
    val receiverId: String,
    val content: String,
    val mediaUrl: String? = null,
    val mediaType: String? = null, // "image" or "video"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "message_reactions")
data class MessageReactionEntity(
    @PrimaryKey val id: String,
    val messageId: String,
    val userId: String,
    val reaction: String
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // "message_request", "like", "comment"
    val fromUserId: String,
    val reelId: String? = null,
    val commentId: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "followers", primaryKeys = ["followerId", "followingId"])
data class FollowerEntity(
    val followerId: String,
    val followingId: String
)

@Entity(tableName = "blocks", primaryKeys = ["blockerId", "blockedId"])
data class BlockEntity(
    val blockerId: String,
    val blockedId: String
)

data class ConversationWithLastMessage(
    val peerId: String,
    val lastMessage: String,
    val timestamp: Long
)
