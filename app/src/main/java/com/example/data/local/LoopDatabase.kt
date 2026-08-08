package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LoopDao {
    // --- Users ---
    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserByIdSync(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE username LIKE '%' || :query || '%' OR fullName LIKE '%' || :query || '%'")
    fun searchUsers(query: String): Flow<List<UserEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM users WHERE username = :username AND id != :currentUserId)")
    suspend fun isUsernameTaken(username: String, currentUserId: String): Boolean

    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<UserEntity>>

    // --- Reels ---
    @Query("SELECT * FROM reels ORDER BY createdAt DESC")
    fun getAllReels(): Flow<List<ReelEntity>>

    @Query("SELECT * FROM reels WHERE userId = :userId ORDER BY createdAt DESC")
    fun getReelsByUserId(userId: String): Flow<List<ReelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReel(reel: ReelEntity)

    @Query("DELETE FROM reels WHERE id = :id")
    suspend fun deleteReel(id: String)

    @Query("SELECT * FROM reels WHERE caption LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchReelsByCaption(query: String): Flow<List<ReelEntity>>

    // --- Reel Likes ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLike(like: ReelLikeEntity)

    @Query("DELETE FROM reel_likes WHERE reelId = :reelId AND userId = :userId")
    suspend fun deleteLike(reelId: String, userId: String)

    @Query("SELECT COUNT(*) FROM reel_likes WHERE reelId = :reelId")
    fun getLikeCount(reelId: String): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM reel_likes WHERE reelId = :reelId AND userId = :userId)")
    fun isReelLikedByUser(reelId: String, userId: String): Flow<Boolean>

    // --- Reel Comments ---
    @Query("SELECT * FROM reel_comments WHERE reelId = :reelId ORDER BY createdAt DESC")
    fun getCommentsForReel(reelId: String): Flow<List<ReelCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: ReelCommentEntity)

    @Query("DELETE FROM reel_comments WHERE id = :id")
    suspend fun deleteComment(id: String)

    @Query("SELECT COUNT(*) FROM reel_comments WHERE reelId = :reelId")
    fun getCommentCount(reelId: String): Flow<Int>

    // --- Reel Views ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertView(view: ReelViewEntity)

    @Query("SELECT COUNT(*) FROM reel_views WHERE reelId = :reelId")
    fun getViewCount(reelId: String): Flow<Int>

    // --- Stories ---
    @Query("SELECT * FROM stories ORDER BY createdAt DESC")
    fun getAllStories(): Flow<List<StoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: StoryEntity)

    // --- Messages ---
    @Query("SELECT * FROM messages WHERE (senderId = :user1 AND receiverId = :user2) OR (senderId = :user2 AND receiverId = :user1) ORDER BY createdAt ASC")
    fun getMessagesForChat(user1: String, user2: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteMessage(id: String)

    @Query("DELETE FROM messages WHERE (senderId = :userId AND receiverId = :otherId) OR (senderId = :otherId AND receiverId = :userId)")
    suspend fun deleteConversation(userId: String, otherId: String)

    @Query("SELECT * FROM messages WHERE senderId = :userId OR receiverId = :userId ORDER BY createdAt DESC")
    fun getAllMessagesForUser(userId: String): Flow<List<MessageEntity>>

    // --- Message Reactions ---
    @Query("SELECT * FROM message_reactions WHERE messageId = :messageId")
    fun getReactionsForMessage(messageId: String): Flow<List<MessageReactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReaction(reaction: MessageReactionEntity)

    @Query("DELETE FROM message_reactions WHERE messageId = :messageId AND userId = :userId AND reaction = :reaction")
    suspend fun deleteReaction(messageId: String, userId: String, reaction: String)

    // --- Notifications ---
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun getNotificationsForUser(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markNotificationsAsRead(userId: String)

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND isRead = 0")
    fun getUnreadNotificationCount(userId: String): Flow<Int>

    // --- Followers ---
    @Query("SELECT * FROM followers WHERE followingId = :userId")
    fun getFollowers(userId: String): Flow<List<FollowerEntity>>

    @Query("SELECT * FROM followers WHERE followerId = :userId")
    fun getFollowing(userId: String): Flow<List<FollowerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollower(follower: FollowerEntity)

    @Query("DELETE FROM followers WHERE followerId = :followerId AND followingId = :followingId")
    suspend fun deleteFollower(followerId: String, followingId: String)

    // --- Blocks ---
    @Query("SELECT * FROM blocks WHERE blockerId = :userId")
    fun getBlockedUsers(userId: String): Flow<List<BlockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlock(block: BlockEntity)

    @Query("DELETE FROM blocks WHERE blockerId = :blockerId AND blockedId = :blockedId")
    suspend fun deleteBlock(blockerId: String, blockedId: String)
}

@Database(
    entities = [
        UserEntity::class,
        ReelEntity::class,
        ReelLikeEntity::class,
        ReelCommentEntity::class,
        ReelViewEntity::class,
        StoryEntity::class,
        MessageEntity::class,
        MessageReactionEntity::class,
        NotificationEntity::class,
        FollowerEntity::class,
        BlockEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LoopDatabase : RoomDatabase() {
    abstract fun loopDao(): LoopDao
}
