package com.example.engine

object StylishTextEngine {

    data class StyledResult(val name: String, val text: String)

    fun generate(input: String): List<StyledResult> {
        val src = input.ifBlank { "দেশ কিবোর্ড" }
        return listOf(
            StyledResult("Bold", mapAscii(src, boldUpper = 0x1D400, boldLower = 0x1D41A, boldDigits = 0x1D7CE)),
            StyledResult("Italic", mapAscii(src, boldUpper = 0x1D434, boldLower = 0x1D44E, boldDigits = null)),
            StyledResult("Script", mapAscii(src, boldUpper = 0x1D4D0, boldLower = 0x1D4EA, boldDigits = null)),
            StyledResult("Mono", mapAscii(src, boldUpper = 0x1D670, boldLower = 0x1D68A, boldDigits = 0x1D7F6)),
            StyledResult("Sparkle", "✦ $src ✦"),
            StyledResult("Royal", "꧁༒ $src ༒꧂"),
            StyledResult("Badge", "『 $src 』"),
            StyledResult("Heart", "♡ $src ♡")
        )
    }

    private fun mapAscii(input: String, boldUpper: Int, boldLower: Int, boldDigits: Int?): String {
        val sb = StringBuilder()
        for (ch in input) {
            when (ch) {
                in 'A'..'Z' -> sb.appendCodePoint(boldUpper + (ch - 'A'))
                in 'a'..'z' -> sb.appendCodePoint(boldLower + (ch - 'a'))
                in '0'..'9' -> if (boldDigits != null) sb.appendCodePoint(boldDigits + (ch - '0')) else sb.append(ch)
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
