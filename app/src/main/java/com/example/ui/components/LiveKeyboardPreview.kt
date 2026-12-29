package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.KeyKind
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemes
import com.example.engine.BengaliPhoneticEngine
import com.example.engine.FeedbackController
import com.example.engine.SuggestionEngine
import com.example.ime.LipiKeyboardCanvasView

@Composable
fun LiveKeyboardPreview(
    settings: KeyboardSettings,
    mode: KeyboardLayoutMode,
    isShifted: Boolean,
    isCapsLocked: Boolean,
    composingWord: String,
    suggestionEngine: SuggestionEngine,
    onChar: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit,
    onEnter: () -> Unit,
    onShiftTap: () -> Unit,
    onShiftLong: () -> Unit,
    onLanguageSwitch: () -> Unit,
    onSymbolToggle: () -> Unit,
    onAlphaToggle: () -> Unit,
    onCursorMove: (Int) -> Unit,
    onGlide: (String) -> Unit,
    onSuggestionTap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = remember(settings) { KeyboardThemes.resolve(context, settings) }
    val feedback = remember(context) { FeedbackController(context) }

    val suggestions = remember(composingWord, mode, isShifted, isCapsLocked) {
        if (composingWord.isNotEmpty()) {
            suggestionEngine.getSuggestions(composingWord, "", mode, isShifted || isCapsLocked)
        } else {
            when (mode) {
                KeyboardLayoutMode.BN_PHONETIC -> listOf("আমি", "বাংলা", "কেমন", "ভালোবাসি")
                KeyboardLayoutMode.BN_SERIAL, KeyboardLayoutMode.BN_PROBHAT, KeyboardLayoutMode.BN_UNIJOY -> listOf("আমি", "তুমি", "বাংলা", "ধন্যবাদ")
                else -> listOf("Hello", "দেশ কিবোর্ড", "Awesome", "বাংলা")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Color(palette.keyBorder).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .background(Color(palette.background))
    ) {
        if (settings.showSuggestions || settings.showToolbar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(Color(palette.toolbarBg))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (mode == KeyboardLayoutMode.BN_PHONETIC && composingWord.isNotEmpty()) {
                    val livePreview = BengaliPhoneticEngine.getCandidates(composingWord).firstOrNull() ?: composingWord
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(palette.accent).copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$composingWord → $livePreview",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(palette.accent),
                            maxLines = 1
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    suggestions.forEachIndexed { idx, word ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (idx == 0 && composingWord.isNotEmpty()) Color(palette.accent)
                                    else Color(palette.keyBg).copy(alpha = 0.65f)
                                )
                                .clickable {
                                    feedback.trigger(KeyKind.CHAR, settings)
                                    onSuggestionTap(word)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (idx == 0 && composingWord.isNotEmpty()) Color(palette.onAccent)
                                else Color(palette.keyText),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(palette.accent))
                        .clickable {
                            feedback.trigger(KeyKind.LANGUAGE, settings)
                            onLanguageSwitch()
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = mode.shortBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(palette.onAccent)
                    )
                }
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                LipiKeyboardCanvasView(ctx)
            },
            update = { view ->
                view.listener = object : LipiKeyboardCanvasView.Listener {
                    override fun onKeyOutput(text: String, kind: KeyKind) {
                        feedback.trigger(kind, settings)
                        when (kind) {
                            KeyKind.SPACE -> onSpace()
                            else -> onChar(text)
                        }
                    }
                    override fun onShiftTap() {
                        feedback.trigger(KeyKind.SHIFT, settings)
                        onShiftTap()
                    }
                    override fun onShiftLongPress() {
                        feedback.triggerTick(settings)
                        onShiftLong()
                    }
                    override fun onBackspaceTap() {
                        feedback.trigger(KeyKind.BACKSPACE, settings)
                        onBackspace()
                    }
                    override fun onDeleteWord() {
                        feedback.triggerTick(settings)
                        onDeleteWord()
                    }
                    override fun onEnterTap() {
                        feedback.trigger(KeyKind.ENTER, settings)
                        onEnter()
                    }
                    override fun onLanguageSwitch() {
                        feedback.trigger(KeyKind.LANGUAGE, settings)
                        onLanguageSwitch()
                    }
                    override fun onSymbolToggle() {
                        feedback.trigger(KeyKind.MODE_SYMBOLS, settings)
                        onSymbolToggle()
                    }
                    override fun onAlphaToggle() {
                        feedback.trigger(KeyKind.MODE_ALPHA, settings)
                        onAlphaToggle()
                    }
                    override fun onEmojiTap() {
                        feedback.trigger(KeyKind.EMOJI, settings)
                        onChar("😊")
                    }
                    override fun onCursorMove(deltaSteps: Int) {
                        onCursorMove(deltaSteps)
                    }
                    override fun onGlideTrailFinished(rawLetters: String) {
                        feedback.trigger(KeyKind.CHAR, settings)
                        onGlide(rawLetters)
                    }
                    override fun onFeedbackTick() {
                        feedback.triggerTick(settings)
                    }
                }
                view.configure(
                    newSettings = settings,
                    newMode = mode,
                    shifted = isShifted,
                    capsLocked = isCapsLocked,
                    paletteOverride = palette
                )
            }
        )
    }
}
