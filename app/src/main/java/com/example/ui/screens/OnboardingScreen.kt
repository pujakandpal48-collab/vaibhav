package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CurriculumData
import com.example.core.LanguageRegistry
import com.example.data.UserProfile
import com.example.ui.components.EduGeniusLogoMark
import com.example.ui.components.LanguagePickerSheet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    onSaveProgress: (Map<String, Any?>) -> Unit,
    onComplete: (Map<String, Any?>) -> Unit
) {
    var step by remember { mutableIntStateOf(initialProfile.onboardingStep.coerceIn(0, 6)) }
    var fullName by remember { mutableStateOf(initialProfile.fullName) }
    var photoUrl by remember { mutableStateOf(initialProfile.photoUrl) }
    var dob by remember { mutableStateOf(initialProfile.dob.orEmpty()) }
    var country by remember { mutableStateOf(initialProfile.country ?: "India") }
    var state by remember { mutableStateOf(initialProfile.state.orEmpty()) }
    var city by remember { mutableStateOf(initialProfile.city.orEmpty()) }

    var studentClass by remember { mutableIntStateOf(initialProfile.studentClass.coerceIn(1, 12)) }
    var stream by remember { mutableStateOf(initialProfile.stream.orEmpty()) }
    var schoolName by remember { mutableStateOf(initialProfile.schoolName.orEmpty()) }
    var board by remember { mutableStateOf(initialProfile.board.ifBlank { "CBSE" }) }
    var academicSession by remember { mutableStateOf(initialProfile.academicSession ?: "2026-27") }

    var selectedSubjects by remember { mutableStateOf(initialProfile.subjects.toSet()) }
    var appLanguage by remember { mutableStateOf(initialProfile.appLanguage.ifBlank { "en" }) }
    var tutorLanguage by remember { mutableStateOf(initialProfile.tutorLanguage.ifBlank { "hinglish" }) }
    var conversationStyle by remember { mutableStateOf(initialProfile.conversationStyle.ifBlank { "Friendly" }) }

    var selectedGoals by remember { mutableStateOf(initialProfile.learningGoals.toSet()) }
    var dailyGoalMinutes by remember { mutableIntStateOf(initialProfile.dailyStudyGoalMinutes.takeIf { it in 10..600 } ?: 60) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showAppLangPicker by remember { mutableStateOf(false) }
    var showTutorLangPicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }

    fun buildPayload(completed: Boolean, targetStep: Int): Map<String, Any?> = mapOf(
        "fullName" to fullName.trim().ifBlank { "Student" },
        "photoUrl" to photoUrl?.takeIf { it.isNotBlank() },
        "dob" to dob.trim().takeIf { it.isNotBlank() },
        "country" to country.trim().takeIf { it.isNotBlank() },
        "state" to state.trim().takeIf { it.isNotBlank() },
        "city" to city.trim().takeIf { it.isNotBlank() },
        "studentClass" to studentClass,
        "stream" to stream.takeIf { studentClass >= 11 && it.isNotBlank() },
        "schoolName" to schoolName.trim().takeIf { it.isNotBlank() },
        "board" to board,
        "academicSession" to academicSession,
        "subjects" to selectedSubjects.toList().ifEmpty { CurriculumData.subjectsFor(studentClass, stream).take(3) },
        "appLanguage" to appLanguage,
        "tutorLanguage" to tutorLanguage,
        "conversationStyle" to conversationStyle,
        "learningGoals" to selectedGoals.toList().ifEmpty { listOf("Understand difficult subjects") },
        "dailyStudyGoalMinutes" to dailyGoalMinutes,
        "onboardingStep" to targetStep,
        "onboardingCompleted" to completed
    )

    BackHandler(enabled = step > 0) {
        validationError = null
        step -= 1
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    IconButton(onClick = { validationError = null; step -= 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                    }
                } else {
                    EduGeniusLogoMark(size = 38.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Step ${step + 1} of 7",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (step + 1) / 7f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Animated Step Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                    when (currentStep) {
                        0 -> StepWelcome()
                        1 -> StepPersonal(
                            fullName = fullName,
                            onNameChange = { fullName = it; validationError = null },
                            photoUrl = photoUrl,
                            onPickPhoto = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            dob = dob,
                            onDobChange = { dob = it },
                            country = country,
                            onCountryChange = { country = it },
                            state = state,
                            onStateChange = { state = it },
                            city = city,
                            onCityChange = { city = it }
                        )
                        2 -> StepEducation(
                            studentClass = studentClass,
                            onClassChange = { cls ->
                                studentClass = cls
                                val valid = CurriculumData.subjectsFor(cls, stream).toSet()
                                selectedSubjects = selectedSubjects.intersect(valid)
                            },
                            stream = stream,
                            onStreamChange = { stream = it },
                            schoolName = schoolName,
                            onSchoolChange = { schoolName = it },
                            board = board,
                            onBoardChange = { board = it },
                            session = academicSession,
                            onSessionChange = { academicSession = it }
                        )
                        3 -> StepSubjects(
                            studentClass = studentClass,
                            stream = stream,
                            selected = selectedSubjects,
                            onToggle = { subj ->
                                selectedSubjects = if (subj in selectedSubjects) selectedSubjects - subj else selectedSubjects + subj
                                validationError = null
                            }
                        )
                        4 -> StepLanguages(
                            appLanguage = appLanguage,
                            tutorLanguage = tutorLanguage,
                            style = conversationStyle,
                            onOpenAppLang = { showAppLangPicker = true },
                            onOpenTutorLang = { showTutorLangPicker = true },
                            onStyleChange = { conversationStyle = it }
                        )
                        5 -> StepGoals(
                            selectedGoals = selectedGoals,
                            onToggleGoal = { g ->
                                selectedGoals = if (g in selectedGoals) selectedGoals - g else selectedGoals + g
                            },
                            dailyMinutes = dailyGoalMinutes,
                            onDailyChange = { dailyGoalMinutes = it }
                        )
                        6 -> StepSummary(
                            fullName = fullName,
                            studentClass = studentClass,
                            stream = stream,
                            board = board,
                            subjects = selectedSubjects.toList(),
                            appLanguage = appLanguage,
                            tutorLanguage = tutorLanguage,
                            goals = selectedGoals.toList(),
                            dailyMinutes = dailyGoalMinutes,
                            onJumpToStep = { step = it }
                        )
                    }
                }

                if (validationError != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { validationError = null; step -= 1 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        when (step) {
                            1 -> if (fullName.trim().length < 2) {
                                validationError = "Please enter your full name to continue."
                                return@Button
                            }
                            3 -> if (selectedSubjects.isEmpty()) {
                                validationError = "Select at least one subject to personalize your dashboard."
                                return@Button
                            }
                        }
                        validationError = null
                        if (step < 6) {
                            val next = step + 1
                            onSaveProgress(buildPayload(completed = false, targetStep = next))
                            step = next
                        } else {
                            onComplete(buildPayload(completed = true, targetStep = 7))
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("onboarding_next_button")
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Get Started"
                            6 -> "Complete & Open Dashboard"
                            else -> "Continue"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = if (step == 6) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showAppLangPicker) {
        LanguagePickerSheet(
            title = "Preferred App Language",
            selectedCode = appLanguage,
            onSelect = { appLanguage = it.code },
            onDismiss = { showAppLangPicker = false }
        )
    }
    if (showTutorLangPicker) {
        LanguagePickerSheet(
            title = "AI Study Tutor Language",
            selectedCode = tutorLanguage,
            onSelect = { tutorLanguage = it.code },
            onDismiss = { showTutorLangPicker = false }
        )
    }
}

@Composable
private fun StepWelcome() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(12.dp))
        EduGeniusLogoMark(size = 76.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Welcome to EduGenius AI",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Let's personalize your Class 1–12 workspace, AI Study Tutor voice language, subjects, and daily study goals in just a minute.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Image(
            painter = painterResource(id = R.drawable.img_onboarding_goals_1797661222913),
            contentDescription = "Student achievement illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(24.dp))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPersonal(
    fullName: String, onNameChange: (String) -> Unit,
    photoUrl: String?, onPickPhoto: () -> Unit,
    dob: String, onDobChange: (String) -> Unit,
    country: String, onCountryChange: (String) -> Unit,
    state: String, onStateChange: (String) -> Unit,
    city: String, onCityChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Personal Information", style = MaterialTheme.typography.headlineMedium)
        Text("Tell us a little about yourself. Only your name is required.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onPickPhoto),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = "Profile photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            OutlinedButton(onClick = onPickPhoto, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Profile Photo")
            }
        }

        OutlinedTextField(
            value = fullName, onValueChange = onNameChange,
            label = { Text("Full Name *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
        )
        OutlinedTextField(
            value = dob, onValueChange = onDobChange,
            label = { Text("Date of Birth (optional, e.g. 2011-05-14)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Text("Country", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CurriculumData.countries.forEach { c ->
                FilterChip(selected = country == c, onClick = { onCountryChange(c) }, label = { Text(c) })
            }
        }
        OutlinedTextField(
            value = state, onValueChange = onStateChange,
            label = { Text("State / Province") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = city, onValueChange = onCityChange,
            label = { Text("City (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepEducation(
    studentClass: Int, onClassChange: (Int) -> Unit,
    stream: String, onStreamChange: (String) -> Unit,
    schoolName: String, onSchoolChange: (String) -> Unit,
    board: String, onBoardChange: (String) -> Unit,
    session: String, onSessionChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Education Details", style = MaterialTheme.typography.headlineMedium)
        Text("Select your class so EduGenius AI adapts explanations and quizzes to your exact level.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text("Choose Your Class (1–12)", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..12).forEach { cls ->
                val selected = studentClass == cls
                Surface(
                    modifier = Modifier
                        .size(width = 64.dp, height = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onClassChange(cls) }
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Cl $cls",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (studentClass >= 11) {
            Text("Stream (Class 11–12)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurriculumData.streams.forEach { st ->
                    FilterChip(selected = stream == st, onClick = { onStreamChange(st) }, label = { Text(st) })
                }
            }
        }

        Text("Education Board", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CurriculumData.boards.forEach { b ->
                FilterChip(selected = board == b, onClick = { onBoardChange(b) }, label = { Text(b) })
            }
        }

        Text("Academic Session", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CurriculumData.sessions.forEach { s ->
                FilterChip(selected = session == s, onClick = { onSessionChange(s) }, label = { Text(s) })
            }
        }

        OutlinedTextField(
            value = schoolName, onValueChange = onSchoolChange,
            label = { Text("School Name (optional)") },
            leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepSubjects(
    studentClass: Int,
    stream: String,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    val options = remember(studentClass, stream) {
        CurriculumData.subjectsFor(studentClass, stream)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Select Your Subjects", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Showing subjects tailored for Class $studentClass${if (studentClass >= 11 && stream.isNotBlank()) " ($stream)" else ""}. Choose all that apply.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { subj ->
                val isSelected = subj in selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(subj) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else null,
                    label = { Text(subj) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepLanguages(
    appLanguage: String,
    tutorLanguage: String,
    style: String,
    onOpenAppLang: () -> Unit,
    onOpenTutorLang: () -> Unit,
    onStyleChange: (String) -> Unit
) {
    val appLang = LanguageRegistry.byCode(appLanguage)
    val tutorLang = LanguageRegistry.byCode(tutorLanguage)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Language Preferences", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Choose your app menu language and the language your AI Study Tutor should reply in. You can mix Hindi, Hinglish, and English anytime!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LanguageSelectorCard(
            title = "Preferred App Language",
            subtitle = "${appLang.nativeName} (${appLang.name})",
            onClick = onOpenAppLang
        )

        LanguageSelectorCard(
            title = "Preferred AI Tutor Language",
            subtitle = "${tutorLang.nativeName} (${tutorLang.name})",
            onClick = onOpenTutorLang
        )

        Text("Conversation Style", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CurriculumData.conversationStyles.forEach { st ->
                FilterChip(selected = style == st, onClick = { onStyleChange(st) }, label = { Text(st) })
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Example (Hinglish Mode)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.height(4.dp))
                Text("Student: Photosynthesis kya hota hai?", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text("AI Tutor: Photosynthesis ek process hai jisme plants sunlight ki help se apna food banate hain!", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun LanguageSelectorCard(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(subtitle, style = MaterialTheme.typography.titleMedium)
            }
            Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepGoals(
    selectedGoals: Set<String>,
    onToggleGoal: (String) -> Unit,
    dailyMinutes: Int,
    onDailyChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Your Learning Goals", style = MaterialTheme.typography.headlineMedium)
        Text("Pick what matters most to you right now and set a realistic daily study target.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CurriculumData.learningGoals.forEach { goal ->
                val isSelected = goal in selectedGoals
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggleGoal(goal) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else null,
                    label = { Text(goal) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text("Daily Study Goal", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CurriculumData.dailyGoalOptions.forEach { mins ->
                FilterChip(
                    selected = dailyMinutes == mins,
                    onClick = { onDailyChange(mins) },
                    label = { Text(if (mins >= 60) "${mins / 60}h${if (mins % 60 > 0) " ${mins % 60}m" else ""}" else "$mins min") }
                )
            }
        }
    }
}

@Composable
private fun StepSummary(
    fullName: String,
    studentClass: Int,
    stream: String,
    board: String,
    subjects: List<String>,
    appLanguage: String,
    tutorLanguage: String,
    goals: List<String>,
    dailyMinutes: Int,
    onJumpToStep: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Ready to Learn!", style = MaterialTheme.typography.headlineMedium)
        Text("Review your profile summary below. You can edit any section now or anytime later in Settings.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        SummaryRow("Student", fullName.ifBlank { "Student" }) { onJumpToStep(1) }
        SummaryRow("Class & Board", "Class $studentClass • $board${if (studentClass >= 11 && stream.isNotBlank()) " • $stream" else ""}") { onJumpToStep(2) }
        SummaryRow("Subjects", subjects.joinToString(", ").ifBlank { "Default subjects" }) { onJumpToStep(3) }
        SummaryRow(
            "Languages",
            "App: ${LanguageRegistry.byCode(appLanguage).name} • AI Tutor: ${LanguageRegistry.byCode(tutorLanguage).name}"
        ) { onJumpToStep(4) }
        SummaryRow("Daily Goal", "$dailyMinutes min / day • ${goals.size} goal(s)") { onJumpToStep(5) }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, onEdit: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(10.dp)) {
                Text("Edit")
            }
        }
    }
}
