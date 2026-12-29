package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccentPreset
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemeId
import com.example.data.KeyboardThemes
import com.example.engine.SuggestionEngine
import com.example.ui.components.LiveKeyboardPreview
import kotlin.math.roundToInt

@Composable
fun ThemesScreen(
    settings: KeyboardSettings,
    previewMode: KeyboardLayoutMode,
    suggestionEngine: SuggestionEngine,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onPreviewLanguageSwitch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiveKeyboardPreview(
                settings = settings,
                mode = previewMode,
                isShifted = false,
                isCapsLocked = false,
                composingWord = "",
                suggestionEngine = suggestionEngine,
                onChar = {}, onSpace = {}, onBackspace = {}, onDeleteWord = {},
                onEnter = {}, onShiftTap = {}, onShiftLong = {},
                onLanguageSwitch = onPreviewLanguageSwitch,
                onSymbolToggle = {}, onAlphaToggle = {}, onCursorMove = {},
                onGlide = {}, onSuggestionTap = {}
            )
        }

        // RGB Mechanical Lighting Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (settings.rgbEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("💡 RGB লাইটিং ও ক্লিক বাতি", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = settings.rgbEnabled,
                            onCheckedChange = { c -> onUpdateSettings { it.copy(rgbEnabled = c) } },
                            modifier = Modifier.testTag("themes_rgb_switch")
                        )
                    }
                    if (settings.rgbEnabled) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(com.example.data.RgbMode.entries) { rm ->
                                androidx.compose.material3.FilterChip(
                                    selected = settings.rgbMode == rm,
                                    onClick = { onUpdateSettings { it.copy(rgbMode = rm) } },
                                    label = { Text(rm.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rgb_mode_${rm.id}")
                                )
                            }
                        }
                        CompactSlider("গতি", "${(settings.rgbSpeed * 100).roundToInt()}%", settings.rgbSpeed, 0.4f..2.2f) { v ->
                            onUpdateSettings { it.copy(rgbSpeed = v) }
                        }
                    }
                }
            }
        }

        // Clean 2-column theme grid
        item {
            val chunked = KeyboardThemeId.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                chunked.forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { themeId ->
                            val palette = remember(themeId) {
                                KeyboardThemes.resolve(context, settings.copy(customAccentOverride = false), themeId)
                            }
                            val selected = settings.themeId == themeId
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onUpdateSettings { it.copy(themeId = themeId, customAccentOverride = false) }
                                    }
                                    .testTag("theme_card_${themeId.id}"),
                                shape = RoundedCornerShape(16.dp),
                                color = Color(palette.background),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(palette.accent) else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = themeId.titleEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color(palette.keyText),
                                            maxLines = 1
                                        )
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(palette.accent)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color(palette.onAccent),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        repeat(3) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(palette.keyBg))
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color(palette.accent))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Accent Swatches
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                LazyRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(AccentPreset.entries) { preset ->
                        val isSelected = settings.customAccentOverride && settings.accentPreset == preset
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(preset.colorArgb))
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    onUpdateSettings {
                                        it.copy(customAccentOverride = true, accentPreset = preset)
                                    }
                                }
                                .testTag("accent_swatch_${preset.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.label,
                                    tint = Color(0xFF0B0E14),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Sliders
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactSlider("উচ্চতা", "${(settings.keyboardHeightScale * 100).roundToInt()}%", settings.keyboardHeightScale, 0.78f..1.25f) { v ->
                        onUpdateSettings { it.copy(keyboardHeightScale = v) }
                    }
                    CompactSlider("কর্নার", "${settings.keyCornerRadiusDp.roundToInt()}dp", settings.keyCornerRadiusDp, 0f..18f) { v ->
                        onUpdateSettings { it.copy(keyCornerRadiusDp = v) }
                    }
                    CompactSlider("ফন্ট", "${(settings.keyFontScale * 100).roundToInt()}%", settings.keyFontScale, 0.82f..1.24f) { v ->
                        onUpdateSettings { it.copy(keyFontScale = v) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("কী-বর্ডার", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.showKeyBorders, onCheckedChange = { c -> onUpdateSettings { it.copy(showKeyBorders = c) } })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("কী-শ্যাডো", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.showKeyShadows, onCheckedChange = { c -> onUpdateSettings { it.copy(showKeyShadows = c) } })
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSlider(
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
