package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun SearchTab(viewModel: MainViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchFilter by viewModel.searchFilter.collectAsState()
    val lang by viewModel.currentLang.collectAsState()

    val users by viewModel.allUsers.collectAsState()
    val reels by viewModel.allReels.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    // Filtered data based on query
    val filteredUsers = remember(searchQuery, users, currentUser) {
        if (searchQuery.isBlank()) {
            users.filter { it.id != currentUser?.id }
        } else {
            users.filter {
                it.id != currentUser?.id &&
                it.username.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val filteredReels = remember(searchQuery, reels) {
        if (searchQuery.isBlank()) {
            reels
        } else {
            reels.filter {
                it.caption.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .statusBarsPadding()
            .padding(top = 16.dp)
    ) {
        // --- Search bar input field ---
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text(if (lang == "ar") "ابحث عن أصدقاء، ريلز، هاشتاغات..." else "Search friends, reels, hashtags...") },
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
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- Filter Tabs Selector ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val filters = listOf(
                Pair("users", if (lang == "ar") "الأشخاص" else "People"),
                Pair("reels", if (lang == "ar") "المنشورات" else "Posts")
            )

            filters.forEach { (key, label) ->
                val isSelected = searchFilter == key
                Button(
                    onClick = { viewModel.setSearchFilter(key) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) PrimaryPurple else Color(0x11FFFFFF)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else Lavender,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Results Section ---
        if (searchFilter == "users") {
            if (filteredUsers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (lang == "ar") "لا يوجد نتائج مطابقة للبحث." else "No users found matching query.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredUsers) { user ->
                        UserSearchRow(
                            user = user,
                            onClick = { viewModel.navigateTo(Screen.UserProfile(user.id)) }
                        )
                    }
                }
            }
        } else {
            if (filteredReels.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (lang == "ar") "لا يوجد منشورات تطابق هذا البحث." else "No posts found matching query.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredReels) { reel ->
                        ReelGridItem(
                            reel = reel,
                            onClick = {
                                viewModel.switchTab(Tab.Reels)
                                // We can also navigate or scroll if needed, but switching to tab is robust
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserSearchRow(
    user: UserEntity,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .clickable { onClick() }
            .border(BorderStroke(1.dp, BorderLavender), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = user.avatarUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=100&q=80",
            contentDescription = user.fullName,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user.fullName,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
                if (user.isVerified) {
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
                text = "@" + user.username,
                color = Lavender,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (user.bio.isNotEmpty()) {
                Text(
                    text = user.bio,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun ReelGridItem(
    reel: ReelEntity,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.DarkGray)
            .clickable { onClick() }
    ) {
        // Simple static overlay or icon representing video post since playing is on Reels view
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF161226)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = Lavender.copy(alpha = 0.3f),
                modifier = Modifier.size(36.dp)
            )
            
            // Text overlays representing captions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Text(
                    text = reel.caption,
                    color = Color.White,
                    fontSize = 10.sp,
                    maxLines = 2,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 12.sp
                )
            }
        }
    }
}
