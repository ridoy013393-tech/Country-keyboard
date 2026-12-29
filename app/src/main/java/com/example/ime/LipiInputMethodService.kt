package com.example.ime

import android.Manifest
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.LipiBoardApp
import com.example.MainActivity
import com.example.R
import com.example.data.ClipboardItem
import com.example.data.ImePanel
import com.example.data.KeyKind
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemeId
import com.example.data.KeyboardThemes
import com.example.data.OneHandedMode
import com.example.data.ResolvedKeyboardPalette
import com.example.engine.BengaliPhoneticEngine
import com.example.engine.EmojiCatalog
import com.example.engine.FeedbackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class LipiInputMethodService : InputMethodService(), LipiKeyboardCanvasView.Listener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var app: LipiBoardApp
    private lateinit var feedback: FeedbackController
    private var clipboardManager: ClipboardManager? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private var rootLayout: LinearLayout? = null
    private var toolbarContainer: LinearLayout? = null
    private var bodyContainer: FrameLayout? = null
    private var keyboardView: LipiKeyboardCanvasView? = null
    private var bottomSpacer: View? = null

    private var settings: KeyboardSettings = KeyboardSettings()
    private var palette: ResolvedKeyboardPalette? = null
    private var currentMode: KeyboardLayoutMode = KeyboardLayoutMode.EN_QWERTY
    private var previousAlphaMode: KeyboardLayoutMode = KeyboardLayoutMode.EN_QWERTY
    private var activePanel: ImePanel = ImePanel.KEYBOARD
    private var isShifted: Boolean = false
    private var isCapsLocked: Boolean = false
    private var isListeningVoice: Boolean = false
    private var isSensitiveField: Boolean = false

    private val currentWord = StringBuilder()
    private var previousWord: String = ""
    private var lastSpaceTimestamp: Long = 0L
    private var shiftTapTimestamp: Long = 0L
    private var clipboardItems: List<ClipboardItem> = emptyList()
    private var selectedEmojiCategory = 0

    private val uiTypeface: Typeface by lazy {
        ResourcesCompat.getFont(this, R.font.hind_siliguri) ?: Typeface.DEFAULT
    }

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!settings.clipboardAutoSave || settings.incognitoMode || isSensitiveField) return@OnPrimaryClipChangedListener
        val clip = clipboardManager?.primaryClip ?: return@OnPrimaryClipChangedListener
        if (settings.clipboardIgnoreSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isSensitive = clip.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
            if (isSensitive) return@OnPrimaryClipChangedListener
        }
        if (clip.itemCount == 0) return@OnPrimaryClipChangedListener
        val text = clip.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
        if (!text.isNullOrEmpty()) {
            app.appScope.launch {
                app.repository.saveClip(text, settings.maxClipboardItems)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        app = application as LipiBoardApp
        feedback = FeedbackController(this)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipListener)

        settings = app.preferences.settings.value
        currentMode = settings.defaultLayout
        if (!currentMode.isSymbol) previousAlphaMode = currentMode
        palette = KeyboardThemes.resolve(this, settings)

        serviceScope.launch {
            app.preferences.settings.collect { next ->
                val layoutChanged = settings.defaultLayout != next.defaultLayout && !currentMode.isSymbol
                settings = next
                if (layoutChanged) {
                    currentMode = next.defaultLayout
                    previousAlphaMode = currentMode
                }
                palette = KeyboardThemes.resolve(this@LipiInputMethodService, settings)
                refreshAllUi()
            }
        }

        serviceScope.launch {
            app.repository.clipboardItems.collect { list ->
                clipboardItems = list
                if (activePanel == ImePanel.CLIPBOARD) {
                    renderActiveBodyPanel()
                }
            }
        }
    }

    override fun onCreateInputView(): View {
        val density = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (44 * density).toInt()
            )
            setPadding((6 * density).toInt(), 0, (6 * density).toInt(), 0)
        }

        val body = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val kbView = LipiKeyboardCanvasView(this).apply {
            listener = this@LipiInputMethodService
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (settings.bottomPaddingDp * density).toInt()
            )
        }

        root.addView(toolbar)
        root.addView(body)
        root.addView(spacer)

        rootLayout = root
        toolbarContainer = toolbar
        bodyContainer = body
        keyboardView = kbView
        bottomSpacer = spacer

        refreshAllUi()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentWord.clear()
        previousWord = ""
        activePanel = ImePanel.KEYBOARD

        val inputType = info?.inputType ?: 0
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        isSensitiveField = (info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0 ||
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD

        if (settings.autoCapitalize && !currentMode.isBengali && !isSensitiveField) {
            isShifted = shouldAutoCapitalize()
        } else {
            isShifted = false
        }
        isCapsLocked = false

        app.appScope.launch { app.suggestionEngine.warmCache() }
        refreshAllUi()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopVoiceListening()
        currentWord.clear()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopVoiceListening()
        clipboardManager?.removePrimaryClipChangedListener(clipListener)
        serviceScope.cancel()
    }

    private fun refreshAllUi() {
        val p = palette ?: KeyboardThemes.resolve(this, settings)
        val density = resources.displayMetrics.density
        rootLayout?.setBackgroundColor(p.background)
        toolbarContainer?.visibility = if (settings.showToolbar || settings.showSuggestions) View.VISIBLE else View.GONE
        toolbarContainer?.setBackgroundColor(p.toolbarBg)
        bottomSpacer?.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            (settings.bottomPaddingDp * density).toInt()
        )
        bottomSpacer?.setBackgroundColor(p.backgroundEnd)
        renderToolbarStrip()
        renderActiveBodyPanel()
    }

    private fun renderToolbarStrip() {
        val container = toolbarContainer ?: return
        val p = palette ?: KeyboardThemes.resolve(this, settings)
        val density = resources.displayMetrics.density
        container.removeAllViews()

        val suggestions = if (settings.showSuggestions && activePanel == ImePanel.KEYBOARD && !currentMode.isSymbol) {
            app.suggestionEngine.getSuggestions(
                currentWord = currentWord.toString(),
                previousWord = previousWord,
                mode = currentMode,
                isShifted = isShifted || isCapsLocked
            )
        } else emptyList()

        if (currentWord.isNotEmpty() && suggestions.isNotEmpty()) {
            // Show phonetic live suggestions row
            suggestions.forEachIndexed { idx, suggestion ->
                val chip = TextView(this).apply {
                    text = suggestion
                    typeface = if (idx == 0) Typeface.create(uiTypeface, Typeface.BOLD) else uiTypeface
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(if (idx == 0) p.onAccent else p.keyText)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding((12 * density).toInt(), (4 * density).toInt(), (12 * density).toInt(), (4 * density).toInt())
                    background = roundedBg(
                        if (idx == 0) p.accent else Color.TRANSPARENT,
                        10 * density
                    )
                    layoutParams = LinearLayout.LayoutParams(0, (34 * density).toInt(), 1f).apply {
                        setMargins((2 * density).toInt(), 0, (2 * density).toInt(), 0)
                    }
                    setOnClickListener {
                        feedback.trigger(KeyKind.CHAR, settings)
                        applySuggestion(suggestion)
                    }
                }
                container.addView(chip)
            }
            return
        }

        // Idle toolbar strip with crisp quick tools + incognito / layout badge
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val items = listOf(
            Triple("⌨", ImePanel.KEYBOARD, "KB"),
            Triple("😊", ImePanel.EMOJI, "Emoji"),
            Triple("📋", ImePanel.CLIPBOARD, "Clip"),
            Triple("✥", ImePanel.EDIT_PAD, "Edit"),
            Triple("🎨", ImePanel.THEME_QUICK, "Theme")
        )

        items.forEach { (icon, panel, desc) ->
            val active = activePanel == panel
            row.addView(makeToolbarBtn(icon, desc, active, p) {
                feedback.trigger(KeyKind.CHAR, settings)
                activePanel = if (activePanel == panel && panel != ImePanel.KEYBOARD) ImePanel.KEYBOARD else panel
                renderToolbarStrip()
                renderActiveBodyPanel()
            })
        }

        // Voice typing trigger
        row.addView(makeToolbarBtn(if (isListeningVoice) "⏹" else "🎤", "Voice", isListeningVoice, p) {
            feedback.trigger(KeyKind.CHAR, settings)
            toggleVoiceTyping()
        })

        // One-handed quick toggle
        val oneHandLabel = when (settings.oneHandedMode) {
            OneHandedMode.OFF -> "▣"
            OneHandedMode.LEFT -> "◧"
            OneHandedMode.RIGHT -> "◨"
        }
        row.addView(makeToolbarBtn(oneHandLabel, "OneHand", settings.oneHandedMode != OneHandedMode.OFF, p) {
            feedback.trigger(KeyKind.CHAR, settings)
            val next = when (settings.oneHandedMode) {
                OneHandedMode.OFF -> OneHandedMode.RIGHT
                OneHandedMode.RIGHT -> OneHandedMode.LEFT
                OneHandedMode.LEFT -> OneHandedMode.OFF
            }
            app.preferences.update { it.copy(oneHandedMode = next) }
        })

        // Quick RGB toggle
        row.addView(makeToolbarBtn("💡", "RGB", settings.rgbEnabled, p) {
            feedback.trigger(KeyKind.CHAR, settings)
            app.preferences.update { it.copy(rgbEnabled = !it.rgbEnabled) }
        })

        // Incognito toggle
        row.addView(makeToolbarBtn("🕶", "Incognito", settings.incognitoMode, p) {
            feedback.trigger(KeyKind.CHAR, settings)
            app.preferences.update { it.copy(incognitoMode = !it.incognitoMode) }
        })

        // Open full Studio Settings
        row.addView(makeToolbarBtn("⚙", "Settings", false, p) {
            feedback.trigger(KeyKind.CHAR, settings)
            openStudioApp()
        })

        // Quick EN/BN badge
        val badge = TextView(this).apply {
            text = currentMode.shortBadge
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(p.onAccent)
            gravity = Gravity.CENTER
            setPadding((10 * density).toInt(), (3 * density).toInt(), (10 * density).toInt(), (3 * density).toInt())
            background = roundedBg(p.accent, 10 * density)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (30 * density).toInt()
            ).apply {
                setMargins((6 * density).toInt(), 0, (4 * density).toInt(), 0)
            }
            setOnClickListener { onLanguageSwitch() }
        }
        row.addView(badge)

        scroll.addView(row)
        container.addView(scroll)
    }

    private fun makeToolbarBtn(
        symbol: String,
        desc: String,
        isActive: Boolean,
        p: ResolvedKeyboardPalette,
        onClick: () -> Unit
    ): TextView {
        val density = resources.displayMetrics.density
        return TextView(this).apply {
            text = symbol
            contentDescription = desc
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(if (isActive) p.onAccent else p.keyText)
            gravity = Gravity.CENTER
            background = roundedBg(if (isActive) p.accent else Color.TRANSPARENT, 10 * density)
            layoutParams = LinearLayout.LayoutParams(
                (42 * density).toInt(),
                (36 * density).toInt()
            ).apply {
                setMargins((2 * density).toInt(), 0, (2 * density).toInt(), 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun renderActiveBodyPanel() {
        val body = bodyContainer ?: return
        val p = palette ?: KeyboardThemes.resolve(this, settings)
        body.removeAllViews()

        when (activePanel) {
            ImePanel.KEYBOARD -> {
                val kb = keyboardView ?: return
                kb.configure(
                    newSettings = settings,
                    newMode = currentMode,
                    shifted = isShifted,
                    capsLocked = isCapsLocked,
                    paletteOverride = p
                )
                body.addView(kb)
            }
            ImePanel.EMOJI -> body.addView(buildEmojiPanel(p))
            ImePanel.CLIPBOARD -> body.addView(buildClipboardPanel(p))
            ImePanel.EDIT_PAD -> body.addView(buildEditPadPanel(p))
            ImePanel.THEME_QUICK -> body.addView(buildQuickThemePanel(p))
        }
    }

    private fun buildEmojiPanel(p: ResolvedKeyboardPalette): View {
        val density = resources.displayMetrics.density
        val panelHeight = (235 * settings.keyboardHeightScale * density).toInt()
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, panelHeight)
            setBackgroundColor(p.background)
        }

        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding((6 * density).toInt(), (4 * density).toInt(), (6 * density).toInt(), (4 * density).toInt())
        }
        EmojiCatalog.categories.forEachIndexed { idx, cat ->
            val selected = idx == selectedEmojiCategory
            val tab = TextView(this).apply {
                text = cat.icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (cat.id == "kaomoji") 10f else 18f)
                setTextColor(if (selected) p.onAccent else p.keyText)
                gravity = Gravity.CENTER
                background = roundedBg(if (selected) p.accent else Color.TRANSPARENT, 8 * density)
                layoutParams = LinearLayout.LayoutParams((48 * density).toInt(), (36 * density).toInt()).apply {
                    setMargins((2 * density).toInt(), 0, (2 * density).toInt(), 0)
                }
                setOnClickListener {
                    selectedEmojiCategory = idx
                    renderActiveBodyPanel()
                }
            }
            tabs.addView(tab)
        }
        tabScroll.addView(tabs)
        wrapper.addView(tabScroll)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val cat = EmojiCatalog.categories.getOrElse(selectedEmojiCategory) { EmojiCatalog.categories.first() }
        val cols = if (cat.id == "kaomoji") 3 else 7
        val grid = GridLayout(this).apply {
            columnCount = cols
            setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (8 * density).toInt())
        }
        val screenW = resources.displayMetrics.widthPixels
        val cellW = (screenW - (16 * density).toInt()) / cols
        cat.items.forEach { emoji ->
            val tv = TextView(this).apply {
                text = emoji
                setTextColor(p.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (cat.id == "kaomoji") 13f else 24f)
                gravity = Gravity.CENTER
                layoutParams = GridLayout.LayoutParams().apply {
                    width = cellW
                    height = (44 * density).toInt()
                }
                setOnClickListener {
                    feedback.trigger(KeyKind.CHAR, settings)
                    currentInputConnection?.commitText(emoji, 1)
                }
            }
            grid.addView(tv)
        }
        scroll.addView(grid)
        wrapper.addView(scroll)
        return wrapper
    }

    private fun buildClipboardPanel(p: ResolvedKeyboardPalette): View {
        val density = resources.displayMetrics.density
        val panelHeight = (235 * settings.keyboardHeightScale * density).toInt()
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, panelHeight)
            setBackgroundColor(p.background)
            setPadding((10 * density).toInt(), (8 * density).toInt(), (10 * density).toInt(), (8 * density).toInt())
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (6 * density).toInt())
        }
        header.addView(TextView(this).apply {
            text = "ক্লিপবোর্ড (${clipboardItems.size})"
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextColor(p.keyText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        header.addView(TextView(this).apply {
            text = "মুছুন"
            setTextColor(p.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
            setOnClickListener {
                app.appScope.launch { app.repository.clearUnpinnedClips() }
            }
        })
        wrapper.addView(header)

        if (clipboardItems.isEmpty()) {
            wrapper.addView(TextView(this).apply {
                text = "এখনো কোনো টেক্সট কপি করা হয়নি।\nযেকোনো কিছু কপি করলেই এখানে স্বয়ংক্রিয়ভাবে সংরক্ষিত হবে।"
                setTextColor(p.keyHintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            })
            return wrapper
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        clipboardItems.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundedBg(p.keyBg, 10 * density)
                setPadding((12 * density).toInt(), (10 * density).toInt(), (8 * density).toInt(), (10 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, (6 * density).toInt()) }
                setOnClickListener {
                    feedback.trigger(KeyKind.CHAR, settings)
                    currentInputConnection?.commitText(item.content, 1)
                }
            }
            card.addView(TextView(this).apply {
                text = (if (item.isPinned) "📌 " else "") + item.content
                setTextColor(p.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            card.addView(TextView(this).apply {
                text = if (item.isPinned) "★" else "☆"
                setTextColor(p.accent)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
                setOnClickListener {
                    app.appScope.launch { app.repository.togglePinClip(item.id, item.isPinned) }
                }
            })
            card.addView(TextView(this).apply {
                text = "✕"
                setTextColor(p.keyHintText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt())
                setOnClickListener {
                    app.appScope.launch { app.repository.deleteClip(item.id) }
                }
            })
            listCol.addView(card)
        }
        scroll.addView(listCol)
        wrapper.addView(scroll)
        return wrapper
    }

    private fun buildEditPadPanel(p: ResolvedKeyboardPalette): View {
        val density = resources.displayMetrics.density
        val panelHeight = (225 * settings.keyboardHeightScale * density).toInt()
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, panelHeight)
            setBackgroundColor(p.background)
            setPadding((12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt())
        }

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        fun makeActionRow(actions: List<Pair<String, () -> Unit>>): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (46 * density).toInt()
                ).apply { setMargins(0, (3 * density).toInt(), 0, (3 * density).toInt()) }
                actions.forEach { (label, action) ->
                    addView(TextView(this@LipiInputMethodService).apply {
                        text = label
                        typeface = Typeface.create(uiTypeface, Typeface.BOLD)
                        setTextColor(p.keyText)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        gravity = Gravity.CENTER
                        background = roundedBg(p.keyBg, 10 * density)
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                            setMargins((3 * density).toInt(), 0, (3 * density).toInt(), 0)
                        }
                        setOnClickListener {
                            feedback.trigger(KeyKind.CHAR, settings)
                            action()
                        }
                    })
                }
            }
        }

        grid.addView(makeActionRow(listOf(
            "Select All" to { currentInputConnection?.performContextMenuAction(android.R.id.selectAll) },
            "▲" to { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP) },
            "Copy" to { currentInputConnection?.performContextMenuAction(android.R.id.copy) }
        )))
        grid.addView(makeActionRow(listOf(
            "◀" to { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT) },
            "▼" to { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN) },
            "▶" to { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT) }
        )))
        grid.addView(makeActionRow(listOf(
            "Cut" to { currentInputConnection?.performContextMenuAction(android.R.id.cut) },
            "Paste" to { currentInputConnection?.performContextMenuAction(android.R.id.paste) },
            "Del Word" to { onDeleteWord() }
        )))
        wrapper.addView(grid)
        return wrapper
    }

    private fun buildQuickThemePanel(p: ResolvedKeyboardPalette): View {
        val density = resources.displayMetrics.density
        val panelHeight = (225 * settings.keyboardHeightScale * density).toInt()
        val scroll = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, panelHeight)
            setBackgroundColor(p.background)
        }
        val grid = GridLayout(this).apply {
            columnCount = 2
            setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
        }
        val colW = (resources.displayMetrics.widthPixels - (32 * density).toInt()) / 2
        KeyboardThemeId.entries.forEach { themeId ->
            val previewPalette = KeyboardThemes.resolve(this, settings, themeId)
            val isSelected = settings.themeId == themeId
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundedBg(previewPalette.background, 12 * density).apply {
                    setStroke(
                        if (isSelected) (2.5f * density).toInt() else (1f * density).toInt(),
                        if (isSelected) previewPalette.accent else previewPalette.keyBorder
                    )
                }
                setPadding((10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt(), (10 * density).toInt())
                layoutParams = GridLayout.LayoutParams().apply {
                    width = colW
                    setMargins((3 * density).toInt(), (3 * density).toInt(), (3 * density).toInt(), (3 * density).toInt())
                }
                setOnClickListener {
                    feedback.trigger(KeyKind.CHAR, settings)
                    app.preferences.update { it.copy(themeId = themeId, customAccentOverride = false) }
                }
            }
            card.addView(TextView(this).apply {
                text = themeId.titleEn
                typeface = Typeface.create(uiTypeface, Typeface.BOLD)
                setTextColor(previewPalette.keyText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            })
            val swatches = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, (6 * density).toInt(), 0, 0)
            }
            listOf(previewPalette.keyBg, previewPalette.functionalKeyBg, previewPalette.accent).forEach { c ->
                swatches.addView(View(this).apply {
                    background = roundedBg(c, 5 * density)
                    layoutParams = LinearLayout.LayoutParams((20 * density).toInt(), (10 * density).toInt()).apply {
                        setMargins(0, 0, (4 * density).toInt(), 0)
                    }
                })
            }
            card.addView(swatches)
            grid.addView(card)
        }
        scroll.addView(grid)
        return scroll
    }

    // ---- LipiKeyboardCanvasView.Listener ----

    override fun onKeyOutput(text: String, kind: KeyKind) {
        val ic = currentInputConnection ?: return
        feedback.trigger(kind, settings)

        when (kind) {
            KeyKind.SPACE -> {
                if (currentMode == KeyboardLayoutMode.BN_PHONETIC && currentWord.isNotEmpty()) {
                    val converted = BengaliPhoneticEngine.getCandidates(currentWord.toString()).firstOrNull()
                        ?: currentWord.toString()
                    commitComposingWord(ic, converted, appendSpace = true)
                    return
                }
                val now = System.currentTimeMillis()
                if (settings.doubleSpacePeriod && now - lastSpaceTimestamp < 320L && currentWord.isEmpty()) {
                    val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
                    if (before.endsWith(" ")) {
                        ic.deleteSurroundingText(1, 0)
                        val period = if (currentMode.isBengali) "। " else ". "
                        ic.commitText(period, 1)
                        lastSpaceTimestamp = 0L
                        if (settings.autoCapitalize && !currentMode.isBengali) {
                            isShifted = true
                        }
                        refreshAllUi()
                        return
                    }
                }
                lastSpaceTimestamp = now
                finalizeCurrentWord(ic, appendText = " ")
            }
            KeyKind.PERIOD, KeyKind.COMMA -> {
                if (currentMode == KeyboardLayoutMode.BN_PHONETIC && currentWord.isNotEmpty()) {
                    val converted = BengaliPhoneticEngine.getCandidates(currentWord.toString()).firstOrNull()
                        ?: currentWord.toString()
                    val tail = if (settings.autoSpacePunctuation) "$text " else text
                    commitComposingWord(ic, converted + tail, appendSpace = false)
                } else {
                    val tail = if (settings.autoSpacePunctuation) "$text " else text
                    finalizeCurrentWord(ic, appendText = tail)
                }
                if (kind == KeyKind.PERIOD && settings.autoCapitalize && !currentMode.isBengali) {
                    isShifted = true
                }
                refreshAllUi()
            }
            else -> {
                if (currentMode == KeyboardLayoutMode.BN_PHONETIC && text.length == 1 && text[0].isLetter()) {
                    currentWord.append(text)
                    val preview = BengaliPhoneticEngine.getCandidates(currentWord.toString()).firstOrNull()
                        ?: currentWord.toString()
                    if (settings.showPhoneticPreview) {
                        ic.setComposingText(preview, 1)
                    } else {
                        ic.setComposingText(currentWord.toString(), 1)
                    }
                } else if (!currentMode.isSymbol && text.length == 1 && isWordChar(text[0])) {
                    currentWord.append(text)
                    ic.commitText(text, 1)
                } else {
                    finalizeCurrentWord(ic, appendText = text)
                }

                if (isShifted && !isCapsLocked) {
                    isShifted = false
                }
                recordStats(keystrokes = 1)
                refreshAllUi()
            }
        }
    }

    private fun applySuggestion(suggestion: String) {
        val ic = currentInputConnection ?: return
        if (currentMode == KeyboardLayoutMode.BN_PHONETIC && currentWord.isNotEmpty()) {
            commitComposingWord(ic, suggestion, appendSpace = true)
        } else if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
            ic.commitText("$suggestion ", 1)
            learnIfAllowed(suggestion)
            previousWord = suggestion
            currentWord.clear()
            recordStats(words = 1)
            refreshAllUi()
        } else {
            ic.commitText("$suggestion ", 1)
            learnIfAllowed(suggestion)
            previousWord = suggestion
            recordStats(words = 1)
            refreshAllUi()
        }
    }

    private fun commitComposingWord(ic: InputConnection, word: String, appendSpace: Boolean) {
        ic.finishComposingText()
        ic.commitText(if (appendSpace) "$word " else word, 1)
        learnIfAllowed(word)
        previousWord = word
        currentWord.clear()
        recordStats(words = 1)
        refreshAllUi()
    }

    private fun finalizeCurrentWord(ic: InputConnection, appendText: String) {
        if (currentWord.isNotEmpty()) {
            val word = currentWord.toString()
            ic.finishComposingText()
            learnIfAllowed(word)
            previousWord = word
            currentWord.clear()
            recordStats(words = 1)
        }
        ic.commitText(appendText, 1)
        refreshAllUi()
    }

    override fun onShiftTap() {
        feedback.trigger(KeyKind.SHIFT, settings)
        val now = System.currentTimeMillis()
        if (now - shiftTapTimestamp < 320L) {
            isCapsLocked = !isCapsLocked
            isShifted = isCapsLocked
            shiftTapTimestamp = 0L
        } else {
            if (isCapsLocked) {
                isCapsLocked = false
                isShifted = false
            } else {
                isShifted = !isShifted
            }
            shiftTapTimestamp = now
        }
        renderActiveBodyPanel()
    }

    override fun onShiftLongPress() {
        isCapsLocked = !isCapsLocked
        isShifted = isCapsLocked
        renderActiveBodyPanel()
    }

    override fun onBackspaceTap() {
        val ic = currentInputConnection ?: return
        feedback.trigger(KeyKind.BACKSPACE, settings)
        if (currentWord.isNotEmpty()) {
            currentWord.deleteCharAt(currentWord.lastIndex)
            if (currentMode == KeyboardLayoutMode.BN_PHONETIC) {
                if (currentWord.isEmpty()) {
                    ic.setComposingText("", 1)
                    ic.finishComposingText()
                } else {
                    val preview = BengaliPhoneticEngine.getCandidates(currentWord.toString()).firstOrNull()
                        ?: currentWord.toString()
                    ic.setComposingText(if (settings.showPhoneticPreview) preview else currentWord.toString(), 1)
                }
            } else {
                ic.deleteSurroundingTextInCodePoints(1, 0)
            }
        } else {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingTextInCodePoints(1, 0)
            }
        }
        if (settings.autoCapitalize && !currentMode.isBengali && currentWord.isEmpty()) {
            isShifted = shouldAutoCapitalize()
        }
        refreshAllUi()
    }

    override fun onDeleteWord() {
        val ic = currentInputConnection ?: return
        if (currentWord.isNotEmpty()) {
            if (currentMode == KeyboardLayoutMode.BN_PHONETIC) {
                ic.setComposingText("", 1)
                ic.finishComposingText()
            } else {
                ic.deleteSurroundingText(currentWord.length, 0)
            }
            currentWord.clear()
        } else {
            val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: ""
            val trimEnd = before.trimEnd()
            val lastSpace = trimEnd.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
            val deleteCount = if (lastSpace == -1) before.length else (before.length - lastSpace - 1)
            if (deleteCount > 0) ic.deleteSurroundingText(deleteCount, 0)
        }
        refreshAllUi()
    }

    override fun onEnterTap() {
        val ic = currentInputConnection ?: return
        feedback.trigger(KeyKind.ENTER, settings)
        if (currentMode == KeyboardLayoutMode.BN_PHONETIC && currentWord.isNotEmpty()) {
            val converted = BengaliPhoneticEngine.getCandidates(currentWord.toString()).firstOrNull()
                ?: currentWord.toString()
            ic.commitText(converted, 1)
            learnIfAllowed(converted)
            currentWord.clear()
        } else if (currentWord.isNotEmpty()) {
            ic.finishComposingText()
            learnIfAllowed(currentWord.toString())
            currentWord.clear()
        }
        val info = currentInputEditorInfo
        val actionId = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        if (actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(actionId)
        } else {
            ic.commitText("\n", 1)
        }
        if (settings.autoCapitalize && !currentMode.isBengali) {
            isShifted = true
        }
        refreshAllUi()
    }

    override fun onLanguageSwitch() {
        feedback.trigger(KeyKind.LANGUAGE, settings)
        currentInputConnection?.finishComposingText()
        currentWord.clear()
        val cycle = app.preferences.getEnabledLanguageCycle(settings)
        val idx = cycle.indexOf(currentMode)
        currentMode = cycle[(idx + 1) % cycle.size]
        previousAlphaMode = currentMode
        isShifted = false
        isCapsLocked = false
        refreshAllUi()
    }

    override fun onSymbolToggle() {
        feedback.trigger(KeyKind.MODE_SYMBOLS, settings)
        currentInputConnection?.finishComposingText()
        currentWord.clear()
        currentMode = when (currentMode) {
            KeyboardLayoutMode.SYMBOLS_1 -> KeyboardLayoutMode.SYMBOLS_2
            KeyboardLayoutMode.SYMBOLS_2 -> KeyboardLayoutMode.SYMBOLS_1
            else -> {
                previousAlphaMode = currentMode
                KeyboardLayoutMode.SYMBOLS_1
            }
        }
        renderActiveBodyPanel()
        renderToolbarStrip()
    }

    override fun onAlphaToggle() {
        feedback.trigger(KeyKind.MODE_ALPHA, settings)
        currentMode = previousAlphaMode
        renderActiveBodyPanel()
        renderToolbarStrip()
    }

    override fun onEmojiTap() {
        feedback.trigger(KeyKind.EMOJI, settings)
        activePanel = if (activePanel == ImePanel.EMOJI) ImePanel.KEYBOARD else ImePanel.EMOJI
        refreshAllUi()
    }

    override fun onCursorMove(deltaSteps: Int) {
        val code = if (deltaSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(deltaSteps).coerceAtMost(8)) {
            sendDownUpKeyEvents(code)
        }
    }

    override fun onGlideTrailFinished(rawLetters: String) {
        val matched = app.suggestionEngine.matchGlideWord(rawLetters, currentMode) ?: return
        val ic = currentInputConnection ?: return
        feedback.trigger(KeyKind.CHAR, settings)
        val before = ic.getTextBeforeCursor(1, 0)?.toString() ?: ""
        val prefix = if (before.isNotEmpty() && !before.endsWith(" ") && !before.endsWith("\n")) " " else ""
        ic.commitText("$prefix$matched ", 1)
        learnIfAllowed(matched)
        previousWord = matched
        recordStats(words = 1, glideWords = 1)
        refreshAllUi()
    }

    override fun onFeedbackTick() {
        feedback.triggerTick(settings)
    }

    private fun toggleVoiceTyping() {
        if (isListeningVoice) {
            stopVoiceListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            Toast.makeText(this, "ভয়েস টাইপিংয়ের জন্য দেশ কিবোর্ড অ্যাপ থেকে মাইক্রোফোন অনুমতি দিন।", Toast.LENGTH_SHORT).show()
            openStudioApp()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "এই ডিভাইসে ভয়েস রিকগনিশন পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val sr = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListeningVoice = false
                    renderToolbarStrip()
                }
                override fun onError(error: Int) {
                    isListeningVoice = false
                    renderToolbarStrip()
                }
                override fun onResults(results: Bundle?) {
                    isListeningVoice = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        currentInputConnection?.commitText("$spoken ", 1)
                        val count = spoken.trim().split(Regex("\\s+")).size.toLong()
                        recordStats(words = count, voiceWords = count)
                    }
                    renderToolbarStrip()
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (currentMode.isBengali) "bn-BD" else "en-US")
            }
            isListeningVoice = true
            renderToolbarStrip()
            sr.startListening(intent)
        } catch (_: Exception) {
            isListeningVoice = false
            renderToolbarStrip()
        }
    }

    private fun stopVoiceListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
        isListeningVoice = false
    }

    private fun openStudioApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun shouldAutoCapitalize(): Boolean {
        val ic = currentInputConnection ?: return false
        val before = ic.getTextBeforeCursor(3, 0)?.toString() ?: return true
        if (before.isEmpty()) return true
        val trimmed = before.trimEnd()
        return trimmed.isEmpty() || trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")
    }

    private fun isWordChar(ch: Char): Boolean = ch.isLetter() || ch in '\u0980'..'\u09FF'

    private fun learnIfAllowed(word: String) {
        if (!settings.personalizedLearning || settings.incognitoMode || isSensitiveField) return
        val lang = if (currentMode.isBengali) "bn" else "en"
        app.appScope.launch {
            app.repository.learnWord(word, lang)
            app.suggestionEngine.warmCache()
        }
    }

    private fun recordStats(keystrokes: Long = 0L, words: Long = 0L, glideWords: Long = 0L, voiceWords: Long = 0L) {
        if (settings.incognitoMode) return
        app.appScope.launch {
            app.repository.recordTyping(keystrokes, words, glideWords, voiceWords)
        }
    }

    private fun roundedBg(color: Int, radiusPx: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = radiusPx
        }
    }
}
