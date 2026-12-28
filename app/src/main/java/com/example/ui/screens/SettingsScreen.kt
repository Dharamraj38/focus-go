package com.example.ui.screens

import androidx.compose.ui.draw.scale
import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.BuildConfig
import com.example.data.model.PomodoroConfig
import com.example.timer.TimerNotifications
import com.example.ui.components.AmbientActions
import com.example.ui.components.DailyGoalSettingsCard
import com.example.ui.components.DurationStepperCard
import com.example.ui.components.FullAmbientSoundSettingsSection
import com.example.ui.components.PresetsRow
import com.example.ui.components.PrivacyBadge
import com.example.ui.components.ThemeModeSelector
import com.example.ui.components.ThemePaletteGallery
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.InnerShape
import com.example.ui.theme.PillShape
import com.example.ui.theme.Space
import com.example.ui.theme.soft
import com.example.ui.viewmodel.PomodoroUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val COLOR_PICKER_OPTIONS = listOf(
    0xFFFF5722, // Orange
    0xFFE91E63, // Pink
    0xFF9C27B0, // Purple
    0xFF3F51B5, // Indigo
    0xFF2196F3, // Blue
    0xFF00BCD4, // Cyan
    0xFF009688, // Teal
    0xFF4CAF50, // Green
    0xFFFF9800, // Amber
    0xFF795548  // Brown
)

@Composable
fun SettingsScreen(
    state: PomodoroUiState,
    onUpdateConfig: (PomodoroConfig) -> Unit,
    onAddTag: (String, Long) -> Unit,
    onDeleteTag: (String) -> Unit,
    onClearAllData: () -> Unit,
    ambientActions: AmbientActions = AmbientActions(),
    onAmbientOnlyDuringFocusChange: (Boolean) -> Unit = {},
    onSelectThemePalette: (AppThemePalette) -> Unit = {},
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onKeepScreenOnChange: (Boolean) -> Unit = {},
    onDndDuringFocusChange: (Boolean) -> Unit = {},
    onAskFocusRatingChange: (Boolean) -> Unit = {},
    onDailyReminderChange: (enabled: Boolean, hour: Int, minute: Int) -> Unit = { _, _, _ -> },
    hasDndAccess: () -> Boolean = { false },
    canScheduleExactAlarms: () -> Boolean = { true },
    onExportCsv: (Uri) -> Unit = {},
    onExportBackup: (Uri) -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    var showAddTagDialog by remember { mutableStateOf(false) }
    var permissionRefresh by remember { mutableIntStateOf(0) }
    // Re-check system permissions whenever the user comes back from system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permissionRefresh++ }

    val notificationsAllowed = remember(permissionRefresh) { TimerNotifications.canPostNotifications(context) }
    val dndAccess = remember(permissionRefresh) { hasDndAccess() }
    val exactAlarms = remember(permissionRefresh) { canScheduleExactAlarms() }
    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionRefresh++ }

    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportCsv(uri)
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBackup(uri)
    }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var newTagColor by remember { mutableLongStateOf(0xFFFF5722) }

    val config = state.config
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = Space.x2, vertical = Space.x2),
        // Wide gaps between sections, narrow ones inside them
        verticalArrangement = Arrangement.spacedBy(Space.x3)
    ) {
        // Header
        Column {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Look, durations, sounds and your data",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsSection("Look") {
            // Appearance Mode (Light / Dark / System)
            ThemeModeSelector(
                selectedMode = state.selectedThemeMode,
                onSelectMode = onSelectThemeMode
            )

            // Theme Palettes (6 Curated Best Themes)
            ThemePaletteGallery(
                selectedPalette = state.selectedPalette,
                onSelectPalette = onSelectThemePalette
            )
        }

        SettingsSection("Timer") {
            // Presets
            PresetsRow(
                currentConfig = config,
                onSelectPreset = { preset ->
                    onUpdateConfig(
                        config.copy(
                            focusDurationMinutes = preset.focusMin,
                            shortBreakMinutes = preset.shortBreakMin,
                            longBreakMinutes = preset.longBreakMin,
                            longBreakInterval = preset.rounds
                        )
                    )
                }
            )

            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(Space.x2), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DurationStepperCard(
                        title = "Focus",
                        subtitle = "One session",
                        valueMinutes = config.focusDurationMinutes,
                        range = 1..120,
                        step = 1,
                        accentColor = primaryColor,
                        onValueChange = { onUpdateConfig(config.copy(focusDurationMinutes = it)) },
                        testTagPrefix = "stepper_focus"
                    )

                    DurationStepperCard(
                        title = "Short Break",
                        subtitle = "Between sessions",
                        valueMinutes = config.shortBreakMinutes,
                        range = 1..30,
                        step = 1,
                        accentColor = secondaryColor,
                        onValueChange = { onUpdateConfig(config.copy(shortBreakMinutes = it)) },
                        testTagPrefix = "stepper_short_break"
                    )

                    DurationStepperCard(
                        title = "Long Break",
                        subtitle = "After each round",
                        valueMinutes = config.longBreakMinutes,
                        range = 1..60,
                        step = 1,
                        accentColor = tertiaryColor,
                        onValueChange = { onUpdateConfig(config.copy(longBreakMinutes = it)) },
                        testTagPrefix = "stepper_long_break"
                    )

                    DurationStepperCard(
                        title = "Round",
                        subtitle = "Until the long break",
                        valueMinutes = config.longBreakInterval,
                        range = 2..10,
                        step = 1,
                        accentColor = primaryColor,
                        onValueChange = { onUpdateConfig(config.copy(longBreakInterval = it)) },
                        testTagPrefix = "stepper_interval",
                        unit = "sessions"
                    )
                }
            }

            DailyGoalSettingsCard(
                config = config,
                onUpdateConfig = onUpdateConfig,
                accentColor = secondaryColor
            )
        }

        // Automation & Sound Section
        SettingsSection("Automation and feedback") {
            GlassPanel(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Auto-start breaks
                    ToggleRow(
                        icon = Icons.Default.AutoMode,
                        title = "Auto-start Breaks",
                        subtitle = "Automatically begin break when focus ends",
                        checked = config.autoStartBreaks,
                        onCheckedChange = { onUpdateConfig(config.copy(autoStartBreaks = it)) },
                        testTag = "switch_auto_start_breaks"
                    )

                    // Auto-start focus
                    ToggleRow(
                        icon = Icons.Default.AutoMode,
                        title = "Auto-start Focus",
                        subtitle = "Automatically start next focus when break ends",
                        checked = config.autoStartFocus,
                        onCheckedChange = { onUpdateConfig(config.copy(autoStartFocus = it)) },
                        testTag = "switch_auto_start_focus"
                    )

                    // Sound Chime
                    ToggleRow(
                        icon = Icons.Default.VolumeUp,
                        title = "Sound Notifications",
                        subtitle = "Play bell tone upon timer completion",
                        checked = config.soundEnabled,
                        onCheckedChange = { onUpdateConfig(config.copy(soundEnabled = it)) },
                        testTag = "switch_sound_enabled"
                    )

                    // Vibration Haptics
                    ToggleRow(
                        icon = Icons.Default.Vibration,
                        title = "Vibration & Haptics",
                        subtitle = "Tactile pulse feedback for actions",
                        checked = config.vibrationEnabled,
                        onCheckedChange = { onUpdateConfig(config.copy(vibrationEnabled = it)) },
                        testTag = "switch_vibration_enabled"
                    )

                    // Focus quality rating
                    ToggleRow(
                        icon = Icons.Default.Star,
                        title = "Rate Focus Quality",
                        subtitle = "Ask for a quick 1-5 rating after each focus session",
                        checked = config.askFocusRating,
                        onCheckedChange = onAskFocusRatingChange,
                        testTag = "switch_ask_rating"
                    )
                }
            }
        }

        // Focus environment: notifications, DND, screen
        SettingsSection("While you focus") {
            GlassPanel(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatusRow(
                        icon = Icons.Default.Notifications,
                        title = "Timer Notifications",
                        subtitle = if (notificationsAllowed) {
                            "Live countdown and end-of-session alerts are on"
                        } else {
                            "Off: you won't be alerted when a session ends in the background"
                        },
                        ok = notificationsAllowed,
                        actionLabel = "Allow",
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationPermission) {
                                askedNotificationPermission = true
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openNotificationSettings(context)
                            }
                        },
                        testTag = "status_notifications"
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        StatusRow(
                            icon = Icons.Default.Alarm,
                            title = "Precise Session Alarms",
                            subtitle = if (exactAlarms) {
                                "Sessions end exactly on time, even with the screen off"
                            } else {
                                "Without this, the end alert may be delayed a few minutes"
                            },
                            ok = exactAlarms,
                            actionLabel = "Allow",
                            onAction = { openExactAlarmSettings(context) },
                            testTag = "status_exact_alarms"
                        )
                    }

                    ToggleRow(
                        icon = Icons.Default.DoNotDisturbOn,
                        title = "Do Not Disturb During Focus",
                        subtitle = when {
                            !config.dndDuringFocus -> "Silence other notifications while you focus"
                            dndAccess -> "On: DND turns on with focus and off for breaks"
                            else -> "Needs permission. Tap \"Grant\" below"
                        },
                        checked = config.dndDuringFocus,
                        onCheckedChange = { enabled ->
                            onDndDuringFocusChange(enabled)
                            if (enabled && !dndAccess) openDndAccessSettings(context)
                        },
                        testTag = "switch_dnd_focus"
                    )
                    if (config.dndDuringFocus && !dndAccess) {
                        TextButton(onClick = { openDndAccessSettings(context) }) {
                            Text("Grant Do Not Disturb access")
                        }
                    }

                    ToggleRow(
                        icon = Icons.Default.Smartphone,
                        title = "Keep Screen On",
                        subtitle = "Prevent the screen from sleeping while the timer runs",
                        checked = config.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange,
                        testTag = "switch_keep_screen_on"
                    )

                    ToggleRow(
                        icon = Icons.Default.AlarmOn,
                        title = "Daily Focus Reminder",
                        subtitle = if (config.dailyReminderEnabled) {
                            "Every day at ${formatReminderTime(context, config.dailyReminderHour, config.dailyReminderMinute)} (skipped once your goal is met)"
                        } else {
                            "A gentle nudge if you haven't reached your goal yet"
                        },
                        checked = config.dailyReminderEnabled,
                        onCheckedChange = { enabled ->
                            onDailyReminderChange(enabled, config.dailyReminderHour, config.dailyReminderMinute)
                        },
                        testTag = "switch_daily_reminder"
                    )
                    if (config.dailyReminderEnabled) {
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute -> onDailyReminderChange(true, hour, minute) },
                                    config.dailyReminderHour,
                                    config.dailyReminderMinute,
                                    DateFormat.is24HourFormat(context)
                                ).show()
                            },
                            shape = InnerShape,
                            modifier = Modifier.testTag("reminder_time_button")
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Change time (${formatReminderTime(context, config.dailyReminderHour, config.dailyReminderMinute)})")
                        }
                    }
                }
            }
        }

        // Ambient Background Soundscapes
        FullAmbientSoundSettingsSection(
            mix = state.ambientMix,
            isPlaying = state.isAmbientPlaying,
            volume = state.ambientVolume,
            onlyDuringFocus = config.ambientOnlyDuringFocus,
            actions = ambientActions,
            onOnlyDuringFocusChange = onAmbientOnlyDuringFocusChange
        )

        Column(verticalArrangement = Arrangement.spacedBy(Space.x1)) {
            // Tags Management
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                TextButton(
                    onClick = { showAddTagDialog = true },
                    modifier = Modifier.testTag("add_tag_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Tag")
                }
            }

            GlassPanel(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.tags.forEach { tag ->
                        val color = Color(tag.colorHex)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(color, shape = CircleShape)
                                )
                                Text(
                                    text = tag.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (tag.isDefault) {
                                    Surface(
                                        shape = PillShape,
                                        color = MaterialTheme.soft.inner
                                    ) {
                                        Text(
                                            text = "Preset",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (!tag.isDefault) {
                                IconButton(
                                    onClick = { onDeleteTag(tag.name) },
                                    modifier = Modifier.size(32.dp).testTag("delete_tag_${tag.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Delete Tag",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Privacy & Data Management Section
        SettingsSection("Your data") {
            GlassPanel(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = secondaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "No Cloud, No Account",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sessions, tasks and settings are stored only in this app's private storage on your device. " +
                                    "The app has no internet permission and is excluded from cloud backup, so use the backup below to move your data.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { backupLauncher.launch("focus-go-backup-$today.json") },
                            shape = InnerShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("backup_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Back up")
                        }
                        OutlinedButton(
                            onClick = {
                                restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                            },
                            shape = InnerShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Restore")
                        }
                    }

                    OutlinedButton(
                        onClick = { csvLauncher.launch("focus-go-sessions-$today.csv") },
                        shape = InnerShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export history as CSV (spreadsheet)")
                    }

                    Button(
                        onClick = { showClearDataDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = InnerShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_all_data_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear All Focus History")
                    }
                }
            }
        }

        Column {
            PrivacyBadge()
            Text(
                text = "Focus Go ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    // Add Tag Dialog
    if (showAddTagDialog) {
        AlertDialog(
            onDismissRequest = { showAddTagDialog = false },
            title = { Text("Add Custom Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_tag_name_input")
                    )

                    Text(
                        text = "Pick Color",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        COLOR_PICKER_OPTIONS.take(5).forEach { colorLong ->
                            ColorChoice(
                                color = Color(colorLong),
                                isSelected = newTagColor == colorLong,
                                onClick = { newTagColor = colorLong }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        COLOR_PICKER_OPTIONS.drop(5).forEach { colorLong ->
                            ColorChoice(
                                color = Color(colorLong),
                                isSelected = newTagColor == colorLong,
                                onClick = { newTagColor = colorLong }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTagName.isNotBlank()) {
                            onAddTag(newTagName.trim(), newTagColor)
                            newTagName = ""
                            showAddTagDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_tag_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTagDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Clear All History Dialog
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Clear All Focus History?") },
            text = {
                Text("This will permanently delete all session logs and reset streak calculations. Tasks and settings are kept. Consider making a backup first. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_all_button")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.x1)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = Space.half)
        )
        content()
    }
}

@Composable
private fun ColorChoice(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (MaterialTheme.soft.isDark) MaterialTheme.soft.onInk else Color.White,
                checkedTrackColor = MaterialTheme.soft.accent
            ),
            modifier = Modifier.scale(0.8f).testTag(testTag)
        )
    }
}

@Composable
private fun StatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ok: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (ok) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Enabled",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        } else {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

private fun formatReminderTime(context: Context, hour: Int, minute: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    return DateFormat.getTimeFormat(context).format(cal.time)
}

private fun safeStart(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Fall back to the app's details page, which exists on every device.
        try {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            )
        } catch (ignored: ActivityNotFoundException) {
            // Nothing else we can do.
        }
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }
    safeStart(context, intent)
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        safeStart(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
    }
}

private fun openDndAccessSettings(context: Context) {
    safeStart(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
}
