package com.example.ui.screens

import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.model.ReelEntity
import com.example.data.model.StoryEntity
import com.example.data.model.UserEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.Screen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTab(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit
) {
    val lang by viewModel.currentLang.collectAsState()
    val reels by viewModel.allReels.collectAsState()
    val users by viewModel.allUsers.collectAsState()
    val stories by viewModel.allStories.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var activeStoryToView by remember { mutableStateOf<StoryEntity?>(null) }
    var selectedReelForComments by remember { mutableStateOf<ReelEntity?>(null) }

    var publishOptionsOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // --- Custom Header ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(Color(0xBB050505))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Chats Navigation Button
                IconButton(onClick = { viewModel.navigateTo(Screen.Conversations) }) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = "Chats",
                        tint = Lavender,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Logo Title
                Text(
                    text = "𝓛𝓸𝓸𝓹",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    color = Lavender
                )

                // Plus Add Action Button
                IconButton(onClick = { publishOptionsOpen = true }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Post",
                        tint = Lavender,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Stories and Posts List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // --- Stories Row Section ---
                item {
                    StoriesRow(
                        stories = stories,
                        users = users,
                        currentUser = currentUser,
                        onAddStory = { viewModel.navigateTo(Screen.AddStory) },
                        onViewStory = { activeStoryToView = it },
                        lang = lang
                    )
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0x11FFFFFF))
                    )
                }

                // --- Feed Posts Section ---
                if (reels.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 120.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.EmojiEmotions,
                                contentDescription = null,
                                tint = SoftPurple.copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (lang == "ar") "تابع أشخاصاً لمشاهدة ريلز ممتعة!" else "Follow creators to see their stories!",
                                color = TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    items(reels) { reel ->
                        val owner = users.find { it.id == reel.userId }
                        PostCard(
                            reel = reel,
                            owner = owner,
                            viewModel = viewModel,
                            onOpenComments = { selectedReelForComments = reel },
                            lang = lang
                        )
                    }
                }
            }
        }

        // --- Custom Publish Options Modal Sheet ---
        if (publishOptionsOpen) {
            AlertDialog(
                onDismissRequest = { publishOptionsOpen = false },
                containerColor = SurfaceCard,
                title = {
                    Text(
                        text = if (lang == "ar") "انشر ما يحلو لك ✨" else "Share what you love ✨",
                        color = Lavender,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                publishOptionsOpen = false
                                viewModel.navigateTo(Screen.AddReel)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (lang == "ar") "نشر فيديو ريل جديد" else "Publish Reel Video",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                publishOptionsOpen = false
                                viewModel.navigateTo(Screen.AddStory)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = Lavender)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (lang == "ar") "نشر قصة يومية" else "Publish Story",
                                color = Lavender,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { publishOptionsOpen = false }) {
                        Text(if (lang == "ar") "إلغاء" else "Cancel", color = TextSecondary)
                    }
                }
            )
        }

        // --- Story Viewer Screen Modal Overlay ---
        activeStoryToView?.let { story ->
            val storyOwner = users.find { it.id == story.userId }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                // Main Story image
                AsyncImage(
                    model = story.mediaUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )

                // Top story owner header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = storyOwner?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
                            contentDescription = null,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = storyOwner?.fullName ?: "Loop User",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "@" + (storyOwner?.username ?: "user"),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(onClick = { activeStoryToView = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
        }

        // --- Comments Bottom Sheet Dialog ---
        selectedReelForComments?.let { reel ->
            CommentsBottomSheet(
                reel = reel,
                viewModel = viewModel,
                onDismiss = { selectedReelForComments = null },
                lang = lang
            )
        }
    }
}

@Composable
fun StoriesRow(
    stories: List<StoryEntity>,
    users: List<UserEntity>,
    currentUser: UserEntity?,
    onAddStory: () -> Unit,
    onViewStory: (StoryEntity) -> Unit,
    lang: String
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Add User Story Circle
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onAddStory() }
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(BorderStroke(2.dp, SoftPurple), CircleShape)
                        .padding(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0x33C7B9FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Story",
                            tint = Lavender,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (lang == "ar") "قصتي" else "My Story",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Active stories
        val groupedStories = stories.groupBy { it.userId }
        items(groupedStories.keys.toList()) { userId ->
            if (userId == currentUser?.id) return@items
            val user = users.find { it.id == userId } ?: return@items
            val latestStory = groupedStories[userId]?.firstOrNull() ?: return@items

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onViewStory(latestStory) }
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(
                            BorderStroke(
                                2.dp,
                                Brush.linearGradient(listOf(Lavender, PrimaryPurple))
                            ),
                            CircleShape
                        )
                        .padding(3.dp)
                ) {
                    AsyncImage(
                        model = user.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
                        contentDescription = user.fullName,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = user.fullName.take(10),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun PostCard(
    reel: ReelEntity,
    owner: UserEntity?,
    viewModel: MainViewModel,
    onOpenComments: () -> Unit,
    lang: String
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    
    val commentsCountFlow = remember(reel.id) { viewModel.repository.getCommentCount(reel.id) }
    val commentsCount by commentsCountFlow.collectAsState(initial = 0)

    val likesCountFlow = remember(reel.id) { viewModel.repository.getLikeCount(reel.id) }
    val likesCount by likesCountFlow.collectAsState(initial = 0)

    val isLikedFlow = remember(reel.id, currentUser?.id) { 
        viewModel.repository.isReelLikedByUser(reel.id, currentUser?.id ?: "") 
    }
    val isLiked by isLikedFlow.collectAsState(initial = false)

    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, BorderLavender)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Post Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.clickable {
                        viewModel.navigateTo(Screen.UserProfile(reel.userId))
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = owner?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
                        contentDescription = owner?.fullName,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = owner?.fullName ?: "Loop User",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            if (owner?.isVerified == true) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = SoftPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "@" + (owner?.username ?: "user"),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                // Delete own posts OR show report options
                IconButton(onClick = {
                    if (reel.userId == currentUser?.id) {
                        viewModel.deleteReel(reel.id)
                    } else {
                        viewModel.blockUser(reel.userId)
                    }
                }) {
                    Icon(
                        imageVector = if (reel.userId == currentUser?.id) Icons.Default.DeleteOutline else Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = TextSecondary
                    )
                }
            }

            // Post Video view
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(Color.Black)
                    .clickable { isPlaying = !isPlaying },
                contentAlignment = Alignment.Center
            ) {
                // Embedded android VideoView for direct reliable playbacks
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoPath(reel.videoUrl)
                            setOnPreparedListener { player ->
                                player.isLooping = true
                                if (isPlaying) player.start()
                                if (isMuted) player.setVolume(0f, 0f) else player.setVolume(1f, 1f)
                            }
                        }
                    },
                    update = { view ->
                        if (isPlaying) {
                            view.start()
                        } else {
                            view.pause()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Big play pause icon overlays
                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                // Volume button overlays
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = "Mute",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Post Actions (Like, Comment, Share)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.toggleLike(reel.id) }) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) Color(0xFFFF4D6D) else TextSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = likesCount.toString(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(16.dp))

                IconButton(onClick = { onOpenComments() }) {
                    Icon(
                        imageVector = Icons.Default.ModeComment,
                        contentDescription = "Comment",
                        tint = TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = commentsCount.toString(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(16.dp))

                IconButton(onClick = { /* Share simulation */ }) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Post Caption
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = reel.caption,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(reel.createdAt)),
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun CommentsBottomSheet(
    reel: ReelEntity,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    lang: String
) {
    val commentsFlow = remember(reel.id) { viewModel.repository.getCommentsForReel(reel.id) }
    val comments by commentsFlow.collectAsState(initial = emptyList())
    val users by viewModel.allUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var commentText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        containerColor = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .height(550.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (lang == "ar") "التعليقات" else "Comments",
                    color = Lavender,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                IconButton(onClick = { onDismiss() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Lavender)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (comments.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (lang == "ar") "لا توجد تعليقات بعد. كن أول من يعلق!" else "No comments yet. Start the conversation!",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(comments) { comment ->
                            val commentator = users.find { it.id == comment.userId }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                AsyncImage(
                                    model = commentator?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = commentator?.fullName ?: "User",
                                        fontWeight = FontWeight.Bold,
                                        color = Lavender,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = comment.comment,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Text(
                                        text = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(comment.createdAt)),
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                if (comment.userId == currentUser?.id || reel.userId == currentUser?.id) {
                                    IconButton(
                                        onClick = { viewModel.deleteComment(comment.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF4D6D), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Comment input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text(if (lang == "ar") "اكتب تعليقاً..." else "Write a comment...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SoftPurple,
                            unfocusedBorderColor = Color(0x11FFFFFF),
                            focusedContainerColor = Color(0x05FFFFFF),
                            unfocusedContainerColor = Color(0x05FFFFFF)
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                viewModel.addComment(reel.id, commentText)
                                commentText = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PrimaryPurple)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        confirmButton = {}
    )
}
