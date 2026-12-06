package com.example.dukaankhatapro

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.os.SystemClock
import java.util.Locale

class PaymentNotificationListener : NotificationListenerService() {

    private lateinit var tts: TextToSpeech
    private var ttsReady = false

    private var lastMessage = ""
    private var lastSpokenTime = 0L

    private val paymentApps = setOf(
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "com.paytm",
        "in.org.npci.upiapp"
    )

    override fun onCreate() {
        super.onCreate()

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts.setLanguage(Locale("hi", "IN"))
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED

                if (ttsReady) {
                    tts.setSpeechRate(0.9f)
                }
            }
        }
    }

    override fun onNotificationPosted(
        sbn: StatusBarNotification
    ) {
        if (sbn.packageName !in paymentApps) return

        val extras = sbn.notification.extras

        val title = extras.getCharSequence(
            Notification.EXTRA_TITLE
        )?.toString() ?: ""

        val message = extras.getCharSequence(
            Notification.EXTRA_BIG_TEXT
        )?.toString()
            ?: extras.getCharSequence(
                Notification.EXTRA_TEXT
            )?.toString()
            ?: ""

        val fullText = "$title $message"

        val lowerText = fullText.lowercase(Locale.ROOT)

        // Ignore money sent / debit notifications
        val debitWords = listOf(
            "debited", "sent", "paid",
            "withdrawn", "भेजे", "भेजा",
            "कटे", "निकाले"
        )

        if (debitWords.any { lowerText.contains(it) }) return

        // Only accept incoming payment messages
        val creditWords = listOf(
            "credited", "received",
            "payment received", "money received",
            "जमा", "प्राप्त", "मिले",
            "आया", "आए"
        )

        if (!creditWords.any { lowerText.contains(it) }) return

        // Find amount
        val amountRegex = Regex(
            """(?:₹|INR|Rs\.?)\s?([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
            RegexOption.IGNORE_CASE
        )

        val amount = amountRegex.find(fullText)
            ?.groupValues?.get(1) ?: return

        val now = SystemClock.elapsedRealtime()
        val uniqueMessage = "${sbn.packageName}:$amount:$fullText"

        // Prevent duplicate voice alerts
        if (uniqueMessage == lastMessage &&
            now - lastSpokenTime < 30000L
        ) return

        lastMessage = uniqueMessage
        lastSpokenTime = now

        if (ttsReady) {
            val speech = "आपका पेमेंट $amount रुपये प्राप्त हुआ।"

            tts.speak(
                speech,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "payment_voice"
            )
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}
