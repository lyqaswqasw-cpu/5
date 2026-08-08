package com.example.ui.screens

import android.widget.VideoView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ModeComment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.model.ReelEntity
import com.example.data.model.UserEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.Screen

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReelsTab(viewModel: MainViewModel) {
    val reels by viewModel.allReels.collectAsState()
    val users by viewModel.allUsers.collectAsState()
    val lang by viewModel.currentLang.collectAsState()

    var selectedReelForComments by remember { mutableStateOf<ReelEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (reels.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.Movie,
                    contentDescription = null,
                    tint = SoftPurple.copy(alpha = 0.5f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (lang == "ar") "لا توجد فيديوهات ريلز حتى الآن." else "No reels published yet.",
                    color = TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })

            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = reels[page]
                val owner = users.find { it.id == reel.userId }

                ReelPageItem(
                    reel = reel,
                    owner = owner,
                    viewModel = viewModel,
                    isActive = pagerState.currentPage == page,
                    onOpenComments = { selectedReelForComments = reel },
                    lang = lang
                )
            }
        }

        // --- Comments Bottom Sheet Overlay ---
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
fun ReelPageItem(
    reel: ReelEntity,
    owner: UserEntity?,
    viewModel: MainViewModel,
    isActive: Boolean,
    onOpenComments: () -> Unit,
    lang: String
) {
    val currentUser by viewModel.currentUser.collectAsState()
    var isMuted by remember { mutableStateOf(true) }

    val commentsCountFlow = remember(reel.id) { viewModel.repository.getCommentCount(reel.id) }
    val commentsCount by commentsCountFlow.collectAsState(initial = 0)

    val likesCountFlow = remember(reel.id) { viewModel.repository.getLikeCount(reel.id) }
    val likesCount by likesCountFlow.collectAsState(initial = 0)

    val isLikedFlow = remember(reel.id, currentUser?.id) { 
        viewModel.repository.isReelLikedByUser(reel.id, currentUser?.id ?: "") 
    }
    val isLiked by isLikedFlow.collectAsState(initial = false)

    val followingFlow = remember(currentUser?.id) { 
        viewModel.repository.getFollowing(currentUser?.id ?: "") 
    }
    val following by followingFlow.collectAsState(initial = emptyList())
    val isFollowing = following.any { it.followingId == reel.userId }

    // Increment View count once active
    LaunchedEffect(isActive) {
        if (isActive && currentUser != null) {
            viewModel.repository.insertView(reel.id, currentUser!!.id)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Fullscreen Translucent Video View
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoPath(reel.videoUrl)
                    setOnPreparedListener { player ->
                        player.isLooping = true
                        if (isActive) player.start()
                        if (isMuted) player.setVolume(0f, 0f) else player.setVolume(1f, 1f)
                    }
                }
            },
            update = { view ->
                if (isActive) {
                    view.start()
                } else {
                    view.pause()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Dark gradient shade overlay for text clarity
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.1f),
                            Color.Black.copy(alpha = 0.8f)
                        )
                    )
                )
        )

        // Bottom Left - Creator Information & Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.75f)
                .padding(24.dp)
                .navigationBarsPadding() // avoid overlapping with systems gesture bar
        ) {
            // User Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    viewModel.navigateTo(Screen.UserProfile(reel.userId))
                }
            ) {
                AsyncImage(
                    model = owner?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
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
                        color = Lavender,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (reel.userId != currentUser?.id) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Button(
                        onClick = { viewModel.toggleFollow(reel.userId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) Color(0x22FFFFFF) else PrimaryPurple
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = if (isFollowing) (if (lang == "ar") "متابَع" else "Following") else (if (lang == "ar") "متابعة" else "Follow"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Caption Text
            Text(
                text = reel.caption,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right Side - Actions Panel (Like, Comment, Share, Audio/Mute)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 40.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Like Action
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { viewModel.toggleLike(reel.id) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.4f))
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) Color(0xFFFF4D6D) else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = likesCount.toString(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Comment Action
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { onOpenComments() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.4f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ModeComment,
                        contentDescription = "Comment",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = commentsCount.toString(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Mute Action Toggle
            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Options Action (Delete or block)
            IconButton(
                onClick = {
                    if (reel.userId == currentUser?.id) {
                        viewModel.deleteReel(reel.id)
                    } else {
                        viewModel.blockUser(reel.userId)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
            ) {
                Icon(
                    imageVector = if (reel.userId == currentUser?.id) Icons.Default.DeleteOutline else Icons.Default.Block,
                    contentDescription = "Options",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
