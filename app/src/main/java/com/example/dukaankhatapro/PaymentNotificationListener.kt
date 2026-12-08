package com.example.dukaankhatapro

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.regex.Pattern

class PaymentNotificationListener : NotificationListenerService() {

    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var lastAlertTime = 0L

    override fun onCreate() {
        super.onCreate()
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = textToSpeech?.setLanguage(Locale("hi", "IN"))
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // प्रमुख UPI ऐप्स के पैकेज नाम
        val paymentApps = listOf(
            "com.google.android.apps.nbu.paisa.user", // Google Pay
            "com.phonepe.app",                        // PhonePe
            "net.one97.paytm",                        // Paytm
            "in.org.npci.upiapp",                     // BHIM
            "com.phonepe.app.business",               // PhonePe Business
            "com.paytm.business",                     // Paytm for Business
            "com.google.android.apps.nbu.paisa.merchant" // GPay for Business
        )

        if (sbn.packageName !in paymentApps) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val message = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        val combinedText = "$title $message".lowercase(Locale.ROOT)

        // पेमेंट आने की पहचान करने वाले शब्द
        val paymentKeywords = listOf(
            "received",
            "credited",
            "payment received",
            "पैसे मिले",
            "प्राप्त हुए",
            "जमा हुए"
        )

        if (paymentKeywords.none { combinedText.contains(it) }) return

        // 10 सेकंड के अंदर दोबारा वही अलर्ट न बोले
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastAlertTime < 10000) return
        lastAlertTime = currentTime

        // नोटिफिकेशन से रुपये (Amount) निकालना
        val amount = extractAmount("$title $message")

        // हिंदी में बोलने वाला मैसेज
        val speechText = if (amount != null) {
            "Smart Udhar Khata में $amount रुपये प्राप्त हुए"
        } else {
            "Smart Udhar Khata में नया पेमेंट प्राप्त हुआ"
        }

        speakOut(speechText)
    }

    // ₹ या Rs के आगे लिखे नंबर को निकालने का फंक्शन
    private fun extractAmount(text: String): String? {
        val pattern = Pattern.compile("(?:₹|rs\\.?|inr)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            return matcher.group(1)?.replace(",", "")
        }
        return null
    }

    private fun speakOut(text: String) {
        if (ttsReady && textToSpeech != null) {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "UPI_PAYMENT_ALERT")
        }
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}
