package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppTranslations
import com.example.core.CurriculumData
import com.example.core.LanguageRegistry
import com.example.core.MultilingualSpeechManager
import com.example.data.TutorMessage
import com.example.data.UserProfile
import com.example.ui.components.EduGeniusLogoMark
import com.example.ui.components.LanguageChipButton
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.ReportContentDialog
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandPurple
import com.example.ui.viewmodel.AiTaskState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTutorScreen(
    profile: UserProfile,
    messages: List<TutorMessage>,
    aiState: AiTaskState,
    initialSubject: String?,
    autoStartVoice: Boolean,
    onAutoStartVoiceConsumed: () -> Unit,
    onSendMessage: (question: String, subject: String, langCode: String, viaVoice: Boolean) -> Unit,
    onChangeTutorLanguage: (String) -> Unit,
    onClearHistory: () -> Unit,
    onDismissError: () -> Unit,
    onReportMessage: (messageId: String?, reason: String) -> Unit
) {
    val context = LocalContext.current
    val strings = remember(profile.appLanguage) { AppTranslations.stringsFor(profile.appLanguage) }
    val subjects = remember(profile.subjects, profile.studentClass, profile.stream) {
        (listOf("All Subjects") + profile.subjects.ifEmpty {
            CurriculumData.subjectsFor(profile.studentClass, profile.stream.orEmpty()).take(5)
        }).distinct()
    }

    var selectedSubject by remember(initialSubject) {
        mutableStateOf(initialSubject?.takeIf { it.isNotBlank() } ?: "All Subjects")
    }
    var activeLangCode by remember(profile.tutorLanguage) { mutableStateOf(profile.tutorLanguage.ifBlank { "hinglish" }) }
    var inputText by remember { mutableStateOf("") }
    var lastInputWasVoice by remember { mutableStateOf(false) }
    var showLangSheet by remember { mutableStateOf(false) }
    var reportTargetId by remember { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var permissionHint by remember { mutableStateOf<String?>(null) }

    val speechManager = remember(context) { MultilingualSpeechManager(context) }
    val speechState by speechManager.state.collectAsStateWithLifecycle()
    val speakingId by speechManager.speakingMessageId.collectAsStateWithLifecycle()

    DisposableEffect(speechManager) {
        onDispose { speechManager.release() }
    }

    fun triggerVoiceCapture() {
        permissionHint = null
        speechManager.startListening(languageCode = activeLangCode) { spoken ->
            inputText = spoken
            lastInputWasVoice = true
            // Automatically submit clear spoken questions to the AI Study Tutor
            onSendMessage(spoken, selectedSubject, activeLangCode, true)
            inputText = ""
            lastInputWasVoice = false
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            triggerVoiceCapture()
        } else {
            permissionHint = "Microphone permission is needed to speak your questions. You can still type below."
        }
    }

    fun onMicClicked() {
        if (speechState.isListening) {
            speechManager.stopListening()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            triggerVoiceCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(autoStartVoice) {
        if (autoStartVoice) {
            onAutoStartVoiceConsumed()
            onMicClicked()
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, aiState) {
        val total = messages.size + (if (aiState is AiTaskState.Streaming || aiState is AiTaskState.Loading) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    val starterPrompts = remember(activeLangCode, profile.studentClass) {
        when (activeLangCode) {
            "hinglish" -> listOf(
                "Photosynthesis kya hota hai?",
                "Quadratic equation solve karne ka easy trick batao",
                "Newton's 3 laws simple example ke sath samjhao",
                "Active aur Passive voice practice questions do"
            )
            "hi" -> listOf(
                "प्रकाश संश्लेषण क्या होता है?",
                "पाइथागोरस प्रमेय को आसान भाषा में समझाएं",
                "संधि और समास में अंतर बताएं",
                "कक्षा ${profile.studentClass} के लिए अभ्यास प्रश्न दें"
            )
            else -> listOf(
                "Explain photosynthesis in simple steps",
                "Help me understand fractions with real examples",
                "Give me 3 practice questions for Class ${profile.studentClass} Science",
                "What are the main tenses in English grammar?"
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Tutor Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EduGeniusLogoMark(size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.navTutor,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Class ${profile.studentClass} • ${LanguageRegistry.byCode(activeLangCode).name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LanguageChipButton(
                        languageCode = activeLangCode,
                        onClick = { showLangSheet = true }
                    )
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = onClearHistory) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat history")
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Quick Voice Language + Subject Switcher
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("hinglish" to "Hinglish", "hi" to "हिन्दी", "en" to "English")) { (code, label) ->
                        FilterChip(
                            selected = activeLangCode == code,
                            onClick = {
                                activeLangCode = code
                                onChangeTutorLanguage(code)
                            },
                            label = { Text(label) }
                        )
                    }
                    items(subjects) { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && aiState is AiTaskState.Idle) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(BrandBlue, BrandPurple))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Mic, null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Ask or Speak Any Doubt",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tap the mic to speak in Hindi, Hinglish, English, or any of 21 languages. EduGenius AI answers step-by-step for Class ${profile.studentClass}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 360.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            starterPrompts.forEach { prompt ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onSendMessage(prompt, selectedSubject, activeLangCode, false)
                                        },
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                ChatBubble(
                    message = msg,
                    isSpeaking = speakingId == msg.id,
                    onSpeak = { speechManager.speakText(msg.id, msg.text, msg.languageCode) },
                    onReport = {
                        reportTargetId = msg.id
                        showReportDialog = true
                    }
                )
            }

            when (aiState) {
                is AiTaskState.Loading -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(6.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("EduGenius AI is thinking…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                is AiTaskState.Streaming -> item {
                    ChatBubble(
                        message = TutorMessage(id = "streaming", role = "model", text = aiState.text, languageCode = activeLangCode),
                        isSpeaking = false,
                        onSpeak = {},
                        onReport = {},
                        showActions = false
                    )
                }
                is AiTaskState.Error -> item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissError) { Text("Dismiss") }
                        }
                    }
                }
                else -> {}
            }
        }

        // Voice Listening Banner
        AnimatedVisibility(visible = speechState.isListening) {
            val waveScale by animateFloatAsState(targetValue = 0.6f + speechState.rmsDb * 0.8f, label = "voice_rms")
            Surface(
                color = BrandBlue.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(BrandBlue.copy(alpha = waveScale.coerceIn(0.4f, 1f))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.listening} (${LanguageRegistry.byCode(activeLangCode).name})",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandBlue
                        )
                        Text(
                            text = speechState.partialText.ifBlank { strings.speakQuestion },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(onClick = { speechManager.stopListening() }) { Text("Stop") }
                }
            }
        }

        // Speech Error or Permission Hint
        val notice = permissionHint ?: speechState.errorMessage
        if (notice != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(notice, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        permissionHint = null
                        speechManager.clearError()
                    }) { Text("OK") }
                }
            }
        }

        // Bottom Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Voice Mic Button
                Surface(
                    shape = CircleShape,
                    color = if (speechState.isListening) AccentCoral else BrandPurple,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onMicClicked() }
                        .testTag("tutor_voice_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (speechState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (speechState.isListening) "Stop listening" else "Speak question",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it; lastInputWasVoice = false },
                    placeholder = { Text(strings.askTutorHint) },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tutor_message_input")
                )

                Spacer(Modifier.width(8.dp))

                val canSend = inputText.isNotBlank() && aiState !is AiTaskState.Loading
                Surface(
                    shape = CircleShape,
                    color = if (canSend) BrandBlue else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSend) {
                            onSendMessage(inputText, selectedSubject, activeLangCode, lastInputWasVoice)
                            inputText = ""
                            lastInputWasVoice = false
                        }
                        .testTag("tutor_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send question",
                            tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showLangSheet) {
        LanguagePickerSheet(
            title = "AI Tutor & Voice Language",
            selectedCode = activeLangCode,
            onSelect = { lang ->
                activeLangCode = lang.code
                onChangeTutorLanguage(lang.code)
            },
            onDismiss = { showLangSheet = false }
        )
    }

    if (showReportDialog) {
        ReportContentDialog(
            targetType = "AI Tutor",
            onSubmit = { reason -> onReportMessage(reportTargetId, reason) },
            onDismiss = { showReportDialog = false }
        )
    }
}

@Composable
private fun ChatBubble(
    message: TutorMessage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onReport: () -> Unit,
    showActions: Boolean = true
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) BrandBlue else MaterialTheme.colorScheme.surface,
            tonalElevation = if (isUser) 0.dp else 2.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isUser) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = BrandPurple, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("EduGenius AI", style = MaterialTheme.typography.labelSmall, color = BrandPurple, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                } else if (message.viaVoice) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Mic, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Voice question", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
                if (!isUser && showActions) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop reading" else "Read answer aloud",
                                tint = if (isSpeaking) AccentCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onReport) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = "Report answer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
