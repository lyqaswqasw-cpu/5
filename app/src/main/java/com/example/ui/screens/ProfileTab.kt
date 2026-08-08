package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ReelEntity
import com.example.data.model.UserEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.Screen
import com.example.ui.viewmodel.Tab

@Composable
fun ProfileTab(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    ProfileView(viewModel = viewModel, userId = currentUser?.id ?: "", onOpenSettings = onOpenSettings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileView(
    viewModel: MainViewModel,
    userId: String,
    onOpenSettings: () -> Unit
) {
    val lang by viewModel.currentLang.collectAsState()
    val users by viewModel.allUsers.collectAsState()
    val reels by viewModel.allReels.collectAsState()
    val loggedInUser by viewModel.currentUser.collectAsState()

    val profileUser = remember(userId, users) {
        users.find { it.id == userId }
    } ?: loggedInUser

    val isOwnProfile = profileUser?.id == loggedInUser?.id

    // Follower and following lists
    val followersFlow = remember(profileUser?.id) {
        viewModel.repository.getFollowers(profileUser?.id ?: "")
    }
    val followers by followersFlow.collectAsState(initial = emptyList())

    val followingFlow = remember(profileUser?.id) {
        viewModel.repository.getFollowing(profileUser?.id ?: "")
    }
    val following by followingFlow.collectAsState(initial = emptyList())

    val myFollowingFlow = remember(loggedInUser?.id) {
        viewModel.repository.getFollowing(loggedInUser?.id ?: "")
    }
    val myFollowing by myFollowingFlow.collectAsState(initial = emptyList())
    val isFollowing = myFollowing.any { it.followingId == profileUser?.id }

    val userReels = remember(profileUser?.id, reels) {
        reels.filter { it.userId == profileUser?.id }
    }

    var isEditProfileOpen by remember { mutableStateOf(false) }
    var isFollowersSheetOpen by remember { mutableStateOf(false) }
    var isFollowingSheetOpen by remember { mutableStateOf(false) }

    // Edit profile state variables
    var editFullName by remember(profileUser) { mutableStateOf(profileUser?.fullName ?: "") }
    var editBio by remember(profileUser) { mutableStateOf(profileUser?.bio ?: "") }
    var editAvatarUrl by remember(profileUser) { mutableStateOf(profileUser?.avatarUrl ?: "") }
    var editBannerUrl by remember(profileUser) { mutableStateOf(profileUser?.bannerUrl ?: "") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(Color(0xBB050505))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back button or settings
                if (!isOwnProfile) {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Main) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Lavender)
                    }
                } else {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Conversations) }) {
                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Chats", tint = Lavender)
                    }
                }

                Text(
                    text = "@" + (profileUser?.username ?: "user"),
                    color = Lavender,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                if (isOwnProfile) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Lavender)
                    }
                } else {
                    IconButton(onClick = { viewModel.navigateTo(Screen.Conversations) }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = Lavender)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Background cover and avatar section
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        // Banner background
                        AsyncImage(
                            model = profileUser?.bannerUrl ?: "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=600&q=80",
                            contentDescription = "Banner cover",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentScale = ContentScale.Crop
                        )

                        // Avatar floating over banner
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 24.dp)
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(DeepBlack)
                                .border(BorderStroke(3.dp, Lavender), CircleShape)
                        ) {
                            AsyncImage(
                                model = profileUser?.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80",
                                contentDescription = "Avatar",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                // Profile detail section
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profileUser?.fullName ?: "Loop Creator",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (profileUser?.isVerified == true) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.Verified,
                                    contentDescription = "Verified",
                                    tint = SoftPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "@" + (profileUser?.username ?: "user"),
                            color = Lavender,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )

                        if (profileUser?.bio?.isNotEmpty() == true) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = profileUser.bio,
                                color = TextSecondary,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Followers and stats counters row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Posts Count
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = userReels.size.toString(),
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (lang == "ar") "منشورات" else "Posts",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }

                                // Followers Count clickable
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { isFollowersSheetOpen = true }
                                ) {
                                    Text(
                                        text = followers.size.toString(),
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (lang == "ar") "متابِعون" else "Followers",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }

                                // Following Count clickable
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { isFollowingSheetOpen = true }
                                ) {
                                    Text(
                                        text = following.size.toString(),
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (lang == "ar") "متابَعين" else "Following",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            // Profile action buttons (Edit or follow/chat)
                            if (isOwnProfile) {
                                Button(
                                    onClick = { isEditProfileOpen = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (lang == "ar") "تعديل الملف" else "Edit Profile",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // Chat button
                                    IconButton(
                                        onClick = {
                                            viewModel.startConversationWith(profileUser?.id ?: "")
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x11FFFFFF))
                                    ) {
                                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Chat", tint = Lavender, modifier = Modifier.size(18.dp))
                                    }

                                    // Follow Button
                                    Button(
                                        onClick = { viewModel.toggleFollow(profileUser?.id ?: "") },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFollowing) Color(0x22FFFFFF) else PrimaryPurple
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.height(36.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = if (isFollowing) (if (lang == "ar") "متابَع" else "Following") else (if (lang == "ar") "متابعة" else "Follow"),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0x11FFFFFF))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Grid post listing
                if (userReels.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (lang == "ar") "لا توجد منشورات حتى الآن." else "No posts added yet.",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    item {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp) // Bound height nested within LazyColumn
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gridItems(userReels) { reel ->
                                ReelGridItem(
                                    reel = reel,
                                    onClick = {
                                        viewModel.switchTab(Tab.Reels)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- Edit Profile overlay bottom sheet model ---
        if (isEditProfileOpen) {
            AlertDialog(
                onDismissRequest = { isEditProfileOpen = false },
                containerColor = SurfaceCard,
                title = {
                    Text(
                        text = if (lang == "ar") "تعديل الملف الشخصي" else "Edit Profile Details",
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
                        OutlinedTextField(
                            value = editFullName,
                            onValueChange = { editFullName = it },
                            placeholder = { Text(if (lang == "ar") "الاسم الكامل" else "Full Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SoftPurple,
                                unfocusedBorderColor = Color(0x11FFFFFF),
                                focusedContainerColor = Color(0x05FFFFFF),
                                unfocusedContainerColor = Color(0x05FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = editBio,
                            onValueChange = { editBio = it },
                            placeholder = { Text(if (lang == "ar") "النبذة التعريفية" else "Bio description") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SoftPurple,
                                unfocusedBorderColor = Color(0x11FFFFFF),
                                focusedContainerColor = Color(0x05FFFFFF),
                                unfocusedContainerColor = Color(0x05FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = editAvatarUrl,
                            onValueChange = { editAvatarUrl = it },
                            placeholder = { Text(if (lang == "ar") "رابط الصورة الشخصية" else "Profile Picture URL") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SoftPurple,
                                unfocusedBorderColor = Color(0x11FFFFFF),
                                focusedContainerColor = Color(0x05FFFFFF),
                                unfocusedContainerColor = Color(0x05FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = editBannerUrl,
                            onValueChange = { editBannerUrl = it },
                            placeholder = { Text(if (lang == "ar") "رابط صورة الغلاف" else "Cover Banner URL") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SoftPurple,
                                unfocusedBorderColor = Color(0x11FFFFFF),
                                focusedContainerColor = Color(0x05FFFFFF),
                                unfocusedContainerColor = Color(0x05FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateProfile(
                                fullName = editFullName,
                                bio = editBio,
                                avatarUrl = editAvatarUrl.ifBlank { null },
                                bannerUrl = editBannerUrl.ifBlank { null }
                            )
                            isEditProfileOpen = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Text(if (lang == "ar") "حفظ التغييرات" else "Save Changes", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isEditProfileOpen = false }) {
                        Text(if (lang == "ar") "إلغاء" else "Cancel", color = TextSecondary)
                    }
                }
            )
        }

        // --- Followers overlay List ---
        if (isFollowersSheetOpen) {
            AlertDialog(
                onDismissRequest = { isFollowersSheetOpen = false },
                containerColor = SurfaceCard,
                title = {
                    Text(
                        text = if (lang == "ar") "المتابِعون" else "Followers",
                        color = Lavender,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (followers.isEmpty()) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                                    Text(text = if (lang == "ar") "لا يوجد متابعين بعد" else "No followers yet", color = TextSecondary)
                                }
                            }
                        } else {
                            items(followers) { follow ->
                                val followerUser = users.find { it.id == follow.followerId }
                                if (followerUser != null) {
                                    UserSearchRow(
                                        user = followerUser,
                                        onClick = {
                                            isFollowersSheetOpen = false
                                            viewModel.navigateTo(Screen.UserProfile(followerUser.id))
                                        }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { isFollowersSheetOpen = false }) {
                        Text(if (lang == "ar") "إغلاق" else "Close", color = Lavender)
                    }
                }
            )
        }

        // --- Following overlay List ---
        if (isFollowingSheetOpen) {
            AlertDialog(
                onDismissRequest = { isFollowingSheetOpen = false },
                containerColor = SurfaceCard,
                title = {
                    Text(
                        text = if (lang == "ar") "يتابع" else "Following",
                        color = Lavender,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (following.isEmpty()) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                                    Text(text = if (lang == "ar") "لا يتابع أحداً بعد" else "Not following anyone yet", color = TextSecondary)
                                }
                            }
                        } else {
                            items(following) { follow ->
                                val followedUser = users.find { it.id == follow.followingId }
                                if (followedUser != null) {
                                    UserSearchRow(
                                        user = followedUser,
                                        onClick = {
                                            isFollowingSheetOpen = false
                                            viewModel.navigateTo(Screen.UserProfile(followedUser.id))
                                        }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { isFollowingSheetOpen = false }) {
                        Text(if (lang == "ar") "إغلاق" else "Close", color = Lavender)
                    }
                }
            )
        }
    }
}
