package com.example.engine

import com.example.data.KeyKind
import com.example.data.KeySpec
import com.example.data.KeyboardLayoutMode

object KeyboardLayouts {

    fun buildRows(
        mode: KeyboardLayoutMode,
        showNumberRow: Boolean,
        useBengaliNumerals: Boolean,
        showLanguageKey: Boolean,
        isShifted: Boolean
    ): List<List<KeySpec>> {
        val rows = mutableListOf<List<KeySpec>>()

        if (mode == KeyboardLayoutMode.BN_SERIAL) {
            rows.addAll(serialBengaliRows())
            rows.add(bottomRow(mode = mode, showLanguageKey = showLanguageKey, isShifted = isShifted))
            return rows
        }

        if (showNumberRow && !mode.isSymbol) {
            rows.add(numberRow(useBengali = mode.isBengali && useBengaliNumerals))
        }

        val coreRows = when (mode) {
            KeyboardLayoutMode.EN_QWERTY, KeyboardLayoutMode.BN_PHONETIC -> qwertyRows(isBengaliPhonetic = mode == KeyboardLayoutMode.BN_PHONETIC)
            KeyboardLayoutMode.BN_PROBHAT -> probhatRows()
            KeyboardLayoutMode.BN_UNIJOY -> unijoyRows()
            KeyboardLayoutMode.BN_SERIAL -> serialBengaliRows()
            KeyboardLayoutMode.SYMBOLS_1 -> symbolsPage1(useBengali = useBengaliNumerals)
            KeyboardLayoutMode.SYMBOLS_2 -> symbolsPage2()
        }
        rows.addAll(coreRows)
        rows.add(bottomRow(mode = mode, showLanguageKey = showLanguageKey, isShifted = isShifted))
        return rows
    }

    private fun serialBengaliRows(): List<List<KeySpec>> {
        // Top Bar: Serial কার/মাত্রা signs (Shift -> স্বরবর্ণ অ-আ-ই-ঈ...)
        val karRow = listOf(
            KeySpec("া", shiftedLabel = "অ", hint = "অ", alternates = listOf("অ", "আ")),
            KeySpec("ি", shiftedLabel = "আ", hint = "আ", alternates = listOf("আ", "ই")),
            KeySpec("ী", shiftedLabel = "ই", hint = "ই", alternates = listOf("ই", "ঈ")),
            KeySpec("ু", shiftedLabel = "ঈ", hint = "ঈ", alternates = listOf("ঈ", "উ")),
            KeySpec("ূ", shiftedLabel = "উ", hint = "উ", alternates = listOf("উ", "ঊ")),
            KeySpec("ৃ", shiftedLabel = "ঊ", hint = "ঊ", alternates = listOf("ঊ", "ঋ")),
            KeySpec("ে", shiftedLabel = "ঋ", hint = "ঋ", alternates = listOf("ঋ", "এ")),
            KeySpec("ৈ", shiftedLabel = "এ", hint = "এ", alternates = listOf("এ", "ঐ")),
            KeySpec("ো", shiftedLabel = "ঐ", hint = "ঐ", alternates = listOf("ঐ", "ও")),
            KeySpec("ৌ", shiftedLabel = "ও", hint = "ও", alternates = listOf("ও", "ঔ"))
        )
        // Serial Consonants Row 1: ক খ গ ঘ ঙ চ ছ জ ঝ ঞ (Shift -> ১-০)
        val r1 = listOf(
            KeySpec("ক", shiftedLabel = "১", hint = "১", alternates = listOf("ক্ষ", "ক্ত", "ক্র")),
            KeySpec("খ", shiftedLabel = "২", hint = "২"),
            KeySpec("গ", shiftedLabel = "৩", hint = "৩", alternates = listOf("গ্র", "গ্ধ")),
            KeySpec("ঘ", shiftedLabel = "৪", hint = "৪"),
            KeySpec("ঙ", shiftedLabel = "৫", hint = "৫", alternates = listOf("ং")),
            KeySpec("চ", shiftedLabel = "৬", hint = "৬", alternates = listOf("চ্চ", "চ্ছ")),
            KeySpec("ছ", shiftedLabel = "৭", hint = "৭"),
            KeySpec("জ", shiftedLabel = "৮", hint = "৮", alternates = listOf("জ্ঞ", "জ্জ")),
            KeySpec("ঝ", shiftedLabel = "৯", hint = "৯"),
            KeySpec("ঞ", shiftedLabel = "০", hint = "০", alternates = listOf("ঞ্চ", "ঞ্জ"))
        )
        // Serial Consonants Row 2: ট ঠ ড ঢ ণ ত থ দ ধ ন (Shift -> যুক্তবর্ণ)
        val r2 = listOf(
            KeySpec("ট", shiftedLabel = "ক্ষ", hint = "ক্ষ", alternates = listOf("ট্ট", "ট্র")),
            KeySpec("ঠ", shiftedLabel = "জ্ঞ", hint = "জ্ঞ"),
            KeySpec("ড", shiftedLabel = "ত্র", hint = "ত্র", alternates = listOf("ড়", "ড্ড")),
            KeySpec("ঢ", shiftedLabel = "শ্র", hint = "শ্র", alternates = listOf("ঢ়")),
            KeySpec("ণ", shiftedLabel = "ঞ্জ", hint = "ঞ্জ", alternates = listOf("ণ্ড", "ণ্ট")),
            KeySpec("ত", shiftedLabel = "ন্ত", hint = "ন্ত", alternates = listOf("ত্ত", "ত্র", "ৎ")),
            KeySpec("থ", shiftedLabel = "ন্দ", hint = "ন্দ"),
            KeySpec("দ", shiftedLabel = "দ্ধ", hint = "দ্ধ", alternates = listOf("দ্ভ", "দ্র")),
            KeySpec("ধ", shiftedLabel = "স্থ", hint = "স্থ", alternates = listOf("ধ্য", "ধ্র")),
            KeySpec("ন", shiftedLabel = "ন্ড", hint = "ন্ড", alternates = listOf("ন্ত", "ন্দ", "ন্ন"))
        )
        // Serial Consonants Row 3: প ফ ব ভ ম য র ল শ ষ
        val r3 = listOf(
            KeySpec("প", shiftedLabel = "ঔ", hint = "ঔ", alternates = listOf("প্ত", "প্র")),
            KeySpec("ফ", shiftedLabel = "ং", hint = "ং"),
            KeySpec("ব", shiftedLabel = "ঃ", hint = "ঃ", alternates = listOf("ব্দ", "ব্র")),
            KeySpec("ভ", shiftedLabel = "ঁ", hint = "ঁ", alternates = listOf("ভ্র")),
            KeySpec("ম", shiftedLabel = "্", hint = "্", alternates = listOf("ম্প", "ম্ম")),
            KeySpec("য", shiftedLabel = "্র", hint = "্র", alternates = listOf("য়", "্য")),
            KeySpec("র", shiftedLabel = "্য", hint = "্য", alternates = listOf("্র", "র্")),
            KeySpec("ল", shiftedLabel = "্ব", hint = "্ব", alternates = listOf("ল্প", "ল্ল")),
            KeySpec("শ", shiftedLabel = "র্", hint = "র্", alternates = listOf("শ্র", "শ্চ")),
            KeySpec("ষ", shiftedLabel = "ৎ", hint = "ৎ", alternates = listOf("ষ্ট", "ষ্ণ"))
        )
        // Serial Consonants Row 4: স হ ড় ঢ় য় ৎ ্ ং ঃ ঁ
        val r4 = listOf(
            KeySpec("⇧", kind = KeyKind.SHIFT, weight = 1.35f, isFunctional = true),
            KeySpec("স", shiftedLabel = "!", hint = "!", alternates = listOf("স্ত", "স্থ", "স্ব")),
            KeySpec("হ", shiftedLabel = "?", hint = "?", alternates = listOf("হ্ম", "হ্র")),
            KeySpec("ড়", shiftedLabel = "ঃ", hint = "ঃ"),
            KeySpec("ঢ়", shiftedLabel = "ং", hint = "ং"),
            KeySpec("য়", shiftedLabel = "ঁ", hint = "ঁ"),
            KeySpec("্", shiftedLabel = "্র", hint = "্র", alternates = listOf("্র", "্য", "্ব", "র্")),
            KeySpec("ং", shiftedLabel = "—", hint = "ং", alternates = listOf("ং", "ঃ", "ঁ", "ৎ")),
            KeySpec("⌫", kind = KeyKind.BACKSPACE, weight = 1.45f, isFunctional = true)
        )
        return listOf(karRow, r1, r2, r3, r4)
    }

    private fun numberRow(useBengali: Boolean): List<KeySpec> {
        val labels = if (useBengali) {
            listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
        } else {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        }
        val alts = if (useBengali) {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        } else {
            listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
        }
        return labels.mapIndexed { idx, ch ->
            KeySpec(label = ch, output = ch, alternates = listOf(alts[idx]), weight = 1f)
        }
    }

    private fun qwertyRows(isBengaliPhonetic: Boolean): List<List<KeySpec>> {
        val r1 = listOf(
            KeySpec("q", hint = "1", alternates = listOf("1", "ক")),
            KeySpec("w", hint = "2", alternates = listOf("2", "ওয়")),
            KeySpec("e", hint = "3", alternates = listOf("3", "é", "è", "ê", "এ")),
            KeySpec("r", hint = "4", alternates = listOf("4", "র", "ড়", "ৃ")),
            KeySpec("t", hint = "5", alternates = listOf("5", "ত", "ট", "থ", "ঠ")),
            KeySpec("y", hint = "6", alternates = listOf("6", "য়")),
            KeySpec("u", hint = "7", alternates = listOf("7", "ú", "ù", "উ", "ঊ")),
            KeySpec("i", hint = "8", alternates = listOf("8", "í", "î", "ই", "ঈ")),
            KeySpec("o", hint = "9", alternates = listOf("9", "ó", "ô", "ও", "অ")),
            KeySpec("p", hint = "0", alternates = listOf("0", "প", "ফ"))
        )
        val r2 = listOf(
            KeySpec("a", hint = "@", alternates = listOf("@", "á", "à", "â", "আ", "া")),
            KeySpec("s", hint = "#", alternates = listOf("#", "স", "শ", "ষ")),
            KeySpec("d", hint = if (isBengaliPhonetic) "৳" else "$", alternates = listOf("৳", "$", "দ", "ড", "ধ", "ঢ")),
            KeySpec("f", hint = "%", alternates = listOf("%", "ফ")),
            KeySpec("g", hint = "&", alternates = listOf("&", "গ", "ঘ")),
            KeySpec("h", hint = "-", alternates = listOf("-", "_", "হ", "ঃ")),
            KeySpec("j", hint = "+", alternates = listOf("+", "জ", "ঝ", "জ্ঞ")),
            KeySpec("k", hint = "(", alternates = listOf("(", "ক", "খ", "ক্ষ")),
            KeySpec("l", hint = ")", alternates = listOf(")", "ল"))
        )
        val r3 = buildList {
            add(KeySpec("⇧", kind = KeyKind.SHIFT, weight = 1.45f, isFunctional = true))
            addAll(
                listOf(
                    KeySpec("z", hint = "*", alternates = listOf("*", "য")),
                    KeySpec("x", hint = "\"", alternates = listOf("\"", "ক্স")),
                    KeySpec("c", hint = "'", alternates = listOf("'", "চ", "ছ")),
                    KeySpec("v", hint = ":", alternates = listOf(":", "ভ")),
                    KeySpec("b", hint = ";", alternates = listOf(";", "ব", "ভ")),
                    KeySpec("n", hint = "!", alternates = listOf("!", "ন", "ণ", "ঙ", "ঞ")),
                    KeySpec("m", hint = "?", alternates = listOf("?", "ম", "ঁ"))
                )
            )
            add(KeySpec("⌫", kind = KeyKind.BACKSPACE, weight = 1.45f, isFunctional = true))
        }
        return listOf(r1, r2, r3)
    }

    private fun probhatRows(): List<List<KeySpec>> {
        val r1 = listOf(
            KeySpec("দ", shiftedLabel = "ধ", hint = "ধ", alternates = listOf("ধ", "দ্ধ")),
            KeySpec("ূ", shiftedLabel = "ঊ", hint = "ঊ", alternates = listOf("ঊ", "ূ")),
            KeySpec("ী", shiftedLabel = "ঈ", hint = "ঈ", alternates = listOf("ঈ", "ী")),
            KeySpec("র", shiftedLabel = "ড়", hint = "ড়", alternates = listOf("ড়", "ঢ়", "্র")),
            KeySpec("ট", shiftedLabel = "ঠ", hint = "ঠ", alternates = listOf("ঠ", "ট্ট")),
            KeySpec("এ", shiftedLabel = "ঐ", hint = "ঐ", alternates = listOf("ঐ", "ৈ")),
            KeySpec("ু", shiftedLabel = "উ", hint = "উ", alternates = listOf("উ", "ু")),
            KeySpec("ি", shiftedLabel = "ই", hint = "ই", alternates = listOf("ই", "ি")),
            KeySpec("ও", shiftedLabel = "ঔ", hint = "ঔ", alternates = listOf("ঔ", "ৌ")),
            KeySpec("প", shiftedLabel = "ফ", hint = "ফ", alternates = listOf("ফ"))
        )
        val r2 = listOf(
            KeySpec("া", shiftedLabel = "অ", hint = "অ", alternates = listOf("অ", "আ")),
            KeySpec("স", shiftedLabel = "ষ", hint = "ষ", alternates = listOf("ষ", "শ")),
            KeySpec("ড", shiftedLabel = "ঢ", hint = "ঢ", alternates = listOf("ঢ")),
            KeySpec("ত", shiftedLabel = "থ", hint = "থ", alternates = listOf("থ", "ৎ")),
            KeySpec("গ", shiftedLabel = "ঘ", hint = "ঘ", alternates = listOf("ঘ", "ঙ")),
            KeySpec("হ", shiftedLabel = "ঃ", hint = "ঃ", alternates = listOf("ঃ")),
            KeySpec("জ", shiftedLabel = "ঝ", hint = "ঝ", alternates = listOf("ঝ", "জ্ঞ")),
            KeySpec("ক", shiftedLabel = "খ", hint = "খ", alternates = listOf("খ", "ক্ষ")),
            KeySpec("ল", shiftedLabel = "ং", hint = "ং", alternates = listOf("ং"))
        )
        val r3 = buildList {
            add(KeySpec("⇧", kind = KeyKind.SHIFT, weight = 1.45f, isFunctional = true))
            addAll(
                listOf(
                    KeySpec("য়", shiftedLabel = "য", hint = "য", alternates = listOf("য", "্য")),
                    KeySpec("শ", shiftedLabel = "ঢ়", hint = "ঢ়", alternates = listOf("ঢ়", "ষ")),
                    KeySpec("চ", shiftedLabel = "ছ", hint = "ছ", alternates = listOf("ছ")),
                    KeySpec("আ", shiftedLabel = "ঋ", hint = "ঋ", alternates = listOf("ঋ", "ৃ")),
                    KeySpec("ব", shiftedLabel = "ভ", hint = "ভ", alternates = listOf("ভ")),
                    KeySpec("ন", shiftedLabel = "ণ", hint = "ণ", alternates = listOf("ণ", "ঞ")),
                    KeySpec("ম", shiftedLabel = "্", hint = "্", alternates = listOf("্", "ঁ"))
                )
            )
            add(KeySpec("⌫", kind = KeyKind.BACKSPACE, weight = 1.45f, isFunctional = true))
        }
        return listOf(r1, r2, r3)
    }

    private fun unijoyRows(): List<List<KeySpec>> {
        val r1 = listOf(
            KeySpec("ঙ", shiftedLabel = "ং", hint = "ং"),
            KeySpec("য", shiftedLabel = "য়", hint = "য়", alternates = listOf("্য")),
            KeySpec("ড", shiftedLabel = "ঢ", hint = "ঢ"),
            KeySpec("প", shiftedLabel = "ফ", hint = "ফ"),
            KeySpec("ট", shiftedLabel = "ঠ", hint = "ঠ"),
            KeySpec("চ", shiftedLabel = "ছ", hint = "ছ"),
            KeySpec("জ", shiftedLabel = "ঝ", hint = "ঝ", alternates = listOf("জ্ঞ")),
            KeySpec("হ", shiftedLabel = "ঞ", hint = "ঞ"),
            KeySpec("গ", shiftedLabel = "ঘ", hint = "ঘ"),
            KeySpec("ড়", shiftedLabel = "ঢ়", hint = "ঢ়")
        )
        val r2 = listOf(
            KeySpec("ৃ", shiftedLabel = "ঋ", hint = "ঋ"),
            KeySpec("ু", shiftedLabel = "ূ", hint = "ূ", alternates = listOf("উ", "ঊ")),
            KeySpec("ি", shiftedLabel = "ী", hint = "ী", alternates = listOf("ই", "ঈ")),
            KeySpec("া", shiftedLabel = "অ", hint = "অ", alternates = listOf("আ")),
            KeySpec("্", shiftedLabel = "।", hint = "।", alternates = listOf("্", "ঃ")),
            KeySpec("ব", shiftedLabel = "ভ", hint = "ভ"),
            KeySpec("ক", shiftedLabel = "খ", hint = "খ", alternates = listOf("ক্ষ")),
            KeySpec("ত", shiftedLabel = "থ", hint = "থ", alternates = listOf("ৎ")),
            KeySpec("দ", shiftedLabel = "ধ", hint = "ধ")
        )
        val r3 = buildList {
            add(KeySpec("⇧", kind = KeyKind.SHIFT, weight = 1.45f, isFunctional = true))
            addAll(
                listOf(
                    KeySpec("্র", shiftedLabel = "্য", hint = "্য"),
                    KeySpec("ও", shiftedLabel = "ৌ", hint = "ৌ"),
                    KeySpec("ে", shiftedLabel = "ৈ", hint = "ৈ", alternates = listOf("এ", "ঐ")),
                    KeySpec("র", shiftedLabel = "ল", hint = "ল"),
                    KeySpec("ন", shiftedLabel = "স", hint = "স", alternates = listOf("শ", "ষ")),
                    KeySpec("স", shiftedLabel = "ষ", hint = "ষ"),
                    KeySpec("ম", shiftedLabel = "শ", hint = "শ", alternates = listOf("ণ", "ঁ"))
                )
            )
            add(KeySpec("⌫", kind = KeyKind.BACKSPACE, weight = 1.45f, isFunctional = true))
        }
        return listOf(r1, r2, r3)
    }

    private fun symbolsPage1(useBengali: Boolean): List<List<KeySpec>> {
        val r1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").mapIndexed { idx, s ->
            val bn = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")[idx]
            val shown = if (useBengali) bn else s
            KeySpec(shown, output = shown, alternates = listOf(if (useBengali) s else bn))
        }
        val r2 = listOf("@", "#", "৳", "$", "_", "&", "-", "+", "(", ")").map { ch ->
            KeySpec(ch, alternates = if (ch == "$") listOf("€", "£", "₹", "¥", "৳") else emptyList())
        }
        val r3 = buildList {
            add(KeySpec("=\\<", kind = KeyKind.MODE_SYMBOLS, weight = 1.45f, isFunctional = true))
            addAll(listOf("*", "\"", "'", ":", ";", "!", "?").map { KeySpec(it) })
            add(KeySpec("⌫", kind = KeyKind.BACKSPACE, weight = 1.45f, isFunctional = true))
        }
        return listOf(r1, r2, r3)
    }

    private fun symbolsPage2(): List<List<KeySpec>> {
        val r1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "△").map { KeySpec(it) }
        val r2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(it) }
        val r3 = buildList {
            add(KeySpec("?123", kind = KeyKind.MODE_SYMBOLS, weight = 1.45f, isFunctional = true))
            addAll(listOf("%", "©", "®", "™", "✓", "[", "]").map { KeySpec(it) })
            add(KeySpec("⌫", kind = KeyKind.BACKSPACE, weight = 1.45f, isFunctional = true))
        }
        return listOf(r1, r2, r3)
    }

    private fun bottomRow(
        mode: KeyboardLayoutMode,
        showLanguageKey: Boolean,
        isShifted: Boolean
    ): List<KeySpec> {
        val periodLabel = if (mode.isBengali) "।" else "."
        val periodAlts = if (mode.isBengali) listOf(".", "!", "?", ",", "—", "…") else listOf("!", "?", ",", "।", "…", "@", ".com")
        val spaceLabel = when (mode) {
            KeyboardLayoutMode.EN_QWERTY -> if (isShifted) "English" else "English"
            KeyboardLayoutMode.BN_PHONETIC -> "বাংলা · অভ্র"
            KeyboardLayoutMode.BN_SERIAL -> "বাংলা · ক-খ-গ"
            KeyboardLayoutMode.BN_PROBHAT -> "বাংলা · প্রভাত"
            KeyboardLayoutMode.BN_UNIJOY -> "বাংলা · বিজয়"
            KeyboardLayoutMode.SYMBOLS_1, KeyboardLayoutMode.SYMBOLS_2 -> "Space"
        }

        return buildList {
            if (mode.isSymbol) {
                add(KeySpec("ABC", kind = KeyKind.MODE_ALPHA, weight = 1.45f, isFunctional = true))
            } else {
                add(KeySpec("?123", kind = KeyKind.MODE_SYMBOLS, weight = 1.45f, isFunctional = true))
            }
            add(KeySpec(",", output = ",", kind = KeyKind.COMMA, weight = 0.9f, isFunctional = true, alternates = listOf(";", ":", "!")))
            if (showLanguageKey && !mode.isSymbol) {
                add(KeySpec("🌐", kind = KeyKind.LANGUAGE, weight = 1.0f, isFunctional = true))
            } else {
                add(KeySpec("☺", kind = KeyKind.EMOJI, weight = 1.0f, isFunctional = true))
            }
            add(KeySpec(spaceLabel, output = " ", kind = KeyKind.SPACE, weight = 3.7f))
            add(KeySpec(periodLabel, output = periodLabel, kind = KeyKind.PERIOD, weight = 0.9f, isFunctional = true, alternates = periodAlts))
            add(KeySpec("↵", kind = KeyKind.ENTER, weight = 1.55f, isAccent = true, isFunctional = true))
        }
    }
}
