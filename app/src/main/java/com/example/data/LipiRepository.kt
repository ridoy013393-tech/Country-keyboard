package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LipiRepository(private val db: LipiDatabase) {

    val clipboardItems: Flow<List<ClipboardItem>> = db.clipboardDao().observeAll()
    val shortcuts: Flow<List<TextShortcut>> = db.shortcutDao().observeAll()
    val userWords: Flow<List<UserWord>> = db.userWordDao().observeAll()
    val typingStats: Flow<TypingStats> = db.statsDao().observe().map { it ?: TypingStats() }
    val emojiMixes: Flow<List<EmojiMixItem>> = db.emojiMixDao().observeAll()

    suspend fun ensureSeedData() {
        if (db.shortcutDao().count() == 0) {
            val seeds = listOf(
                TextShortcut(trigger = "omw", expansion = "On my way!"),
                TextShortcut(trigger = "salam", expansion = "আসসালামু আলাইকুম, কেমন আছেন?"),
                TextShortcut(trigger = "ty", expansion = "Thank you so much!"),
                TextShortcut(trigger = "brb", expansion = "Be right back in a moment."),
                TextShortcut(trigger = "dhonno", expansion = "অসংখ্য ধন্যবাদ ভাই!"),
                TextShortcut(trigger = "shuvo", expansion = "শুভ সকাল! আপনার দিনটি সুন্দর হোক।")
            )
            seeds.forEach { db.shortcutDao().upsert(it) }
        }
        if (db.statsDao().getNow() == null) {
            db.statsDao().upsert(TypingStats())
        }
    }

    suspend fun saveClip(text: String, maxItems: Int) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || cleaned.length > 4000) return
        db.clipboardDao().insert(ClipboardItem(content = cleaned))
        db.clipboardDao().trimUnpinned(maxItems.coerceAtLeast(10))
    }

    suspend fun togglePinClip(id: Long, currentPinned: Boolean) {
        db.clipboardDao().setPinned(id, !currentPinned)
    }

    suspend fun deleteClip(id: Long) {
        db.clipboardDao().deleteById(id)
    }

    suspend fun clearUnpinnedClips() {
        db.clipboardDao().clearUnpinned()
    }

    suspend fun upsertShortcut(trigger: String, expansion: String) {
        val cleanTrigger = trigger.trim().lowercase()
        val cleanExpansion = expansion.trim()
        if (cleanTrigger.isEmpty() || cleanExpansion.isEmpty()) return
        db.shortcutDao().upsert(TextShortcut(trigger = cleanTrigger, expansion = cleanExpansion))
    }

    suspend fun deleteShortcut(id: Long) {
        db.shortcutDao().deleteById(id)
    }

    suspend fun getShortcutsSnapshot(): List<TextShortcut> = db.shortcutDao().getAllNow()

    suspend fun learnWord(word: String, language: String) {
        val cleaned = word.trim()
        if (cleaned.length < 2 || cleaned.length > 40) return
        val existing = db.userWordDao().findExact(cleaned, language)
        if (existing != null) {
            db.userWordDao().upsert(
                existing.copy(
                    frequency = existing.frequency + 1,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        } else {
            db.userWordDao().upsert(
                UserWord(word = cleaned, language = language, frequency = 1)
            )
        }
    }

    suspend fun getLearnedWords(language: String): List<UserWord> =
        db.userWordDao().getTopByLanguage(language)

    suspend fun deleteUserWord(id: Long) {
        db.userWordDao().deleteById(id)
    }

    suspend fun clearLearnedWords() {
        db.userWordDao().clearAll()
    }

    suspend fun recordTyping(
        keystrokes: Long = 0L,
        words: Long = 0L,
        glideWords: Long = 0L,
        voiceWords: Long = 0L
    ) {
        val current = db.statsDao().getNow() ?: TypingStats()
        db.statsDao().upsert(
            current.copy(
                totalKeystrokes = current.totalKeystrokes + keystrokes,
                totalWords = current.totalWords + words,
                totalGlideWords = current.totalGlideWords + glideWords,
                totalVoiceWords = current.totalVoiceWords + voiceWords,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetStats() {
        db.statsDao().upsert(TypingStats())
    }

    suspend fun saveEmojiMix(emojiA: String, emojiB: String, styleId: String) {
        db.emojiMixDao().insert(EmojiMixItem(emojiA = emojiA, emojiB = emojiB, styleId = styleId))
    }

    suspend fun deleteEmojiMix(id: Long) {
        db.emojiMixDao().deleteById(id)
    }
}
