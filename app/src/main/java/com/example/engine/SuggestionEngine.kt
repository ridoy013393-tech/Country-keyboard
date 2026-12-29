package com.example.engine

import com.example.data.KeyboardLayoutMode
import com.example.data.LipiRepository
import com.example.data.TextShortcut
import com.example.data.UserWord

class SuggestionEngine(private val repository: LipiRepository) {

    @Volatile
    private var shortcutsCache: List<TextShortcut> = emptyList()

    @Volatile
    private var learnedEnCache: List<UserWord> = emptyList()

    @Volatile
    private var learnedBnCache: List<UserWord> = emptyList()

    suspend fun warmCache() {
        shortcutsCache = repository.getShortcutsSnapshot()
        learnedEnCache = repository.getLearnedWords("en")
        learnedBnCache = repository.getLearnedWords("bn")
    }

    fun getSuggestions(
        currentWord: String,
        previousWord: String,
        mode: KeyboardLayoutMode,
        isShifted: Boolean
    ): List<String> {
        val trimmed = currentWord.trim()
        val prevLower = previousWord.trim().lowercase()

        // 1. Check text shortcuts first!
        val shortcutMatch = if (trimmed.isNotEmpty()) {
            shortcutsCache.firstOrNull { it.trigger.equals(trimmed, ignoreCase = true) }?.expansion
        } else null

        if (mode == KeyboardLayoutMode.BN_PHONETIC) {
            if (trimmed.isEmpty()) {
                val nextBn = bnBigrams[previousWord.trim()] ?: defaultBnStarters
                return nextBn.take(4)
            }
            val phonetic = BengaliPhoneticEngine.getCandidates(trimmed).toMutableList()
            val primaryBn = phonetic.firstOrNull()
            if (primaryBn != null) {
                val learnedMatches = learnedBnCache
                    .map { it.word }
                    .filter { it.startsWith(primaryBn) && it != primaryBn }
                phonetic.addAll(learnedMatches)
            }
            if (shortcutMatch != null) {
                return (listOf(shortcutMatch) + phonetic).distinct().take(4)
            }
            return phonetic.distinct().take(4)
        }

        if (mode.isBengali) {
            if (trimmed.isEmpty()) {
                return (bnBigrams[previousWord.trim()] ?: defaultBnStarters).take(4)
            }
            val pool = LinkedHashSet<String>()
            if (shortcutMatch != null) pool.add(shortcutMatch)
            learnedBnCache.filter { it.word.startsWith(trimmed) }.forEach { pool.add(it.word) }
            bnDictionary.filter { it.startsWith(trimmed) }.forEach { pool.add(it) }
            return pool.take(4)
        }

        // English QWERTY
        if (trimmed.isEmpty()) {
            val next = enBigrams[prevLower] ?: defaultEnStarters
            return next.take(4)
        }

        val lower = trimmed.lowercase()
        val pool = LinkedHashSet<String>()
        if (shortcutMatch != null) pool.add(shortcutMatch)

        learnedEnCache
            .filter { it.word.lowercase().startsWith(lower) }
            .sortedByDescending { it.frequency }
            .forEach { pool.add(matchCase(it.word, trimmed, isShifted)) }

        enDictionary
            .filter { it.startsWith(lower) }
            .forEach { pool.add(matchCase(it, trimmed, isShifted)) }

        if (pool.size < 3 && lower.length >= 2) {
            // Fuzzy single-typo fallback
            enDictionary
                .filter { kotlin.math.abs(it.length - lower.length) <= 1 && it.first() == lower.first() }
                .sortedBy { editDistance(it, lower) }
                .take(3)
                .forEach { pool.add(matchCase(it, trimmed, isShifted)) }
        }
        return pool.take(4)
    }

    /**
     * Matches a glide-swiped letter sequence (e.g., "hheelloo" -> "hello") against the local dictionary.
     */
    fun matchGlideWord(rawTrail: String, mode: KeyboardLayoutMode): String? {
        if (rawTrail.length < 2) return null
        val collapsed = buildString {
            rawTrail.lowercase().forEach { ch ->
                if (isEmpty() || last() != ch) append(ch)
            }
        }
        if (collapsed.length < 2) return null

        val first = collapsed.first()
        val last = collapsed.last()
        val dictionary = if (mode == KeyboardLayoutMode.BN_PHONETIC) {
            val override = BengaliPhoneticEngine.getCandidates(collapsed).firstOrNull()
            val enMatches = enDictionary.filter { it.length >= 2 && it.first() == first && it.last() == last }
            if (override != null && enMatches.isEmpty()) return override
            return enMatches.maxByOrNull { subsequenceScore(it, collapsed) }?.let {
                BengaliPhoneticEngine.getCandidates(it).firstOrNull() ?: it
            } ?: override
        } else {
            val custom = learnedEnCache.map { it.word.lowercase() }
            (custom + enDictionary).distinct()
        }

        val candidates = dictionary.filter { word ->
            word.length >= 2 && word.first() == first && word.last() == last
        }
        if (candidates.isEmpty()) return null

        return candidates.maxByOrNull { word ->
            val score = subsequenceScore(word, collapsed)
            val lenPenalty = kotlin.math.abs(word.length - collapsed.length.coerceAtMost(word.length + 2)) * 0.25f
            score - lenPenalty
        }
    }

    private fun subsequenceScore(word: String, trail: String): Float {
        var wi = 0
        var matched = 0
        for (ch in trail) {
            if (wi < word.length && word[wi] == ch) {
                matched++
                wi++
            }
        }
        val ratio = matched.toFloat() / word.length.toFloat()
        return ratio * 10f
    }

    private fun matchCase(candidate: String, typed: String, isShifted: Boolean): String {
        if (typed.isEmpty()) return if (isShifted) candidate.replaceFirstChar { it.uppercase() } else candidate
        return when {
            typed.length > 1 && typed.all { it.isUpperCase() } -> candidate.uppercase()
            typed.first().isUpperCase() -> candidate.replaceFirstChar { it.uppercase() }
            else -> candidate
        }
    }

    private fun editDistance(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                dp[j] = if (a[i - 1] == b[j - 1]) prev else 1 + minOf(prev, dp[j], dp[j - 1])
                prev = temp
            }
        }
        return dp[b.length]
    }

    companion object {
        private val defaultEnStarters = listOf("I", "Hello", "The", "How")
        private val defaultBnStarters = listOf("আমি", "কেমন", "হ্যালো", "ধন্যবাদ")

        private val enBigrams = mapOf(
            "i" to listOf("am", "will", "have", "love"),
            "how" to listOf("are", "is", "about", "much"),
            "are" to listOf("you", "we", "they", "good"),
            "thank" to listOf("you", "god", "him", "her"),
            "good" to listOf("morning", "night", "job", "afternoon"),
            "have" to listOf("a", "to", "you", "been"),
            "i'm" to listOf("good", "coming", "here", "ready"),
            "what" to listOf("is", "are", "about", "time"),
            "see" to listOf("you", "me", "that", "later"),
            "let" to listOf("me", "us", "it", "him"),
            "happy" to listOf("birthday", "new", "to", "day"),
            "on" to listOf("my", "the", "your", "time")
        )

        private val bnBigrams = mapOf(
            "আমি" to listOf("ভালো", "আছি", "তোমাকে", "এখন"),
            "কেমন" to listOf("আছো", "আছেন", "লাগছে", "হয়েছে"),
            "তুমি" to listOf("কেমন", "কোথায়", "কি", "আমার"),
            "আপনি" to listOf("কেমন", "কোথায়", "কী", "এখন"),
            "ভালো" to listOf("আছি", "লাগছে", "থাকো", "বাসি"),
            "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন", "কামনা"),
            "অসংখ্য" to listOf("ধন্যবাদ", "ভালোবাসা", "শুভেচ্ছা"),
            "আসসালামু" to listOf("আলাইকুম"),
            "আমার" to listOf("নাম", "বন্ধু", "দেশ", "কাজ")
        )

        private val enDictionary = listOf(
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not",
            "on", "with", "he", "as", "you", "do", "at", "this", "but", "his", "by", "from",
            "they", "we", "say", "her", "she", "or", "an", "will", "my", "one", "all", "would",
            "there", "their", "what", "so", "up", "out", "if", "about", "who", "get", "which",
            "go", "me", "when", "make", "can", "like", "time", "no", "just", "him", "know",
            "take", "people", "into", "year", "your", "good", "some", "could", "them", "see",
            "other", "than", "then", "now", "look", "only", "come", "its", "over", "think",
            "also", "back", "after", "use", "two", "how", "our", "work", "first", "well", "way",
            "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
            "hello", "hi", "hey", "morning", "evening", "night", "afternoon", "today", "tomorrow",
            "yesterday", "thanks", "thank", "please", "sorry", "welcome", "great", "awesome",
            "amazing", "beautiful", "happy", "love", "friend", "friends", "family", "home",
            "house", "school", "office", "phone", "call", "message", "text", "video", "photo",
            "music", "song", "movie", "game", "play", "read", "write", "type", "keyboard",
            "lipiboard", "android", "github", "build", "install", "update", "version", "settings",
            "theme", "dark", "light", "color", "custom", "feature", "features", "modern", "fast",
            "smart", "privacy", "secure", "backup", "restore", "clipboard", "emoji", "voice",
            "bangla", "bengali", "english", "language", "layout", "phonetic", "probhat", "unijoy",
            "bangladesh", "dhaka", "chattogram", "sylhet", "coming", "going", "eating", "working",
            "sleeping", "waiting", "meeting", "ready", "done", "finish", "start", "open", "close",
            "send", "share", "save", "copy", "paste", "delete", "search", "help", "support",
            "question", "answer", "problem", "solution", "idea", "plan", "project", "code",
            "app", "apps", "mobile", "screen", "button", "internet", "online", "offline", "data",
            "free", "best", "super", "nice", "cool", "fine", "okay", "ok", "yes", "sure", "maybe",
            "always", "never", "sometimes", "often", "already", "still", "again", "soon", "later",
            "here", "where", "why", "which", "really", "very", "much", "more", "less", "little",
            "big", "small", "long", "short", "high", "low", "right", "left", "easy", "hard",
            "true", "false", "check", "test", "live", "word", "words", "typing", "swipe", "glide",
            "sound", "vibration", "haptic", "number", "symbol", "shortcut", "dictionary"
        )

        private val bnDictionary = listOf(
            "আমি", "আমার", "আমাদের", "আমাকে", "আমরা", "তুমি", "তোমার", "তোমাকে", "তোমরা",
            "আপনি", "আপনার", "আপনাকে", "তিনি", "তার", "তাদের", "সে", "বাংলা", "বাংলাদেশ",
            "ঢাকা", "চট্টগ্রাম", "সিলেট", "রাজশাহী", "খুলনা", "বরিশাল", "কেমন", "আছো", "আছেন",
            "আছি", "আছে", "ছিল", "ছিলো", "হবে", "হয়", "হয়ে", "হচ্ছে", "করবো", "করছি", "করছো",
            "করছেন", "করা", "করো", "করে", "করি", "করতে", "ভালো", "ভালোবাসি", "ভালোবাসা", "সুন্দর",
            "বন্ধু", "বন্ধুরা", "ধন্যবাদ", "স্বাগতম", "শুভ", "সকাল", "বিকাল", "সন্ধ্যা", "রাত", "রাত্রি",
            "দিন", "আজ", "আজকে", "কাল", "কালকে", "এখন", "তখন", "যখন", "কখন", "কথা", "কোথায়",
            "কেন", "কী", "কি", "কীভাবে", "কিভাবে", "না", "নাই", "হ্যাঁ", "জ্বী", "ঠিক", "সালাম",
            "আসসালামু", "আলাইকুম", "জীবন", "সময়", "মানুষ", "দেশ", "বাড়ি", "বাজার", "খবর", "খাবার",
            "পানি", "ভাত", "চা", "বই", "কাজ", "বুঝতে", "পারছি", "পারবো", "চাই", "যাও", "যাবো",
            "যাচ্ছি", "এসো", "আসো", "মন", "কোনো", "সব", "সবাই", "কিন্তু", "এবং", "আর", "বা", "যদি",
            "তাহলে", "কারণ", "অনেক", "খুব", "একটু", "বেশি", "কম", "নতুন", "পুরোনো", "বড়", "ছোট",
            "প্রথম", "পৃথিবী", "আকাশ", "বৃষ্টি", "চাঁদ", "সূর্য", "গান", "ছবি", "ভিডিও", "ফোন",
            "অ্যাপ", "কিবোর্ড", "লিপি", "প্রয়োজন", "সহজ", "কঠিন", "আসলে", "সত্যি", "পরিবার",
            "মা", "বাবা", "ভাই", "বোন", "দাদা", "আপু", "দিদি", "এক", "দুই", "তিন", "চার", "পাঁচ",
            "ছয়", "সাত", "আট", "নয়", "দশ", "অসংখ্য", "শুভেচ্ছা", "জন্মদিন", "কামনা", "নাম"
        )
    }
}
