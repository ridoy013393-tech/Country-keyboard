package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class KeyboardPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun update(transform: (KeyboardSettings) -> KeyboardSettings) {
        val next = transform(_settings.value)
        writeSettings(next)
        _settings.value = next
    }

    fun resetToDefaults() {
        val defaults = KeyboardSettings()
        writeSettings(defaults)
        _settings.value = defaults
    }

    fun exportToJson(): String {
        val s = _settings.value
        return JSONObject().apply {
            put("defaultLayout", s.defaultLayout.id)
            put("enableEnglish", s.enableEnglish)
            put("enableBnPhonetic", s.enableBnPhonetic)
            put("enableBnSerial", s.enableBnSerial)
            put("enableBnProbhat", s.enableBnProbhat)
            put("enableBnUnijoy", s.enableBnUnijoy)
            put("showLanguageKey", s.showLanguageKey)
            put("showNumberRow", s.showNumberRow)
            put("useBengaliNumerals", s.useBengaliNumerals)
            put("showToolbar", s.showToolbar)
            put("oneHandedMode", s.oneHandedMode.id)
            put("themeId", s.themeId.id)
            put("accentPreset", s.accentPreset.id)
            put("customAccentOverride", s.customAccentOverride)
            put("keyCornerRadiusDp", s.keyCornerRadiusDp.toDouble())
            put("showKeyBorders", s.showKeyBorders)
            put("showKeyShadows", s.showKeyShadows)
            put("showSecondaryHints", s.showSecondaryHints)
            put("keyboardHeightScale", s.keyboardHeightScale.toDouble())
            put("keyFontScale", s.keyFontScale.toDouble())
            put("bottomPaddingDp", s.bottomPaddingDp)
            put("showSuggestions", s.showSuggestions)
            put("autoCapitalize", s.autoCapitalize)
            put("doubleSpacePeriod", s.doubleSpacePeriod)
            put("autoSpacePunctuation", s.autoSpacePunctuation)
            put("personalizedLearning", s.personalizedLearning)
            put("enableGlideTyping", s.enableGlideTyping)
            put("enableSpacebarCursor", s.enableSpacebarCursor)
            put("enableBackspaceSwipe", s.enableBackspaceSwipe)
            put("showPhoneticPreview", s.showPhoneticPreview)
            put("soundEnabled", s.soundEnabled)
            put("soundVolume", s.soundVolume.toDouble())
            put("vibrationEnabled", s.vibrationEnabled)
            put("vibrationDurationMs", s.vibrationDurationMs)
            put("keyPopupEnabled", s.keyPopupEnabled)
            put("longPressDelayMs", s.longPressDelayMs)
            put("rgbEnabled", s.rgbEnabled)
            put("rgbMode", s.rgbMode.id)
            put("rgbSpeed", s.rgbSpeed.toDouble())
            put("incognitoMode", s.incognitoMode)
            put("clipboardAutoSave", s.clipboardAutoSave)
            put("maxClipboardItems", s.maxClipboardItems)
            put("clipboardIgnoreSensitive", s.clipboardIgnoreSensitive)
        }.toString(2)
    }

    fun importFromJson(jsonText: String): Boolean {
        return try {
            val o = JSONObject(jsonText)
            val current = _settings.value
            val imported = current.copy(
                defaultLayout = KeyboardLayoutMode.fromId(o.optString("defaultLayout", current.defaultLayout.id)),
                enableEnglish = o.optBoolean("enableEnglish", current.enableEnglish),
                enableBnPhonetic = o.optBoolean("enableBnPhonetic", current.enableBnPhonetic),
                enableBnSerial = o.optBoolean("enableBnSerial", current.enableBnSerial),
                enableBnProbhat = o.optBoolean("enableBnProbhat", current.enableBnProbhat),
                enableBnUnijoy = o.optBoolean("enableBnUnijoy", current.enableBnUnijoy),
                showLanguageKey = o.optBoolean("showLanguageKey", current.showLanguageKey),
                showNumberRow = o.optBoolean("showNumberRow", current.showNumberRow),
                useBengaliNumerals = o.optBoolean("useBengaliNumerals", current.useBengaliNumerals),
                showToolbar = o.optBoolean("showToolbar", current.showToolbar),
                oneHandedMode = OneHandedMode.fromId(o.optString("oneHandedMode", current.oneHandedMode.id)),
                themeId = KeyboardThemeId.fromId(o.optString("themeId", current.themeId.id)),
                accentPreset = AccentPreset.fromId(o.optString("accentPreset", current.accentPreset.id)),
                customAccentOverride = o.optBoolean("customAccentOverride", current.customAccentOverride),
                keyCornerRadiusDp = o.optDouble("keyCornerRadiusDp", current.keyCornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 20f),
                showKeyBorders = o.optBoolean("showKeyBorders", current.showKeyBorders),
                showKeyShadows = o.optBoolean("showKeyShadows", current.showKeyShadows),
                showSecondaryHints = o.optBoolean("showSecondaryHints", current.showSecondaryHints),
                keyboardHeightScale = o.optDouble("keyboardHeightScale", current.keyboardHeightScale.toDouble()).toFloat().coerceIn(0.75f, 1.30f),
                keyFontScale = o.optDouble("keyFontScale", current.keyFontScale.toDouble()).toFloat().coerceIn(0.8f, 1.3f),
                bottomPaddingDp = o.optInt("bottomPaddingDp", current.bottomPaddingDp).coerceIn(0, 32),
                showSuggestions = o.optBoolean("showSuggestions", current.showSuggestions),
                autoCapitalize = o.optBoolean("autoCapitalize", current.autoCapitalize),
                doubleSpacePeriod = o.optBoolean("doubleSpacePeriod", current.doubleSpacePeriod),
                autoSpacePunctuation = o.optBoolean("autoSpacePunctuation", current.autoSpacePunctuation),
                personalizedLearning = o.optBoolean("personalizedLearning", current.personalizedLearning),
                enableGlideTyping = o.optBoolean("enableGlideTyping", current.enableGlideTyping),
                enableSpacebarCursor = o.optBoolean("enableSpacebarCursor", current.enableSpacebarCursor),
                enableBackspaceSwipe = o.optBoolean("enableBackspaceSwipe", current.enableBackspaceSwipe),
                showPhoneticPreview = o.optBoolean("showPhoneticPreview", current.showPhoneticPreview),
                soundEnabled = o.optBoolean("soundEnabled", current.soundEnabled),
                soundVolume = o.optDouble("soundVolume", current.soundVolume.toDouble()).toFloat().coerceIn(0f, 1f),
                vibrationEnabled = o.optBoolean("vibrationEnabled", current.vibrationEnabled),
                vibrationDurationMs = o.optInt("vibrationDurationMs", current.vibrationDurationMs).coerceIn(0, 50),
                keyPopupEnabled = o.optBoolean("keyPopupEnabled", current.keyPopupEnabled),
                longPressDelayMs = o.optInt("longPressDelayMs", current.longPressDelayMs).coerceIn(180, 600),
                rgbEnabled = o.optBoolean("rgbEnabled", current.rgbEnabled),
                rgbMode = RgbMode.fromId(o.optString("rgbMode", current.rgbMode.id)),
                rgbSpeed = o.optDouble("rgbSpeed", current.rgbSpeed.toDouble()).toFloat().coerceIn(0.4f, 2.2f),
                incognitoMode = o.optBoolean("incognitoMode", current.incognitoMode),
                clipboardAutoSave = o.optBoolean("clipboardAutoSave", current.clipboardAutoSave),
                maxClipboardItems = o.optInt("maxClipboardItems", current.maxClipboardItems).coerceIn(10, 150),
                clipboardIgnoreSensitive = o.optBoolean("clipboardIgnoreSensitive", current.clipboardIgnoreSensitive)
            )
            writeSettings(imported)
            _settings.value = imported
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getEnabledLanguageCycle(s: KeyboardSettings = _settings.value): List<KeyboardLayoutMode> {
        val list = mutableListOf<KeyboardLayoutMode>()
        if (s.enableEnglish) list.add(KeyboardLayoutMode.EN_QWERTY)
        if (s.enableBnPhonetic) list.add(KeyboardLayoutMode.BN_PHONETIC)
        if (s.enableBnSerial) list.add(KeyboardLayoutMode.BN_SERIAL)
        if (s.enableBnProbhat) list.add(KeyboardLayoutMode.BN_PROBHAT)
        if (s.enableBnUnijoy) list.add(KeyboardLayoutMode.BN_UNIJOY)
        return if (list.isEmpty()) listOf(KeyboardLayoutMode.EN_QWERTY) else list
    }

    private fun readSettings(): KeyboardSettings {
        val d = KeyboardSettings()
        return KeyboardSettings(
            defaultLayout = KeyboardLayoutMode.fromId(prefs.getString("defaultLayout", d.defaultLayout.id) ?: d.defaultLayout.id),
            enableEnglish = prefs.getBoolean("enableEnglish", d.enableEnglish),
            enableBnPhonetic = prefs.getBoolean("enableBnPhonetic", d.enableBnPhonetic),
            enableBnSerial = prefs.getBoolean("enableBnSerial", d.enableBnSerial),
            enableBnProbhat = prefs.getBoolean("enableBnProbhat", d.enableBnProbhat),
            enableBnUnijoy = prefs.getBoolean("enableBnUnijoy", d.enableBnUnijoy),
            showLanguageKey = prefs.getBoolean("showLanguageKey", d.showLanguageKey),
            showNumberRow = prefs.getBoolean("showNumberRow", d.showNumberRow),
            useBengaliNumerals = prefs.getBoolean("useBengaliNumerals", d.useBengaliNumerals),
            showToolbar = prefs.getBoolean("showToolbar", d.showToolbar),
            oneHandedMode = OneHandedMode.fromId(prefs.getString("oneHandedMode", d.oneHandedMode.id) ?: d.oneHandedMode.id),
            themeId = KeyboardThemeId.fromId(prefs.getString("themeId", d.themeId.id) ?: d.themeId.id),
            accentPreset = AccentPreset.fromId(prefs.getString("accentPreset", d.accentPreset.id) ?: d.accentPreset.id),
            customAccentOverride = prefs.getBoolean("customAccentOverride", d.customAccentOverride),
            keyCornerRadiusDp = prefs.getFloat("keyCornerRadiusDp", d.keyCornerRadiusDp),
            showKeyBorders = prefs.getBoolean("showKeyBorders", d.showKeyBorders),
            showKeyShadows = prefs.getBoolean("showKeyShadows", d.showKeyShadows),
            showSecondaryHints = prefs.getBoolean("showSecondaryHints", d.showSecondaryHints),
            keyboardHeightScale = prefs.getFloat("keyboardHeightScale", d.keyboardHeightScale),
            keyFontScale = prefs.getFloat("keyFontScale", d.keyFontScale),
            bottomPaddingDp = prefs.getInt("bottomPaddingDp", d.bottomPaddingDp),
            showSuggestions = prefs.getBoolean("showSuggestions", d.showSuggestions),
            autoCapitalize = prefs.getBoolean("autoCapitalize", d.autoCapitalize),
            doubleSpacePeriod = prefs.getBoolean("doubleSpacePeriod", d.doubleSpacePeriod),
            autoSpacePunctuation = prefs.getBoolean("autoSpacePunctuation", d.autoSpacePunctuation),
            personalizedLearning = prefs.getBoolean("personalizedLearning", d.personalizedLearning),
            enableGlideTyping = prefs.getBoolean("enableGlideTyping", d.enableGlideTyping),
            enableSpacebarCursor = prefs.getBoolean("enableSpacebarCursor", d.enableSpacebarCursor),
            enableBackspaceSwipe = prefs.getBoolean("enableBackspaceSwipe", d.enableBackspaceSwipe),
            showPhoneticPreview = prefs.getBoolean("showPhoneticPreview", d.showPhoneticPreview),
            soundEnabled = prefs.getBoolean("soundEnabled", d.soundEnabled),
            soundVolume = prefs.getFloat("soundVolume", d.soundVolume),
            vibrationEnabled = prefs.getBoolean("vibrationEnabled", d.vibrationEnabled),
            vibrationDurationMs = prefs.getInt("vibrationDurationMs", d.vibrationDurationMs),
            keyPopupEnabled = prefs.getBoolean("keyPopupEnabled", d.keyPopupEnabled),
            longPressDelayMs = prefs.getInt("longPressDelayMs", d.longPressDelayMs),
            rgbEnabled = prefs.getBoolean("rgbEnabled", d.rgbEnabled),
            rgbMode = RgbMode.fromId(prefs.getString("rgbMode", d.rgbMode.id) ?: d.rgbMode.id),
            rgbSpeed = prefs.getFloat("rgbSpeed", d.rgbSpeed),
            incognitoMode = prefs.getBoolean("incognitoMode", d.incognitoMode),
            clipboardAutoSave = prefs.getBoolean("clipboardAutoSave", d.clipboardAutoSave),
            maxClipboardItems = prefs.getInt("maxClipboardItems", d.maxClipboardItems),
            clipboardIgnoreSensitive = prefs.getBoolean("clipboardIgnoreSensitive", d.clipboardIgnoreSensitive)
        )
    }

    private fun writeSettings(s: KeyboardSettings) {
        prefs.edit().apply {
            putString("defaultLayout", s.defaultLayout.id)
            putBoolean("enableEnglish", s.enableEnglish)
            putBoolean("enableBnPhonetic", s.enableBnPhonetic)
            putBoolean("enableBnSerial", s.enableBnSerial)
            putBoolean("enableBnProbhat", s.enableBnProbhat)
            putBoolean("enableBnUnijoy", s.enableBnUnijoy)
            putBoolean("showLanguageKey", s.showLanguageKey)
            putBoolean("showNumberRow", s.showNumberRow)
            putBoolean("useBengaliNumerals", s.useBengaliNumerals)
            putBoolean("showToolbar", s.showToolbar)
            putString("oneHandedMode", s.oneHandedMode.id)
            putString("themeId", s.themeId.id)
            putString("accentPreset", s.accentPreset.id)
            putBoolean("customAccentOverride", s.customAccentOverride)
            putFloat("keyCornerRadiusDp", s.keyCornerRadiusDp)
            putBoolean("showKeyBorders", s.showKeyBorders)
            putBoolean("showKeyShadows", s.showKeyShadows)
            putBoolean("showSecondaryHints", s.showSecondaryHints)
            putFloat("keyboardHeightScale", s.keyboardHeightScale)
            putFloat("keyFontScale", s.keyFontScale)
            putInt("bottomPaddingDp", s.bottomPaddingDp)
            putBoolean("showSuggestions", s.showSuggestions)
            putBoolean("autoCapitalize", s.autoCapitalize)
            putBoolean("doubleSpacePeriod", s.doubleSpacePeriod)
            putBoolean("autoSpacePunctuation", s.autoSpacePunctuation)
            putBoolean("personalizedLearning", s.personalizedLearning)
            putBoolean("enableGlideTyping", s.enableGlideTyping)
            putBoolean("enableSpacebarCursor", s.enableSpacebarCursor)
            putBoolean("enableBackspaceSwipe", s.enableBackspaceSwipe)
            putBoolean("showPhoneticPreview", s.showPhoneticPreview)
            putBoolean("soundEnabled", s.soundEnabled)
            putFloat("soundVolume", s.soundVolume)
            putBoolean("vibrationEnabled", s.vibrationEnabled)
            putInt("vibrationDurationMs", s.vibrationDurationMs)
            putBoolean("keyPopupEnabled", s.keyPopupEnabled)
            putInt("longPressDelayMs", s.longPressDelayMs)
            putBoolean("rgbEnabled", s.rgbEnabled)
            putString("rgbMode", s.rgbMode.id)
            putFloat("rgbSpeed", s.rgbSpeed)
            putBoolean("incognitoMode", s.incognitoMode)
            putBoolean("clipboardAutoSave", s.clipboardAutoSave)
            putInt("maxClipboardItems", s.maxClipboardItems)
            putBoolean("clipboardIgnoreSensitive", s.clipboardIgnoreSensitive)
            apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "lipiboard_prefs"
    }
}
