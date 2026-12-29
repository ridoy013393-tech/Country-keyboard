package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.TypingStats
import com.example.engine.BengaliPhoneticEngine
import com.example.engine.SuggestionEngine
import com.example.ui.ImeSystemStatus
import com.example.ui.components.LiveKeyboardPreview
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.ObsidianBg

@Composable
fun StudioScreen(
    settings: KeyboardSettings,
    imeStatus: ImeSystemStatus,
    typingStats: TypingStats,
    playgroundText: String,
    previewCursorPos: Int,
    composingWord: String,
    previewMode: KeyboardLayoutMode,
    isShifted: Boolean,
    isCapsLocked: Boolean,
    suggestionEngine: SuggestionEngine,
    onSelectPreviewMode: (KeyboardLayoutMode) -> Unit,
    onClearPlayground: () -> Unit,
    onPreviewChar: (String) -> Unit,
    onPreviewSpace: () -> Unit,
    onPreviewBackspace: () -> Unit,
    onPreviewDeleteWord: () -> Unit,
    onPreviewEnter: () -> Unit,
    onPreviewShiftTap: () -> Unit,
    onPreviewShiftLong: () -> Unit,
    onPreviewLanguageSwitch: () -> Unit,
    onPreviewSymbolToggle: () -> Unit,
    onPreviewAlphaToggle: () -> Unit,
    onPreviewCursorMove: (Int) -> Unit,
    onPreviewGlide: (String) -> Unit,
    onPreviewSuggestionTap: (String) -> Unit,
    onOpenMicPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_keyboard_1798565564054)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Minimal Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 6.2f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_keyboard_1798565564054,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBg.copy(alpha = 0.94f),
                                    ObsidianBg.copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "দেশ কিবোর্ড",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    IconButton(
                        onClick = onOpenMicPermission,
                        modifier = Modifier.testTag("grant_voice_permission_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice typing",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Compact 2-button Activation Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("enable_ime_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (imeStatus.isEnabled) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.primary,
                        contentColor = if (imeStatus.isEnabled) EmeraldOk else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (imeStatus.isEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (imeStatus.isEnabled) "চালু আছে" else "১. চালু করুন", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showInputMethodPicker()
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("select_ime_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (imeStatus.isDefault) EmeraldOk else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(
                        text = if (imeStatus.isDefault) "ডিফল্ট ✓" else "২. বাছাই করুন",
                        color = if (imeStatus.isDefault) EmeraldOk else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        // Layout Selector Chips (including কখগ serial & EN→BN phonetic!)
        item {
            val modes = listOf(
                KeyboardLayoutMode.EN_QWERTY,
                KeyboardLayoutMode.BN_PHONETIC,
                KeyboardLayoutMode.BN_SERIAL,
                KeyboardLayoutMode.BN_PROBHAT,
                KeyboardLayoutMode.BN_UNIJOY
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modes) { m ->
                    FilterChip(
                        selected = previewMode == m,
                        onClick = { onSelectPreviewMode(m) },
                        label = {
                            Text(
                                if (m == KeyboardLayoutMode.BN_PHONETIC) "EN→বাংলা" else m.shortBadge,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("layout_chip_${m.id}")
                    )
                }
            }
        }

        // Clean Live Playground Box
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                val liveSuffix = if (composingWord.isNotEmpty() && previewMode == KeyboardLayoutMode.BN_PHONETIC) {
                    BengaliPhoneticEngine.getCandidates(composingWord).firstOrNull() ?: composingWord
                } else composingWord
                val safeCursor = previewCursorPos.coerceIn(0, playgroundText.length)
                val renderedText = if (playgroundText.isEmpty() && liveSuffix.isEmpty()) {
                    if (previewMode == KeyboardLayoutMode.BN_PHONETIC) "ami bangla likhun…" else "এখানে লিখুন…"
                } else {
                    playgroundText.substring(0, safeCursor) +
                        liveSuffix +
                        "│" +
                        playgroundText.substring(safeCursor)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = renderedText,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = if (playgroundText.isEmpty() && liveSuffix.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(vertical = 12.dp)
                    )
                    IconButton(
                        onClick = onOpenMicPermission,
                        modifier = Modifier.testTag("playground_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice to text",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (playgroundText.isNotEmpty() || composingWord.isNotEmpty()) {
                        IconButton(
                            onClick = onClearPlayground,
                            modifier = Modifier.testTag("clear_playground_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Embedded Live Desh Keyboard
        item {
            LiveKeyboardPreview(
                settings = settings,
                mode = previewMode,
                isShifted = isShifted,
                isCapsLocked = isCapsLocked,
                composingWord = composingWord,
                suggestionEngine = suggestionEngine,
                onChar = onPreviewChar,
                onSpace = onPreviewSpace,
                onBackspace = onPreviewBackspace,
                onDeleteWord = onPreviewDeleteWord,
                onEnter = onPreviewEnter,
                onShiftTap = onPreviewShiftTap,
                onShiftLong = onPreviewShiftLong,
                onLanguageSwitch = onPreviewLanguageSwitch,
                onSymbolToggle = onPreviewSymbolToggle,
                onAlphaToggle = onPreviewAlphaToggle,
                onCursorMove = onPreviewCursorMove,
                onGlide = onPreviewGlide,
                onSuggestionTap = onPreviewSuggestionTap,
                modifier = Modifier.testTag("live_keyboard_preview")
            )
        }
    }
}
