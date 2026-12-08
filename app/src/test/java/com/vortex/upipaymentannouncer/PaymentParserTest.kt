package com.vortex.upipaymentannouncer

import com.vortex.upipaymentannouncer.engine.PaymentParser
import com.vortex.upipaymentannouncer.engine.Phrases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentParserTest {

    private fun ok(title: String?, text: String?, paise: Long, sender: String?) {
        val p = PaymentParser.parse(title, text)
        requireNotNull(p) { "expected a payment for '$title' / '$text'" }
        assertEquals(paise, p.amountPaise)
        assertEquals(sender, p.sender)
    }

    private fun no(title: String?, text: String?) = assertNull(PaymentParser.parse(title, text))

    @Test fun gpaySentYou() = ok("Rahul Sharma sent you ₹1,250", "Tap to view", 125000, "Rahul Sharma")
    @Test fun gpayPaidYou() = ok("Anita paid you ₹40.50", null, 4050, "Anita")
    @Test fun phonepeReceivedFrom() = ok("Money received", "Received ₹50 from RAHUL KUMAR", 5000, "Rahul Kumar")
    @Test fun lakhFormatting() = ok("Payment received", "₹1,00,000.50 received from Anita via UPI", 10000050, "Anita")
    @Test fun paytmRs() = ok("Paytm", "Rs. 99 received in your Paytm account from Suresh", 9900, "Suresh")
    @Test fun hinglishNeAapko() = ok("Rahul ne aapko ₹20 bheje", null, 2000, "Rahul")
    @Test fun hinglishAapkoSe() = ok("Aapko Priya se ₹300 mile", null, 30000, "Priya")
    @Test fun teluguTransliterated() = ok("Meeru Ravi nundi ₹150 pondaru", null, 15000, "Ravi")
    @Test fun creditedNoSender() = ok("₹200 credited to your account", "UPI Ref 123456", 20000, null)
    @Test fun vpaSenderDropped() = ok("Received Rs 2500.00 from rahul@okaxis", null, 250000, null)
    @Test fun inrPrefix() = ok("Payment received", "INR 75 received from Mohan on BHIM", 7500, "Mohan")
    @Test fun rupeesSuffix() = ok("BharatPe", "350 rupees received from Kiran", 35000, "Kiran")
    @Test fun hindiScript() = ok("राहुल से ₹500 प्राप्त हुए", null, 50000, "राहुल")

    @Test fun debitIgnored() = no("Paid ₹500 to Rahul", "Payment successful")
    @Test fun youSentIgnored() = no("You sent ₹50 to Rahul", null)
    @Test fun cashbackIgnored() = no("Cashback of ₹10 received", null)
    @Test fun requestIgnored() = no("Rahul requested ₹200", "Pay now")
    @Test fun debitedIgnored() = no("₹300 debited from A/c XX12", null)
    @Test fun offerIgnored() = no("Get ₹100 cashback on your first recharge", null)
    @Test fun noAmountIgnored() = no("Money received", "Tap to see details")
    @Test fun unrelatedIgnored() = no("Your order has shipped", "Arriving tomorrow")

    @Test fun spokenAmountEnglishLakh() {
        assertEquals("1 lakh 25000 rupees", Phrases.spokenAmount(Phrases.lang("en"), 12500000))
        assertEquals("250 rupees and 50 paise", Phrases.spokenAmount(Phrases.lang("en"), 25050))
    }

    @Test fun phraseStyles() {
        val en = Phrases.lang("en")
        assertEquals("Received 250 rupees from Rahul.", Phrases.payment(en, 25000, "Rahul", "PhonePe", "classic", true, "", false))
        assertEquals("250 rupees received.", Phrases.payment(en, 25000, "Rahul", "PhonePe", "short", true, "", false))
        assertEquals("Received 250 rupees from Rahul on PhonePe.", Phrases.payment(en, 25000, "Rahul", "PhonePe", "detailed", true, "", false))
        assertEquals(
            "Big payment alert! Received 250 rupees. Star Cafe. Thank you, visit again!",
            Phrases.payment(en, 25000, "Rahul", "PhonePe", "shopkeeper", false, "Star Cafe", true),
        )
    }
}
