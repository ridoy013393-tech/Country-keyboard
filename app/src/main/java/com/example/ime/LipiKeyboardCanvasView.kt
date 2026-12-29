package com.example.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.KeyKind
import com.example.data.KeySpec
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemes
import com.example.data.OneHandedMode
import com.example.data.ResolvedKeyboardPalette
import com.example.data.RgbMode
import com.example.engine.KeyboardLayouts
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

class LipiKeyboardCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onKeyOutput(text: String, kind: KeyKind)
        fun onShiftTap()
        fun onShiftLongPress()
        fun onBackspaceTap()
        fun onDeleteWord()
        fun onEnterTap()
        fun onLanguageSwitch()
        fun onSymbolToggle()
        fun onAlphaToggle()
        fun onEmojiTap()
        fun onCursorMove(deltaSteps: Int)
        fun onGlideTrailFinished(rawLetters: String)
        fun onFeedbackTick()
    }

    var listener: Listener? = null

    private var settings: KeyboardSettings = KeyboardSettings()
    private var palette: ResolvedKeyboardPalette = KeyboardThemes.resolve(context, settings)
    private var layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.EN_QWERTY
    private var isShifted: Boolean = false
    private var isCapsLocked: Boolean = false
    private var showSideDockOverride: OneHandedMode? = null

    private data class KeyRect(
        val spec: KeySpec,
        val bounds: RectF,
        val rowIndex: Int,
        val colIndex: Int
    )

    private var rows: List<List<KeySpec>> = emptyList()
    private var keyRects: List<KeyRect> = emptyList()

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity

    private val uiTypeface: Typeface = ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
    private val boldTypeface: Typeface = Typeface.create(uiTypeface, Typeface.BOLD)

    // Paints
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val popupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowTrailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val rgbBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rgbGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val capsDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tempRect = RectF()
    private var lastShaderBg = 0
    private var lastShaderBgEnd = 0
    private var lastShaderHeight = -1
    private val hsvBuffer = FloatArray(3) { if (it == 0) 0f else 0.92f }

    private data class RgbRipple(
        val cx: Float,
        val cy: Float,
        val startMs: Long,
        val hue: Float
    )

    private val activeRipples = ArrayList<RgbRipple>()
    private var rippleHueCursor = 0f

    // Touch & gesture state
    private val handler = Handler(Looper.getMainLooper())
    private var pressedKey: KeyRect? = null
    private var downX = 0f
    private var downY = 0f
    private var lastCursorX = 0f
    private var lastBackspaceX = 0f
    private var isCursorScrubbing = false
    private var isBackspaceSwiping = false
    private var isGliding = false
    private val glidePath = Path()
    private val glideLetters = StringBuilder()
    private var lastGlideKey: KeyRect? = null

    // Long press alternate picker state
    private var altPopupKey: KeyRect? = null
    private var altOptions: List<String> = emptyList()
    private var selectedAltIndex: Int = 0
    private val altPopupBounds = RectF()

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (pressedKey?.spec?.kind == KeyKind.BACKSPACE && !isBackspaceSwiping) {
                listener?.onBackspaceTap()
                handler.postDelayed(this, 55L)
            }
        }
    }

    private val longPressRunnable = Runnable {
        val key = pressedKey ?: return@Runnable
        when {
            key.spec.kind == KeyKind.SHIFT -> {
                listener?.onShiftLongPress()
                listener?.onFeedbackTick()
            }
            key.spec.kind == KeyKind.BACKSPACE -> {
                // Start repeat deletion
                handler.post(backspaceRepeatRunnable)
            }
            key.spec.alternates.isNotEmpty() && !isGliding -> {
                altPopupKey = key
                altOptions = key.spec.alternates
                selectedAltIndex = 0
                listener?.onFeedbackTick()
                invalidate()
            }
        }
    }

    init {
        isClickable = true
        isFocusable = true
        rebuildRows()
    }

    fun configure(
        newSettings: KeyboardSettings,
        newMode: KeyboardLayoutMode,
        shifted: Boolean,
        capsLocked: Boolean,
        paletteOverride: ResolvedKeyboardPalette? = null,
        oneHandedOverride: OneHandedMode? = null
    ) {
        val oldHeight = desiredHeightPx()
        settings = newSettings
        layoutMode = newMode
        isShifted = shifted
        isCapsLocked = capsLocked
        showSideDockOverride = oneHandedOverride
        palette = paletteOverride ?: KeyboardThemes.resolve(context, newSettings)
        rebuildRows()
        computeKeyRects(width, height)
        if (desiredHeightPx() != oldHeight) {
            requestLayout()
        }
        invalidate()
    }

    private fun rebuildRows() {
        rows = KeyboardLayouts.buildRows(
            mode = layoutMode,
            showNumberRow = settings.showNumberRow,
            useBengaliNumerals = settings.useBengaliNumerals,
            showLanguageKey = settings.showLanguageKey,
            isShifted = isShifted || isCapsLocked
        )
    }

    private fun desiredHeightPx(): Int {
        val baseRowDp = when {
            rows.size >= 6 -> 44f // BN_SERIAL with top kar bar + 4 consonant rows + bottom row
            rows.size >= 5 -> 49f // includes number row
            else -> 54f
        }
        val totalRowsDp = rows.size * baseRowDp + 14f
        val scaledDp = totalRowsDp * settings.keyboardHeightScale.coerceIn(0.75f, 1.30f)
        return (scaledDp * density).toInt()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = desiredHeightPx()
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        ensureBackgroundShader(h)
        computeKeyRects(w, h)
    }

    private fun ensureBackgroundShader(h: Int) {
        if (h != lastShaderHeight || palette.background != lastShaderBg || palette.backgroundEnd != lastShaderBgEnd) {
            lastShaderHeight = h
            lastShaderBg = palette.background
            lastShaderBgEnd = palette.backgroundEnd
            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                palette.background,
                palette.backgroundEnd,
                Shader.TileMode.CLAMP
            )
        }
    }

    private fun computeKeyRects(w: Int, h: Int) {
        if (w <= 0 || h <= 0 || rows.isEmpty()) {
            keyRects = emptyList()
            return
        }
        val sideMode = showSideDockOverride ?: settings.oneHandedMode
        val usableWidth: Float
        val startOffset: Float
        val sideMargin = 5f * density

        when (sideMode) {
            OneHandedMode.LEFT -> {
                usableWidth = w * 0.80f
                startOffset = sideMargin
            }
            OneHandedMode.RIGHT -> {
                usableWidth = w * 0.80f
                startOffset = w - usableWidth - sideMargin
            }
            OneHandedMode.OFF -> {
                usableWidth = w - sideMargin * 2f
                startOffset = sideMargin
            }
        }

        val topPad = 6f * density
        val bottomPad = 6f * density
        val rowGap = 6f * density
        val keyGap = 4.5f * density
        val availH = h - topPad - bottomPad - rowGap * (rows.size - 1)
        val rowH = (availH / rows.size).coerceAtLeast(24f * density)

        val result = mutableListOf<KeyRect>()
        rows.forEachIndexed { rowIdx, row ->
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val isNineLetterHomeRow = row.size == 9 && !row.any { it.isFunctional }
            val extraIndent = if (isNineLetterHomeRow) usableWidth * 0.045f else 0f
            val rowWidth = usableWidth - extraIndent * 2f
            val totalGaps = keyGap * (row.size - 1)
            val unitW = (rowWidth - totalGaps) / totalWeight

            var cursorX = startOffset + extraIndent
            val top = topPad + rowIdx * (rowH + rowGap)
            row.forEachIndexed { colIdx, spec ->
                val kw = unitW * spec.weight
                val rect = RectF(cursorX, top, cursorX + kw, top + rowH)
                result.add(KeyRect(spec, rect, rowIdx, colIdx))
                cursorX += kw + keyGap
            }
        }
        keyRects = result
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Recompute shader only when palette or height changes
        ensureBackgroundShader(height)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val corner = settings.keyCornerRadiusDp * density
        borderPaint.strokeWidth = 1f * density
        borderPaint.color = palette.keyBorder
        shadowPaint.color = palette.keyShadow

        val nowMs = SystemClock.uptimeMillis()
        val rgbOn = settings.rgbEnabled
        val rgbMode = settings.rgbMode
        val rgbSpeed = settings.rgbSpeed.coerceIn(0.4f, 2.2f)
        val wavePhase = (nowMs * 0.06f * rgbSpeed) % 360f
        val breathAlpha = (0.35f + 0.55f * ((sin(nowMs * 0.0028f * rgbSpeed) + 1f) * 0.5f))

        // Clean expired ripples (650ms lifetime)
        activeRipples.removeAll { (nowMs - it.startMs) > 650L }

        val fontScale = settings.keyFontScale.coerceIn(0.8f, 1.3f)

        for (kr in keyRects) {
            val isPressed = kr == pressedKey
            val spec = kr.spec
            val r = kr.bounds

            if (settings.showKeyShadows && !isPressed) {
                tempRect.set(r.left, r.top + 1.8f * density, r.right, r.bottom + 2.2f * density)
                canvas.drawRoundRect(tempRect, corner, corner, shadowPaint)
            }

            keyPaint.color = when {
                spec.isAccent -> if (isPressed) darkenColor(palette.accent) else palette.accent
                spec.kind == KeyKind.SHIFT && (isShifted || isCapsLocked) -> palette.accent
                spec.isFunctional -> if (isPressed) palette.functionalKeyPressedBg else palette.functionalKeyBg
                else -> if (isPressed) palette.keyPressedBg else palette.keyBg
            }

            canvas.drawRoundRect(r, corner, corner, keyPaint)

            // RGB Inner Keypress Glow & Ripple Burst
            if (rgbOn && !spec.isAccent) {
                var rippleIntensity = 0f
                var rippleColor = palette.accent

                if (rgbMode == RgbMode.RIPPLE || rgbMode == RgbMode.DUAL) {
                    val keyCx = r.centerX()
                    val keyCy = r.centerY()
                    for (rip in activeRipples) {
                        val age = (nowMs - rip.startMs).toFloat() / 650f
                        val radius = age * width * 0.55f
                        val dist = hypot(keyCx - rip.cx, keyCy - rip.cy)
                        val band = abs(dist - radius)
                        val ringWidth = 58f * density
                        if (band < ringWidth) {
                            val strength = (1f - band / ringWidth) * (1f - age)
                            if (strength > rippleIntensity) {
                                rippleIntensity = strength
                                hsvBuffer[0] = (rip.hue + dist * 0.25f) % 360f
                                hsvBuffer[1] = 0.88f
                                hsvBuffer[2] = 1f
                                rippleColor = Color.HSVToColor(hsvBuffer)
                            }
                        }
                    }
                }

                if (isPressed && (rgbMode == RgbMode.RIPPLE || rgbMode == RgbMode.DUAL)) {
                    hsvBuffer[0] = (wavePhase + kr.colIndex * 28f) % 360f
                    hsvBuffer[1] = 0.9f
                    hsvBuffer[2] = 1f
                    rippleColor = Color.HSVToColor(hsvBuffer)
                    rippleIntensity = 0.95f
                }

                if (rippleIntensity > 0.04f) {
                    val fillAlpha = (rippleIntensity * 115f).toInt().coerceIn(0, 140)
                    rgbGlowPaint.color = (rippleColor and 0x00FFFFFF) or (fillAlpha shl 24)
                    canvas.drawRoundRect(r, corner, corner, rgbGlowPaint)

                    val strokeAlpha = (rippleIntensity * 255f).toInt().coerceIn(0, 255)
                    rgbBorderPaint.color = (rippleColor and 0x00FFFFFF) or (strokeAlpha shl 24)
                    rgbBorderPaint.strokeWidth = (1.6f + rippleIntensity * 1.4f) * density
                    canvas.drawRoundRect(r, corner, corner, rgbBorderPaint)
                } else if (rgbMode == RgbMode.WAVE || rgbMode == RgbMode.DUAL) {
                    val hue = (wavePhase + kr.colIndex * 24f + kr.rowIndex * 18f) % 360f
                    hsvBuffer[0] = hue
                    hsvBuffer[1] = 0.85f
                    hsvBuffer[2] = 1f
                    val col = Color.HSVToColor(hsvBuffer)
                    rgbBorderPaint.color = (col and 0x00FFFFFF) or (0x9E shl 24)
                    rgbBorderPaint.strokeWidth = 1.25f * density
                    canvas.drawRoundRect(r, corner, corner, rgbBorderPaint)
                } else if (rgbMode == RgbMode.BREATH) {
                    hsvBuffer[0] = (wavePhase * 0.5f) % 360f
                    hsvBuffer[1] = 0.82f
                    hsvBuffer[2] = 1f
                    val col = Color.HSVToColor(hsvBuffer)
                    val a = (breathAlpha * 175f).toInt().coerceIn(0, 200)
                    rgbBorderPaint.color = (col and 0x00FFFFFF) or (a shl 24)
                    rgbBorderPaint.strokeWidth = 1.2f * density
                    canvas.drawRoundRect(r, corner, corner, rgbBorderPaint)
                }
            } else if (settings.showKeyBorders && !spec.isAccent) {
                canvas.drawRoundRect(r, corner, corner, borderPaint)
            }

            val displayLabel = resolveDisplayLabel(spec)
            val textSizeSp = when {
                spec.kind == KeyKind.SPACE -> 11.5f
                spec.kind == KeyKind.MODE_SYMBOLS || spec.kind == KeyKind.MODE_ALPHA -> 12.5f
                spec.kind == KeyKind.ENTER || spec.kind == KeyKind.BACKSPACE -> 19f
                spec.kind == KeyKind.SHIFT -> 19f
                spec.kind == KeyKind.LANGUAGE || spec.kind == KeyKind.EMOJI -> 17f
                displayLabel.length > 1 -> 15.5f
                else -> 20f
            } * fontScale

            textPaint.typeface = if (spec.isFunctional || spec.isAccent) boldTypeface else uiTypeface
            textPaint.textSize = textSizeSp * scaledDensity
            textPaint.color = when {
                spec.isAccent -> palette.onAccent
                spec.kind == KeyKind.SHIFT && (isShifted || isCapsLocked) -> palette.onAccent
                spec.kind == KeyKind.SPACE -> palette.keyHintText
                else -> palette.keyText
            }

            val fm = textPaint.fontMetrics
            val textY = r.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(displayLabel, r.centerX(), textY, textPaint)

            // Secondary hint in top-right corner
            if (settings.showSecondaryHints && !spec.hint.isNullOrEmpty() && !spec.isFunctional) {
                hintPaint.typeface = uiTypeface
                hintPaint.textSize = 9.5f * fontScale * scaledDensity
                hintPaint.color = palette.keyHintText
                canvas.drawText(spec.hint, r.right - 5.5f * density, r.top + 11.5f * density, hintPaint)
            }

            // Caps-lock indicator dot on Shift key
            if (spec.kind == KeyKind.SHIFT && isCapsLocked) {
                capsDotPaint.color = palette.onAccent
                canvas.drawCircle(r.centerX(), r.bottom - 7f * density, 2.3f * density, capsDotPaint)
            }
        }

        // Draw glide trail if active
        if (isGliding) {
            glowTrailPaint.color = (palette.trailColor and 0x00FFFFFF) or 0x44000000
            glowTrailPaint.strokeWidth = 11f * density
            canvas.drawPath(glidePath, glowTrailPaint)

            trailPaint.color = palette.trailColor
            trailPaint.strokeWidth = 4.2f * density
            canvas.drawPath(glidePath, trailPaint)
        }

        // Draw long-press alternate popup strip
        val altKey = altPopupKey
        val pk = pressedKey
        if (altKey != null && altOptions.isNotEmpty()) {
            drawAlternatesPopup(canvas, altKey, corner)
        } else if (pk != null && settings.keyPopupEnabled && !isGliding && !isCursorScrubbing && !isBackspaceSwiping) {
            if (!pk.spec.isFunctional && pk.spec.kind == KeyKind.CHAR) {
                drawKeyPreviewPopup(canvas, pk, corner)
            }
        }

        // Keep animating smoothly while continuous RGB mode or active click ripples exist
        val needsContinuousAnim = rgbOn && (rgbMode == RgbMode.WAVE || rgbMode == RgbMode.BREATH || rgbMode == RgbMode.DUAL)
        if (isAttachedToWindow && (needsContinuousAnim || activeRipples.isNotEmpty())) {
            postInvalidateOnAnimation()
        }
    }

    private fun drawKeyPreviewPopup(canvas: Canvas, kr: KeyRect, corner: Float) {
        val r = kr.bounds
        val popupW = r.width().coerceAtLeast(42f * density) * 1.18f
        val popupH = r.height() * 1.05f
        val left = (r.centerX() - popupW / 2f).coerceIn(4f * density, width - popupW - 4f * density)
        val top = (r.top - popupH - 6f * density).coerceAtLeast(2f * density)
        val rect = RectF(left, top, left + popupW, top + popupH)

        popupPaint.color = palette.keyShadow
        tempRect.set(rect.left, rect.top + 3f * density, rect.right, rect.bottom + 3f * density)
        canvas.drawRoundRect(tempRect, corner + 2f, corner + 2f, popupPaint)
        popupPaint.color = palette.popupBg
        canvas.drawRoundRect(rect, corner + 2f, corner + 2f, popupPaint)
        canvas.drawRoundRect(rect, corner + 2f, corner + 2f, borderPaint)

        popupTextPaint.typeface = boldTypeface
        popupTextPaint.textSize = 27f * settings.keyFontScale * scaledDensity
        popupTextPaint.color = palette.popupText
        val fm = popupTextPaint.fontMetrics
        canvas.drawText(resolveDisplayLabel(kr.spec), rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) / 2f, popupTextPaint)
    }

    private fun drawAlternatesPopup(canvas: Canvas, kr: KeyRect, corner: Float) {
        val itemW = 38f * density
        val itemH = 44f * density
        val totalW = itemW * altOptions.size + 10f * density
        val left = (kr.bounds.centerX() - totalW / 2f).coerceIn(4f * density, width - totalW - 4f * density)
        val top = (kr.bounds.top - itemH - 8f * density).coerceAtLeast(2f * density)
        altPopupBounds.set(left, top, left + totalW, top + itemH)

        popupPaint.color = palette.keyShadow
        tempRect.set(altPopupBounds.left, altPopupBounds.top + 3f * density, altPopupBounds.right, altPopupBounds.bottom + 3f * density)
        canvas.drawRoundRect(tempRect, corner + 4f, corner + 4f, popupPaint)
        popupPaint.color = palette.popupBg
        canvas.drawRoundRect(altPopupBounds, corner + 4f, corner + 4f, popupPaint)
        canvas.drawRoundRect(altPopupBounds, corner + 4f, corner + 4f, borderPaint)

        altOptions.forEachIndexed { idx, opt ->
            val cellLeft = left + 5f * density + idx * itemW
            val cellRect = RectF(cellLeft, top + 4f * density, cellLeft + itemW, top + itemH - 4f * density)
            if (idx == selectedAltIndex) {
                popupPaint.color = palette.accent
                canvas.drawRoundRect(cellRect, corner, corner, popupPaint)
                popupTextPaint.color = palette.onAccent
            } else {
                popupTextPaint.color = palette.popupText
            }
            popupTextPaint.typeface = uiTypeface
            popupTextPaint.textSize = 18f * scaledDensity
            val fm = popupTextPaint.fontMetrics
            canvas.drawText(opt, cellRect.centerX(), cellRect.centerY() - (fm.ascent + fm.descent) / 2f, popupTextPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val hit = findKeyAt(x, y)
                pressedKey = hit
                downX = x
                downY = y
                lastCursorX = x
                lastBackspaceX = x
                isCursorScrubbing = false
                isBackspaceSwiping = false
                isGliding = false
                glidePath.reset()
                glideLetters.clear()
                lastGlideKey = hit
                altPopupKey = null
                altOptions = emptyList()

                if (hit != null) {
                    if (settings.rgbEnabled && (settings.rgbMode == RgbMode.RIPPLE || settings.rgbMode == RgbMode.DUAL)) {
                        rippleHueCursor = (rippleHueCursor + 47f) % 360f
                        activeRipples.add(RgbRipple(hit.bounds.centerX(), hit.bounds.centerY(), SystemClock.uptimeMillis(), rippleHueCursor))
                        if (activeRipples.size > 6) activeRipples.removeAt(0)
                    }
                    listener?.onFeedbackTick()
                    handler.removeCallbacks(longPressRunnable)
                    handler.removeCallbacks(backspaceRepeatRunnable)
                    handler.postDelayed(longPressRunnable, settings.longPressDelayMs.toLong())
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val pk = pressedKey ?: return true

                // If long-press alternate picker is open, highlight hovered option
                if (altPopupKey != null && altOptions.isNotEmpty()) {
                    val relX = (x - (altPopupBounds.left + 5f * density)).coerceAtLeast(0f)
                    val itemW = 38f * density
                    val idx = (relX / itemW).toInt().coerceIn(0, altOptions.lastIndex)
                    if (idx != selectedAltIndex) {
                        selectedAltIndex = idx
                        listener?.onFeedbackTick()
                        invalidate()
                    }
                    return true
                }

                // Spacebar cursor trackpad scrubbing
                if (pk.spec.kind == KeyKind.SPACE && settings.enableSpacebarCursor) {
                    val dxTotal = abs(x - downX)
                    if (dxTotal > 14f * density || isCursorScrubbing) {
                        isCursorScrubbing = true
                        handler.removeCallbacks(longPressRunnable)
                        val stepPx = 14f * density
                        val delta = x - lastCursorX
                        if (abs(delta) >= stepPx) {
                            val steps = (delta / stepPx).toInt()
                            listener?.onCursorMove(steps)
                            listener?.onFeedbackTick()
                            lastCursorX += steps * stepPx
                        }
                        return true
                    }
                }

                // Swipe-left on Backspace deletes whole words
                if (pk.spec.kind == KeyKind.BACKSPACE && settings.enableBackspaceSwipe) {
                    if (downX - x > 28f * density || isBackspaceSwiping) {
                        isBackspaceSwiping = true
                        handler.removeCallbacks(longPressRunnable)
                        handler.removeCallbacks(backspaceRepeatRunnable)
                        val stepPx = 38f * density
                        if (lastBackspaceX - x >= stepPx) {
                            listener?.onDeleteWord()
                            listener?.onFeedbackTick()
                            lastBackspaceX = x
                        }
                        return true
                    }
                }

                // Glide typing trail across alpha keys
                if (settings.enableGlideTyping && !pk.spec.isFunctional && !layoutMode.isSymbol &&
                    (layoutMode == KeyboardLayoutMode.EN_QWERTY || layoutMode == KeyboardLayoutMode.BN_PHONETIC)
                ) {
                    val dist = abs(x - downX) + abs(y - downY)
                    if (dist > 28f * density || isGliding) {
                        if (!isGliding) {
                            isGliding = true
                            handler.removeCallbacks(longPressRunnable)
                            glidePath.moveTo(downX, downY)
                            appendGlideChar(pk)
                        }
                        glidePath.lineTo(x, y)
                        val over = findKeyAt(x, y)
                        if (over != null && over != lastGlideKey && !over.spec.isFunctional) {
                            appendGlideChar(over)
                            lastGlideKey = over
                        }
                        invalidate()
                        return true
                    }
                }

                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                handler.removeCallbacks(backspaceRepeatRunnable)

                val pk = pressedKey
                if (event.actionMasked == MotionEvent.ACTION_UP && pk != null) {
                    when {
                        altPopupKey != null && altOptions.isNotEmpty() -> {
                            val chosen = altOptions.getOrNull(selectedAltIndex)
                            if (chosen != null) listener?.onKeyOutput(chosen, KeyKind.CHAR)
                        }
                        isGliding && glideLetters.length >= 2 -> {
                            listener?.onGlideTrailFinished(glideLetters.toString())
                        }
                        isCursorScrubbing || isBackspaceSwiping -> {
                            // Already handled during move
                        }
                        else -> {
                            dispatchKeyTap(pk.spec)
                        }
                    }
                }

                pressedKey = null
                altPopupKey = null
                altOptions = emptyList()
                isGliding = false
                isCursorScrubbing = false
                isBackspaceSwiping = false
                glidePath.reset()
                glideLetters.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun appendGlideChar(kr: KeyRect) {
        val ch = kr.spec.output.lowercase()
        if (ch.length == 1 && ch[0].isLetter()) {
            glideLetters.append(ch)
        }
    }

    private fun dispatchKeyTap(spec: KeySpec) {
        when (spec.kind) {
            KeyKind.SHIFT -> listener?.onShiftTap()
            KeyKind.BACKSPACE -> listener?.onBackspaceTap()
            KeyKind.ENTER -> listener?.onEnterTap()
            KeyKind.LANGUAGE -> listener?.onLanguageSwitch()
            KeyKind.MODE_SYMBOLS -> listener?.onSymbolToggle()
            KeyKind.MODE_ALPHA -> listener?.onAlphaToggle()
            KeyKind.EMOJI -> listener?.onEmojiTap()
            KeyKind.DELETE_WORD -> listener?.onDeleteWord()
            KeyKind.SPACE -> listener?.onKeyOutput(" ", KeyKind.SPACE)
            KeyKind.COMMA -> listener?.onKeyOutput(spec.output, KeyKind.COMMA)
            KeyKind.PERIOD -> listener?.onKeyOutput(spec.output, KeyKind.PERIOD)
            KeyKind.CHAR -> {
                val out = resolveOutput(spec)
                listener?.onKeyOutput(out, KeyKind.CHAR)
            }
        }
    }

    private fun resolveDisplayLabel(spec: KeySpec): String {
        val shiftActive = isShifted || isCapsLocked
        return when {
            shiftActive && !spec.shiftedLabel.isNullOrEmpty() -> spec.shiftedLabel
            shiftActive && spec.kind == KeyKind.CHAR && spec.label.length == 1 -> spec.label.uppercase()
            spec.kind == KeyKind.SHIFT && isCapsLocked -> "⇪"
            else -> spec.label
        }
    }

    private fun resolveOutput(spec: KeySpec): String {
        val shiftActive = isShifted || isCapsLocked
        return when {
            shiftActive && !spec.shiftedOutput.isNullOrEmpty() -> spec.shiftedOutput
            shiftActive && spec.output.length == 1 -> spec.output.uppercase()
            else -> spec.output
        }
    }

    private fun findKeyAt(x: Float, y: Float): KeyRect? {
        keyRects.firstOrNull { it.bounds.contains(x, y) }?.let { return it }
        // Nearest key forgiving hit-test
        return keyRects.minByOrNull { kr ->
            val dx = x - kr.bounds.centerX()
            val dy = y - kr.bounds.centerY()
            dx * dx + dy * dy
        }
    }

    private fun darkenColor(color: Int): Int {
        val a = (color ushr 24) and 0xFF
        val r = (((color ushr 16) and 0xFF) * 0.82f).toInt()
        val g = (((color ushr 8) and 0xFF) * 0.82f).toInt()
        val b = ((color and 0xFF) * 0.82f).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
