package com.vortex.upipaymentannouncer.data

import android.content.Context
import com.vortex.upipaymentannouncer.util.Dates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * In-memory cache of all payments backed by SQLite. All writes go through here.
 *
 * The cache is loaded lazily and synchronously on first use, so the notification listener never sees an
 * empty list right after a cold start (which used to break "today's total" and the daily-target check).
 */
class PaymentRepository(private val context: Context) {
    private val db = PaymentDb(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _payments = MutableStateFlow<List<Payment>>(emptyList())
    val payments: StateFlow<List<Payment>> = _payments.asStateFlow()
    @Volatile private var loaded = false

    init {
        scope.launch { ensureLoaded() }
    }

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (!loaded) {
                _payments.value = db.all()
                loaded = true
            }
        }
    }

    @Synchronized
    private fun reload() {
        _payments.value = db.all()
        loaded = true
    }

    /** Synchronous insert, safe to call from the listener worker thread. */
    @Synchronized
    fun add(p: Payment): Payment {
        ensureLoaded()
        val saved = p.copy(id = db.insert(p))
        _payments.value = (_payments.value + saved).sortedByDescending { it.timestamp }
        return saved
    }

    /**
     * True if this exact payment was already stored: same app, same amount, timestamp within [toleranceMs].
     * Catches UPI apps re-posting / updating the same notification minutes later.
     */
    fun isDuplicate(pkg: String, amountPaise: Long, timestamp: Long, toleranceMs: Long = 3_000L): Boolean {
        ensureLoaded()
        return _payments.value.any {
            it.appPackage == pkg && it.amountPaise == amountPaise && kotlin.math.abs(it.timestamp - timestamp) <= toleranceMs
        }
    }

    fun update(p: Payment) = scope.launch { db.update(p); reload() }
    fun delete(id: Long) = scope.launch { db.delete(id); reload() }
    fun clearAll() = scope.launch { db.clear(); reload() }

    fun todayPayments(now: Long = System.currentTimeMillis()): List<Payment> {
        ensureLoaded()
        val start = Dates.startOfDay(now)
        return _payments.value.filter { it.timestamp >= start }
    }

    fun todayTotalPaise(): Long = todayPayments().sumOf { it.amountPaise }

    /** Writes a CSV file into cache and returns it for sharing. */
    fun exportCsv(list: List<Payment> = _payments.value): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(dir, "payvani_payments_$stamp.csv")
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        file.bufferedWriter().use { w ->
            w.write("Date,Amount (INR),Sender,App,Note,Favourite\n")
            list.forEach { p ->
                w.write(
                    listOf(
                        fmt.format(Date(p.timestamp)),
                        "%.2f".format(Locale.US, p.rupees),
                        p.sender.orEmpty(),
                        p.appName,
                        p.note,
                        if (p.favorite) "yes" else "",
                    ).joinToString(",") { csv(it) } + "\n"
                )
            }
        }
        return file
    }

    /** Quotes CSV cells and neutralises spreadsheet formulas (CSV injection) in sender names / notes. */
    private fun csv(raw: String): String {
        val s = if (raw.isNotEmpty() && raw[0] in "=+-@\t\r") "'$raw" else raw
        return if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }
}
