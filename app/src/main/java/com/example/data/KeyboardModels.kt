package com.example.data

enum class KeyboardLayoutMode(val id: String, val labelBn: String, val labelEn: String, val shortBadge: String) {
    EN_QWERTY("en_qwerty", "ইংরেজি", "English", "EN"),
    BN_PHONETIC("bn_phonetic", "বাংলা ফোনেটিক", "BN Phonetic", "অভ্র"),
    BN_SERIAL("bn_serial", "বাংলা সিরিয়াল", "BN Serial", "কখগ"),
    BN_PROBHAT("bn_probhat", "বাংলা প্রভাত", "BN Probhat", "প্রভাত"),
    BN_UNIJOY("bn_unijoy", "বাংলা ইউনিজয়", "BN Unijoy", "বিজয়"),
    SYMBOLS_1("symbols_1", "সিম্বল ১", "Symbols 1", "?123"),
    SYMBOLS_2("symbols_2", "সিম্বল ২", "Symbols 2", "=\\<");

    val isBengali: Boolean
        get() = this == BN_PHONETIC || this == BN_SERIAL || this == BN_PROBHAT || this == BN_UNIJOY

    val isSymbol: Boolean
        get() = this == SYMBOLS_1 || this == SYMBOLS_2

    companion object {
        fun fromId(id: String): KeyboardLayoutMode =
            entries.firstOrNull { it.id == id } ?: EN_QWERTY
    }
}

enum class OneHandedMode(val id: String, val label: String) {
    OFF("off", "পূর্ণ"),
    LEFT("left", "বাম"),
    RIGHT("right", "ডান");

    companion object {
        fun fromId(id: String): OneHandedMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

enum class ImePanel {
    KEYBOARD,
    EMOJI,
    CLIPBOARD,
    EDIT_PAD,
    THEME_QUICK
}

enum class RgbMode(val id: String, val label: String) {
    RIPPLE("ripple", "ক্লিক বাতি"),
    WAVE("wave", "রেইনবো ওয়েভ"),
    BREATH("breath", "ব্রিদিং গ্লো"),
    DUAL("dual", "ওয়েভ + ক্লিক");

    companion object {
        fun fromId(id: String): RgbMode =
            entries.firstOrNull { it.id == id } ?: DUAL
    }
}

enum class KeyKind {
    CHAR,
    SHIFT,
    BACKSPACE,
    ENTER,
    SPACE,
    MODE_SYMBOLS,
    MODE_ALPHA,
    LANGUAGE,
    EMOJI,
    COMMA,
    PERIOD,
    DELETE_WORD
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val shiftedLabel: String? = null,
    val shiftedOutput: String? = shiftedLabel,
    val hint: String? = null,
    val kind: KeyKind = KeyKind.CHAR,
    val weight: Float = 1f,
    val alternates: List<String> = emptyList(),
    val isAccent: Boolean = false,
    val isFunctional: Boolean = false
)

enum class AccentPreset(val id: String, val label: String, val colorArgb: Long) {
    MINT("mint", "Mint", 0xFF2DD4BF),
    CYAN("cyan", "Cyan", 0xFF22D3EE),
    INDIGO("indigo", "Indigo", 0xFF818CF8),
    AMBER("amber", "Amber", 0xFFFBBF24),
    CORAL("coral", "Coral", 0xFFFB7185),
    EMERALD("emerald", "Emerald", 0xFF34D399),
    VIOLET("violet", "Violet", 0xFFC084FC);

    companion object {
        fun fromId(id: String): AccentPreset =
            entries.firstOrNull { it.id == id } ?: MINT
    }
}

enum class KeyboardThemeId(val id: String, val titleEn: String, val titleBn: String) {
    OBSIDIAN_PRO("obsidian_pro", "Obsidian Pro", "অবসিডিয়ান প্রো"),
    MATERIAL_YOU("material_you", "Material You", "ম্যাটেরিয়াল ইউ"),
    AMOLED_NIGHT("amoled_night", "AMOLED Midnight", "অ্যামোলেড নাইট"),
    ALABASTER("alabaster", "Alabaster Light", "সাদা মিনিমাল"),
    CYBER_NEON("cyber_neon", "Cyber Neon", "সাইবার নিয়ন"),
    WARM_ESPRESSO("warm_espresso", "Espresso Gold", "এসপ্রেসো গোল্ড"),
    SAKURA_GLASS("sakura_glass", "Sakura Rose", "সাকুরা রোজ"),
    NORDIC_FOREST("nordic_forest", "Nordic Forest", "নর্ডিক ফরেস্ট");

    companion object {
        fun fromId(id: String): KeyboardThemeId =
            entries.firstOrNull { it.id == id } ?: OBSIDIAN_PRO
    }
}

data class KeyboardSettings(
    // Language & Layout
    val defaultLayout: KeyboardLayoutMode = KeyboardLayoutMode.EN_QWERTY,
    val enableEnglish: Boolean = true,
    val enableBnPhonetic: Boolean = true,
    val enableBnSerial: Boolean = true,
    val enableBnProbhat: Boolean = true,
    val enableBnUnijoy: Boolean = true,
    val showLanguageKey: Boolean = true,
    val showNumberRow: Boolean = true,
    val useBengaliNumerals: Boolean = true,
    val showToolbar: Boolean = true,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,

    // Appearance & Ergonomics
    val themeId: KeyboardThemeId = KeyboardThemeId.OBSIDIAN_PRO,
    val accentPreset: AccentPreset = AccentPreset.MINT,
    val customAccentOverride: Boolean = false,
    val keyCornerRadiusDp: Float = 10f,
    val showKeyBorders: Boolean = true,
    val showKeyShadows: Boolean = true,
    val showSecondaryHints: Boolean = true,
    val keyboardHeightScale: Float = 1.0f,
    val keyFontScale: Float = 1.0f,
    val bottomPaddingDp: Int = 8,

    // Typing & Intelligence
    val showSuggestions: Boolean = true,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val autoSpacePunctuation: Boolean = false,
    val personalizedLearning: Boolean = true,
    val enableGlideTyping: Boolean = true,
    val enableSpacebarCursor: Boolean = true,
    val enableBackspaceSwipe: Boolean = true,
    val showPhoneticPreview: Boolean = true,

    // Feedback & Touch
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.5f,
    val vibrationEnabled: Boolean = true,
    val vibrationDurationMs: Int = 18,
    val keyPopupEnabled: Boolean = true,
    val longPressDelayMs: Int = 340,

    // RGB Mechanical Lighting
    val rgbEnabled: Boolean = true,
    val rgbMode: RgbMode = RgbMode.DUAL,
    val rgbSpeed: Float = 1.0f,

    // Privacy & Clipboard
    val incognitoMode: Boolean = false,
    val clipboardAutoSave: Boolean = true,
    val maxClipboardItems: Int = 50,
    val clipboardIgnoreSensitive: Boolean = true
)
