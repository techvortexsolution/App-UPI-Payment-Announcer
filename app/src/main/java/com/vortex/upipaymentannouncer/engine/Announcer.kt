package com.vortex.upipaymentannouncer.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.vortex.upipaymentannouncer.data.Catalog
import com.vortex.upipaymentannouncer.data.SettingsRepository
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Speaks announcements one at a time: audio focus → optional volume boost → chime → TTS (× repeat)
 * → restore volume → release focus. All work runs on one background thread so announcements never overlap.
 */
class Announcer(private val context: Context, private val settings: SettingsRepository) {

    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "payvani-voice") }
    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var failed = false
    @Volatile private var configured = false
    @Volatile private var readyLatch = CountDownLatch(1)
    @Volatile private var lastInit = 0L
    private val pending = HashMap<String, CountDownLatch>()

    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(id: String) = Unit
        override fun onDone(id: String) { synchronized(pending) { pending.remove(id) }?.countDown() }
        @Deprecated("Deprecated in Java")
        override fun onError(id: String) { synchronized(pending) { pending.remove(id) }?.countDown() }
    }

    init { initTts() }

    /**
     * (Re)creates the TTS engine. The init callback only flips flags; engine configuration happens lazily in
     * [engine] on the worker thread, so there is no race with the `tts` field being assigned.
     */
    private fun initTts() {
        val latch = CountDownLatch(1)
        readyLatch = latch
        ready = false
        failed = false
        configured = false
        lastInit = SystemClock.elapsedRealtime()
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            failed = !ready
            latch.countDown()
        }
    }

    /** Returns a ready engine, re-initialising it (at most every 10 s) if it failed or its service died. */
    private fun engine(): TextToSpeech? {
        if (failed && SystemClock.elapsedRealtime() - lastInit > 10_000) {
            runCatching { tts?.shutdown() }
            initTts()
        }
        readyLatch.await(5, TimeUnit.SECONDS)
        val e = tts ?: return null
        if (!ready) return null
        if (!configured) {
            e.setAudioAttributes(attrs)
            e.setOnUtteranceProgressListener(progress)
            configured = true
        }
        return e
    }

    val isReady: Boolean get() = ready

    /** Returns true if the TTS engine has voice data for this language. */
    fun isLanguageSupported(code: String): Boolean {
        val engine = tts ?: return false
        if (!ready) return true
        return engine.isLanguageAvailable(Phrases.lang(code).locale) >= TextToSpeech.LANG_AVAILABLE
    }

    data class Request(
        val text: String,
        val locale: Locale,
        val chimeId: String,
        val chimeTimes: Int = 1,
        val repeat: Int = 1,
        val voiceId: String? = null,
    )

    /** Builds the request with the user's current voice settings and enqueues it. */
    fun say(
        text: String,
        langCode: String = settings.current.language,
        withChime: Boolean = true,
        big: Boolean = false,
        repeat: Int = 1,
        voiceId: String? = null,
    ) {
        val s = settings.current
        enqueue(
            Request(
                text = text,
                locale = Phrases.lang(langCode).locale,
                chimeId = if (withChime) s.chimeId else "none",
                chimeTimes = if (big) 2 else 1,
                repeat = repeat,
                voiceId = voiceId,
            )
        )
    }

    private fun enqueue(req: Request) = worker.execute { speakBlocking(req) }

    private fun speakBlocking(req: Request) {
        val engine = engine()
        val s = settings.current
        val voice = Catalog.voice(req.voiceId ?: s.voiceId)

        // On Android 17+ this is refused (AUDIOFOCUS_REQUEST_FAILED) when PayVani is in the background without
        // the always-on foreground service — see SoundboxService. We still try to play either way.
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .build()
        runCatching { audio.requestAudioFocus(focus) }

        val stream = AudioManager.STREAM_MUSIC
        val oldVol = audio.getStreamVolume(stream)
        val maxVol = audio.getStreamMaxVolume(stream)
        val boosted = s.maxVolume && oldVol < maxVol
        if (boosted) runCatching { audio.setStreamVolume(stream, maxVol, 0) }

        try {
            if (req.chimeId != "none") ChimePlayer.playBlocking(req.chimeId, req.chimeTimes)
            if (engine != null) {
                val locale = if (engine.isLanguageAvailable(req.locale) >= TextToSpeech.LANG_AVAILABLE) req.locale else Locale.forLanguageTag("en-IN")
                engine.language = locale
                engine.setSpeechRate((voice.rate * s.speed).coerceIn(0.4f, 2.2f))
                engine.setPitch(voice.pitch)
                repeat(req.repeat.coerceIn(1, 3)) {
                    val id = UUID.randomUUID().toString()
                    val latch = CountDownLatch(1)
                    synchronized(pending) { pending[id] = latch }
                    val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f) }
                    val result = engine.speak(req.text, TextToSpeech.QUEUE_ADD, params, id)
                    if (result != TextToSpeech.SUCCESS) {
                        // The TTS service died or was switched: rebuild the engine before the next announcement.
                        synchronized(pending) { pending.remove(id) }
                        failed = true
                        lastInit = 0L
                        return@repeat
                    }
                    latch.await(20, TimeUnit.SECONDS)
                    Thread.sleep(250)
                }
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            if (boosted) runCatching { audio.setStreamVolume(stream, oldVol, 0) }
            runCatching { audio.abandonAudioFocusRequest(focus) }
        }
    }

    fun previewChime(id: String) = worker.execute { ChimePlayer.playBlocking(id) }
}
