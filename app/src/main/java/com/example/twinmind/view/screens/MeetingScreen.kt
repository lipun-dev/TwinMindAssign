package com.example.twinmind.view.screens

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.twinmind.model.RecordingState
import com.example.twinmind.repo.StreamingSummaryState
import com.example.twinmind.viewModel.RecordingViewModel
import com.example.twinmind.viewModel.SummaryViewModel
import kotlinx.coroutines.launch


val PrimaryBlue = Color(0xFF0284C7)
val RecordingRed = Color(0xFFEF4444)

@Composable
fun IntegratedMeetingScreen(
    recordingViewModel: RecordingViewModel = hiltViewModel(),
    summaryViewModel: SummaryViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    // 1. Observe all States from ViewModels
    val recordingState by recordingViewModel.recordingState.collectAsState()
    val timerText by recordingViewModel.timerText.collectAsState()
    val liveTranscript by recordingViewModel.liveTranscript.collectAsState()
    val summaryState by summaryViewModel.uiState.collectAsState()

    val isStopped = recordingState is RecordingState.Stopped || recordingState is RecordingState.Error
    val isRecording = !isStopped

    // 2. Setup Pager
    val pagerState = rememberPagerState(initialPage = 2) { 3 }
    val coroutineScope = rememberCoroutineScope()
    val tabs = listOf("Questions", "Notes", "Transcript")

    // 3. Logic Integration: Auto-generate summary & switch tab on Stop
    LaunchedEffect(recordingState) {
        if (isStopped) {
             // Index 1 is the "Notes" tab
            recordingViewModel.currentMeetingId?.let { meetingId ->
                summaryViewModel.checkAndGenerateSummary(meetingId)
            }
            pagerState.animateScrollToPage(1)
        }

    }

    SideEffect {
        Log.d("UI_MeetingScreen", "🔄 summaryState → isLoading=${summaryState.isLoading} | title=${summaryState.title} | summary=${summaryState.summary?.take(40)} | error=${summaryState.error} | actionItems=${summaryState.actionItems?.size} | keyPoints=${summaryState.keyPoints?.size}")
    }
    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets(0.dp), // Handle insets manually
        floatingActionButton = {
            if (isStopped) {
                FloatingActionButton(
                    onClick = { /* Handle Edit Notes */ },
                    containerColor = Color.White,
                    contentColor = DarkBlueText,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
            }
        },
        bottomBar = {
            // Logic Integration: Switch bottom bar based on recording state
            if (isRecording) {
                RecordingBottomBar(
                    timerText = timerText,
                    onStopClick = {
                        recordingViewModel.stopRecording()
                        summaryViewModel.checkAndGenerateSummary("1")
                    }
                )
            } else {
                StoppedBottomBar()
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .statusBarsPadding()
        ) {
            // --- Top App Bar Area ---
            Spacer(modifier = Modifier.height(16.dp))
            TopNavBar(onBack = onBack, timerText = timerText, isRecording = isRecording)

            Spacer(modifier = Modifier.height(24.dp))

            // --- Dynamic Header ---
            Text(
                text = if (isRecording) "Listening and taking notes..." else "Untitled",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = DarkBlueText,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            if (!isRecording) {
                Text(
                    text = "Mar 15 • 02:49 PM • $timerText", // Using final timer text
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- Tabs ---
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = Color.White,
                contentColor = DarkBlueText,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                        color = PrimaryBlue,
                        height = 3.dp
                    )
                },
                divider = { Divider(color = Color(0xFFF0F4F8)) }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (pagerState.currentPage == index) DarkBlueText else Color.Gray,
                                fontSize = 15.sp
                            )
                        }
                    )
                }
            }

            // --- Pager Content ---
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Questions", color = Color.Gray) }
                    1 -> IntegratedNotesTab(isRecording = isRecording,summaryState = summaryState,
                        onRetryClick = { id -> summaryViewModel.retryGeneration(id) },
                        meetingId = recordingViewModel.currentMeetingId)
                    2 -> IntegratedTranscriptTab(isRecording, liveTranscript)
                }
            }
        }
    }
}

@Composable
fun TopNavBar(onBack: () -> Unit, timerText: String, isRecording: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onBack() }
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DarkBlueText)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Back", color = DarkBlueText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        // Top Timer Indicator
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) RecordingRed else Color.Black)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(timerText, color = DarkBlueText, fontWeight = FontWeight.Medium, fontSize = 16.sp)
        }

        // Empty spacer to balance the Row properly
        Spacer(modifier = Modifier.width(60.dp))
    }
}

@Composable
fun RecordingBottomBar(timerText: String, onStopClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .navigationBarsPadding()
    ) {
        Surface(
            shape = CircleShape,
            color = DarkBlueText,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Chat Button Placeholder
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.padding(4.dp).height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("✨", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chat", color = DarkBlueText, fontWeight = FontWeight.Medium)
                    }
                }

                // Center: Timer
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("|||", color = Color(0xFF60A5FA), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(timerText, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                }

                // Right: Stop Button
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.padding(4.dp).height(48.dp)
                        .clickable { onStopClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(12.dp).background(RecordingRed)) // Red Square
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Stop", color = DarkBlueText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StoppedBottomBar() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, DarkBlueText)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().clickable { /* Chat Action */ },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✨", fontSize = 18.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(style = SpanStyle(
                            color = DarkBlueText,
                            fontWeight = FontWeight.Medium
                        )
                        ) { append("Chat with this ") }
                        withStyle(style = SpanStyle(color = OrangeText, fontWeight = FontWeight.Medium)) { append("note") }
                    },
                    fontSize = 16.sp
                )
            }
        }
    }
}

// --- Integrates SummaryViewModel UI ---
@Composable
fun IntegratedNotesTab(
    isRecording: Boolean,
    summaryState: StreamingSummaryState,
    meetingId: String?,
    onRetryClick: (String) -> Unit
) {

    SideEffect {
        Log.d("UI_NotesTab", "🔄 summaryState → isLoading=${summaryState.isLoading} | title=${summaryState.title} | summary=${summaryState.summary?.take(40)} | error=${summaryState.error} | actionItems=${summaryState.actionItems?.size} | keyPoints=${summaryState.keyPoints?.size}")
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        if (isRecording) {
            Text("Summary", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DarkBlueText)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Your AI summary will appear when you hit Stop", color = Color.Gray, fontSize = 16.sp)
        } else {
            // Integration: Shows Loading or Generated Summary exactly as your original code did
            if (summaryState.isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PrimaryBlue, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Syncing transcripts...", style = MaterialTheme.typography.bodyLarge, color = DarkBlueText)
                }
            }

            summaryState.error?.let { errorMessage ->
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error)
                Button(onClick = { meetingId?.let { onRetryClick(it) } }) { Text("Retry") }
                Spacer(modifier = Modifier.height(16.dp))
            }

            summaryState.summary?.let { summary ->
                Text("Summary", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = DarkBlueText)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = summary, style = MaterialTheme.typography.bodyLarge, color = Color.DarkGray)
                Spacer(modifier = Modifier.height(24.dp))
            }

            summaryState.actionItems?.let { items ->
                if (items.isNotEmpty()) {
                    Text("Action Items", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = DarkBlueText)
                    Spacer(modifier = Modifier.height(8.dp))
                    items.forEach { item -> Text("• $item", style = MaterialTheme.typography.bodyLarge, color = Color.DarkGray) }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            summaryState.keyPoints?.let { points ->
                if (points.isNotEmpty()) {
                    Text("Key Points", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = DarkBlueText)
                    Spacer(modifier = Modifier.height(8.dp))
                    points.forEach { point -> Text("- $point", style = MaterialTheme.typography.bodyLarge, color = Color.DarkGray) }
                }
            }
        }
    }
}

// --- Integrates RecordingViewModel Live Transcript ---
@Composable
fun IntegratedTranscriptTab(isRecording: Boolean, liveTranscript: String) {
    val scrollState = rememberScrollState()

    // Logic Integration: Auto-scroll to bottom as transcript updates
    LaunchedEffect(liveTranscript) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        if (isRecording && liveTranscript.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(60.dp))
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFE0F2FE)),
                    contentAlignment = Alignment.Center
                ) { Text("|||", color = PrimaryBlue, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Live Transcript", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DarkBlueText)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your conversation will appear here in\nabout 15 seconds. The Transcript\nupdates automatically as you speak.",
                    textAlign = TextAlign.Center, color = Color.Gray, fontSize = 15.sp, lineHeight = 22.sp
                )
            }
        } else {
            // Renders the actual Live Transcript from Room/API
            Text(
                text = liveTranscript,
                fontSize = 16.sp,
                color = DarkBlueText,
                modifier = Modifier.fillMaxSize().verticalScroll(scrollState)
            )
        }
    }
}