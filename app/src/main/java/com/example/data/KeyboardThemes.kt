package com.example.data

import android.content.Context
import android.os.Build
import androidx.annotation.ColorInt
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.ui.graphics.toArgb

data class ResolvedKeyboardPalette(
    val id: KeyboardThemeId,
    val isDark: Boolean,
    @ColorInt val background: Int,
    @ColorInt val backgroundEnd: Int,
    @ColorInt val toolbarBg: Int,
    @ColorInt val keyBg: Int,
    @ColorInt val keyPressedBg: Int,
    @ColorInt val functionalKeyBg: Int,
    @ColorInt val functionalKeyPressedBg: Int,
    @ColorInt val keyBorder: Int,
    @ColorInt val keyShadow: Int,
    @ColorInt val keyText: Int,
    @ColorInt val keyHintText: Int,
    @ColorInt val accent: Int,
    @ColorInt val onAccent: Int,
    @ColorInt val popupBg: Int,
    @ColorInt val popupText: Int,
    @ColorInt val trailColor: Int
)

object KeyboardThemes {

    fun resolve(
        context: Context,
        settings: KeyboardSettings,
        overrideThemeId: KeyboardThemeId? = null
    ): ResolvedKeyboardPalette {
        val targetId = overrideThemeId ?: settings.themeId
        val base = when (targetId) {
            KeyboardThemeId.OBSIDIAN_PRO -> ResolvedKeyboardPalette(
                id = targetId,
                isDark = true,
                background = 0xFF0C1018.toInt(),
                backgroundEnd = 0xFF090C12.toInt(),
                toolbarBg = 0xFF111724.toInt(),
                keyBg = 0xFF1B2333.toInt(),
                keyPressedBg = 0xFF2B3850.toInt(),
                functionalKeyBg = 0xFF141B29.toInt(),
                functionalKeyPressedBg = 0xFF243045.toInt(),
                keyBorder = 0x33FFFFFF,
                keyShadow = 0x66000000,
                keyText = 0xFFF1F5F9.toInt(),
                keyHintText = 0xFF7D8EA8.toInt(),
                accent = 0xFF2DD4BF.toInt(),
                onAccent = 0xFF042F2E.toInt(),
                popupBg = 0xFF263349.toInt(),
                popupText = 0xFFFFFFFF.toInt(),
                trailColor = 0xCC2DD4BF.toInt()
            )
            KeyboardThemeId.MATERIAL_YOU -> resolveMaterialYou(context)
            KeyboardThemeId.AMOLED_NIGHT -> ResolvedKeyboardPalette(
                id = targetId,
                isDark = true,
                background = 0xFF000000.toInt(),
                backgroundEnd = 0xFF000000.toInt(),
                toolbarBg = 0xFF060606.toInt(),
                keyBg = 0xFF111111.toInt(),
                keyPressedBg = 0xFF222222.toInt(),
                functionalKeyBg = 0xFF0B0B0B.toInt(),
                functionalKeyPressedBg = 0xFF1C1C1C.toInt(),
                keyBorder = 0x3822D3EE,
                keyShadow = 0x00000000,
                keyText = 0xFFF8FAFC.toInt(),
                keyHintText = 0xFF64748B.toInt(),
                accent = 0xFF22D3EE.toInt(),
                onAccent = 0xFF042126.toInt(),
                popupBg = 0xFF1A1A1A.toInt(),
                popupText = 0xFFFFFFFF.toInt(),
                trailColor = 0xCC22D3EE.toInt()
            )
            KeyboardThemeId.ALABASTER -> ResolvedKeyboardPalette(
                id = targetId,
                isDark = false,
                background = 0xFFE9EEF5.toInt(),
                backgroundEnd = 0xFFDDE5F0.toInt(),
                toolbarBg = 0xFFF4F7FB.toInt(),
                keyBg = 0xFFFFFFFF.toInt(),
                keyPressedBg = 0xFFDCE7F7.toInt(),
                functionalKeyBg = 0xFFD4DDEC.toInt(),
                functionalKeyPressedBg = 0xFFC2CFE2.toInt(),
                keyBorder = 0x220F172A,
                keyShadow = 0x220F172A,
                keyText = 0xFF0F172A.toInt(),
                keyHintText = 0xFF64748B.toInt(),
                accent = 0xFF4F46E5.toInt(),
                onAccent = 0xFFFFFFFF.toInt(),
                popupBg = 0xFFFFFFFF.toInt(),
                popupText = 0xFF0F172A.toInt(),
                trailColor = 0xCC4F46E5.toInt()
            )
            KeyboardThemeId.CYBER_NEON -> ResolvedKeyboardPalette(
                id = targetId,
                isDark = true,
                background = 0xFF0D0620.toInt(),
                backgroundEnd = 0xFF070414.toInt(),
                toolbarBg = 0xFF150A30.toInt(),
                keyBg = 0xFF1F1242.toInt(),
                keyPressedBg = 0xFF361F6E.toInt(),
                functionalKeyBg = 0xFF160B33.toInt(),
                functionalKeyPressedBg = 0xFF2B175B.toInt(),
                keyBorder = 0x55C084FC,
                keyShadow = 0x66050010,
                keyText = 0xFFF5F3FF.toInt(),
                keyHintText = 0xFFA78BFA.toInt(),
                accent = 0xFFF43F5E.toInt(),
                onAccent = 0xFFFFFFFF.toInt(),
                popupBg = 0xFF341A6D.toInt(),
                popupText = 0xFFFFFFFF.toInt(),
                trailColor = 0xCCF43F5E.toInt()
            )
            KeyboardThemeId.WARM_ESPRESSO -> ResolvedKeyboardPalette(
                id = targetId,
                isDark = true,
                background = 0xFF17120E.toInt(),
                backgroundEnd = 0xFF0F0B08.toInt(),
                toolbarBg = 0xFF211A14.toInt(),
                keyBg = 0xFF2D241C.toInt(),
                keyPressedBg = 0xFF423528.toInt(),
                functionalKeyBg = 0xFF221B15.toInt(),
                functionalKeyPressedBg = 0xFF352A20.toInt(),
                keyBorder = 0x2DFBBF24,
                keyShadow = 0x55000000,
                keyText = 0xFFFEF3C7.toInt(),
                keyHintText = 0xFFB8A389.toInt(),
                accent = 0xFFF59E0B.toInt(),
                onAccent = 0xFF1C1304.toInt(),
                popupBg = 0xFF3E3125.toInt(),
                popupText = 0xFFFEF3C7.toInt(),
                trailColor = 0xCCF59E0B.toInt()
            )
            KeyboardThemeId.SAKURA_GLASS -> ResolvedKeyboardPalette(
                id = targetId,
                isDark = true,
                background = 0xFF231320.toInt(),
                backgroundEnd = 0xFF160B14.toInt(),
                toolbarBg = 0xFF2E1A2A.toInt(),
                keyBg = 0xFF3B2236.toInt(),
                keyPressedBg = 0xFF56324E.toInt(),
                functionalKeyBg = 0xFF2C1828.toInt(),
                functionalKeyPressedBg = 0xFF462740.toInt(),
                keyBorder = 0x3DFDA4AF,
                keyShadow = 0x55000000,
                keyText = 0xFFFFF1F2.toInt(),
                keyHintText = 0xFFE6A2B0.toInt(),
                accent = 0xFFFB7185.toInt(),
                onAccent = 0xFF2E050E.toInt(),
                popupBg = 0xFF512F4A.toInt(),
                popupText = 0xFFFFF1F2.toInt(),
                trailColor = 0xCCFB7185.toInt()
            )
            KeyboardThemeId.NORDIC_FOREST -> ResolvedKeyboardPalette(
                id = targetId,
                isDark = true,
                background = 0xFF0C1814.toInt(),
                backgroundEnd = 0xFF07100D.toInt(),
                toolbarBg = 0xFF12231D.toInt(),
                keyBg = 0xFF193028.toInt(),
                keyPressedBg = 0xFF26473B.toInt(),
                functionalKeyBg = 0xFF13251F.toInt(),
                functionalKeyPressedBg = 0xFF1F3B31.toInt(),
                keyBorder = 0x306EE7B7,
                keyShadow = 0x55000000,
                keyText = 0xFFECFDF5.toInt(),
                keyHintText = 0xFF7CB4A0.toInt(),
                accent = 0xFF34D399.toInt(),
                onAccent = 0xFF032318.toInt(),
                popupBg = 0xFF234237.toInt(),
                popupText = 0xFFECFDF5.toInt(),
                trailColor = 0xCC34D399.toInt()
            )
        }

        return if (settings.customAccentOverride && overrideThemeId == null) {
            val accent = settings.accentPreset.colorArgb.toInt()
            val onAccent = if (isColorLight(accent)) 0xFF0B0E14.toInt() else 0xFFFFFFFF.toInt()
            val trail = (accent and 0x00FFFFFF) or 0xCC000000.toInt()
            base.copy(accent = accent, onAccent = onAccent, trailColor = trail)
        } else {
            base
        }
    }

    private fun resolveMaterialYou(context: Context): ResolvedKeyboardPalette {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = dynamicDarkColorScheme(context)
            ResolvedKeyboardPalette(
                id = KeyboardThemeId.MATERIAL_YOU,
                isDark = true,
                background = scheme.surfaceContainerLowest.toArgb(),
                backgroundEnd = scheme.surface.toArgb(),
                toolbarBg = scheme.surfaceContainerLow.toArgb(),
                keyBg = scheme.surfaceContainerHigh.toArgb(),
                keyPressedBg = scheme.surfaceContainerHighest.toArgb(),
                functionalKeyBg = scheme.surfaceContainer.toArgb(),
                functionalKeyPressedBg = scheme.secondaryContainer.toArgb(),
                keyBorder = 0x28FFFFFF,
                keyShadow = 0x55000000,
                keyText = scheme.onSurface.toArgb(),
                keyHintText = scheme.onSurfaceVariant.toArgb(),
                accent = scheme.primary.toArgb(),
                onAccent = scheme.onPrimary.toArgb(),
                popupBg = scheme.surfaceContainerHighest.toArgb(),
                popupText = scheme.onSurface.toArgb(),
                trailColor = (scheme.primary.toArgb() and 0x00FFFFFF) or 0xCC000000.toInt()
            )
        } else {
            ResolvedKeyboardPalette(
                id = KeyboardThemeId.MATERIAL_YOU,
                isDark = true,
                background = 0xFF10131C.toInt(),
                backgroundEnd = 0xFF0B0D14.toInt(),
                toolbarBg = 0xFF161A25.toInt(),
                keyBg = 0xFF212636.toInt(),
                keyPressedBg = 0xFF31394F.toInt(),
                functionalKeyBg = 0xFF181D29.toInt(),
                functionalKeyPressedBg = 0xFF283044.toInt(),
                keyBorder = 0x2E93C5FD,
                keyShadow = 0x55000000,
                keyText = 0xFFEFF6FF.toInt(),
                keyHintText = 0xFF93A8C7.toInt(),
                accent = 0xFF60A5FA.toInt(),
                onAccent = 0xFF082442.toInt(),
                popupBg = 0xFF2B3347.toInt(),
                popupText = 0xFFFFFFFF.toInt(),
                trailColor = 0xCC60A5FA.toInt()
            )
        }
    }

    private fun isColorLight(@ColorInt color: Int): Boolean {
        val r = ((color shr 16) and 0xFF) / 255.0
        val g = ((color shr 8) and 0xFF) / 255.0
        val b = (color and 0xFF) / 255.0
        val luminance = 0.299 * r + 0.587 * g + 0.114 * b
        return luminance > 0.55
    }
}
