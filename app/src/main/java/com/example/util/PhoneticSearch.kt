package com.example.util

/**
 * Bangla-to-Latin phonetic transliteration & fuzzy matching so users can
 * search Bangla customer names using English letters.
 */
object PhoneticSearch {
    private val banglaMap = mapOf(
        'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "i", 'উ' to "u", 'ঊ' to "u",
        'ঋ' to "ri", 'এ' to "e", 'ঐ' to "oi", 'ও' to "o", 'ঔ' to "ou",
        'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'ঙ' to "ng",
        'চ' to "ch", 'ছ' to "ch", 'জ' to "j", 'ঝ' to "jh", 'ঞ' to "n",
        'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ণ' to "n",
        'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
        'প' to "p", 'ফ' to "f", 'ব' to "b", 'ভ' to "bh", 'ম' to "m",
        'য' to "j", 'র' to "r", 'ল' to "l", 'শ' to "sh", 'ষ' to "sh",
        'স' to "s", 'হ' to "h",
        'ড়' to "r", 'ঢ়' to "r", 'য়' to "y", 'ৎ' to "t", 'ং' to "ng", 'ঃ' to "h",
        'া' to "a", 'ি' to "i", 'ী' to "i", 'ু' to "u", 'ূ' to "u",
        'ৃ' to "ri", 'ে' to "e", 'ৈ' to "oi", 'ো' to "o", 'ৌ' to "ou",
        '্' to "", 'ঁ' to ""
    )

    fun transliterate(input: String): String {
        val sb = StringBuilder()
        for (ch in input.lowercase()) {
            val mapped = banglaMap[ch]
            if (mapped != null) sb.append(mapped) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun normalize(s: String): String =
        transliterate(s)
            .replace("ph", "f")
            .replace("bh", "v")
            .replace("kh", "k")
            .replace("gh", "g")
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("jh", "j")
            .replace("ee", "i")
            .replace("oo", "u")
            .replace(Regex("[aeiou]"), "")
            .replace(Regex("[^a-z0-9]"), "")

    fun matches(target: String, query: String, phoneticEnabled: Boolean): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        val t = target.lowercase()
        if (t.contains(q)) return true
        if (!phoneticEnabled) return false
        val tLatin = transliterate(t)
        val qLatin = transliterate(q)
        if (tLatin.contains(qLatin)) return true
        val tNorm = normalize(t)
        val qNorm = normalize(q)
        return qNorm.length >= 2 && tNorm.contains(qNorm)
    }
}
