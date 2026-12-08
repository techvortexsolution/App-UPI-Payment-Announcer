package com.vortex.upipaymentannouncer.data

import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val onboardingDone: Boolean = false,
    val setupDone: Boolean = false,
    val announceEnabled: Boolean = true,
    val language: String = "en",
    val includeSender: Boolean = true,
    val styleId: String = "classic",
    val shopName: String = "",
    val voiceId: String = "natural",
    val speed: Float = 1.0f,
    val repeatCount: Int = 1,
    val maxVolume: Boolean = true,
    val chimeId: String = "beep",
    val minAmount: Int = 0,
    val bigAmount: Int = 5000,
    val quietEnabled: Boolean = false,
    val quietStart: Int = 22 * 60,
    val quietEnd: Int = 7 * 60,
    val sayTodayTotal: Boolean = false,
    val dailyTarget: Int = 0,
    val dailySummary: Boolean = true,
    val summaryMinutes: Int = 21 * 60,
    val disabledApps: Set<String> = emptySet(),
    val themeId: String = "saffron",
    val darkMode: Int = 0, // 0 system, 1 light, 2 dark
    val upiId: String = "",
    val upiName: String = "",
    /**
     * Always-on soundbox: runs [com.vortex.upipaymentannouncer.service.SoundboxService] (a mediaPlayback foreground
     * service) so announcements can play while PayVani is in the background. Required on Android 17+ (API 37),
     * whose background-audio hardening silences audio from apps without a while-in-use foreground service.
     */
    val alwaysOn: Boolean = ALWAYS_ON_DEFAULT,
)

/** Android 17 = API 37. */
val NEEDS_ALWAYS_ON: Boolean get() = Build.VERSION.SDK_INT >= 37
private val ALWAYS_ON_DEFAULT: Boolean get() = NEEDS_ALWAYS_ON

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("payvani_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()
    val current: AppSettings get() = _state.value

    @Synchronized
    fun update(block: (AppSettings) -> AppSettings) {
        val next = block(_state.value)
        save(next)
        _state.value = next
    }

    private fun load(): AppSettings = with(prefs) {
        val d = AppSettings()
        AppSettings(
            onboardingDone = getBoolean("onboardingDone", d.onboardingDone),
            setupDone = getBoolean("setupDone", d.setupDone),
            announceEnabled = getBoolean("announceEnabled", d.announceEnabled),
            language = getString("language", d.language)!!,
            includeSender = getBoolean("includeSender", d.includeSender),
            styleId = getString("styleId", d.styleId)!!,
            shopName = getString("shopName", d.shopName)!!,
            voiceId = getString("voiceId", d.voiceId)!!,
            speed = getFloat("speed", d.speed),
            repeatCount = getInt("repeatCount", d.repeatCount),
            maxVolume = getBoolean("maxVolume", d.maxVolume),
            chimeId = getString("chimeId", d.chimeId)!!,
            minAmount = getInt("minAmount", d.minAmount),
            bigAmount = getInt("bigAmount", d.bigAmount),
            quietEnabled = getBoolean("quietEnabled", d.quietEnabled),
            quietStart = getInt("quietStart", d.quietStart),
            quietEnd = getInt("quietEnd", d.quietEnd),
            sayTodayTotal = getBoolean("sayTodayTotal", d.sayTodayTotal),
            dailyTarget = getInt("dailyTarget", d.dailyTarget),
            dailySummary = getBoolean("dailySummary", d.dailySummary),
            summaryMinutes = getInt("summaryMinutes", d.summaryMinutes),
            disabledApps = getStringSet("disabledApps", d.disabledApps)!!.toSet(),
            themeId = getString("themeId", d.themeId)!!,
            darkMode = getInt("darkMode", d.darkMode),
            upiId = getString("upiId", d.upiId)!!,
            upiName = getString("upiName", d.upiName)!!,
            alwaysOn = getBoolean("alwaysOn", d.alwaysOn),
        )
    }

    private fun save(s: AppSettings) {
        prefs.edit()
            .putBoolean("onboardingDone", s.onboardingDone)
            .putBoolean("setupDone", s.setupDone)
            .putBoolean("announceEnabled", s.announceEnabled)
            .putString("language", s.language)
            .putBoolean("includeSender", s.includeSender)
            .putString("styleId", s.styleId)
            .putString("shopName", s.shopName)
            .putString("voiceId", s.voiceId)
            .putFloat("speed", s.speed)
            .putInt("repeatCount", s.repeatCount)
            .putBoolean("maxVolume", s.maxVolume)
            .putString("chimeId", s.chimeId)
            .putInt("minAmount", s.minAmount)
            .putInt("bigAmount", s.bigAmount)
            .putBoolean("quietEnabled", s.quietEnabled)
            .putInt("quietStart", s.quietStart)
            .putInt("quietEnd", s.quietEnd)
            .putBoolean("sayTodayTotal", s.sayTodayTotal)
            .putInt("dailyTarget", s.dailyTarget)
            .putBoolean("dailySummary", s.dailySummary)
            .putInt("summaryMinutes", s.summaryMinutes)
            .putStringSet("disabledApps", s.disabledApps)
            .putString("themeId", s.themeId)
            .putInt("darkMode", s.darkMode)
            .putString("upiId", s.upiId)
            .putString("upiName", s.upiName)
            .putBoolean("alwaysOn", s.alwaysOn)
            .apply()
    }
}
