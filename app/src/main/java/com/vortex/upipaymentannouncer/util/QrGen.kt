package com.vortex.upipaymentannouncer.util

import android.graphics.Bitmap
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrGen {
    /** Standard UPI deep link understood by every UPI app. PayVani never processes the payment itself. */
    fun upiUri(vpa: String, name: String, amountRupees: String?, note: String?): String {
        val b = Uri.Builder().scheme("upi").authority("pay")
            .appendQueryParameter("pa", vpa.trim())
            .appendQueryParameter("pn", name.trim().ifBlank { "Merchant" })
            .appendQueryParameter("cu", "INR")
        amountRupees?.trim()?.takeIf { it.isNotEmpty() && it.toDoubleOrNull()?.let { a -> a > 0 } == true }
            ?.let { b.appendQueryParameter("am", "%.2f".format(java.util.Locale.US, it.toDouble())) }
        note?.trim()?.takeIf { it.isNotEmpty() }?.let { b.appendQueryParameter("tn", it) }
        return b.build().toString()
    }

    fun isValidVpa(v: String) = Regex("""^[a-zA-Z0-9.\-_]{2,256}@[a-zA-Z][a-zA-Z0-9.]{1,64}$""").matches(v.trim())

    fun bitmap(content: String, size: Int = 720, fg: Int = 0xFF111111.toInt(), bg: Int = 0xFFFFFFFF.toInt()): Bitmap {
        val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 1)
        val m = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val px = IntArray(size * size) { i -> if (m.get(i % size, i / size)) fg else bg }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
    }
}
