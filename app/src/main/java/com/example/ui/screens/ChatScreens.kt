package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ConversationWithLastMessage
import com.example.data.model.MessageEntity
import com.example.data.model.UserEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.Screen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConversationsScreen(viewModel: MainViewModel) {
    val lang by viewModel.currentLang.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val users by viewModel.allUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showNewChatDialog by remember { mutableStateOf(false) }

    val filteredConversations = remember(conversations, searchQuery, users) {
        if (searchQuery.isBlank()) {
            conversations
        } else {
            conversations.filter { conv ->
                val peer = users.find { it.id == conv.peerId }
                peer?.fullName?.contains(searchQuery, ignoreCase = true) == true ||
                peer?.username?.contains(searchQuery, ignoreCase = true) == true
            }
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepBlack)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Main) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Lavender)
                    }

                    Text(
                        text = if (lang == "ar") "محادثاتي 💜" else "Conversations 💜",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    IconButton(onClick = { showNewChatDialog = true }) {
                        Icon(Icons.Default.AddComment, contentDescription = "New Chat", tint = Lavender)
                    }
                }
            }
        },
        containerColor = DeepBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (lang == "ar") "ابحث عن محادثة..." else "Search chat...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SoftPurple) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SoftPurple,
                    unfocusedBorderColor = Color(0x11FFFFFF),
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            // Conversations List
            if (filteredConversations.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = SoftPurple.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (lang == "ar") "ابدأ محادثة جديدة لتظهر هنا!" else "Start a new conversation to see it here!",
                        color = TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredConversations) { conv ->
                        val peerUser = users.find { it.id == conv.peerId }
                        ConversationRowItem(
                            conversation = conv,
                            peer = peerUser,
                            lang = lang,
                            onClick = {
                                viewModel.navigateTo(Screen.Chat(conv.peerId))
                            }
                        )
                    }
                }
            }
        }

        // --- New Chat Start Dialog ---
        if (showNewChatDialog) {
            val potentialPeers = users.filter { it.id != currentUser?.id }

            AlertDialog(
                onDismissRequest = { showNewChatDialog = false },
                containerColor = SurfaceCard,
                title = {
                    Text(
                        text = if (lang == "ar") "ابدأ محادثة" else "Start a Chat",
                        color = Lavender,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (lang == "ar") "اختر صديقاً للمراسلة:" else "Select a friend to message:",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(potentialPeers) { user ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x05FFFFFF))
                                        .clickable {
                                            showNewChatDialog = false
                                            viewModel.startConversationWith(user.id)
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = user.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = user.fullName,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "@" + user.username,
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showNewChatDialog = false }) {
                        Text(if (lang == "ar") "إغلاق" else "Close", color = Lavender)
                    }
                }
            )
        }
    }
}

@Composable
fun ConversationRowItem(
    conversation: ConversationWithLastMessage,
    peer: UserEntity?,
    lang: String,
    onClick: () -> Unit
) {
    val dateText = remember(conversation.timestamp) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        formatter.format(Date(conversation.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceCard)
            .border(BorderStroke(1.dp, BorderLavender), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Peer Avatar
        Box(modifier = Modifier.size(54.dp)) {
            AsyncImage(
                model = peer?.avatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=100&q=80",
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            // AI dynamic pulsing badge status indicator
            if (peer?.id == "loop_ai") {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple)
                        .border(BorderStroke(2.dp, SurfaceCard), CircleShape)
                        .align(Alignment.BottomEnd)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Message texts details
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = peer?.fullName ?: "Loop Peer",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp
                    )
                    if (peer?.isVerified == true) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = null,
                            tint = SoftPurple,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Text(
                    text = dateText,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = conversation.lastMessage,
                fontSize = 13.sp,
                color = if (peer?.id == "loop_ai") Lavender else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ChatScreen(viewModel: MainViewModel, peerId: String) {
    val lang by viewModel.currentLang.collectAsState()
    val users by viewModel.allUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val messagesFlow = remember(peerId, currentUser?.id) {
        viewModel.repository.getMessagesForChat(currentUser?.id ?: "", peerId)
    }
    val messages by messagesFlow.collectAsState(initial = emptyList())

    val peer = remember(peerId, users) { users.find { it.id == peerId } }

    var isThinkingMode by remember { mutableStateOf(false) }
    var isAILoading by remember { mutableStateOf(false) }

    var textInput by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    // Smooth scroll to bottom on new message incoming
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCard)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .border(BorderStroke(1.dp, BorderLavender), RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { viewModel.navigateTo(Screen.UserProfile(peerId)) }
                    ) {
                        IconButton(onClick = { viewModel.navigateTo(Screen.Conversations) }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Lavender)
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        AsyncImage(
                            model = peer?.avatarUrl ?: "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=100&q=80",
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = peer?.fullName ?: "Chat Peer",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 15.sp
                                )
                                if (peer?.isVerified == true) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = SoftPurple,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (peerId == "loop_ai") (if (lang == "ar") "مستعد للمساعدة 🪐" else "Ready to assist 🪐") else (if (lang == "ar") "متصل الآن" else "Active now"),
                                color = if (peerId == "loop_ai") Lavender else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Thinking Mode toggler for AI assistant
                    if (peerId == "loop_ai") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (lang == "ar") "تفكير عميق" else "Think Mode",
                                fontSize = 10.sp,
                                color = if (isThinkingMode) Lavender else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Switch(
                                checked = isThinkingMode,
                                onCheckedChange = { isThinkingMode = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Lavender,
                                    checkedTrackColor = PrimaryPurple,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = Color(0x22FFFFFF)
                                )
                            )
                        }
                    } else {
                        IconButton(onClick = { viewModel.blockUser(peerId) }) {
                            Icon(Icons.Default.Block, contentDescription = "Block user", tint = Color(0xFFFF4D6D))
                        }
                    }
                }
            }
        },
        containerColor = DeepBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Chat bubble flow
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(messages) { msg ->
                    val isMe = msg.senderId == currentUser?.id
                    ChatBubble(
                        message = msg,
                        isMe = isMe,
                        viewModel = viewModel,
                        lang = lang,
                        onTranslationReceived = { translated ->
                            viewModel.updateMessageContent(msg.id, translated)
                        }
                    )
                }

                if (isAILoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = SoftPurple,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = if (lang == "ar") "Loop يفكر..." else "Loop is analyzing...",
                                color = Lavender,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Input panel bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCard)
                    .border(BorderStroke(1.dp, BorderLavender), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .imePadding() // keep above keyboard dynamically
                    .navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Media attachment simulation icon
                IconButton(onClick = {
                    val fallbackSimulatedImages = listOf(
                        "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=400&q=80",
                        "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?auto=format&fit=crop&w=400&q=80",
                        "https://images.unsplash.com/photo-1501854140801-50d01698950b?auto=format&fit=crop&w=400&q=80"
                    )
                    // Simulate attaching image by setting input text
                    textInput += " [Attached simulated image: ${fallbackSimulatedImages.random()}] "
                }) {
                    Icon(Icons.Outlined.Image, contentDescription = "Add Image", tint = Lavender)
                }

                // Main Text Input Field
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text(if (lang == "ar") "اكتب رسالة..." else "Type a message...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SoftPurple,
                        unfocusedBorderColor = Color(0x11FFFFFF),
                        focusedContainerColor = Color(0x05FFFFFF),
                        unfocusedContainerColor = Color(0x05FFFFFF),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Send Button
                IconButton(
                    onClick = {
                        val trimmed = textInput.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.sendMessage(
                                receiverId = peerId,
                                content = trimmed,
                                isThinkingMode = isThinkingMode,
                                onAILoading = { isAILoading = it }
                            )
                            textInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ChatBubble(
    message: MessageEntity,
    isMe: Boolean,
    viewModel: MainViewModel,
    lang: String,
    onTranslationReceived: (String) -> Unit
) {
    val dateText = remember(message.createdAt) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        formatter.format(Date(message.createdAt))
    }

    var isTranslating by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isMe) 20.dp else 0.dp,
                        bottomEnd = if (isMe) 0.dp else 20.dp
                    )
                )
                .background(if (isMe) PrimaryPurple else SurfaceCard)
                .border(
                    BorderStroke(1.dp, if (isMe) Color.Transparent else BorderLavender),
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isMe) 20.dp else 0.dp,
                        bottomEnd = if (isMe) 0.dp else 20.dp
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column {
                // If it contains simulated attachment image, display it beautifully!
                if (message.content.contains("[Attached simulated image:")) {
                    val imageUrl = message.content
                        .substringAfter("[Attached simulated image:")
                        .substringBefore("]")
                        .trim()
                    
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Attachment preview",
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Main Message Content
                Text(
                    text = message.content,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(if (message.content.length > 20) 1f else 0.4f)
                ) {
                    Text(
                        text = dateText,
                        fontSize = 10.sp,
                        color = if (isMe) Color.White.copy(alpha = 0.7f) else TextSecondary
                    )
                    if (isMe) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Sent",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // --- Custom Interactive AI Tools Bar (Directly under bubbles) ---
        if (!isMe) {
            Row(
                modifier = Modifier
                    .padding(top = 4.dp, start = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. AI Translator Option
                Button(
                    onClick = {
                        isTranslating = true
                        viewModel.translateMessage(
                            text = message.content,
                            onResult = { result ->
                                isTranslating = false
                                onTranslationReceived(result)
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x11C7B9FF)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(24.dp),
                    enabled = !isTranslating
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Translate, contentDescription = null, tint = Lavender, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isTranslating) "..." else (if (lang == "ar") "ترجم بالذكاء" else "AI Translate"),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Lavender
                        )
                    }
                }

                // 2. AI Smart Response Generator (Suggest Answer)
                Button(
                    onClick = {
                        viewModel.sendMessage(
                            receiverId = message.senderId,
                            content = "Generate a beautifully structured response to this: '${message.content}'",
                            isThinkingMode = false,
                            onAILoading = {}
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x11C7B9FF)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(24.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SoftPurple, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (lang == "ar") "ذكاء تفاعلي" else "Smart Reply",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftPurple
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BlockedUsersScreen(viewModel: MainViewModel) {
    val lang by viewModel.currentLang.collectAsState()
    val blockedUsers by viewModel.blockedUsers.collectAsState()
    val users by viewModel.allUsers.collectAsState()

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepBlack)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Main) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Lavender)
                    }

                    Text(
                        text = if (lang == "ar") "المستخدمين المحظورين" else "Blocked Users",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }
            }
        },
        containerColor = DeepBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (blockedUsers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (lang == "ar") "لا يوجد مستخدمين محظورين حالياً." else "No blocked users currently.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(blockedUsers) { block ->
                        val blockedUser = users.find { it.id == block.blockedId }
                        if (blockedUser != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SurfaceCard)
                                    .border(BorderStroke(1.dp, BorderLavender), RoundedCornerShape(16.dp))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = blockedUser.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = blockedUser.fullName,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "@" + blockedUser.username,
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Button(
                                    onClick = { viewModel.unblockUser(block.blockedId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (lang == "ar") "إلغاء الحظر" else "Unblock",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
