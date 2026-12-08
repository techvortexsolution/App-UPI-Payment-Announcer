package com.vortex.upipaymentannouncer.engine

import java.math.BigDecimal
import java.util.Locale

data class ParsedPayment(val amountPaise: Long, val sender: String?)

/**
 * Pure-Kotlin parser that turns UPI app notification text into a credit event.
 * Designed to be strict: it must find a credit keyword, must NOT find a debit/promo keyword,
 * and must find a rupee amount (Indian digit grouping like 1,00,000.50 supported).
 */
object PaymentParser {

    private val CREDIT = listOf(
        "received", "credited", "paid you", "sent you", "has sent", "deposited", "added to your",
        "money in", "ne aapko", "aapko", " mile", "प्राप्त", "मिले", "जमा", "मिळाले", "theke", "nundi",
        "avarinda", "il ninnu", "pasethi", "kadun", "idamirundhu", " ton ", "পেয়েছেন", "பெறப்பட்டது",
        "స్వీకరించారు", "ಸ್ವೀಕರಿಸ", "ലഭിച്ചു", "પ્રાપ્ત", "ਪ੍ਰਾਪਤ", "ମିଳିଲା",
    )

    private val REJECT = listOf(
        "debited", "sent to", "paid to", "you paid", "you sent", "payment to", "transferred to",
        "request", "collect request", "failed", "declined", "unsuccessful", "cashback", "reward", "offer",
        "recharge", "bill", "due", "reminder", "otp", "scratch", "voucher", "coupon", "loan", "emi",
        "autopay", "mandate", "spent", "withdrawn", "refund", "won ", "bonus", "invite", "referral",
        "pay now", "expire", "balance is", "statement",
    )

    private val AMOUNT_PREFIX = Regex("""(?:₹|\brs\.?|\binr)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    private val AMOUNT_SUFFIX = Regex("""\b([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:rupees|rupaye|rs\b|/-)""", RegexOption.IGNORE_CASE)

    private const val NAME = """([\p{L}][\p{L}\p{M} .'&-]{0,40}?)"""
    private val STOP = """(?=\s+(?:on|via|to|in|at|using|through|for|upi|ref|is|has|with|and)\b|\s*[.|,!:;()\n]|\s*$)"""

    private val SENDER_PATTERNS = listOf(
        Regex("""\bfrom\s+$NAME$STOP""", RegexOption.IGNORE_CASE),
        Regex("""^$NAME\s+(?:has\s+)?(?:sent|paid)\s+you\b""", RegexOption.IGNORE_CASE),
        Regex("""^$NAME\s+ne\s+aapko\b""", RegexOption.IGNORE_CASE),
        Regex("""\baapko\s+$NAME\s+se\b""", RegexOption.IGNORE_CASE),
        Regex("""^Apni\s+$NAME\s+theke\b""", RegexOption.IGNORE_CASE),
        Regex("""^Meeru\s+$NAME\s+nundi\b""", RegexOption.IGNORE_CASE),
        Regex("""^Neevu\s+$NAME\s+avarinda\b""", RegexOption.IGNORE_CASE),
        Regex("""^Ningalkku\s+$NAME\s+il\s+ninnu\b""", RegexOption.IGNORE_CASE),
        Regex("""^Tamne\s+$NAME\s+pasethi\b""", RegexOption.IGNORE_CASE),
        Regex("""^Tuhanu\s+$NAME\s+ton\b""", RegexOption.IGNORE_CASE),
        Regex("""^Tumhala\s+$NAME\s+kadun\b""", RegexOption.IGNORE_CASE),
        Regex("""^$NAME-idamirundhu\b""", RegexOption.IGNORE_CASE),
        Regex("""^$NAME\s+से\s"""),
    )

    private val GENERIC_SENDERS = setOf(
        "you", "your", "your bank", "bank", "upi", "a customer", "customer", "unknown", "someone",
        "your account", "account", "paytm", "phonepe", "google pay", "gpay", "bhim", "navi", "a friend",
    )

    fun parse(title: String?, text: String?, bigText: String? = null): ParsedPayment? {
        val segments = listOfNotNull(title, bigText?.takeIf { it.isNotBlank() } ?: text)
            .map(::normalize)
            .filter { it.isNotBlank() }
        if (segments.isEmpty()) return null
        val joined = segments.joinToString(" | ")
        val lower = joined.lowercase(Locale.ROOT)

        if (REJECT.any { lower.contains(it) }) return null
        if (CREDIT.none { lower.contains(it) }) return null

        val amount = segments.firstNotNullOfOrNull { findAmount(it) } ?: return null
        if (amount <= 0 || amount > 10_00_00_000_00L) return null

        val sender = segments.firstNotNullOfOrNull { findSender(it) }
        return ParsedPayment(amount, sender)
    }

    private fun normalize(s: String) = s
        .replace(' ', ' ')
        .replace(' ', ' ')
        .replace("₹", "₹")
        .replace(Regex("""\s+"""), " ")
        .trim()

    internal fun findAmount(s: String): Long? {
        val m = AMOUNT_PREFIX.find(s) ?: AMOUNT_SUFFIX.find(s) ?: return null
        return toPaise(m.groupValues[1])
    }

    internal fun toPaise(raw: String): Long? = runCatching {
        BigDecimal(raw.replace(",", "").trimEnd('.')).movePointRight(2).toLong()
    }.getOrNull()

    internal fun findSender(s: String): String? {
        for (p in SENDER_PATTERNS) {
            val m = p.find(s) ?: continue
            val cleaned = clean(m.groupValues[1]) ?: continue
            return cleaned
        }
        return null
    }

    private fun clean(raw: String): String? {
        var name = raw.trim().trim('.', ',', '-', ':', '\'', ' ')
        if (name.length < 2 || name.contains('@') || name.contains('₹')) return null
        if (name.count { it.isDigit() } > 2) return null
        if (name.lowercase(Locale.ROOT) in GENERIC_SENDERS) return null
        if (name.length > 32) name = name.take(32).substringBeforeLast(' ')
        // "RAHUL KUMAR" -> "Rahul Kumar" so TTS pronounces it as a name.
        if (name == name.uppercase(Locale.ROOT) && name.any { it in 'A'..'Z' }) {
            name = name.lowercase(Locale.ROOT).split(' ').joinToString(" ") { w ->
                w.replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
        }
        return name
    }
}
