package com.tabremote.hid

object HangulQwertyConverter {
    private val CHOSUNG = arrayOf(
        "r", "R", "s", "e", "E", "f", "a", "q", "Q", "t",
        "T", "d", "w", "W", "c", "z", "x", "v", "g"
    )
    private val JUNGSUNG = arrayOf(
        "k", "o", "i", "O", "j", "p", "u", "P", "h", "hk",
        "ho", "hl", "y", "n", "nj", "np", "nl", "b", "m", "ml", "l"
    )
    private val JONGSUNG = arrayOf(
        "", "r", "R", "rt", "s", "sw", "sg", "e", "f", "fr",
        "fa", "fq", "ft", "fx", "fv", "fg", "a", "q", "qt", "t",
        "T", "d", "w", "c", "z", "x", "v", "g"
    )

    private val COMPAT_JAMO = mapOf(
        'ㄱ' to "r", 'ㄲ' to "R", 'ㄳ' to "rt", 'ㄴ' to "s", 'ㄵ' to "sw", 'ㄶ' to "sg",
        'ㄷ' to "e", 'ㄸ' to "E", 'ㄹ' to "f", 'ㄺ' to "fr", 'ㄻ' to "fa", 'ㄼ' to "fq",
        'ㄽ' to "ft", 'ㄾ' to "fx", 'ㄿ' to "fv", 'ㅀ' to "fg", 'ㅁ' to "a", 'ㅂ' to "q",
        'ㅃ' to "Q", 'ㅄ' to "qt", 'ㅅ' to "t", 'ㅆ' to "T", 'ㅇ' to "d", 'ㅈ' to "w",
        'ㅉ' to "W", 'ㅊ' to "c", 'ㅋ' to "z", 'ㅌ' to "x", 'ㅍ' to "v", 'ㅎ' to "g",
        'ㅏ' to "k", 'ㅐ' to "o", 'ㅑ' to "i", 'ㅒ' to "O", 'ㅓ' to "j", 'ㅔ' to "p",
        'ㅕ' to "u", 'ㅖ' to "P", 'ㅗ' to "h", 'ㅘ' to "hk", 'ㅙ' to "ho", 'ㅚ' to "hl",
        'ㅛ' to "y", 'ㅜ' to "n", 'ㅝ' to "nj", 'ㅞ' to "np", 'ㅟ' to "nl", 'ㅠ' to "b",
        'ㅡ' to "m", 'ㅢ' to "ml", 'ㅣ' to "l"
    )

    fun isHangul(ch: Char): Boolean {
        val code = ch.code
        return (code in 0xAC00..0xD7A3) || COMPAT_JAMO.containsKey(ch)
    }

    fun toQwertyStrokes(ch: Char): String? {
        val code = ch.code
        if (code in 0xAC00..0xD7A3) {
            val base = code - 0xAC00
            val cho = base / (21 * 28)
            val jung = (base % (21 * 28)) / 28
            val jong = base % 28
            return CHOSUNG[cho] + JUNGSUNG[jung] + JONGSUNG[jong]
        }
        return COMPAT_JAMO[ch]
    }
}
