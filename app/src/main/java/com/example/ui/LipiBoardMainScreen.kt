package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.EmojiMixScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.screens.ToolsScreen

@Composable
fun LipiBoardMainScreen(viewModel: StudioViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val typingStats by viewModel.typingStats.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val userWords by viewModel.userWords.collectAsStateWithLifecycle()
    val emojiMixes by viewModel.emojiMixes.collectAsStateWithLifecycle()
    val playgroundText by viewModel.playgroundText.collectAsStateWithLifecycle()
    val previewCursorPos by viewModel.previewCursorPos.collectAsStateWithLifecycle()
    val composingWord by viewModel.previewComposing.collectAsStateWithLifecycle()
    val previewMode by viewModel.previewMode.collectAsStateWithLifecycle()
    val isShifted by viewModel.previewShifted.collectAsStateWithLifecycle()
    val isCaps by viewModel.previewCaps.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(StudioTab.STUDIO) }
    val snackbarHostState = remember { SnackbarHostState() }

    val context = androidx.compose.ui.platform.LocalContext.current

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.onPreviewTextCommit("$spoken ")
            }
        }
    }

    val startVoiceInput: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (previewMode.isBengali) "bn-BD" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (previewMode.isBengali) "বাংলায় বলুন…" else "Speak now…")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.showToastMessage("ভয়েস সার্ভিস পাওয়া যায়নি")
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceInput()
        } else {
            viewModel.showToastMessage("মাইক্রোফোন অনুমতি প্রয়োজন")
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    if (currentTab != StudioTab.STUDIO) {
        BackHandler { currentTab = StudioTab.STUDIO }
    }

    val navItems = listOf(
        Triple(StudioTab.STUDIO, stringResource(R.string.nav_studio), Pair(Icons.Rounded.Keyboard, Icons.Outlined.Keyboard)),
        Triple(StudioTab.EMOJI, stringResource(R.string.nav_emoji), Pair(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)),
        Triple(StudioTab.THEMES, stringResource(R.string.nav_themes), Pair(Icons.Rounded.Palette, Icons.Outlined.Palette)),
        Triple(StudioTab.TOOLS, stringResource(R.string.nav_tools), Pair(Icons.Rounded.Build, Icons.Outlined.Build)),
        Triple(StudioTab.SETTINGS, stringResource(R.string.nav_settings), Pair(Icons.Rounded.Settings, Icons.Outlined.Settings))
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (currentTab) {
                        StudioTab.STUDIO -> StudioScreen(
                            settings = settings,
                            imeStatus = imeStatus,
                            typingStats = typingStats,
                            playgroundText = playgroundText,
                            previewCursorPos = previewCursorPos,
                            composingWord = composingWord,
                            previewMode = previewMode,
                            isShifted = isShifted,
                            isCapsLocked = isCaps,
                            suggestionEngine = viewModel.suggestionEngine,
                            onSelectPreviewMode = viewModel::setPreviewLayout,
                            onClearPlayground = viewModel::clearPlayground,
                            onPreviewChar = viewModel::onPreviewChar,
                            onPreviewSpace = viewModel::onPreviewSpace,
                            onPreviewBackspace = viewModel::onPreviewBackspace,
                            onPreviewDeleteWord = viewModel::onPreviewDeleteWord,
                            onPreviewEnter = { viewModel.onPreviewTextCommit("\n") },
                            onPreviewShiftTap = viewModel::onPreviewShiftTap,
                            onPreviewShiftLong = viewModel::onPreviewShiftLong,
                            onPreviewLanguageSwitch = viewModel::onPreviewLanguageCycle,
                            onPreviewSymbolToggle = viewModel::onPreviewSymbolToggle,
                            onPreviewAlphaToggle = viewModel::onPreviewAlphaToggle,
                            onPreviewCursorMove = viewModel::onPreviewCursorMove,
                            onPreviewGlide = viewModel::onPreviewGlide,
                            onPreviewSuggestionTap = viewModel::onPreviewSuggestionTap,
                            onOpenMicPermission = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) startVoiceInput()
                                else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        )
                        StudioTab.EMOJI -> EmojiMixScreen(
                            savedMixes = emojiMixes,
                            onSaveMix = viewModel::saveEmojiMix,
                            onDeleteMix = viewModel::deleteEmojiMix,
                            onShowMessage = viewModel::showToastMessage
                        )
                        StudioTab.THEMES -> ThemesScreen(
                            settings = settings,
                            previewMode = previewMode,
                            suggestionEngine = viewModel.suggestionEngine,
                            onUpdateSettings = viewModel::updateSettings,
                            onPreviewLanguageSwitch = viewModel::onPreviewLanguageCycle
                        )
                        StudioTab.TOOLS -> ToolsScreen(
                            clipboardItems = clipboardItems,
                            shortcuts = shortcuts,
                            userWords = userWords,
                            onAddClip = viewModel::addManualClip,
                            onTogglePinClip = viewModel::togglePinClip,
                            onDeleteClip = viewModel::deleteClip,
                            onClearUnpinnedClips = viewModel::clearUnpinnedClips,
                            onAddShortcut = viewModel::addShortcut,
                            onDeleteShortcut = viewModel::deleteShortcut,
                            onAddUserWord = viewModel::addUserWord,
                            onDeleteUserWord = viewModel::deleteUserWord,
                            onClearUserWords = viewModel::clearUserWords,
                            onShowMessage = viewModel::showToastMessage
                        )
                        StudioTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            typingStats = typingStats,
                            onUpdateSettings = viewModel::updateSettings,
                            onExportJson = viewModel::exportSettingsJson,
                            onImportJson = viewModel::importSettingsJson,
                            onResetSettings = viewModel::resetSettings,
                            onResetStats = viewModel::resetTypingStats,
                            onShowMessage = viewModel::showToastMessage
                        )
                    }
                }
            }
        }
    }
}
