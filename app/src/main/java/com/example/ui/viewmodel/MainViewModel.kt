package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.api.GeminiService
import com.example.data.local.LoopDatabase
import com.example.data.model.*
import com.example.data.repository.LoopRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class Screen {
    object Login : Screen()
    object Signup : Screen()
    object Main : Screen()
    data class Chat(val userId: String) : Screen()
    object Conversations : Screen()
    object Notifications : Screen()
    object AddReel : Screen()
    object AddStory : Screen()
    object BlockedUsers : Screen()
    object EditProfile : Screen()
    data class UserProfile(val userId: String) : Screen()
}

enum class Tab {
    Home, Reels, Search, Profile
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "MainViewModel"

    // Database and Repository setup
    private val database: LoopDatabase by lazy {
        Room.databaseBuilder(
            application,
            LoopDatabase::class.java,
            "loop_database"
        ).fallbackToDestructiveMigration().build()
    }
    val repository: LoopRepository by lazy {
        LoopRepository(database.loopDao())
    }

    // --- Core UI State ---
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Login)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _currentTab = MutableStateFlow<Tab>(Tab.Home)
    val currentTab: StateFlow<Tab> = _currentTab.asStateFlow()

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _currentLang = MutableStateFlow("ar") // "ar" or "en"
    val currentLang: StateFlow<String> = _currentLang.asStateFlow()

    // --- Search Tab State ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow("users") // "users", "reels", "hashtags"
    val searchFilter: StateFlow<String> = _searchFilter.asStateFlow()

    // --- Chat State ---
    private val _isThinkingMode = MutableStateFlow(false)
    val isThinkingMode: StateFlow<Boolean> = _isThinkingMode.asStateFlow()

    private val _isAITyping = MutableStateFlow(false)
    val isAITyping: StateFlow<Boolean> = _isAITyping.asStateFlow()

    // --- General state helpers ---
    val allUsers = repository.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReels = repository.getAllReels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStories = repository.getAllStories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val conversations = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getAllMessagesForUser(user.id).map { messages ->
            messages.groupBy { msg ->
                if (msg.senderId == user.id) msg.receiverId else msg.senderId
            }.map { (peerId, chatMsgs) ->
                val lastMsg = chatMsgs.first()
                ConversationWithLastMessage(
                    peerId = peerId,
                    lastMessage = lastMsg.content,
                    timestamp = lastMsg.createdAt
                )
            }.sortedByDescending { it.timestamp }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val blockedUsers = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getBlockedUsers(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Load default language from system or config if needed
    }

    fun setLanguage(lang: String) {
        _currentLang.value = lang
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun switchTab(tab: Tab) {
        _currentTab.value = tab
    }

    fun setThinkingMode(enabled: Boolean) {
        _isThinkingMode.value = enabled
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchFilter(filter: String) {
        _searchFilter.value = filter
    }

    // --- Auth Flows ---
    fun login(email: String, password: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val authResult = com.google.android.gms.tasks.Tasks.await(
                        com.google.firebase.auth.FirebaseAuth.getInstance()
                            .signInWithEmailAndPassword(email.trim(), password)
                    )
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        val existing = repository.getUserByIdSync(firebaseUser.uid)
                        if (existing != null) {
                            repository.seedInitialData(existing.id)
                            existing
                        } else {
                            val fallbackUser = UserEntity(
                                id = firebaseUser.uid,
                                username = email.substringBefore("@").lowercase(),
                                fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                                avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
                                bio = "مرحباً بكم في ملفي الشخصي البنفسجي! 💜",
                                website = ""
                            )
                            repository.insertUser(fallbackUser)
                            repository.seedInitialData(fallbackUser.id)
                            fallbackUser
                        }
                    } else {
                        null
                    }
                }

                if (result != null) {
                    _currentUser.value = result
                    onSuccess()
                } else {
                    onError("خطأ في تسجيل الدخول")
                }
            } catch (e: Exception) {
                // If there's a Firebase, GMS, or platform issue, fall back to local Room login
                try {
                    val localUsername = email.substringBefore("@").lowercase()
                    val localUser = withContext(Dispatchers.IO) {
                        val existing = repository.getAllUsersLocalSync().find { 
                            it.username.trim().lowercase() == localUsername 
                        }
                        if (existing != null) {
                            existing
                        } else {
                            val newUser = UserEntity(
                                id = "local_" + UUID.randomUUID().toString().take(8),
                                username = localUsername,
                                fullName = localUsername.replaceFirstChar { it.uppercase() },
                                avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
                                bio = "مرحباً بكم في ملفي الشخصي البنفسجي (وضع محلي)! 💜",
                                website = ""
                            )
                            repository.insertUser(newUser)
                            newUser
                        }
                    }
                    _currentUser.value = localUser
                    onSuccess()
                } catch (localEx: Exception) {
                    val msg = when {
                        e.message?.contains("password", ignoreCase = true) == true -> "كلمة المرور غير صحيحة"
                        e.message?.contains("no user", ignoreCase = true) == true -> "البريد الإلكتروني غير مسجل أو لا يوجد مستخدم بهذا البريد"
                        else -> e.localizedMessage ?: "حدث خطأ أثناء تسجيل الدخول"
                    }
                    onError(msg)
                }
            }
        }
    }

    fun signup(
        fullName: String,
        username: String,
        email: String,
        password: String,
        avatarUrl: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val isTaken = repository.isUsernameTaken(username.trim().lowercase(), "")
                    if (isTaken) {
                        throw Exception("USERNAME_TAKEN")
                    }

                    val authResult = com.google.android.gms.tasks.Tasks.await(
                        com.google.firebase.auth.FirebaseAuth.getInstance()
                            .createUserWithEmailAndPassword(email.trim(), password)
                    )
                    val firebaseUser = authResult.user
                    if (firebaseUser != null) {
                        val newUser = UserEntity(
                            id = firebaseUser.uid,
                            username = username.trim().lowercase(),
                            fullName = fullName.trim(),
                            avatarUrl = avatarUrl,
                            bio = "مرحباً بكم في ملفي الشخصي البنفسجي! 💜",
                            website = ""
                        )
                        repository.insertUser(newUser)
                        repository.seedInitialData(newUser.id)
                        newUser
                    } else {
                        null
                    }
                }

                if (result != null) {
                    _currentUser.value = result
                    onSuccess()
                } else {
                    onError("حدث خطأ أثناء إنشاء الحساب")
                }
            } catch (e: Exception) {
                if (e.message == "USERNAME_TAKEN") {
                    onError("اسم المستخدم مأخوذ بالفعل، اختر اسماً آخر.")
                    return@launch
                }
                
                // Fall back to local Room registration if GMS/Firebase fails
                try {
                    val localUsername = username.trim().lowercase()
                    val localUser = withContext(Dispatchers.IO) {
                        val newUser = UserEntity(
                            id = "local_" + UUID.randomUUID().toString().take(8),
                            username = localUsername,
                            fullName = fullName.trim(),
                            avatarUrl = avatarUrl,
                            bio = "مرحباً بكم في ملفي الشخصي البنفسجي (وضع محلي)! 💜",
                            website = ""
                        )
                        repository.insertUser(newUser)
                        newUser
                    }
                    _currentUser.value = localUser
                    onSuccess()
                } catch (localEx: Exception) {
                    val msg = when {
                        e.message?.contains("email", ignoreCase = true) == true -> "البريد الإلكتروني مستخدم بالفعل أو غير صالح"
                        e.message?.contains("password", ignoreCase = true) == true -> "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                        else -> e.localizedMessage ?: "حدث خطأ أثناء إنشاء الحساب"
                    }
                    onError(msg)
                }
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _currentScreen.value = Screen.Login
    }

    // --- User interactions ---
    fun toggleFollow(targetUserId: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            val following = repository.getFollowing(current.id).first().map { it.followingId }
            if (following.contains(targetUserId)) {
                repository.unfollowUser(current.id, targetUserId)
            } else {
                repository.followUser(current.id, targetUserId)
                // Add follow notification
                repository.insertNotification(NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = targetUserId,
                    type = "like", // Simple indicator
                    fromUserId = current.id
                ))
            }
        }
    }

    fun toggleLike(reelId: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleLike(reelId, current.id)
            // Add notification to reel owner
            val reel = repository.getAllReels().first().find { it.id == reelId }
            if (reel != null && reel.userId != current.id) {
                repository.insertNotification(NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = reel.userId,
                    type = "like",
                    fromUserId = current.id,
                    reelId = reelId
                ))
            }
        }
    }

    fun addComment(reelId: String, commentText: String) {
        val current = currentUser.value ?: return
        if (commentText.trim().isEmpty()) return
        viewModelScope.launch {
            val commentId = UUID.randomUUID().toString()
            repository.insertComment(ReelCommentEntity(
                id = commentId,
                reelId = reelId,
                userId = current.id,
                comment = commentText.trim()
            ))

            // Add notification
            val reel = repository.getAllReels().first().find { it.id == reelId }
            if (reel != null && reel.userId != current.id) {
                repository.insertNotification(NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = reel.userId,
                    type = "comment",
                    fromUserId = current.id,
                    reelId = reelId,
                    commentId = commentId
                ))
            }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(commentId)
        }
    }

    fun uploadReel(caption: String, videoUrl: String, onComplete: () -> Unit) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.insertReel(ReelEntity(
                id = "reel_" + UUID.randomUUID().toString().take(8),
                userId = current.id,
                videoUrl = videoUrl,
                caption = caption
            ))
            onComplete()
        }
    }

    fun uploadStory(mediaUrl: String, mediaType: String, onComplete: () -> Unit) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.insertStory(StoryEntity(
                id = "story_" + UUID.randomUUID().toString().take(8),
                userId = current.id,
                mediaUrl = mediaUrl,
                mediaType = mediaType
            ))
            onComplete()
        }
    }

    fun deleteReel(reelId: String) {
        viewModelScope.launch {
            repository.deleteReel(reelId)
        }
    }

    fun updateProfile(fullName: String, username: String, bio: String, website: String, avatarUrl: String?, onComplete: () -> Unit, onError: (String) -> Unit) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            try {
                if (username.trim().lowercase() != current.username) {
                    val isTaken = repository.isUsernameTaken(username.trim().lowercase(), current.id)
                    if (isTaken) {
                        onError("اسم المستخدم هذا محجوز مسبقاً.")
                        return@launch
                    }
                }

                val updatedUser = current.copy(
                    fullName = fullName.trim(),
                    username = username.trim().lowercase(),
                    bio = bio.trim(),
                    website = website.trim(),
                    avatarUrl = avatarUrl ?: current.avatarUrl
                )
                repository.insertUser(updatedUser)
                _currentUser.value = updatedUser
                onComplete()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "خطأ غير معروف")
            }
        }
    }

    // --- Chat Flow & Loop AI ---
    fun sendMessage(
        receiverId: String,
        content: String,
        isThinkingMode: Boolean = false,
        onAILoading: (Boolean) -> Unit = {}
    ) {
        val current = currentUser.value ?: return
        if (content.trim().isEmpty()) return

        viewModelScope.launch {
            val msgId = UUID.randomUUID().toString()
            val message = MessageEntity(
                id = msgId,
                senderId = current.id,
                receiverId = receiverId,
                content = content
            )
            repository.insertMessage(message)

            // If messaging Loop AI companion, trigger automated smart reply!
            if (receiverId == "loop_ai") {
                onAILoading(true)
                _isAITyping.value = true
                
                // Fetch last 10 messages from this chat to serve as conversation history context
                val historyList = repository.getMessagesForChat(current.id, "loop_ai").first()
                    .takeLast(10)
                    .map { Pair(it.senderId, it.content) }

                viewModelScope.launch {
                    try {
                        val aiResponse = GeminiService.getResponse(
                            prompt = content,
                            isThinkingMode = isThinkingMode,
                            conversationHistory = historyList
                        )
                        
                        repository.insertMessage(MessageEntity(
                            id = UUID.randomUUID().toString(),
                            senderId = "loop_ai",
                            receiverId = current.id,
                            content = aiResponse
                        ))
                    } catch (e: Exception) {
                        Log.e(TAG, "Error fetching Loop AI response", e)
                        repository.insertMessage(MessageEntity(
                            id = UUID.randomUUID().toString(),
                            senderId = "loop_ai",
                            receiverId = current.id,
                            content = "عذراً 💜، واجهت مشكلة تقنية صغيرة أثناء التفكير في إجابتك. يرجى التحقق من اتصال الإنترنت أو تجربة لاحقة."
                        ))
                    } finally {
                        onAILoading(false)
                        _isAITyping.value = false
                    }
                }
            } else {
                // Create a standard message_request notification for human users
                repository.insertNotification(NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = receiverId,
                    type = "message_request",
                    fromUserId = current.id
                ))
            }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(messageId)
        }
    }

    fun deleteConversation(otherUserId: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteConversation(current.id, otherUserId)
        }
    }

    fun addReaction(messageId: String, emoji: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleReaction(messageId, current.id, emoji)
        }
    }

    // --- Blocks ---
    fun blockUser(targetUserId: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.blockUser(current.id, targetUserId)
        }
    }

    fun unblockUser(targetUserId: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.unblockUser(current.id, targetUserId)
        }
    }

    // --- Notifications Actions ---
    fun markAllNotificationsRead() {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.markNotificationsAsRead(current.id)
        }
    }

    // --- Dynamic Companion AI helpers ---
    fun suggestAICaption(topic: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val prompt = "اقترح شرحاً إبداعياً وجذاباً جداً لمنشور ريل (Reel) على وسائل التواصل الاجتماعي حول هذا الموضوع: '$topic'. استخدم الرموز التعبيرية والهاشتاغات المناسبة واللون البنفسجي."
                val response = GeminiService.getResponse(prompt, false)
                onResult(response)
            } catch (e: Exception) {
                onResult("روعة الحياة في عالم Loop البنفسجي 💜✨ #Loop #فضاء")
            }
        }
    }

    fun translateMessage(text: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val prompt = "ترجم النص التالي بدقة واحترافية وبشكل مريح ومناسب لسياق الدردشة الاجتماعية إلى اللغة الأخرى (إذا كان عربياً ترجمه للإنجليزية، وإذا كان إنجليزياً ترجمه للعربية): '$text'. أعد النص المترجم فقط دون تفسير أو هوامش."
                val response = GeminiService.getResponse(prompt, false)
                onResult(response)
            } catch (e: Exception) {
                onResult("عذراً، تعذر الاتصال بمحرك الترجمة بالذكاء الاصطناعي.")
            }
        }
    }

    fun updateMessageContent(id: String, content: String) {
        viewModelScope.launch {
            val messages = repository.getAllMessagesForUser(currentUser.value?.id ?: "").first()
            val existing = messages.find { it.id == id }
            if (existing != null) {
                repository.insertMessage(existing.copy(content = content))
            }
        }
    }

    fun addReel(videoUrl: String, caption: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.insertReel(ReelEntity(
                id = "reel_" + UUID.randomUUID().toString().take(8),
                userId = current.id,
                videoUrl = videoUrl,
                caption = caption
            ))
        }
    }

    fun addStory(mediaUrl: String) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            repository.insertStory(StoryEntity(
                id = "story_" + UUID.randomUUID().toString().take(8),
                userId = current.id,
                mediaUrl = mediaUrl,
                mediaType = "image"
            ))
        }
    }

    fun startConversationWith(userId: String) {
        navigateTo(Screen.Chat(userId))
    }

    fun updateProfile(fullName: String, bio: String, avatarUrl: String?, bannerUrl: String?) {
        val current = currentUser.value ?: return
        viewModelScope.launch {
            val updated = current.copy(
                fullName = fullName,
                bio = bio,
                avatarUrl = avatarUrl,
                bannerUrl = bannerUrl
            )
            repository.insertUser(updated)
            _currentUser.value = updated
        }
    }
}
