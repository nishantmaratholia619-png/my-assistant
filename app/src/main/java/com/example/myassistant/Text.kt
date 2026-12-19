package com.example.myassistant

import android.icu.text.Transliterator
import java.util.Locale

/** Helpers for comparing words across scripts (for example "Jarvis" and "जार्विस"). */
object Text {

    private val translit: Transliterator? by lazy {
        try {
            Transliterator.getInstance("Any-Latin; Latin-ASCII")
        } catch (e: Exception) {
            null
        }
    }

    /** Turns digits of any script (Hindi, Bengali, Arabic...) into 0-9. */
    fun normalizeDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) {
            if (Character.isDigit(c)) sb.append('0' + Character.digit(c, 10)) else sb.append(c)
        }
        return sb.toString()
    }

    /**
     * A rough "sound shape" of a word: converted to Latin letters, vowels removed.
     * "यूट्यूब" and "YouTube" both become "tb".
     */
    fun skeleton(s: String): String {
        val latin = try {
            translit?.transliterate(s) ?: s
        } catch (e: Exception) {
            s
        }
        val t = latin.lowercase(Locale.ROOT)
            .replace("ph", "f")
            .replace(Regex("([bcdgjkpt])h"), "\$1")
        val sb = StringBuilder()
        for (ch in t) {
            val c = when (ch) {
                'w' -> 'v'
                'q' -> 'k'
                else -> ch
            }
            if (c in 'a'..'z' && c !in "aeiouy") sb.append(c)
        }
        return sb.toString()
    }

    fun editDistance(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return dp[b.length]
    }

    /** True when two skeletons are the same (or one letter apart for longer words). */
    fun closeSkeleton(a: String, b: String): Boolean {
        val minLen = minOf(a.length, b.length)
        if (minLen < 2) return false
        val allowed = if (minLen >= 5) 1 else 0
        return editDistance(a, b) <= allowed
    }

    fun sameWord(a: String, b: String): Boolean {
        if (a.equals(b, ignoreCase = true)) return true
        return closeSkeleton(skeleton(a), skeleton(b))
    }
}

/** Finds the assistant's name inside what the person said. */
object Wake {

    private val PUNCT = charArrayOf(',', '.', '!', '?', '"', '\'', '।', '،', ';', ':')

    /**
     * If the transcript contains one of the names, returns the words said after it
     * (an empty string if nothing came after). Returns null if no name was heard.
     */
    fun afterWake(transcript: String, names: List<String>): String? {
        val tokens = transcript.trim().split(Regex("\\s+"))
            .map { it.trim(*PUNCT) }
            .filter { it.isNotEmpty() }
        for (name in names) {
            val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (parts.isEmpty()) continue
            var i = 0
            while (i + parts.size <= tokens.size) {
                var all = true
                for (k in parts.indices) {
                    if (!Text.sameWord(tokens[i + k], parts[k])) {
                        all = false
                        break
                    }
                }
                if (all) return tokens.drop(i + parts.size).joinToString(" ")
                i++
            }
        }
        return null
    }
}
