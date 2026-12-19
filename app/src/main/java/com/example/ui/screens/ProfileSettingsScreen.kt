package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppTranslations
import com.example.core.CurriculumData
import com.example.core.LanguageRegistry
import com.example.data.UserProfile
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.ReportContentDialog
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandPurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    onUpdateProfile: (Map<String, Any?>, String?) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAdmin: () -> Unit,
    onReportIssue: (String) -> Unit,
    onLogout: () -> Unit
) {
    val strings = remember(profile.appLanguage) { AppTranslations.stringsFor(profile.appLanguage) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showAppLangPicker by remember { mutableStateOf(false) }
    var showTutorLangPicker by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateProfile(mapOf("photoUrl" to uri.toString()), "Profile photo updated.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Header
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.photoUrl,
                                contentDescription = "Student profile photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Rounded.Person, null, tint = BrandBlue, modifier = Modifier.size(34.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.fullName.ifBlank { "Student" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                "Class ${profile.studentClass} • ${profile.board}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    OutlinedButton(onClick = { showEditDialog = true }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Insights,
                title = strings.progress,
                subtitle = "Study time, weekly chart, and quiz accuracy",
                onClick = onOpenAnalytics
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Language,
                title = "App Interface Language",
                subtitle = LanguageRegistry.byCode(profile.appLanguage).nativeName,
                onClick = { showAppLangPicker = true }
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.School,
                title = "AI Tutor & Voice Language",
                subtitle = LanguageRegistry.byCode(profile.tutorLanguage).nativeName,
                onClick = { showTutorLangPicker = true }
            )
        }

        item {
            SettingsSwitchRow(
                icon = Icons.Rounded.DarkMode,
                title = strings.darkMode,
                subtitle = "Comfortable night study theme",
                checked = profile.darkMode,
                onCheckedChange = { onUpdateProfile(mapOf("darkMode" to it), null) }
            )
        }

        item {
            SettingsSwitchRow(
                icon = Icons.Rounded.Notifications,
                title = "Study Reminders",
                subtitle = "Keep reminders enabled in your planner",
                checked = profile.notificationsEnabled,
                onCheckedChange = { onUpdateProfile(mapOf("notificationsEnabled" to it), null) }
            )
        }

        if (isAdmin) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenAdmin)
                        .testTag("open_admin_dashboard_button"),
                    color = BrandPurple.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = BrandPurple, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.adminPanel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BrandPurple)
                            Text("Manage students, official notes, and safety reports", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Flag,
                title = "Report a Problem or Content",
                subtitle = "Help keep EduGenius AI safe for every student",
                onClick = { showReportDialog = true }
            )
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = AccentCoral, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.logout, color = AccentCoral, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.fullName) }
        var studentClass by remember { mutableIntStateOf(profile.studentClass) }
        var board by remember { mutableStateOf(profile.board) }
        var dailyGoal by remember { mutableIntStateOf(profile.dailyStudyGoalMinutes) }
        var subjects by remember { mutableStateOf(profile.subjects.toSet()) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    Text("Class: $studentClass", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..12).forEach { c ->
                            FilterChip(selected = studentClass == c, onClick = { studentClass = c }, label = { Text("$c") })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CurriculumData.boards.forEach { b ->
                            FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CurriculumData.dailyGoalOptions.forEach { m ->
                            FilterChip(selected = dailyGoal == m, onClick = { dailyGoal = m }, label = { Text("${m}m") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val validSubjs = subjects.ifEmpty { CurriculumData.subjectsFor(studentClass, profile.stream.orEmpty()).take(4).toSet() }
                        onUpdateProfile(
                            mapOf(
                                "fullName" to name.trim().ifBlank { profile.fullName },
                                "studentClass" to studentClass,
                                "board" to board,
                                "dailyStudyGoalMinutes" to dailyGoal,
                                "subjects" to validSubjs.toList()
                            ),
                            "Profile saved."
                        )
                        showEditDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAppLangPicker) {
        LanguagePickerSheet(
            title = "App Language",
            selectedCode = profile.appLanguage,
            onSelect = { onUpdateProfile(mapOf("appLanguage" to it.code), "Language changed to ${it.name}.") },
            onDismiss = { showAppLangPicker = false }
        )
    }
    if (showTutorLangPicker) {
        LanguagePickerSheet(
            title = "AI Tutor Language",
            selectedCode = profile.tutorLanguage,
            onSelect = { onUpdateProfile(mapOf("tutorLanguage" to it.code), "AI Tutor language set to ${it.name}.") },
            onDismiss = { showTutorLangPicker = false }
        )
    }
    if (showReportDialog) {
        ReportContentDialog(
            targetType = "Other",
            onSubmit = onReportIssue,
            onDismiss = { showReportDialog = false }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
