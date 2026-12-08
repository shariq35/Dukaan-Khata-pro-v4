package com.example.dukaankhatapro

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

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

        val paymentApps = listOf(
            "com.google.android.apps.nbu.paisa.user",
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp"
        )

        if (sbn.packageName !in paymentApps) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val message = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        val combinedText = "$title $message".lowercase(Locale.ROOT)

        val paymentKeywords = listOf(
            "received",
            "credited",
            "payment received",
            "पैसे मिले",
            "प्राप्त हुए",
            "जमा हुए"
        )

        if (paymentKeywords.none { combinedText.contains(it) }) return

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastAlertTime < 10000) return

        lastAlertTime = currentTime
        speakPaymentAlert()
    }

    private fun speakPaymentAlert() {
        if (!ttsReady) return

        textToSpeech?.speak(
            "प्रिय दुकानदार, आपके खाते में भुगतान प्राप्त हुआ है।",
            TextToSpeech.QUEUE_FLUSH,
            null,
            "upi_payment_alert"
        )
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }
}
