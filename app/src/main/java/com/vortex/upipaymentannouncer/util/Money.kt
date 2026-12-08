package com.vortex.upipaymentannouncer.util

object Money {
    /** ₹1,25,000 or ₹1,250.50 with Indian digit grouping. */
    fun format(paise: Long, showPaise: Boolean = true): String {
        val neg = paise < 0
        val abs = kotlin.math.abs(paise)
        val rupees = abs / 100
        val p = abs % 100
        val s = rupees.toString()
        val grouped = if (s.length <= 3) s else {
            val last3 = s.takeLast(3)
            val rest = s.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
            "$rest,$last3"
        }
        val body = if (showPaise && p != 0L) "$grouped.%02d".format(p) else grouped
        return (if (neg) "-₹" else "₹") + body
    }

    /** ₹1.2L, ₹3.4K, ₹2.1Cr for chart labels. */
    fun compact(paise: Long): String {
        val r = paise / 100.0
        return when {
            r >= 1_00_00_000 -> "₹%.1fCr".format(r / 1_00_00_000)
            r >= 1_00_000 -> "₹%.1fL".format(r / 1_00_000)
            r >= 1_000 -> "₹%.1fK".format(r / 1_000)
            else -> "₹" + r.toLong()
        }
    }
}
