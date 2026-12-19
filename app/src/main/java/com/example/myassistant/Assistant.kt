package com.example.myassistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Understands a spoken command and does it. Used by both the screen (mic button)
 * and the hands-free service. Replies go through [speak] in the user's own language.
 */
class Assistant(
    private val ctx: Context,
    private val prefs: Prefs,
    private val speak: (text: String, langTag: String) -> Unit,
    private val onNeedContacts: (() -> Unit)? = null
) {

    private data class Hit(val number: String, val name: String)

    private fun reply(msg: Msg, vararg args: Any) {
        val lang = prefs.lang
        speak(Lexicon.reply(lang.code, msg, *args), lang.tag)
    }

    fun handle(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) {
            reply(Msg.YES)
            return
        }
        val w = Lexicon.words(prefs.lang.code)
        val lower = Text.normalizeDigits(text.lowercase(Locale.ROOT))
        val tokens = lower.split(Regex("\\s+")).toSet()
        when {
            Words.has(w.alarm, lower, tokens) -> setAlarm(lower, tokens, w)
            Words.has(w.open, lower, tokens) -> openApp(text, w)
            Words.has(w.call, lower, tokens) -> callContact(text, w)
            Words.has(w.time, lower, tokens) -> tellTime()
            else -> webSearch(text)
        }
    }

    // -------------------------------------------------------------- helpers

    private fun launch(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    /** Removes command words and filler words, leaving the name of the contact or app. */
    private fun stripTarget(text: String, w: Words, action: List<String>): String =
        text.split(Regex("\\s+")).filter { tok ->
            val l = tok.lowercase(Locale.ROOT)
            tok.isNotBlank() && l !in w.fillers && action.none { Words.matches(it, l, setOf(l)) }
        }.joinToString(" ")

    // ---------------------------------------------------------------- alarm

    private fun setAlarm(lower: String, tokens: Set<String>, w: Words) {
        val m = Regex("(\\d{1,2})(?:[:.](\\d{2}))?").find(lower)
        if (m == null) {
            reply(Msg.ALARM_ASK)
            return
        }
        var hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
        if (Words.has(w.pm, lower, tokens) && hour < 12) hour += 12
        if (hour > 23 || minute > 59) {
            reply(Msg.ALARM_ASK)
            return
        }
        val shown = String.format(Locale.US, "%02d:%02d", hour, minute)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        }
        if (launch(intent)) reply(Msg.ALARM_DONE, shown) else reply(Msg.FAIL)
    }

    // ----------------------------------------------------------------- call

    private fun callContact(text: String, w: Words) {
        val target = stripTarget(text, w, w.call)
        if (target.isEmpty()) {
            reply(Msg.CALL_WHO)
            return
        }
        val digits = Text.normalizeDigits(target).filter { it.isDigit() || it == '+' }
        if (digits.count { it.isDigit() } >= 5) {
            dial(digits, digits)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            onNeedContacts?.invoke()
            reply(Msg.NEED_CONTACTS)
            return
        }
        val hit = findContact(target)
        if (hit == null) reply(Msg.CONTACT_NOT_FOUND, target) else dial(hit.number, hit.name)
    }

    private fun dial(number: String, label: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
        if (launch(intent)) reply(Msg.CALLING, label) else reply(Msg.FAIL)
    }

    /**
     * 1) the name as spoken, 2) matching by sound across scripts (Hindi "मम्मी" finds "Mummy"),
     * 3) shortened names, for languages that add endings to names.
     */
    private fun findContact(target: String): Hit? {
        val tokens = target.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val candidates = (listOf(target) + tokens.sortedByDescending { it.length }).distinct()
        for (c in candidates) {
            queryLike(c)?.let { return it }
        }
        scanBySound(tokens)?.let { return it }
        for (c in candidates) {
            for (len in c.length - 1 downTo 3) {
                queryLike(c.substring(0, len))?.let { return it }
            }
        }
        return null
    }

    private fun queryLike(q: String): Hit? {
        val cursor = ctx.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.NUMBER, Phone.DISPLAY_NAME),
            "${Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$q%"),
            null
        ) ?: return null
        cursor.use {
            if (it.moveToFirst()) {
                val number = it.getString(0) ?: return null
                return Hit(number, it.getString(1) ?: q)
            }
        }
        return null
    }

    private fun scanBySound(tokens: List<String>): Hit? {
        val wanted = tokens.filter { it.length >= 2 }
            .map { Text.skeleton(it) }
            .filter { it.length >= 2 }
        if (wanted.isEmpty()) return null
        val cursor = ctx.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.NUMBER, Phone.DISPLAY_NAME),
            null, null, null
        ) ?: return null
        cursor.use {
            while (it.moveToNext()) {
                val number = it.getString(0) ?: continue
                val name = it.getString(1) ?: continue
                val matches = name.split(Regex("\\s+")).any { part ->
                    val sk = Text.skeleton(part)
                    wanted.any { t -> Text.closeSkeleton(t, sk) }
                }
                if (matches) return Hit(number, name)
            }
        }
        return null
    }

    // ------------------------------------------------------------------ app

    @Suppress("DEPRECATION")
    private fun openApp(text: String, w: Words) {
        val target = stripTarget(text, w, w.open)
        if (target.isEmpty()) {
            reply(Msg.OPEN_WHICH)
            return
        }
        val pm = ctx.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, 0)
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        val lowerTarget = target.lowercase(Locale.ROOT)
        val hit = apps.firstOrNull { it.first.lowercase(Locale.ROOT).contains(lowerTarget) }
            ?: fuzzyApp(target, apps)
        if (hit == null) {
            reply(Msg.APP_NOT_FOUND, target)
            return
        }
        val intent = pm.getLaunchIntentForPackage(hit.second)
        if (intent != null && launch(intent)) reply(Msg.OPENING, hit.first) else reply(Msg.FAIL)
    }

    /** Matches an app by sound, so "यूट्यूब" or "யூடியூப்" finds "YouTube". */
    private fun fuzzyApp(target: String, apps: List<Pair<String, String>>): Pair<String, String>? {
        val words = target.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val probes = (listOf(target) + words).map { Text.skeleton(it) }
            .filter { it.length >= 2 }
            .distinct()
        if (probes.isEmpty()) return null
        var best: Pair<String, String>? = null
        var bestDistance = Int.MAX_VALUE
        for (app in apps) {
            val labels = (listOf(app.first) + app.first.split(Regex("\\s+")))
                .map { Text.skeleton(it) }
                .filter { it.length >= 2 }
            for (p in probes) {
                for (l in labels) {
                    val shortest = minOf(p.length, l.length)
                    val allowed = when {
                        shortest >= 5 -> 2
                        shortest >= 3 -> 1
                        else -> 0
                    }
                    val d = Text.editDistance(p, l)
                    if (d <= allowed && d < bestDistance) {
                        best = app
                        bestDistance = d
                    }
                }
            }
        }
        return best
    }

    // ------------------------------------------------------- time and search

    private fun tellTime() {
        reply(Msg.TIME_IS, SimpleDateFormat("HH:mm", Locale.ROOT).format(Date()))
    }

    private fun webSearch(text: String) {
        val url = "https://www.google.com/search?q=" + Uri.encode(text)
        if (launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
            reply(Msg.SEARCHING, text)
        } else {
            reply(Msg.FAIL)
        }
    }
}
