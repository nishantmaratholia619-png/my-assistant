package com.example.myassistant

import java.util.Locale

/** A language the user can pick. To add one: add it here, and add its words and replies below. */
data class Lang(val label: String, val tag: String) {
    val code: String get() = tag.substringBefore('-')
}

val LANGUAGES = listOf(
    Lang("हिन्दी (Hindi)", "hi-IN"),
    Lang("English (India)", "en-IN"),
    Lang("मराठी (Marathi)", "mr-IN"),
    Lang("বাংলা (Bengali)", "bn-IN"),
    Lang("தமிழ் (Tamil)", "ta-IN"),
    Lang("తెలుగు (Telugu)", "te-IN"),
    Lang("ગુજરાતી (Gujarati)", "gu-IN"),
    Lang("ಕನ್ನಡ (Kannada)", "kn-IN"),
    Lang("മലയാളം (Malayalam)", "ml-IN"),
    Lang("ਪੰਜਾਬੀ (Punjabi)", "pa-IN"),
    Lang("اردو (Urdu)", "ur-IN")
)

/** Everything the assistant can say. */
enum class Msg {
    YES, DIDNT_CATCH, NEED_MIC, NEED_CONTACTS, ALARM_ASK, ALARM_DONE, FAIL,
    CALL_WHO, CONTACT_NOT_FOUND, CALLING, OPEN_WHICH, OPENING, APP_NOT_FOUND,
    TIME_IS, SEARCHING
}

/**
 * Words used to understand commands in one language.
 * An entry starting with "=" must match a whole word; any other entry matches as part of a word
 * (needed for languages that attach endings to words).
 */
class Words(
    val alarm: List<String>,
    val call: List<String>,
    val open: List<String>,
    val time: List<String>,
    val pm: List<String>,
    val fillers: Set<String>
) {
    companion object {
        fun matches(entry: String, lower: String, tokens: Set<String>): Boolean =
            if (entry.startsWith("=")) entry.substring(1) in tokens else lower.contains(entry)

        fun has(entries: List<String>, lower: String, tokens: Set<String>): Boolean =
            entries.any { matches(it, lower, tokens) }
    }
}

object Lexicon {

    // English words work in every language, because people mix them in all the time.
    private val EN = Words(
        alarm = listOf("alarm"),
        call = listOf("=call", "=calling", "=dial", "=dialing"),
        open = listOf("=open", "=launch"),
        time = listOf("=time"),
        pm = listOf("pm", "p.m", "evening", "night", "afternoon"),
        fillers = setOf(
            "please", "plz", "to", "for", "the", "a", "an", "at", "set", "do", "me", "my", "on",
            "up", "can", "you", "could", "would", "now", "hey", "ok", "okay",
            "alarm", "call", "calling", "dial", "dialing", "open", "launch"
        )
    )

    private val NATIVE: Map<String, Words> = mapOf(
        "hi" to Words(
            alarm = listOf("अलार्म", "अलारम", "अलाराम"),
            call = listOf("=कॉल", "=काल", "डायल", "मिलाओ", "फोन लगा", "फोन कर"),
            open = listOf("खोल", "ओपन", "kholo"),
            time = listOf("समय", "टाइम", "कितने बजे", "बजे हैं"),
            pm = listOf("शाम", "रात", "दोपहर"),
            fillers = setOf(
                "को", "करो", "कर", "लगाओ", "लगा", "दो", "दीजिए", "प्लीज", "जी", "का", "की", "के",
                "में", "पर", "कृपया", "मुझे", "मेरे", "मेरा", "मेरी", "एक", "ज़रा", "जरा", "बजे",
                "ko", "karo", "kar", "lagao", "laga", "ka", "ki", "ke", "me", "mein", "pe", "par",
                "baje", "mujhe", "mera", "meri", "dijiye", "kholo"
            )
        ),
        "mr" to Words(
            alarm = listOf("अलार्म", "गजर"),
            call = listOf("=कॉल", "डायल", "फोन लाव", "फोन कर"),
            open = listOf("उघड", "ओपन"),
            time = listOf("वेळ", "वाजले", "टाइम"),
            pm = listOf("संध्याकाळ", "सायंकाळ", "रात्री", "दुपारी", "रात"),
            fillers = setOf(
                "ला", "ना", "कर", "करा", "लावा", "लाव", "द्या", "दे", "मला", "माझ्या", "माझा",
                "माझी", "कृपया", "प्लीज", "चा", "ची", "चे", "ठेव", "वाजता", "वाजताचा", "वाजताची"
            )
        ),
        "bn" to Words(
            alarm = listOf("অ্যালার", "এলার", "অ্যালারাম"),
            call = listOf("=কল", "কল কর", "কল দ", "ফোন কর", "ফোন লাগা", "ডায়াল"),
            open = listOf("খোল", "খুলুন", "খুলে", "ওপেন"),
            time = listOf("সময়", "টাইম", "কয়টা", "কটা বাজে"),
            pm = listOf("বিকাল", "বিকেল", "সন্ধ্যা", "রাত", "দুপুর"),
            fillers = setOf(
                "কে", "কর", "করো", "করুন", "দাও", "দিন", "প্লিজ", "আমার", "একটা", "এখন", "এর"
            )
        ),
        "ta" to Words(
            alarm = listOf("அலாரம்", "அலாரத்", "அலாரங்"),
            call = listOf("=கால்", "அழை", "கால் செய்", "கால் பண்ணு", "போன் செய்", "போன் பண்ணு", "டயல்"),
            open = listOf("திற", "ஓபன்", "ஓப்பன்"),
            time = listOf("நேரம்", "டைம்", "மணி என்ன", "மணி எத்தனை"),
            pm = listOf("மாலை", "இரவு", "மதியம்", "பிற்பகல்"),
            fillers = setOf(
                "ஐ", "க்கு", "செய்", "செய்யவும்", "பண்ணு", "பண்ணுங்க", "வை", "வைக்கவும்",
                "எனக்கு", "என்", "தயவுசெய்து", "ப்ளீஸ்", "ஒரு", "மணிக்கு"
            )
        ),
        "te" to Words(
            alarm = listOf("అలారం", "అలారమ్"),
            call = listOf("=కాల్", "కాల్ చే", "కాల్ చెయ్", "ఫోన్ చే", "డయల్"),
            open = listOf("తెరువ", "తెరవ", "తెర", "ఓపెన్"),
            time = listOf("సమయం", "టైమ్", "టైం", "ఎన్ని గంటలు", "గంటలు ఎంత"),
            pm = listOf("సాయంత్రం", "రాత్రి", "మధ్యాహ్నం"),
            fillers = setOf(
                "కి", "కు", "ని", "చేయి", "చెయ్యి", "చేయండి", "పెట్టు", "పెట్టండి", "నాకు",
                "దయచేసి", "ప్లీజ్", "ఒక", "గంటకు"
            )
        ),
        "gu" to Words(
            alarm = listOf("અલાર્મ", "એલાર્મ", "અલાર્"),
            call = listOf("=કોલ", "=કૉલ", "કોલ કર", "કૉલ કર", "ફોન કર", "ડાયલ"),
            open = listOf("ખોલ", "ઓપન"),
            time = listOf("સમય", "ટાઇમ", "ટાઈમ", "કેટલા વાગ્યા"),
            pm = listOf("સાંજ", "રાત", "બપોર"),
            fillers = setOf(
                "ને", "કરો", "કર", "મૂકો", "મૂક", "લગાવો", "મને", "મારા", "મારી", "કૃપા", "પ્લીઝ",
                "એક", "વાગ્યાનો", "વાગ્યા"
            )
        ),
        "kn" to Words(
            alarm = listOf("ಅಲಾರಂ", "ಅಲಾರಾಂ", "ಅಲಾರ್ಮ್", "ಅಲಾರ"),
            call = listOf("=ಕಾಲ್", "ಕಾಲ್ ಮಾಡ", "ಕರೆ ಮಾಡ", "ಕರೆಮಾಡ", "ಫೋನ್ ಮಾಡ", "ಡಯಲ್"),
            open = listOf("ತೆರೆ", "ಓಪನ್"),
            time = listOf("ಸಮಯ", "ಟೈಮ್", "ಟೈಂ", "ಎಷ್ಟು ಗಂಟೆ"),
            pm = listOf("ಸಂಜೆ", "ರಾತ್ರಿ", "ಮಧ್ಯಾಹ್ನ"),
            fillers = setOf(
                "ಗೆ", "ಅನ್ನು", "ಮಾಡು", "ಮಾಡಿ", "ಹಾಕು", "ಹಾಕಿ", "ಇಡು", "ನನಗೆ", "ದಯವಿಟ್ಟು",
                "ಪ್ಲೀಸ್", "ಒಂದು", "ಗಂಟೆಗೆ"
            )
        ),
        "ml" to Words(
            alarm = listOf("അലാറം", "അലാറ"),
            call = listOf("=കോൾ", "കോൾ ചെയ്യ", "വിളി", "ഫോൺ ചെയ്യ", "ഡയൽ"),
            open = listOf("തുറക്ക", "തുറന്ന", "ഓപ്പൺ"),
            time = listOf("സമയം", "ടൈം", "എത്ര മണി"),
            pm = listOf("വൈകുന്നേരം", "രാത്രി", "ഉച്ച", "ഉച്ചയ്ക്ക്"),
            fillers = setOf(
                "ന്", "നെ", "ചെയ്യൂ", "ചെയ്യുക", "വെക്കൂ", "വെക്കുക", "എനിക്ക്", "ദയവായി",
                "പ്ലീസ്", "ഒരു", "മണിക്ക്"
            )
        ),
        "pa" to Words(
            alarm = listOf("ਅਲਾਰਮ"),
            call = listOf("=ਕਾਲ", "ਕਾਲ ਕਰ", "ਫ਼ੋਨ ਕਰ", "ਫੋਨ ਕਰ", "ਫੋਨ ਲਾ", "ਡਾਇਲ"),
            open = listOf("ਖੋਲ", "ਓਪਨ"),
            time = listOf("ਸਮਾਂ", "ਟਾਈਮ", "ਕਿੰਨੇ ਵਜੇ"),
            pm = listOf("ਸ਼ਾਮ", "ਰਾਤ", "ਦੁਪਹਿਰ"),
            fillers = setOf(
                "ਨੂੰ", "ਕਰੋ", "ਕਰ", "ਲਗਾ", "ਲਗਾਓ", "ਲਾ", "ਮੈਨੂੰ", "ਮੇਰਾ", "ਮੇਰੀ", "ਕਿਰਪਾ", "ਪਲੀਜ਼",
                "ਇੱਕ", "ਵਜੇ", "ਦਾ", "ਦੀ"
            )
        ),
        "ur" to Words(
            alarm = listOf("الارم"),
            call = listOf("=کال", "کال کر", "فون کر", "فون ملا", "ڈائل"),
            open = listOf("کھول", "اوپن"),
            time = listOf("وقت", "ٹائم", "کتنے بجے"),
            pm = listOf("شام", "رات", "دوپہر"),
            fillers = setOf(
                "کو", "کرو", "کریں", "کر", "لگاؤ", "لگا", "دو", "دیں", "مجھے", "میرا", "میری",
                "براہ", "کرم", "پلیز", "ایک", "بجے", "کا", "کی"
            )
        )
    )

    /** Words for a language code, with English words always added. */
    fun words(code: String): Words {
        val n = NATIVE[code] ?: return EN
        return Words(
            alarm = n.alarm + EN.alarm,
            call = n.call + EN.call,
            open = n.open + EN.open,
            time = n.time + EN.time,
            pm = n.pm + EN.pm,
            fillers = n.fillers + EN.fillers
        )
    }

    private val REPLIES: Map<String, Map<Msg, String>> = mapOf(
        "en" to mapOf(
            Msg.YES to "Yes, I'm listening",
            Msg.DIDNT_CATCH to "Sorry, I didn't catch that. Please try again.",
            Msg.NEED_MIC to "I need microphone permission to listen",
            Msg.NEED_CONTACTS to "Please allow contacts access, then say it again",
            Msg.ALARM_ASK to "What time should I set the alarm for?",
            Msg.ALARM_DONE to "Done, alarm set for %s",
            Msg.FAIL to "Sorry, I couldn't do that",
            Msg.CALL_WHO to "Who should I call?",
            Msg.CONTACT_NOT_FOUND to "I couldn't find %s in your contacts",
            Msg.CALLING to "Calling %s",
            Msg.OPEN_WHICH to "Which app should I open?",
            Msg.OPENING to "Opening %s",
            Msg.APP_NOT_FOUND to "I couldn't find an app called %s",
            Msg.TIME_IS to "The time is %s",
            Msg.SEARCHING to "Searching for %s"
        ),
        "hi" to mapOf(
            Msg.YES to "जी, बोलिए",
            Msg.DIDNT_CATCH to "माफ़ कीजिए, समझ नहीं आया। कृपया फिर से बोलिए।",
            Msg.NEED_MIC to "सुनने के लिए मुझे माइक की अनुमति चाहिए",
            Msg.NEED_CONTACTS to "कृपया कॉन्टैक्ट की अनुमति दीजिए, फिर दोबारा बोलिए",
            Msg.ALARM_ASK to "किस समय का अलार्म लगाऊँ?",
            Msg.ALARM_DONE to "ठीक है, %s का अलार्म लगा दिया",
            Msg.FAIL to "माफ़ कीजिए, मैं ये नहीं कर पाया",
            Msg.CALL_WHO to "किसे कॉल करूँ?",
            Msg.CONTACT_NOT_FOUND to "आपके कॉन्टैक्ट में %s नहीं मिला",
            Msg.CALLING to "%s को कॉल लगा रहा हूँ",
            Msg.OPEN_WHICH to "कौन सा ऐप खोलूँ?",
            Msg.OPENING to "%s खोल रहा हूँ",
            Msg.APP_NOT_FOUND to "%s नाम का ऐप नहीं मिला",
            Msg.TIME_IS to "अभी समय है %s",
            Msg.SEARCHING to "%s खोज रहा हूँ"
        ),
        "mr" to mapOf(
            Msg.YES to "हो, बोला",
            Msg.DIDNT_CATCH to "माफ करा, मला समजले नाही. कृपया पुन्हा बोला.",
            Msg.NEED_MIC to "ऐकण्यासाठी मला मायक्रोफोनची परवानगी हवी आहे",
            Msg.NEED_CONTACTS to "कृपया कॉन्टॅक्ट्सची परवानगी द्या, मग पुन्हा बोला",
            Msg.ALARM_ASK to "किती वाजताचा अलार्म लावू?",
            Msg.ALARM_DONE to "ठीक आहे, %s चा अलार्म लावला",
            Msg.FAIL to "माफ करा, मला ते करता आले नाही",
            Msg.CALL_WHO to "कोणाला कॉल करू?",
            Msg.CONTACT_NOT_FOUND to "तुमच्या कॉन्टॅक्ट्समध्ये %s सापडले नाही",
            Msg.CALLING to "%s ला कॉल करत आहे",
            Msg.OPEN_WHICH to "कोणते ॲप उघडू?",
            Msg.OPENING to "%s उघडत आहे",
            Msg.APP_NOT_FOUND to "%s नावाचे ॲप सापडले नाही",
            Msg.TIME_IS to "आत्ता वेळ आहे %s",
            Msg.SEARCHING to "%s शोधत आहे"
        ),
        "bn" to mapOf(
            Msg.YES to "হ্যাঁ, বলুন",
            Msg.DIDNT_CATCH to "দুঃখিত, বুঝতে পারিনি। আবার বলুন।",
            Msg.NEED_MIC to "শোনার জন্য আমার মাইক্রোফোনের অনুমতি দরকার",
            Msg.NEED_CONTACTS to "অনুগ্রহ করে কন্টাক্টের অনুমতি দিন, তারপর আবার বলুন",
            Msg.ALARM_ASK to "কটার অ্যালার্ম সেট করব?",
            Msg.ALARM_DONE to "ঠিক আছে, %s-এর অ্যালার্ম সেট করেছি",
            Msg.FAIL to "দুঃখিত, আমি এটা করতে পারিনি",
            Msg.CALL_WHO to "কাকে কল করব?",
            Msg.CONTACT_NOT_FOUND to "আপনার কন্টাক্টে %s খুঁজে পাইনি",
            Msg.CALLING to "%s-কে কল করছি",
            Msg.OPEN_WHICH to "কোন অ্যাপ খুলব?",
            Msg.OPENING to "%s খুলছি",
            Msg.APP_NOT_FOUND to "%s নামের কোনো অ্যাপ পাইনি",
            Msg.TIME_IS to "এখন সময় %s",
            Msg.SEARCHING to "%s খুঁজছি"
        ),
        "ta" to mapOf(
            Msg.YES to "சொல்லுங்கள், கேட்கிறேன்",
            Msg.DIDNT_CATCH to "மன்னிக்கவும், புரியவில்லை. மீண்டும் சொல்லுங்கள்.",
            Msg.NEED_MIC to "கேட்க எனக்கு மைக்ரோஃபோன் அனுமதி தேவை",
            Msg.NEED_CONTACTS to "தயவுசெய்து தொடர்புகளுக்கான அனுமதி வழங்கி, மீண்டும் சொல்லுங்கள்",
            Msg.ALARM_ASK to "எத்தனை மணிக்கு அலாரம் வைக்கட்டும்?",
            Msg.ALARM_DONE to "சரி, %s க்கு அலாரம் வைத்துவிட்டேன்",
            Msg.FAIL to "மன்னிக்கவும், என்னால் அதைச் செய்ய முடியவில்லை",
            Msg.CALL_WHO to "யாரை அழைக்கட்டும்?",
            Msg.CONTACT_NOT_FOUND to "உங்கள் தொடர்புகளில் %s கிடைக்கவில்லை",
            Msg.CALLING to "%s ஐ அழைக்கிறேன்",
            Msg.OPEN_WHICH to "எந்த ஆப்பைத் திறக்கட்டும்?",
            Msg.OPENING to "%s ஐத் திறக்கிறேன்",
            Msg.APP_NOT_FOUND to "%s என்ற ஆப் கிடைக்கவில்லை",
            Msg.TIME_IS to "இப்போது நேரம் %s",
            Msg.SEARCHING to "%s ஐத் தேடுகிறேன்"
        ),
        "te" to mapOf(
            Msg.YES to "చెప్పండి, వింటున్నాను",
            Msg.DIDNT_CATCH to "క్షమించండి, అర్థం కాలేదు. దయచేసి మళ్లీ చెప్పండి.",
            Msg.NEED_MIC to "వినడానికి నాకు మైక్రోఫోన్ అనుమతి కావాలి",
            Msg.NEED_CONTACTS to "దయచేసి కాంటాక్ట్స్ అనుమతి ఇచ్చి, మళ్లీ చెప్పండి",
            Msg.ALARM_ASK to "ఎన్ని గంటలకు అలారం పెట్టాలి?",
            Msg.ALARM_DONE to "సరే, %s కి అలారం పెట్టాను",
            Msg.FAIL to "క్షమించండి, నేను అది చేయలేకపోయాను",
            Msg.CALL_WHO to "ఎవరికి కాల్ చేయాలి?",
            Msg.CONTACT_NOT_FOUND to "మీ కాంటాక్ట్స్‌లో %s కనిపించలేదు",
            Msg.CALLING to "%s కి కాల్ చేస్తున్నాను",
            Msg.OPEN_WHICH to "ఏ యాప్ తెరవాలి?",
            Msg.OPENING to "%s తెరుస్తున్నాను",
            Msg.APP_NOT_FOUND to "%s అనే యాప్ కనిపించలేదు",
            Msg.TIME_IS to "ఇప్పుడు సమయం %s",
            Msg.SEARCHING to "%s కోసం వెతుకుతున్నాను"
        ),
        "gu" to mapOf(
            Msg.YES to "હા, બોલો",
            Msg.DIDNT_CATCH to "માફ કરજો, સમજાયું નહીં. કૃપા કરીને ફરી બોલો.",
            Msg.NEED_MIC to "સાંભળવા માટે મને માઇક્રોફોનની પરવાનગી જોઈએ",
            Msg.NEED_CONTACTS to "કૃપા કરીને કોન્ટેક્ટ્સની પરવાનગી આપો, પછી ફરી બોલો",
            Msg.ALARM_ASK to "કેટલા વાગ્યાનો અલાર્મ મૂકું?",
            Msg.ALARM_DONE to "ઠીક છે, %s નો અલાર્મ મૂક્યો",
            Msg.FAIL to "માફ કરજો, હું તે કરી શક્યો નહીં",
            Msg.CALL_WHO to "કોને કૉલ કરું?",
            Msg.CONTACT_NOT_FOUND to "તમારા કોન્ટેક્ટ્સમાં %s મળ્યું નહીં",
            Msg.CALLING to "%s ને કૉલ કરી રહ્યો છું",
            Msg.OPEN_WHICH to "કઈ ઍપ ખોલું?",
            Msg.OPENING to "%s ખોલી રહ્યો છું",
            Msg.APP_NOT_FOUND to "%s નામની ઍપ મળી નહીં",
            Msg.TIME_IS to "અત્યારે સમય છે %s",
            Msg.SEARCHING to "%s શોધી રહ્યો છું"
        ),
        "kn" to mapOf(
            Msg.YES to "ಹೇಳಿ, ಕೇಳುತ್ತಿದ್ದೇನೆ",
            Msg.DIDNT_CATCH to "ಕ್ಷಮಿಸಿ, ಅರ್ಥವಾಗಲಿಲ್ಲ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಹೇಳಿ.",
            Msg.NEED_MIC to "ಕೇಳಲು ನನಗೆ ಮೈಕ್ರೊಫೋನ್ ಅನುಮತಿ ಬೇಕು",
            Msg.NEED_CONTACTS to "ದಯವಿಟ್ಟು ಸಂಪರ್ಕಗಳ ಅನುಮತಿ ನೀಡಿ, ನಂತರ ಮತ್ತೆ ಹೇಳಿ",
            Msg.ALARM_ASK to "ಎಷ್ಟು ಗಂಟೆಗೆ ಅಲಾರಂ ಇಡಲಿ?",
            Msg.ALARM_DONE to "ಸರಿ, %s ಕ್ಕೆ ಅಲಾರಂ ಇಟ್ಟಿದ್ದೇನೆ",
            Msg.FAIL to "ಕ್ಷಮಿಸಿ, ನನಗೆ ಅದನ್ನು ಮಾಡಲು ಆಗಲಿಲ್ಲ",
            Msg.CALL_WHO to "ಯಾರಿಗೆ ಕರೆ ಮಾಡಲಿ?",
            Msg.CONTACT_NOT_FOUND to "ನಿಮ್ಮ ಸಂಪರ್ಕಗಳಲ್ಲಿ %s ಸಿಗಲಿಲ್ಲ",
            Msg.CALLING to "%s ಗೆ ಕರೆ ಮಾಡುತ್ತಿದ್ದೇನೆ",
            Msg.OPEN_WHICH to "ಯಾವ ಆ್ಯಪ್ ತೆರೆಯಲಿ?",
            Msg.OPENING to "%s ತೆರೆಯುತ್ತಿದ್ದೇನೆ",
            Msg.APP_NOT_FOUND to "%s ಹೆಸರಿನ ಆ್ಯಪ್ ಸಿಗಲಿಲ್ಲ",
            Msg.TIME_IS to "ಈಗ ಸಮಯ %s",
            Msg.SEARCHING to "%s ಹುಡುಕುತ್ತಿದ್ದೇನೆ"
        ),
        "ml" to mapOf(
            Msg.YES to "പറയൂ, കേൾക്കുന്നുണ്ട്",
            Msg.DIDNT_CATCH to "ക്ഷമിക്കണം, മനസ്സിലായില്ല. ദയവായി ഒന്നുകൂടി പറയൂ.",
            Msg.NEED_MIC to "കേൾക്കാൻ എനിക്ക് മൈക്രോഫോൺ അനുമതി വേണം",
            Msg.NEED_CONTACTS to "ദയവായി കോൺടാക്റ്റ് അനുമതി നൽകൂ, എന്നിട്ട് വീണ്ടും പറയൂ",
            Msg.ALARM_ASK to "എപ്പോഴത്തേക്ക് അലാറം വെക്കണം?",
            Msg.ALARM_DONE to "ശരി, %s ന് അലാറം വെച്ചിട്ടുണ്ട്",
            Msg.FAIL to "ക്ഷമിക്കണം, എനിക്കത് ചെയ്യാൻ കഴിഞ്ഞില്ല",
            Msg.CALL_WHO to "ആരെയാണ് വിളിക്കേണ്ടത്?",
            Msg.CONTACT_NOT_FOUND to "നിങ്ങളുടെ കോൺടാക്റ്റുകളിൽ %s കണ്ടെത്താനായില്ല",
            Msg.CALLING to "%s നെ വിളിക്കുന്നു",
            Msg.OPEN_WHICH to "ഏത് ആപ്പ് തുറക്കണം?",
            Msg.OPENING to "%s തുറക്കുന്നു",
            Msg.APP_NOT_FOUND to "%s എന്ന ആപ്പ് കണ്ടെത്താനായില്ല",
            Msg.TIME_IS to "ഇപ്പോൾ സമയം %s",
            Msg.SEARCHING to "%s തിരയുന്നു"
        ),
        "pa" to mapOf(
            Msg.YES to "ਜੀ, ਦੱਸੋ",
            Msg.DIDNT_CATCH to "ਮਾਫ਼ ਕਰਨਾ, ਸਮਝ ਨਹੀਂ ਆਇਆ। ਕਿਰਪਾ ਕਰਕੇ ਦੁਬਾਰਾ ਬੋਲੋ।",
            Msg.NEED_MIC to "ਸੁਣਨ ਲਈ ਮੈਨੂੰ ਮਾਈਕ੍ਰੋਫ਼ੋਨ ਦੀ ਇਜਾਜ਼ਤ ਚਾਹੀਦੀ ਹੈ",
            Msg.NEED_CONTACTS to "ਕਿਰਪਾ ਕਰਕੇ ਸੰਪਰਕਾਂ ਦੀ ਇਜਾਜ਼ਤ ਦਿਓ, ਫਿਰ ਦੁਬਾਰਾ ਬੋਲੋ",
            Msg.ALARM_ASK to "ਕਿੰਨੇ ਵਜੇ ਦਾ ਅਲਾਰਮ ਲਗਾਵਾਂ?",
            Msg.ALARM_DONE to "ਠੀਕ ਹੈ, %s ਦਾ ਅਲਾਰਮ ਲਗਾ ਦਿੱਤਾ",
            Msg.FAIL to "ਮਾਫ਼ ਕਰਨਾ, ਮੈਂ ਇਹ ਨਹੀਂ ਕਰ ਸਕਿਆ",
            Msg.CALL_WHO to "ਕਿਸ ਨੂੰ ਕਾਲ ਕਰਾਂ?",
            Msg.CONTACT_NOT_FOUND to "ਤੁਹਾਡੇ ਸੰਪਰਕਾਂ ਵਿੱਚ %s ਨਹੀਂ ਮਿਲਿਆ",
            Msg.CALLING to "%s ਨੂੰ ਕਾਲ ਕਰ ਰਿਹਾ ਹਾਂ",
            Msg.OPEN_WHICH to "ਕਿਹੜੀ ਐਪ ਖੋਲ੍ਹਾਂ?",
            Msg.OPENING to "%s ਖੋਲ੍ਹ ਰਿਹਾ ਹਾਂ",
            Msg.APP_NOT_FOUND to "%s ਨਾਂ ਦੀ ਐਪ ਨਹੀਂ ਮਿਲੀ",
            Msg.TIME_IS to "ਹੁਣ ਸਮਾਂ ਹੈ %s",
            Msg.SEARCHING to "%s ਲੱਭ ਰਿਹਾ ਹਾਂ"
        ),
        "ur" to mapOf(
            Msg.YES to "جی، بولیے",
            Msg.DIDNT_CATCH to "معاف کیجیے، سمجھ نہیں آیا۔ براہ کرم دوبارہ بولیے۔",
            Msg.NEED_MIC to "سننے کے لیے مجھے مائیکروفون کی اجازت چاہیے",
            Msg.NEED_CONTACTS to "براہ کرم کانٹیکٹس کی اجازت دیں، پھر دوبارہ بولیے",
            Msg.ALARM_ASK to "کس وقت کا الارم لگاؤں؟",
            Msg.ALARM_DONE to "ٹھیک ہے، %s کا الارم لگا دیا",
            Msg.FAIL to "معاف کیجیے، میں یہ نہیں کر سکا",
            Msg.CALL_WHO to "کسے کال کروں؟",
            Msg.CONTACT_NOT_FOUND to "آپ کے کانٹیکٹس میں %s نہیں ملا",
            Msg.CALLING to "%s کو کال کر رہا ہوں",
            Msg.OPEN_WHICH to "کون سی ایپ کھولوں؟",
            Msg.OPENING to "%s کھول رہا ہوں",
            Msg.APP_NOT_FOUND to "%s نام کی ایپ نہیں ملی",
            Msg.TIME_IS to "ابھی وقت ہے %s",
            Msg.SEARCHING to "%s تلاش کر رہا ہوں"
        )
    )

    /** The reply text in the given language (English if a line is missing). */
    fun reply(code: String, msg: Msg, vararg args: Any): String {
        val template = REPLIES[code]?.get(msg) ?: REPLIES.getValue("en").getValue(msg)
        return if (args.isEmpty()) template else String.format(Locale.ROOT, template, *args)
    }
}
