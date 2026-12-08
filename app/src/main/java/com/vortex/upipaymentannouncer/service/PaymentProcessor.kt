package com.vortex.upipaymentannouncer.service

import android.content.Context
import com.vortex.upipaymentannouncer.data.Payment
import com.vortex.upipaymentannouncer.data.PaymentRepository
import com.vortex.upipaymentannouncer.data.SettingsRepository
import com.vortex.upipaymentannouncer.engine.Announcer
import com.vortex.upipaymentannouncer.engine.PaymentParser
import com.vortex.upipaymentannouncer.engine.Phrases
import com.vortex.upipaymentannouncer.engine.UpiApps
import com.vortex.upipaymentannouncer.util.Dates

/**
 * parse → filter → de-duplicate → store → announce → refresh widget / always-on notification.
 * Called from the listener's worker thread (never the main thread) and from UI actions (simulate).
 */
class PaymentProcessor(
    private val context: Context,
    private val settings: SettingsRepository,
    private val payments: PaymentRepository,
    private val announcer: Announcer,
) {
    private val recentKeys = LinkedHashMap<String, Long>()
    private val prefs = context.getSharedPreferences("payvani_runtime", Context.MODE_PRIVATE)

    @Synchronized
    fun onNotification(
        pkg: String, key: String, title: String?, text: String?, bigText: String?,
        postTime: Long, whenTime: Long = postTime,
    ): Payment? {
        val app = UpiApps.find(pkg) ?: return null
        val s = settings.current
        if (pkg in s.disabledApps) return null

        val parsed = PaymentParser.parse(title, text, bigText) ?: return null
        Health.markEvent(context)

        val now = System.currentTimeMillis()
        val posted = if (postTime > 0) postTime else now
        // Notification.when is stable across re-posts/updates of the same alert, so prefer it as the identity
        // timestamp when it looks sane (not 0, not in the future, not older than a day before posting).
        val stamp = whenTime.takeIf { it > 0 && it <= posted + 60_000 && posted - it < Dates.DAY } ?: posted

        // De-duplicate 1: same notification updated, or same amount from the same app within 45 s.
        recentKeys.entries.removeAll { now - it.value > DEDUP_WINDOW_MS }
        val k1 = "key:$key:${parsed.amountPaise}"
        val k2 = "amt:$pkg:${parsed.amountPaise}"
        if (recentKeys.containsKey(k1) || recentKeys.containsKey(k2)) return null
        recentKeys[k1] = now
        recentKeys[k2] = now
        // De-duplicate 2 (survives process restarts): identical app + amount + timestamp already stored.
        if (payments.isDuplicate(pkg, parsed.amountPaise, stamp)) return null

        val before = payments.todayTotalPaise()
        val quiet = s.quietEnabled && Dates.inQuietHours(s.quietStart, s.quietEnd)
        val belowMin = parsed.amountPaise < s.minAmount * 100L
        // Old notifications (e.g. replayed by some OEM ROMs on reconnect) are saved silently, never announced.
        val stale = now - posted > STALE_MS
        val willAnnounce = s.announceEnabled && !quiet && !belowMin && !stale

        val saved = payments.add(
            Payment(
                amountPaise = parsed.amountPaise,
                sender = parsed.sender,
                appPackage = pkg,
                appName = app.name,
                timestamp = stamp,
                rawText = listOfNotNull(title, bigText ?: text).joinToString(" · ").take(300),
                announced = willAnnounce,
            )
        )
        if (willAnnounce) announce(saved, before)
        TodayWidgetProvider.refresh(context)
        SoundboxService.refresh(context)
        return saved
    }

    private fun announce(p: Payment, todayBefore: Long) {
        val s = settings.current
        val langCode = if (announcer.isLanguageSupported(s.language)) s.language else "en"
        val lang = Phrases.lang(langCode)
        val big = s.bigAmount > 0 && p.amountPaise >= s.bigAmount * 100L
        val text = buildString {
            append(Phrases.payment(lang, p.amountPaise, p.sender, p.appName, s.styleId, s.includeSender, s.shopName, big))
            if (s.sayTodayTotal) {
                val list = payments.todayPayments()
                append(' ').append(Phrases.total(lang, list.sumOf { it.amountPaise }, list.size)).append('.')
            }
        }
        announcer.say(text, langCode, withChime = true, big = big, repeat = s.repeatCount)

        val target = s.dailyTarget * 100L
        val today = Dates.startOfDay()
        if (target > 0 && todayBefore < target && todayBefore + p.amountPaise >= target &&
            prefs.getLong("targetDay", 0) != today
        ) {
            prefs.edit().putLong("targetDay", today).apply()
            announcer.say(lang.target, langCode, withChime = false)
            Notifications.targetReached(context, todayBefore + p.amountPaise)
        }
    }

    /** Speaks today's total on demand (Home quick action, tile, summary). */
    fun speakTodayTotal() {
        val s = settings.current
        val langCode = if (announcer.isLanguageSupported(s.language)) s.language else "en"
        val list = payments.todayPayments()
        announcer.say(Phrases.total(Phrases.lang(langCode), list.sumOf { it.amountPaise }, list.size), langCode)
    }

    fun speakTest() {
        val s = settings.current
        val langCode = if (announcer.isLanguageSupported(s.language)) s.language else "en"
        val lang = Phrases.lang(langCode)
        announcer.say(
            lang.test + " " + Phrases.payment(lang, 25000, "Rahul", "PhonePe", s.styleId, s.includeSender, s.shopName, false),
            langCode,
        )
    }

    /** Replays a stored payment exactly as it would have been announced. */
    fun replay(p: Payment) {
        val s = settings.current
        val langCode = if (announcer.isLanguageSupported(s.language)) s.language else "en"
        announcer.say(
            Phrases.payment(Phrases.lang(langCode), p.amountPaise, p.sender, p.appName, s.styleId, s.includeSender, s.shopName, false),
            langCode,
        )
    }

    /** Injects a realistic fake notification through the full pipeline (demo / troubleshooting). */
    fun simulate() {
        val names = listOf("Rahul Sharma", "Priya", "Amit Kumar", "Sneha", "Arjun", "Fatima")
        val amounts = listOf(20, 50, 120, 250, 499, 1200, 3500, 15000)
        onNotification(
            UpiApps.DEMO_PKG, "demo-${System.nanoTime()}", "Money received",
            "Received ₹${amounts.random()} from ${names.random()}", null, System.currentTimeMillis(),
        )
    }

    companion object {
        const val DEDUP_WINDOW_MS = 45_000L
        const val STALE_MS = 10 * 60_000L
    }
}
