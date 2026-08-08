package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.VideoCameraBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.Screen

@Composable
fun AddReelScreen(viewModel: MainViewModel) {
    val lang by viewModel.currentLang.collectAsState()
    var caption by remember { mutableStateOf("") }
    var selectedVideoUrl by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }

    // Hardcoded high-quality vertical MP4 URLs for simulation that load instantly!
    val simulatedVideos = listOf(
        Pair("Space Aurora", "https://assets.mixkit.co/videos/preview/mixkit-stars-in-space-background-1611-large.mp4"),
        Pair("Cozy Rain", "https://assets.mixkit.co/videos/preview/mixkit-raindrops-on-a-window-sil-1536-large.mp4"),
        Pair("Forest Stream", "https://assets.mixkit.co/videos/preview/mixkit-waterfall-in-forest-2213-large.mp4"),
        Pair("Neon Streets", "https://assets.mixkit.co/videos/preview/mixkit-neon-light-signs-at-night-in-city-streets-34283-large.mp4")
    )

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
                        text = if (lang == "ar") "نشر ريل جديد 🎬" else "Publish New Reel 🎬",
                        fontSize = 18.sp,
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (lang == "ar") "1. اختر الفيديو المراد نشره:" else "1. Choose video to publish:",
                color = Lavender,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            // Video Grid selector simulation
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(simulatedVideos) { (name, url) ->
                    val isSelected = selectedVideoUrl == url
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) PrimaryPurple else SurfaceCard)
                            .border(
                                BorderStroke(2.dp, if (isSelected) Lavender else Color(0x11FFFFFF)),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedVideoUrl = url }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.VideoCameraBack, contentDescription = null, tint = if (isSelected) Color.White else SoftPurple)
                            Text(text = name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text(
                text = if (lang == "ar") "2. اكتب شرح الفيديو:" else "2. Write reel caption:",
                color = Lavender,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                placeholder = { Text(if (lang == "ar") "اكتب شيئاً مميزاً هنا..." else "Describe your reel here...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SoftPurple,
                    unfocusedBorderColor = Color(0x11FFFFFF),
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            // --- Custom Interactive Gemini AI Caption Suggestion helper ---
            Button(
                onClick = {
                    aiLoading = true
                    viewModel.suggestAICaption(
                        topic = caption.ifBlank { "Purple Social Media App" },
                        onResult = { result ->
                            aiLoading = false
                            caption = result
                        }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0x11C7B9FF)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                enabled = !aiLoading
            ) {
                if (aiLoading) {
                    CircularProgressIndicator(color = SoftPurple, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SoftPurple, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lang == "ar") "توليد شرح بالذكاء الاصطناعي ✨" else "Suggest Creative Caption with Gemini ✨",
                            color = SoftPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Submit Post Button
            Button(
                onClick = {
                    if (selectedVideoUrl.isNotBlank() && caption.isNotBlank()) {
                        viewModel.addReel(videoUrl = selectedVideoUrl, caption = caption)
                        viewModel.navigateTo(Screen.Main)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                shape = RoundedCornerShape(28.dp),
                enabled = selectedVideoUrl.isNotBlank() && caption.isNotBlank()
            ) {
                Text(
                    text = if (lang == "ar") "انشر الآن" else "Publish Reel",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun AddStoryScreen(viewModel: MainViewModel) {
    val lang by viewModel.currentLang.collectAsState()
    var selectedImageUrl by remember { mutableStateOf("") }

    // Curated high quality Unsplash images that render beautifully inside the app
    val storyImages = listOf(
        "https://images.unsplash.com/photo-1518531933037-91b2f5f229cc?auto=format&fit=crop&w=400&q=80",
        "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=400&q=80",
        "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?auto=format&fit=crop&w=400&q=80",
        "https://images.unsplash.com/photo-1501854140801-50d01698950b?auto=format&fit=crop&w=400&q=80",
        "https://images.unsplash.com/photo-1447752875215-b2761acb3c5d?auto=format&fit=crop&w=400&q=80",
        "https://images.unsplash.com/photo-1469474968028-56623f02e42e?auto=format&fit=crop&w=400&q=80"
    )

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
                        text = if (lang == "ar") "نشر قصة يومية 📸" else "Publish Daily Story 📸",
                        fontSize = 18.sp,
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (lang == "ar") "اختر صورة لقصتك:" else "Select an image for your story:",
                color = Lavender,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            // Story Image Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(storyImages) { url ->
                    val isSelected = selectedImageUrl == url
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceCard)
                            .border(
                                BorderStroke(3.dp, if (isSelected) Lavender else Color.Transparent),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedImageUrl = url }
                    ) {
                        AsyncImage(
                            model = url,
                            contentDescription = "Story image preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            // Submit Story Button
            Button(
                onClick = {
                    if (selectedImageUrl.isNotBlank()) {
                        viewModel.addStory(selectedImageUrl)
                        viewModel.navigateTo(Screen.Main)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                shape = RoundedCornerShape(28.dp),
                enabled = selectedImageUrl.isNotBlank()
            ) {
                Text(
                    text = if (lang == "ar") "شارك القصة الآن" else "Share Story Now",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
