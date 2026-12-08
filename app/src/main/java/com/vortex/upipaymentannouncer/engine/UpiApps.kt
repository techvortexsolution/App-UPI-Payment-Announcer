package com.vortex.upipaymentannouncer.engine

import androidx.compose.ui.graphics.Color

data class UpiApp(val pkg: String, val name: String, val short: String, val color: Long)

/**
 * Allow-list of apps whose notifications are inspected. Notifications from any other
 * package are ignored immediately and never stored (privacy + Play policy).
 * Names are written as plain text; PayVani is not affiliated with any of them.
 */
object UpiApps {
    const val DEMO_PKG = "payvani.demo"

    val all = listOf(
        UpiApp("com.google.android.apps.nbu.paisa.user", "Google Pay", "G", 0xFF1A73E8),
        UpiApp("com.google.android.apps.nbu.paisa.merchant", "Google Pay for Business", "GB", 0xFF34A853),
        UpiApp("com.phonepe.app", "PhonePe", "Pe", 0xFF5F259F),
        UpiApp("com.phonepe.app.business", "PhonePe Business", "PB", 0xFF6739B7),
        UpiApp("net.one97.paytm", "Paytm", "P", 0xFF00BAF2),
        UpiApp("com.paytm.business", "Paytm for Business", "PF", 0xFF002E6E),
        UpiApp("in.org.npci.upiapp", "BHIM", "B", 0xFFF57C00),
        UpiApp("com.naviapp", "Navi", "N", 0xFF0F9D58),
        UpiApp("com.dreamplug.androidapp", "CRED", "C", 0xFF212121),
        UpiApp("com.mobikwik_new", "MobiKwik", "M", 0xFF2C7BE5),
        UpiApp("in.amazon.mShop.android.shopping", "Amazon Pay", "A", 0xFFFF9900),
        UpiApp("com.bharatpe.app", "BharatPe", "BP", 0xFF00B4A0),
        UpiApp("money.super.payments", "super.money", "S", 0xFF7B2FF7),
        UpiApp("com.freecharge.android", "Freecharge", "F", 0xFFF26722),
        UpiApp("com.myairtelapp", "Airtel Thanks", "Ai", 0xFFE40000),
        UpiApp("com.nextbillion.groww", "Groww", "Gr", 0xFF00B386),
        UpiApp("indwin.c3.shareapp", "slice", "sl", 0xFF8C3CFF),
        UpiApp("com.sbi.lotusintouch", "SBI YONO", "Y", 0xFF280071),
    )

    private val byPkg = all.associateBy { it.pkg }

    fun find(pkg: String): UpiApp? = byPkg[pkg] ?: if (pkg == DEMO_PKG) UpiApp(DEMO_PKG, "Demo", "D", 0xFF9E9E9E) else null

    fun colorOf(pkg: String): Color = Color(find(pkg)?.color ?: 0xFF607D8B)
    fun shortOf(pkg: String): String = find(pkg)?.short ?: "₹"
}
