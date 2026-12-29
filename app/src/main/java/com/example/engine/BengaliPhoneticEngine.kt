package com.example.engine

/**
 * Rule-based Avro-inspired Bengali Phonetic transliteration engine.
 * Converts Romanized Bengali input (e.g., "ami", "bangla", "valobashi", "kemon")
 * into natural Unicode Bengali script with contextual vowel signs (kar), conjuncts (juktakkhor),
 * and smart alternative candidates.
 */
object BengaliPhoneticEngine {

    private val exactOverrides: Map<String, List<String>> = mapOf(
        "ami" to listOf("আমি", "অ্যামি"),
        "amar" to listOf("আমার"),
        "amader" to listOf("আমাদের"),
        "amake" to listOf("আমাকে"),
        "amra" to listOf("আমরা"),
        "tumi" to listOf("তুমি"),
        "tomar" to listOf("তোমার"),
        "tomake" to listOf("তোমাকে"),
        "tomra" to listOf("তোমরা"),
        "apni" to listOf("আপনি"),
        "apnar" to listOf("আপনার"),
        "apnake" to listOf("আপনাকে"),
        "tini" to listOf("তিনি"),
        "tader" to listOf("তাদের"),
        "tar" to listOf("তার"),
        "se" to listOf("সে"),
        "she" to listOf("সে"),
        "bangla" to listOf("বাংলা"),
        "bangladesh" to listOf("বাংলাদেশ"),
        "dhaka" to listOf("ঢাকা"),
        "chattogram" to listOf("চট্টগ্রাম"),
        "chittagong" to listOf("চট্টগ্রাম"),
        "sylhet" to listOf("সিলেট"),
        "rajshahi" to listOf("রাজশাহী"),
        "khulna" to listOf("খুলনা"),
        "barishal" to listOf("বরিশাল"),
        "kemon" to listOf("কেমন"),
        "acho" to listOf("আছো", "আছ"),
        "achen" to listOf("আছেন"),
        "achi" to listOf("আছি"),
        "ache" to listOf("আছে"),
        "chilo" to listOf("ছিলো", "ছিল"),
        "hobe" to listOf("হবে"),
        "hoy" to listOf("হয়", "হয়"),
        "hoye" to listOf("হয়ে", "হয়ে"),
        "hocche" to listOf("হচ্ছে"),
        "korbo" to listOf("করবো", "করব"),
        "korchi" to listOf("করছি"),
        "korcho" to listOf("করছো", "করছ"),
        "korchen" to listOf("করছেন"),
        "kora" to listOf("করা"),
        "koro" to listOf("করো", "কর"),
        "kore" to listOf("করে"),
        "kori" to listOf("করি"),
        "korte" to listOf("করতে"),
        "valo" to listOf("ভালো", "ভাল"),
        "bhalo" to listOf("ভালো", "ভাল"),
        "valobashi" to listOf("ভালোবাসি"),
        "bhalobashi" to listOf("ভালোবাসি"),
        "valobasha" to listOf("ভালোবাসা"),
        "bhalobasha" to listOf("ভালোবাসা"),
        "sundor" to listOf("সুন্দর"),
        "shundor" to listOf("সুন্দর"),
        "bondhu" to listOf("বন্ধু"),
        "bondhura" to listOf("বন্ধুরা"),
        "dhonnobad" to listOf("ধন্যবাদ"),
        "shagotom" to listOf("স্বাগতম"),
        "shuvo" to listOf("শুভ"),
        "shokal" to listOf("সকাল"),
        "sokal" to listOf("সকাল"),
        "bikal" to listOf("বিকাল"),
        "sondha" to listOf("সন্ধ্যা"),
        "shondha" to listOf("সন্ধ্যা"),
        "rat" to listOf("রাত"),
        "ratri" to listOf("রাত্রি"),
        "din" to listOf("দিন"),
        "aj" to listOf("আজ"),
        "ajke" to listOf("আজকে"),
        "kal" to listOf("কাল"),
        "kalke" to listOf("কালকে"),
        "ekhon" to listOf("এখন"),
        "tokhon" to listOf("তখন"),
        "jokhon" to listOf("যখন"),
        "kokhon" to listOf("কখন"),
        "kotha" to listOf("কথা"),
        "kothay" to listOf("কোথায়", "কোথায়"),
        "keno" to listOf("কেনো", "কেন"),
        "ki" to listOf("কী", "কি"),
        "kivabe" to listOf("কিভাবে", "কীভাবে"),
        "kibhabe" to listOf("কীভাবে", "কিভাবে"),
        "na" to listOf("না"),
        "nai" to listOf("নাই"),
        "ha" to listOf("হ্যাঁ", "হা"),
        "hae" to listOf("হ্যাঁ"),
        "hyan" to listOf("হ্যাঁ"),
        "ji" to listOf("জ্বী", "জি"),
        "thik" to listOf("ঠিক"),
        "assalamualaikum" to listOf("আসসালামু আলাইকুম"),
        "salam" to listOf("সালাম"),
        "jibon" to listOf("জীবন"),
        "shomoy" to listOf("সময়", "সময়"),
        "somoy" to listOf("সময়", "সময়"),
        "manush" to listOf("মানুষ"),
        "desh" to listOf("দেশ"),
        "bari" to listOf("বাড়ি", "বাড়ি"),
        "bazar" to listOf("বাজার"),
        "khobor" to listOf("খবর"),
        "khabar" to listOf("খাবার"),
        "pani" to listOf("পানি"),
        "bhat" to listOf("ভাত"),
        "cha" to listOf("চা"),
        "boi" to listOf("বই"),
        "kaj" to listOf("কাজ"),
        "bujhte" to listOf("বুঝতে"),
        "parchi" to listOf("পারছি"),
        "parbo" to listOf("পারবো"),
        "chai" to listOf("চাই"),
        "jao" to listOf("যাও"),
        "jabo" to listOf("যাবো", "যাব"),
        "jachi" to listOf("যাচ্ছি"),
        "jacchi" to listOf("যাচ্ছি"),
        "esho" to listOf("এসো", "এস"),
        "asho" to listOf("আসো", "আস"),
        "aso" to listOf("আসো", "আস"),
        "mon" to listOf("মন"),
        "kono" to listOf("কোনো", "কোন"),
        "shob" to listOf("সব"),
        "sob" to listOf("সব"),
        "shobai" to listOf("সবাই"),
        "sobai" to listOf("সবাই"),
        "kintu" to listOf("কিন্তু"),
        "ebong" to listOf("এবং"),
        "ar" to listOf("আর"),
        "ba" to listOf("বা"),
        "jodi" to listOf("যদি"),
        "tahole" to listOf("তাহলে"),
        "karon" to listOf("কারণ"),
        "onekei" to listOf("অনেকেই"),
        "onek" to listOf("অনেক"),
        "khub" to listOf("খুব"),
        "ektu" to listOf("একটু"),
        "beshi" to listOf("বেশি"),
        "kom" to listOf("কম"),
        "notun" to listOf("নতুন"),
        "purono" to listOf("পুরোনো", "পুরনো"),
        "boro" to listOf("বড়", "বড়"),
        "choto" to listOf("ছোট"),
        "prothom" to listOf("প্রথম"),
        "prithibi" to listOf("পৃথিবী"),
        "akash" to listOf("আকাশ"),
        "bristi" to listOf("বৃষ্টি"),
        "chad" to listOf("চাঁদ"),
        "surjo" to listOf("সূর্য"),
        "shurjo" to listOf("সূর্য"),
        "gaan" to listOf("গান"),
        "gan" to listOf("গান"),
        "chobi" to listOf("ছবি"),
        "video" to listOf("ভিডিও"),
        "phone" to listOf("ফোন"),
        "app" to listOf("অ্যাপ"),
        "keyboard" to listOf("কিবোর্ড"),
        "lipi" to listOf("লিপি"),
        "proyojon" to listOf("প্রয়োজন", "প্রয়োজন"),
        "shohoj" to listOf("সহজ"),
        "kothin" to listOf("কঠিন"),
        "ashole" to listOf("আসলে"),
        "sotti" to listOf("সত্যি"),
        "shotti" to listOf("সত্যি"),
        "poribar" to listOf("পরিবার"),
        "ma" to listOf("মা"),
        "baba" to listOf("বাবা"),
        "bhai" to listOf("ভাই"),
        "vai" to listOf("ভাই"),
        "bon" to listOf("বোন"),
        "dada" to listOf("দাদা"),
        "apu" to listOf("আপু"),
        "didi" to listOf("দিদি"),
        "ek" to listOf("এক"),
        "dui" to listOf("দুই"),
        "tin" to listOf("তিন"),
        "char" to listOf("চার"),
        "pach" to listOf("পাঁচ"),
        "choy" to listOf("ছয়"),
        "sat" to listOf("সাত"),
        "shat" to listOf("সাত"),
        "at" to listOf("আট"),
        "noy" to listOf("নয়"),
        "dosh" to listOf("দশ")
    )

    private val independentVowels = mapOf(
        "o" to "অ",
        "a" to "আ",
        "aa" to "আ",
        "i" to "ই",
        "ee" to "ঈ",
        "ii" to "ঈ",
        "I" to "ঈ",
        "u" to "উ",
        "oo" to "ঊ",
        "uu" to "ঊ",
        "U" to "ঊ",
        "rri" to "ঋ",
        "e" to "এ",
        "OI" to "ঐ",
        "oi" to "ঐ",
        "O" to "ও",
        "OU" to "ঔ",
        "ou" to "ঔ"
    )

    private val vowelSigns = mapOf(
        "o" to "",
        "a" to "া",
        "aa" to "া",
        "i" to "ি",
        "ee" to "ী",
        "ii" to "ী",
        "I" to "ী",
        "u" to "ু",
        "oo" to "ূ",
        "uu" to "ূ",
        "U" to "ূ",
        "rri" to "ৃ",
        "e" to "ে",
        "OI" to "ৈ",
        "oi" to "ৈ",
        "O" to "ো",
        "OU" to "ৌ",
        "ou" to "ৌ"
    )

    private val consonants = mapOf(
        "kSh" to "ক্ষ",
        "kkh" to "ক্ষ",
        "jNG" to "জ্ঞ",
        "cch" to "চ্ছ",
        "ngg" to "ঙ্গ",
        "nch" to "ঞ্চ",
        "kh" to "খ",
        "gh" to "ঘ",
        "Ng" to "ঙ",
        "ch" to "ছ",
        "jh" to "ঝ",
        "NG" to "ঞ",
        "Th" to "ঠ",
        "Dh" to "ঢ",
        "th" to "থ",
        "dh" to "ধ",
        "ph" to "ফ",
        "bh" to "ভ",
        "sh" to "শ",
        "Sh" to "ষ",
        "Rh" to "ঢ়",
        "ng" to "ং",
        "t`" to "ৎ",
        "k" to "ক",
        "g" to "গ",
        "c" to "চ",
        "j" to "জ",
        "T" to "ট",
        "D" to "ড",
        "N" to "ণ",
        "t" to "ত",
        "d" to "দ",
        "n" to "ন",
        "p" to "প",
        "f" to "ফ",
        "b" to "ব",
        "v" to "ভ",
        "m" to "ম",
        "z" to "য",
        "r" to "র",
        "l" to "ল",
        "S" to "শ",
        "s" to "স",
        "h" to "হ",
        "R" to "ড়",
        "y" to "য়",
        "Y" to "য়",
        "w" to "ওয়",
        "q" to "ক",
        "x" to "ক্স"
    )

    private val specialMarks = mapOf(
        "^" to "ঁ",
        ":" to "ঃ",
        "." to "।",
        ".." to "..",
        "0" to "০",
        "1" to "১",
        "2" to "২",
        "3" to "৩",
        "4" to "৪",
        "5" to "৫",
        "6" to "৬",
        "7" to "৭",
        "8" to "৮",
        "9" to "৯"
    )

    private val orderedTokens: List<String> = buildList {
        addAll(consonants.keys)
        addAll(independentVowels.keys)
        addAll(specialMarks.keys)
    }.distinct().sortedByDescending { it.length }

    fun getCandidates(rawEnglish: String): List<String> {
        if (rawEnglish.isEmpty()) return emptyList()
        val lower = rawEnglish.lowercase()
        val results = LinkedHashSet<String>()

        exactOverrides[lower]?.let { results.addAll(it) }
        val transliterated = transliterate(rawEnglish)
        if (transliterated.isNotEmpty()) {
            results.add(transliterated)
        }
        // Always include lower-cased rule transliteration if different from case-sensitive
        if (lower != rawEnglish) {
            val lowerRule = transliterate(lower)
            if (lowerRule.isNotEmpty()) results.add(lowerRule)
        }
        // Offer raw English fallback as final candidate for mixing words
        if (rawEnglish.any { it.isLetter() }) {
            results.add(rawEnglish)
        }
        return results.take(5)
    }

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        val lower = input.lowercase()
        val exact = exactOverrides[lower]
        if (exact != null && exact.isNotEmpty() && input == lower) {
            return exact.first()
        }

        val out = StringBuilder()
        var i = 0
        var prevWasConsonant = false

        while (i < input.length) {
            val token = matchToken(input, i)
            if (token == null) {
                val ch = input[i]
                out.append(ch)
                prevWasConsonant = false
                i++
                continue
            }

            when {
                token in specialMarks -> {
                    out.append(specialMarks[token])
                    prevWasConsonant = false
                }
                token in consonants -> {
                    if (prevWasConsonant) {
                        val lastToken = out.toString()
                        val endsWithModifier = lastToken.endsWith("ং") || lastToken.endsWith("ঃ") ||
                            lastToken.endsWith("ঁ") || lastToken.endsWith("ৎ") || lastToken.endsWith("্")
                        if (!endsWithModifier && token != "ng" && token != "t`") {
                            out.append("্")
                        }
                    }
                    out.append(consonants[token])
                    prevWasConsonant = token != "ng" && token != "t`"
                }
                token in independentVowels -> {
                    if (prevWasConsonant) {
                        val sign = vowelSigns[token] ?: ""
                        // For trailing "o" after consonant, usually inherent vowel (no explicit sign)
                        out.append(sign)
                    } else {
                        out.append(independentVowels[token])
                    }
                    prevWasConsonant = false
                }
            }
            i += token.length
        }

        return out.toString()
    }

    private fun matchToken(input: String, start: Int): String? {
        for (token in orderedTokens) {
            if (start + token.length <= input.length) {
                val slice = input.substring(start, start + token.length)
                if (slice == token) return token
            }
        }
        // Fallback case-insensitive check
        for (token in orderedTokens) {
            if (start + token.length <= input.length) {
                val slice = input.substring(start, start + token.length)
                if (slice.equals(token, ignoreCase = true)) return token
            }
        }
        return null
    }
}
