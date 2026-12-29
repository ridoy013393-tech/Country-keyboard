package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.OneHandedMode
import com.example.data.TypingStats
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    typingStats: TypingStats,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onResetSettings: () -> Unit,
    onResetStats: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    var expandLanguages by remember { mutableStateOf(true) }
    var expandTyping by remember { mutableStateOf(false) }
    var expandTouch by remember { mutableStateOf(false) }
    var expandPrivacy by remember { mutableStateOf(false) }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("রিস্টোর JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("JSON পেস্ট করুন…") },
                    modifier = Modifier.fillMaxWidth().height(130.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (onImportJson(importText)) {
                        showImportDialog = false
                        importText = ""
                    }
                }) { Text("রিস্টোর") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("রিসেট করবেন?") },
            confirmButton = {
                Button(onClick = {
                    onResetSettings()
                    showResetDialog = false
                }) { Text("হ্যাঁ") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("না") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Languages & Layouts (expanded by default)
        item {
            CollapsibleCard("ভাষা ও লেআউট", expandLanguages, { expandLanguages = !expandLanguages }) {
                val allModes = listOf(
                    KeyboardLayoutMode.EN_QWERTY,
                    KeyboardLayoutMode.BN_PHONETIC,
                    KeyboardLayoutMode.BN_SERIAL,
                    KeyboardLayoutMode.BN_PROBHAT,
                    KeyboardLayoutMode.BN_UNIJOY
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allModes) { mode ->
                        FilterChip(
                            selected = settings.defaultLayout == mode,
                            onClick = { onUpdateSettings { it.copy(defaultLayout = mode) } },
                            label = { Text(mode.shortBadge) }
                        )
                    }
                }
                CleanToggle("বাংলা সিরিয়াল (ক-খ-গ)", settings.enableBnSerial) { v -> onUpdateSettings { it.copy(enableBnSerial = v) } }
                CleanToggle("বাংলা ফোনেটিক (অভ্র)", settings.enableBnPhonetic) { v -> onUpdateSettings { it.copy(enableBnPhonetic = v) } }
                CleanToggle("বাংলা প্রভাত", settings.enableBnProbhat) { v -> onUpdateSettings { it.copy(enableBnProbhat = v) } }
                CleanToggle("বাংলা ইউনিজয়", settings.enableBnUnijoy) { v -> onUpdateSettings { it.copy(enableBnUnijoy = v) } }
                CleanToggle("সংখ্যা সারি", settings.showNumberRow) { v -> onUpdateSettings { it.copy(showNumberRow = v) } }
                CleanToggle("বাংলা সংখ্যা (১-০)", settings.useBengaliNumerals) { v -> onUpdateSettings { it.copy(useBengaliNumerals = v) } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OneHandedMode.entries.forEach { oh ->
                        FilterChip(
                            selected = settings.oneHandedMode == oh,
                            onClick = { onUpdateSettings { it.copy(oneHandedMode = oh) } },
                            label = { Text(oh.label) }
                        )
                    }
                }
            }
        }

        // 2. Typing & Gestures (collapsible)
        item {
            CollapsibleCard("টাইপিং ও জেসচার", expandTyping, { expandTyping = !expandTyping }) {
                CleanToggle("সাজেশন বার", settings.showSuggestions) { v -> onUpdateSettings { it.copy(showSuggestions = v) } }
                CleanToggle("গ্লাইড টাইপিং", settings.enableGlideTyping) { v -> onUpdateSettings { it.copy(enableGlideTyping = v) } }
                CleanToggle("স্পেসবার কার্সর", settings.enableSpacebarCursor) { v -> onUpdateSettings { it.copy(enableSpacebarCursor = v) } }
                CleanToggle("সোয়াইপ ডিলিট", settings.enableBackspaceSwipe) { v -> onUpdateSettings { it.copy(enableBackspaceSwipe = v) } }
                CleanToggle("অটো ক্যাপিটালাইজ", settings.autoCapitalize) { v -> onUpdateSettings { it.copy(autoCapitalize = v) } }
                CleanToggle("ডাবল-স্পেস দাঁড়ি", settings.doubleSpacePeriod) { v -> onUpdateSettings { it.copy(doubleSpacePeriod = v) } }
                CleanToggle("পার্সোনাল লার্নিং", settings.personalizedLearning) { v -> onUpdateSettings { it.copy(personalizedLearning = v) } }
            }
        }

        // 3. Sound, Vibration & RGB (collapsible)
        item {
            CollapsibleCard("সাউন্ড, ভাইব্রেশন ও RGB", expandTouch, { expandTouch = !expandTouch }) {
                CleanToggle("RGB লাইটিং ও ক্লিক বাতি", settings.rgbEnabled) { v -> onUpdateSettings { it.copy(rgbEnabled = v) } }
                if (settings.rgbEnabled) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(com.example.data.RgbMode.entries) { rm ->
                            FilterChip(
                                selected = settings.rgbMode == rm,
                                onClick = { onUpdateSettings { it.copy(rgbMode = rm) } },
                                label = { Text(rm.label, maxLines = 1) }
                            )
                        }
                    }
                    CleanSlider("RGB গতি", "${(settings.rgbSpeed * 100).roundToInt()}%", settings.rgbSpeed, 0.4f..2.2f) { v ->
                        onUpdateSettings { it.copy(rgbSpeed = v) }
                    }
                }
                CleanToggle("সাউন্ড", settings.soundEnabled) { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
                CleanSlider("ভলিউম", "${(settings.soundVolume * 100).roundToInt()}%", settings.soundVolume, 0f..1f) { v ->
                    onUpdateSettings { it.copy(soundVolume = v) }
                }
                CleanToggle("ভাইব্রেশন", settings.vibrationEnabled) { v -> onUpdateSettings { it.copy(vibrationEnabled = v) } }
                CleanSlider("তীব্রতা", "${settings.vibrationDurationMs} ms", settings.vibrationDurationMs.toFloat(), 0f..50f) { v ->
                    onUpdateSettings { it.copy(vibrationDurationMs = v.roundToInt()) }
                }
                CleanToggle("কী-প্রেস পপআপ", settings.keyPopupEnabled) { v -> onUpdateSettings { it.copy(keyPopupEnabled = v) } }
            }
        }

        // 4. Privacy & Clipboard (collapsible)
        item {
            CollapsibleCard("প্রাইভেসি ও ক্লিপবোর্ড", expandPrivacy, { expandPrivacy = !expandPrivacy }) {
                CleanToggle("ইনকগনিটো মোড", settings.incognitoMode) { v -> onUpdateSettings { it.copy(incognitoMode = v) } }
                CleanToggle("ক্লিপবোর্ড অটো-সেভ", settings.clipboardAutoSave) { v -> onUpdateSettings { it.copy(clipboardAutoSave = v) } }
                CleanToggle("পাসওয়ার্ড সুরক্ষা", settings.clipboardIgnoreSensitive) { v -> onUpdateSettings { it.copy(clipboardIgnoreSensitive = v) } }
                CleanSlider("সর্বোচ্চ ক্লিপ", "${settings.maxClipboardItems}", settings.maxClipboardItems.toFloat(), 10f..120f) { v ->
                    onUpdateSettings { it.copy(maxClipboardItems = v.roundToInt()) }
                }
            }
        }

        // 5. Compact Backup & Reset
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val json = onExportJson()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Desh Keyboard Backup", json))
                        onShowMessage("ব্যাকআপ কপি হয়েছে!")
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_settings_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null)
                    Text("  ব্যাকআপ")
                }
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("import_settings_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Text("  রিস্টোর")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "শব্দ: ${typingStats.totalWords}  ·  গ্লাইড: ${typingStats.totalGlideWords}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { showResetDialog = true }, modifier = Modifier.testTag("reset_settings_button")) {
                    Text("রিসেট")
                }
            }
        }
    }
}

@Composable
private fun CollapsibleCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { onToggle() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CleanToggle(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CleanSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}
