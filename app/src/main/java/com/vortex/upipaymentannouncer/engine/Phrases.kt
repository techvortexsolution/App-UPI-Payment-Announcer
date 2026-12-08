package com.vortex.upipaymentannouncer.engine

import java.util.Locale

data class Lang(
    val code: String,
    val label: String,
    val native: String,
    val locale: Locale,
    val withSender: String,
    val noSender: String,
    val short: String,
    val viaApp: String,
    val thanks: String,
    val big: String,
    val total: String,
    val target: String,
    val test: String,
    val rupee: String,
    val paise: String,
    val and: String,
)

/** Spoken templates. {amt} = spoken amount, {from} = sender, {app} = app name, {n} = count. */
object Phrases {
    val languages = listOf(
        Lang("en", "English", "English", Locale.forLanguageTag("en-IN"),
            "Received {amt} from {from}", "Received {amt}", "{amt} received", " on {app}",
            "Thank you, visit again!", "Big payment alert!", "Today's total collection is {amt} from {n} payments",
            "Congratulations! Today's target is achieved.", "PayVani is ready. You will hear every payment like this.",
            "rupees", "paise", "and"),
        Lang("hinglish", "Hinglish", "Hinglish", Locale.forLanguageTag("en-IN"),
            "{from} se {amt} mile", "{amt} mile", "{amt} prapt hue", " {app} par",
            "Dhanyavaad, phir aaiye!", "Bada payment aaya!", "Aaj ka total {amt}, {n} payments",
            "Badhai ho! Aaj ka target poora hua.", "PayVani taiyaar hai. Har payment aise sunaai dega.",
            "rupaye", "paise", "aur"),
        Lang("hi", "Hindi", "हिन्दी", Locale.forLanguageTag("hi-IN"),
            "{from} से {amt} प्राप्त हुए", "{amt} प्राप्त हुए", "{amt} मिले", " {app} पर",
            "धन्यवाद, फिर पधारें!", "बड़ा भुगतान आया!", "आज का कुल संग्रह {amt}, {n} भुगतान",
            "बधाई हो! आज का लक्ष्य पूरा हुआ।", "पे वाणी तैयार है। हर भुगतान ऐसे सुनाई देगा।",
            "रुपये", "पैसे", "और"),
        Lang("mr", "Marathi", "मराठी", Locale.forLanguageTag("mr-IN"),
            "{from} कडून {amt} मिळाले", "{amt} मिळाले", "{amt} मिळाले", " {app} वर",
            "धन्यवाद, पुन्हा या!", "मोठे पेमेंट आले!", "आजचे एकूण संकलन {amt}, {n} पेमेंट",
            "अभिनंदन! आजचे लक्ष्य पूर्ण झाले.", "पे वाणी तयार आहे. प्रत्येक पेमेंट असे ऐकू येईल.",
            "रुपये", "पैसे", "आणि"),
        Lang("gu", "Gujarati", "ગુજરાતી", Locale.forLanguageTag("gu-IN"),
            "{from} તરફથી {amt} પ્રાપ્ત થયા", "{amt} પ્રાપ્ત થયા", "{amt} મળ્યા", " {app} પર",
            "આભાર, ફરી પધારજો!", "મોટું પેમેન્ટ આવ્યું!", "આજનું કુલ કલેક્શન {amt}, {n} પેમેન્ટ",
            "અભિનંદન! આજનું લક્ષ્ય પૂર્ણ થયું.", "પે વાણી તૈયાર છે. દરેક પેમેન્ટ આ રીતે સંભળાશે.",
            "રૂપિયા", "પૈસા", "અને"),
        Lang("bn", "Bengali", "বাংলা", Locale.forLanguageTag("bn-IN"),
            "{from} থেকে {amt} পেয়েছেন", "{amt} পেয়েছেন", "{amt} এসেছে", " {app} এ",
            "ধন্যবাদ, আবার আসবেন!", "বড় পেমেন্ট এসেছে!", "আজকের মোট সংগ্রহ {amt}, {n}টি পেমেন্ট",
            "অভিনন্দন! আজকের লক্ষ্য পূরণ হয়েছে।", "পে বাণী প্রস্তুত। প্রতিটি পেমেন্ট এভাবে শুনবেন।",
            "টাকা", "পয়সা", "এবং"),
        Lang("ta", "Tamil", "தமிழ்", Locale.forLanguageTag("ta-IN"),
            "{from} இலிருந்து {amt} பெறப்பட்டது", "{amt} பெறப்பட்டது", "{amt} வந்தது", " {app} மூலம்",
            "நன்றி, மீண்டும் வருக!", "பெரிய தொகை வந்தது!", "இன்றைய மொத்த வசூல் {amt}, {n} பரிவர்த்தனைகள்",
            "வாழ்த்துக்கள்! இன்றைய இலக்கு நிறைவேறியது.", "பே வாணி தயார். ஒவ்வொரு பணமும் இப்படி அறிவிக்கப்படும்.",
            "ரூபாய்", "பைசா", "மற்றும்"),
        Lang("te", "Telugu", "తెలుగు", Locale.forLanguageTag("te-IN"),
            "{from} నుండి {amt} స్వీకరించారు", "{amt} స్వీకరించారు", "{amt} వచ్చాయి", " {app} లో",
            "ధన్యవాదాలు, మళ్ళీ రండి!", "పెద్ద చెల్లింపు వచ్చింది!", "ఈరోజు మొత్తం వసూలు {amt}, {n} చెల్లింపులు",
            "అభినందనలు! ఈరోజు లక్ష్యం పూర్తయింది.", "పే వాణి సిద్ధంగా ఉంది. ప్రతి చెల్లింపు ఇలా వినిపిస్తుంది.",
            "రూపాయలు", "పైసలు", "మరియు"),
        Lang("kn", "Kannada", "ಕನ್ನಡ", Locale.forLanguageTag("kn-IN"),
            "{from} ನಿಂದ {amt} ಸ್ವೀಕರಿಸಲಾಗಿದೆ", "{amt} ಸ್ವೀಕರಿಸಲಾಗಿದೆ", "{amt} ಬಂದಿದೆ", " {app} ನಲ್ಲಿ",
            "ಧನ್ಯವಾದಗಳು, ಮತ್ತೆ ಬನ್ನಿ!", "ದೊಡ್ಡ ಪಾವತಿ ಬಂದಿದೆ!", "ಇಂದಿನ ಒಟ್ಟು ಸಂಗ್ರಹ {amt}, {n} ಪಾವತಿಗಳು",
            "ಅಭಿನಂದನೆಗಳು! ಇಂದಿನ ಗುರಿ ತಲುಪಿದೆ.", "ಪೇ ವಾಣಿ ಸಿದ್ಧವಾಗಿದೆ. ಪ್ರತಿ ಪಾವತಿ ಹೀಗೆ ಕೇಳಿಸುತ್ತದೆ.",
            "ರೂಪಾಯಿ", "ಪೈಸೆ", "ಮತ್ತು"),
        Lang("ml", "Malayalam", "മലയാളം", Locale.forLanguageTag("ml-IN"),
            "{from} ൽ നിന്ന് {amt} ലഭിച്ചു", "{amt} ലഭിച്ചു", "{amt} വന്നു", " {app} വഴി",
            "നന്ദി, വീണ്ടും വരിക!", "വലിയ പേയ്മെന്റ് വന്നു!", "ഇന്നത്തെ ആകെ കളക്ഷൻ {amt}, {n} പേയ്മെന്റുകൾ",
            "അഭിനന്ദനങ്ങൾ! ഇന്നത്തെ ലക്ഷ്യം പൂർത്തിയായി.", "പേ വാണി തയ്യാറാണ്. ഓരോ പേയ്മെന്റും ഇങ്ങനെ കേൾക്കാം.",
            "രൂപ", "പൈസ", "ഒപ്പം"),
        Lang("pa", "Punjabi", "ਪੰਜਾਬੀ", Locale.forLanguageTag("pa-IN"),
            "{from} ਤੋਂ {amt} ਪ੍ਰਾਪਤ ਹੋਏ", "{amt} ਪ੍ਰਾਪਤ ਹੋਏ", "{amt} ਮਿਲੇ", " {app} ਤੇ",
            "ਧੰਨਵਾਦ, ਫਿਰ ਆਉਣਾ!", "ਵੱਡਾ ਭੁਗਤਾਨ ਆਇਆ!", "ਅੱਜ ਦਾ ਕੁੱਲ ਸੰਗ੍ਰਹਿ {amt}, {n} ਭੁਗਤਾਨ",
            "ਵਧਾਈਆਂ! ਅੱਜ ਦਾ ਟੀਚਾ ਪੂਰਾ ਹੋਇਆ।", "ਪੇ ਵਾਣੀ ਤਿਆਰ ਹੈ। ਹਰ ਭੁਗਤਾਨ ਇਸ ਤਰ੍ਹਾਂ ਸੁਣਾਈ ਦੇਵੇਗਾ।",
            "ਰੁਪਏ", "ਪੈਸੇ", "ਅਤੇ"),
        Lang("or", "Odia", "ଓଡ଼ିଆ", Locale.forLanguageTag("or-IN"),
            "{from} ଙ୍କଠାରୁ {amt} ମିଳିଲା", "{amt} ମିଳିଲା", "{amt} ଆସିଲା", " {app} ରେ",
            "ଧନ୍ୟବାଦ, ପୁଣି ଆସନ୍ତୁ!", "ବଡ଼ ପେମେଣ୍ଟ ଆସିଲା!", "ଆଜିର ମୋଟ ସଂଗ୍ରହ {amt}, {n}ଟି ପେମେଣ୍ଟ",
            "ଅଭିନନ୍ଦନ! ଆଜିର ଲକ୍ଷ୍ୟ ପୂରଣ ହେଲା।", "ପେ ବାଣୀ ପ୍ରସ୍ତୁତ। ପ୍ରତ୍ୟେକ ପେମେଣ୍ଟ ଏହିପରି ଶୁଣାଯିବ।",
            "ଟଙ୍କା", "ପଇସା", "ଓ"),
    )

    fun lang(code: String): Lang = languages.firstOrNull { it.code == code } ?: languages.first()

    /** "1 lakh 25 thousand 300" style for English voices; plain digits for regional voices. */
    fun spokenAmount(lang: Lang, paise: Long): String {
        val rupees = paise / 100
        val p = paise % 100
        val number = if (lang.code == "en" || lang.code == "hinglish") indianWords(rupees) else rupees.toString()
        val base = "$number ${lang.rupee}"
        return if (p > 0) "$base ${lang.and} $p ${lang.paise}" else base
    }

    private fun indianWords(n: Long): String {
        if (n < 1_00_000) return n.toString()
        val crore = n / 1_00_00_000
        val lakh = (n % 1_00_00_000) / 1_00_000
        val rest = n % 1_00_000
        return buildList {
            if (crore > 0) add("$crore crore")
            if (lakh > 0) add("$lakh lakh")
            if (rest > 0) add(rest.toString())
        }.joinToString(" ")
    }

    fun payment(
        lang: Lang,
        paise: Long,
        sender: String?,
        appName: String,
        styleId: String,
        includeSender: Boolean,
        shopName: String,
        big: Boolean,
    ): String {
        val amt = spokenAmount(lang, paise)
        val useSender = includeSender && !sender.isNullOrBlank() && styleId != "short"
        val core = when {
            styleId == "short" -> lang.short.replace("{amt}", amt)
            useSender -> lang.withSender.replace("{amt}", amt).replace("{from}", sender!!)
            else -> lang.noSender.replace("{amt}", amt)
        }
        return buildString {
            if (big) append(lang.big).append(' ')
            append(core)
            if (styleId == "detailed" && appName.isNotBlank()) append(lang.viaApp.replace("{app}", appName))
            append('.')
            if (shopName.isNotBlank()) append(' ').append(shopName).append('.')
            if (styleId == "shopkeeper") append(' ').append(lang.thanks)
        }
    }

    fun total(lang: Lang, paise: Long, count: Int): String =
        lang.total.replace("{amt}", spokenAmount(lang, paise)).replace("{n}", count.toString())
}
