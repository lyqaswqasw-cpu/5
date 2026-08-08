package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.Screen
import com.example.ui.viewmodel.Tab

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val lang by viewModel.currentLang.collectAsState()

    var isSettingsOpen by remember { mutableStateOf(false) }
    var isPrivacyOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
    ) {
        // Main Screen Scaffold with Bottom Bar
        Scaffold(
            bottomBar = {
                CustomBottomNavigationBar(
                    currentTab = currentTab,
                    onTabSelected = { viewModel.switchTab(it) },
                    lang = lang
                )
            },
            containerColor = DeepBlack
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Tab Content Switcher with Crossfade or AnimatedContent
                Crossfade(
                    targetState = currentTab,
                    animationSpec = tween(durationMillis = 250),
                    label = "tab_fade"
                ) { tab ->
                    when (tab) {
                        Tab.Home -> HomeTab(viewModel, onOpenSettings = { isSettingsOpen = true })
                        Tab.Reels -> ReelsTab(viewModel)
                        Tab.Search -> SearchTab(viewModel)
                        Tab.Profile -> ProfileTab(viewModel, onOpenSettings = { isSettingsOpen = true })
                    }
                }
            }
        }

        // --- Custom Settings Side Menu Overlay & Slider ---
        if (isSettingsOpen) {
            // Semi-transparent dim background overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .clickable { isSettingsOpen = false }
            )

            // Settings Sliding Box (RTL: slides from left/right or simple elegant drawer)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(280.dp)
                    .align(if (lang == "ar") Alignment.CenterStart else Alignment.CenterEnd)
                    .background(SurfaceCard)
                    .padding(24.dp)
                    .clickable(enabled = false) { } // prevent clicks from bubbling through
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == "ar") "الإعدادات" else "Settings",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Lavender
                        )
                        IconButton(onClick = { isSettingsOpen = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Lavender)
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // 1. Language Toggle
                    SettingsItem(
                        icon = Icons.Default.Language,
                        title = if (lang == "ar") "اللغة" else "Language",
                        subtitle = if (lang == "ar") "العربية" else "English",
                        onClick = {
                            viewModel.setLanguage(if (lang == "ar") "en" else "ar")
                        }
                    )

                    // 2. Blocked Users Screen Navigation
                    SettingsItem(
                        icon = Icons.Default.Block,
                        title = if (lang == "ar") "المستخدمين المحظورين" else "Blocked Users",
                        onClick = {
                            isSettingsOpen = false
                            viewModel.navigateTo(Screen.BlockedUsers)
                        }
                    )

                    // 3. Privacy Policy Modal
                    SettingsItem(
                        icon = Icons.Default.Shield,
                        title = if (lang == "ar") "سياسة الخصوصية" else "Privacy Policy",
                        onClick = {
                            isSettingsOpen = false
                            isPrivacyOpen = true
                        }
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // 4. Logout Button
                    Button(
                        onClick = {
                            isSettingsOpen = false
                            viewModel.logout()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x11FF4D6D)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = Brush.horizontalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFFF4D6D)))
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color(0xFFFF4D6D))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (lang == "ar") "تسجيل الخروج" else "Logout",
                                color = Color(0xFFFF4D6D),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // --- Privacy Policy Dialog ---
        if (isPrivacyOpen) {
            AlertDialog(
                onDismissRequest = { isPrivacyOpen = false },
                containerColor = SurfaceCard,
                title = {
                    Text(
                        text = if (lang == "ar") "سياسة الخصوصية" else "Privacy Policy",
                        color = Lavender,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (lang == "ar")
                                "في Loop، خصوصيتك هي أولويتنا القصوى. نقوم بتخزين بياناتك وملفاتك محلياً بشكل آمن لضمان سرية محادثاتك ومنشوراتك بالكامل."
                            else
                                "At Loop, your privacy is our absolute priority. We securely store your data and files locally to guarantee full confidentiality of your chats and posts.",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (lang == "ar")
                                "لا نقوم بمشاركة أي من بياناتك أو موقعك مع أي طرف ثالث على الإطلاق."
                            else
                                "We never share any of your private details or location with any third party whatsoever.",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (lang == "ar")
                                "آخر تحديث: أغسطس 2026"
                            else
                                "Last updated: August 2026",
                            color = Lavender.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { isPrivacyOpen = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Text(if (lang == "ar") "إغلاق" else "Close", color = Color.White)
                    }
                }
            )
        }
    }
}

@Composable
fun CustomBottomNavigationBar(
    currentTab: Tab,
    onTabSelected: (Tab) -> Unit,
    lang: String
) {
    // Custom modern translucent glassmorphic bar
    Surface(
        color = Color(0xCC050505),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(), // CRITICAL for gesture bar safe area insets
        tonalElevation = 8.dp,
        border = BorderStroke(1.dp, Color(0x11FFFFFF))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                TabItem(Tab.Home, Icons.Default.Home, if (lang == "ar") "الرئيسية" else "Home"),
                TabItem(Tab.Reels, Icons.Default.Movie, if (lang == "ar") "الريلز" else "Reels"),
                TabItem(Tab.Search, Icons.Default.Search, if (lang == "ar") "بحث" else "Search"),
                TabItem(Tab.Profile, Icons.Default.Person, if (lang == "ar") "حسابي" else "Profile")
            )

            tabs.forEach { item ->
                val isSelected = currentTab == item.tab
                val tintColor = if (isSelected) Lavender else TextSecondary

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTabSelected(item.tab) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tintColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = tintColor
                    )
                }
            }
        }
    }
}

data class TabItem(val tab: Tab, val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: String)

@Composable
fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x05FFFFFF))
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Lavender, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            if (subtitle != null) {
                Text(text = subtitle, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
    }
}
