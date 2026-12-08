package com.vortex.upipaymentannouncer.data

/** A single received payment. Amount is stored in paise to avoid floating point errors. */
data class Payment(
    val id: Long = 0,
    val amountPaise: Long,
    val sender: String?,
    val appPackage: String,
    val appName: String,
    val timestamp: Long,
    val rawText: String = "",
    val note: String = "",
    val favorite: Boolean = false,
    val announced: Boolean = true,
) {
    val rupees: Double get() = amountPaise / 100.0
}
