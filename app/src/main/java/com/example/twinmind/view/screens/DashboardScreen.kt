package com.example.twinmind.view.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


val DarkBlueText = Color(0xFF0A3D5D)
val LightGreenPill = Color(0xFFE8F5E9)
val OrangeText = Color(0xFFD97706)
val BorderGray = Color(0xFFE5E7EB)

@Composable
fun TwinMindDashboardScreen(onCaptureNotesClick: () -> Unit) {
    Scaffold(
        bottomBar = {
            CaptureNotesBottomBar(onClick = onCaptureNotesClick)
        },
        containerColor = Color.White,
        contentWindowInsets = WindowInsets(0.dp,0.dp,0.dp,0.dp)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFE0F2FE).copy(alpha = 0.5f), Color.Transparent)
                        )
                    )
            )

            // 2. Main Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(34.dp))
                TopBar()
                Spacer(modifier = Modifier.height(32.dp))
                GreetingSection()

                // Pushes the rest of the content down below the mountain graphic
                Spacer(modifier = Modifier.height(130.dp))

                ChatWithMemoriesPill()
                Spacer(modifier = Modifier.height(24.dp))
                CardsRow()
                Spacer(modifier = Modifier.height(24.dp))
                CalendarSyncCard()
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun TopBar() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Menu",
            modifier = Modifier.size(32.dp),
            tint = DarkBlueText
        )

        Surface(
            shape = CircleShape,
            color = LightGreenPill,
            modifier = Modifier.clickable { /* View Digest Action */ }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info, // Use your Lightbulb icon here
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "View Digest",
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
fun GreetingSection() {
    Column {
        Text(
            text = "Hey Lipun Das",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = DarkBlueText
        )
        Text(
            text = "Welcome back, do you want me",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = DarkBlueText
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "to capture notes for you?",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = DarkBlueText
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = DarkBlueText,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .border(1.dp, BorderGray, CircleShape)
                    .padding(4.dp)
            )
        }
    }
}

@Composable
fun ChatWithMemoriesPill() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, BorderGray)
    ) {
        Row(
            modifier = Modifier
                .clickable { /* Action */ }
                .padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Star, // Replace with Sparkle icon
                contentDescription = null,
                tint = DarkBlueText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(style = SpanStyle(
                        color = DarkBlueText,
                        fontWeight = FontWeight.Medium
                    )
                    ) {
                        append("Chat with all your ")
                    }
                    withStyle(style = SpanStyle(color = OrangeText, fontWeight = FontWeight.Medium)) {
                        append("memories")
                    }
                },
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun CardsRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // To-Do Card
        DashboardCard(
            modifier = Modifier.weight(1f),
            title = "To-Do",
            subtitle = "View Tasks >",
            icon = Icons.Default.List, // Replace with custom checklist icon
            gradientColors = listOf(Color.White, Color(0xFFE0F2FE))
        )

        // Notes & Chats Card
        DashboardCard(
            modifier = Modifier.weight(1f),
            title = "Notes & Chats",
            subtitle = "View Memories >",
            icon = Icons.Default.Info, // Replace with custom folder icon
            iconTint = OrangeText,
            gradientColors = listOf(Color.White, Color(0xFFFFEDD5))
        )
    }
}

@Composable
fun DashboardCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color = DarkBlueText,
    gradientColors: List<Color>
) {
    Box(
        modifier = modifier
            .height(110.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(colors = gradientColors))
            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .clickable { /* Action */ }
            .padding(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
        )

        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Black)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
fun CalendarSyncCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderGray)
    ) {
        Row(
            modifier = Modifier
                .clickable { /* Action */ }
                .padding(16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Calendar Icon Placeholder
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF9FAFB))
                    .border(1.dp, BorderGray, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                // You can replace this with an actual Calendar Image/Drawable
                Text("31", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1976D2))
                // Simulated Google Calendar lines
                Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(12.dp).background(Color(0xFFEA4335)))
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sync your Calendar", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                    Icon(imageVector = Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.Black)
                }
                Spacer(modifier = Modifier.height(4.dp))

                CalendarChecklistItem("Prep before every meeting")
                Spacer(modifier = Modifier.height(4.dp))
                CalendarChecklistItem("Remember events and attendees")
            }
        }
    }
}

@Composable
fun CalendarChecklistItem(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = Color.Gray,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, color = Color.Gray, fontSize = 13.sp)
    }
}

@Composable
fun CaptureNotesBottomBar(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(Color.White) // Ensure background is solid behind the button
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DarkBlueText),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Default.Add, // Use Mic icon
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Capture Notes",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        }
    }
}