package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LipiBoardApp
import com.example.data.ClipboardItem
import com.example.data.EmojiMixItem
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.TextShortcut
import com.example.data.TypingStats
import com.example.data.UserWord
import com.example.engine.BengaliPhoneticEngine
import com.example.ime.LipiInputMethodService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImeSystemStatus(
    val isEnabled: Boolean = false,
    val isDefault: Boolean = false
)

enum class StudioTab(val route: String) {
    STUDIO("studio"),
    EMOJI("emoji"),
    THEMES("themes"),
    TOOLS("tools"),
    SETTINGS("settings")
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LipiBoardApp
    private val preferences = app.preferences
    private val repository = app.repository
    val suggestionEngine = app.suggestionEngine

    val settings: StateFlow<KeyboardSettings> = preferences.settings

    val clipboardItems: StateFlow<List<ClipboardItem>> = repository.clipboardItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<TextShortcut>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userWords: StateFlow<List<UserWord>> = repository.userWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val typingStats: StateFlow<TypingStats> = repository.typingStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TypingStats())

    val emojiMixes: StateFlow<List<EmojiMixItem>> = repository.emojiMixes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _imeStatus = MutableStateFlow(ImeSystemStatus())
    val imeStatus: StateFlow<ImeSystemStatus> = _imeStatus.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Live interactive playground state inside Studio
    private val _playgroundText = MutableStateFlow("")
    val playgroundText: StateFlow<String> = _playgroundText.asStateFlow()

    private val _previewComposing = MutableStateFlow("")
    val previewComposing: StateFlow<String> = _previewComposing.asStateFlow()

    private val _previewMode = MutableStateFlow(settings.value.defaultLayout)
    val previewMode: StateFlow<KeyboardLayoutMode> = _previewMode.asStateFlow()

    private var lastAlphaPreviewMode: KeyboardLayoutMode =
        if (settings.value.defaultLayout.isSymbol) KeyboardLayoutMode.EN_QWERTY else settings.value.defaultLayout

    private val _previewShifted = MutableStateFlow(false)
    val previewShifted: StateFlow<Boolean> = _previewShifted.asStateFlow()

    private val _previewCaps = MutableStateFlow(false)
    val previewCaps: StateFlow<Boolean> = _previewCaps.asStateFlow()

    private val _previewCursorPos = MutableStateFlow(0)
    val previewCursorPos: StateFlow<Int> = _previewCursorPos.asStateFlow()

    init {
        refreshImeStatus()
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val targetComponent = ComponentName(ctx, LipiInputMethodService::class.java)
        val enabledList = imm?.enabledInputMethodList ?: emptyList()
        val isEnabled = enabledList.any { info ->
            info.packageName == targetComponent.packageName &&
                info.serviceName == targetComponent.className
        }
        val defaultId = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        val isDefault = defaultId == targetComponent.flattenToShortString() ||
            defaultId == targetComponent.flattenToString()
        _imeStatus.value = ImeSystemStatus(isEnabled = isEnabled, isDefault = isDefault)
    }

    fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        val prevDefault = settings.value.defaultLayout
        preferences.update(transform)
        val nextDefault = settings.value.defaultLayout
        if (prevDefault != nextDefault) {
            _previewMode.value = nextDefault
            if (!nextDefault.isSymbol) lastAlphaPreviewMode = nextDefault
        }
    }

    fun resetSettings() {
        preferences.resetToDefaults()
        _previewMode.value = KeyboardLayoutMode.EN_QWERTY
        _statusMessage.value = "সব সেটিংস ডিফল্টে রিসেট করা হয়েছে"
    }

    fun exportSettingsJson(): String = preferences.exportToJson()

    fun importSettingsJson(json: String): Boolean {
        val ok = preferences.importFromJson(json)
        _statusMessage.value = if (ok) "ব্যাকআপ সফলভাবে রিস্টোর হয়েছে!" else "সঠিক JSON ফরম্যাট নয়"
        return ok
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showToastMessage(msg: String) {
        _statusMessage.value = msg
    }

    // ---- Clipboard, Shortcut, Dictionary CRUD ----

    fun addManualClip(text: String) {
        viewModelScope.launch {
            repository.saveClip(text, settings.value.maxClipboardItems)
            _statusMessage.value = "ক্লিপবোর্ডে সংরক্ষিত হয়েছে"
        }
    }

    fun togglePinClip(item: ClipboardItem) {
        viewModelScope.launch { repository.togglePinClip(item.id, item.isPinned) }
    }

    fun deleteClip(id: Long) {
        viewModelScope.launch { repository.deleteClip(id) }
    }

    fun clearUnpinnedClips() {
        viewModelScope.launch {
            repository.clearUnpinnedClips()
            _statusMessage.value = "আনপিন করা ক্লিপ মুছে ফেলা হয়েছে"
        }
    }

    fun addShortcut(trigger: String, expansion: String) {
        viewModelScope.launch {
            repository.upsertShortcut(trigger, expansion)
            suggestionEngine.warmCache()
            _statusMessage.value = "শর্টকাট '$trigger' সংরক্ষিত হয়েছে"
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
            suggestionEngine.warmCache()
        }
    }

    fun addUserWord(word: String, language: String) {
        viewModelScope.launch {
            repository.learnWord(word, language)
            suggestionEngine.warmCache()
            _statusMessage.value = "অভিধানে যোগ করা হয়েছে"
        }
    }

    fun deleteUserWord(id: Long) {
        viewModelScope.launch {
            repository.deleteUserWord(id)
            suggestionEngine.warmCache()
        }
    }

    fun clearUserWords() {
        viewModelScope.launch {
            repository.clearLearnedWords()
            suggestionEngine.warmCache()
            _statusMessage.value = "শেখা শব্দ তালিকা পরিষ্কার হয়েছে"
        }
    }

    fun resetTypingStats() {
        viewModelScope.launch {
            repository.resetStats()
            _statusMessage.value = "রিসেট হয়েছে"
        }
    }

    fun saveEmojiMix(emojiA: String, emojiB: String, styleId: String) {
        viewModelScope.launch {
            repository.saveEmojiMix(emojiA, emojiB, styleId)
            _statusMessage.value = "ইমোজি মিক্স সেভ হয়েছে ★"
        }
    }

    fun deleteEmojiMix(id: Long) {
        viewModelScope.launch { repository.deleteEmojiMix(id) }
    }

    // ---- Live Embedded Keyboard Playground Handlers ----

    fun clearPlayground() {
        _playgroundText.value = ""
        _previewComposing.value = ""
        _previewCursorPos.value = 0
    }

    fun onPreviewTextCommit(text: String) {
        val current = _playgroundText.value
        val safePos = _previewCursorPos.value.coerceIn(0, current.length)
        val updated = current.substring(0, safePos) + text + current.substring(safePos)
        _playgroundText.value = updated
        _previewCursorPos.value = safePos + text.length
        _previewComposing.value = ""
    }

    fun onPreviewChar(ch: String) {
        if (_previewMode.value == KeyboardLayoutMode.BN_PHONETIC && ch.length == 1 && ch[0].isLetter()) {
            _previewComposing.value += ch
        } else {
            val comp = _previewComposing.value
            if (comp.isNotEmpty()) {
                val converted = BengaliPhoneticEngine.getCandidates(comp).firstOrNull() ?: comp
                onPreviewTextCommit(converted + ch)
            } else {
                onPreviewTextCommit(ch)
            }
        }
        if (_previewShifted.value && !_previewCaps.value) _previewShifted.value = false
    }

    fun onPreviewSpace() {
        val comp = _previewComposing.value
        if (comp.isNotEmpty()) {
            val out = if (_previewMode.value == KeyboardLayoutMode.BN_PHONETIC) {
                BengaliPhoneticEngine.getCandidates(comp).firstOrNull() ?: comp
            } else comp
            onPreviewTextCommit("$out ")
        } else {
            onPreviewTextCommit(" ")
        }
    }

    fun onPreviewSuggestionTap(word: String) {
        onPreviewTextCommit("$word ")
    }

    fun onPreviewBackspace() {
        if (_previewComposing.value.isNotEmpty()) {
            _previewComposing.value = _previewComposing.value.dropLast(1)
            return
        }
        val current = _playgroundText.value
        val safePos = _previewCursorPos.value.coerceIn(0, current.length)
        if (safePos > 0) {
            val cp = Character.codePointBefore(current, safePos)
            val charCount = Character.charCount(cp)
            val removeStart = (safePos - charCount).coerceAtLeast(0)
            _playgroundText.value = current.removeRange(removeStart, safePos)
            _previewCursorPos.value = removeStart
        }
    }

    fun onPreviewDeleteWord() {
        if (_previewComposing.value.isNotEmpty()) {
            _previewComposing.value = ""
            return
        }
        val current = _playgroundText.value
        val safePos = _previewCursorPos.value.coerceIn(0, current.length)
        val before = current.substring(0, safePos).trimEnd()
        val lastSpace = before.lastIndexOfAny(charArrayOf(' ', '\n'))
        val newStart = if (lastSpace == -1) 0 else lastSpace + 1
        _playgroundText.value = current.substring(0, newStart) + current.substring(safePos)
        _previewCursorPos.value = newStart
    }

    fun onPreviewCursorMove(delta: Int) {
        _previewCursorPos.value = (_previewCursorPos.value + delta).coerceIn(0, _playgroundText.value.length)
    }

    fun onPreviewShiftTap() {
        if (_previewCaps.value) {
            _previewCaps.value = false
            _previewShifted.value = false
        } else {
            _previewShifted.value = !_previewShifted.value
        }
    }

    fun onPreviewShiftLong() {
        _previewCaps.value = !_previewCaps.value
        _previewShifted.value = _previewCaps.value
    }

    fun setPreviewLayout(mode: KeyboardLayoutMode) {
        if (_previewComposing.value.isNotEmpty()) {
            val out = BengaliPhoneticEngine.getCandidates(_previewComposing.value).firstOrNull()
                ?: _previewComposing.value
            onPreviewTextCommit(out)
        }
        _previewMode.value = mode
        if (!mode.isSymbol) lastAlphaPreviewMode = mode
    }

    fun onPreviewLanguageCycle() {
        val cycle = preferences.getEnabledLanguageCycle(settings.value)
        val idx = cycle.indexOf(_previewMode.value)
        setPreviewLayout(cycle[(idx + 1) % cycle.size])
    }

    fun onPreviewSymbolToggle() {
        _previewMode.value = when (_previewMode.value) {
            KeyboardLayoutMode.SYMBOLS_1 -> KeyboardLayoutMode.SYMBOLS_2
            KeyboardLayoutMode.SYMBOLS_2 -> KeyboardLayoutMode.SYMBOLS_1
            else -> {
                lastAlphaPreviewMode = _previewMode.value
                KeyboardLayoutMode.SYMBOLS_1
            }
        }
    }

    fun onPreviewAlphaToggle() {
        _previewMode.value = lastAlphaPreviewMode
    }

    fun onPreviewGlide(rawLetters: String) {
        val matched = suggestionEngine.matchGlideWord(rawLetters, _previewMode.value) ?: return
        val current = _playgroundText.value
        val safePos = _previewCursorPos.value.coerceIn(0, current.length)
        val before = current.substring(0, safePos)
        val needsSpace = before.isNotEmpty() && !before.endsWith(" ") && !before.endsWith("\n")
        onPreviewTextCommit((if (needsSpace) " " else "") + "$matched ")
    }
}
