
package com.example.dukaankhatapro

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.os.SystemClock
import java.util.Locale

class PaymentNotificationListener : NotificationListenerService() {

    private var tts: TextToSpeech? = null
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

                val result = tts?.setLanguage(
                    Locale("hi", "IN")
                )

                ttsReady =
                    result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED

                if (ttsReady) {
                    tts?.setSpeechRate(0.9f)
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
            ?: return

        val fullText = "$title $message"
        val lowerText = fullText.lowercase(Locale.ROOT)

        // Ignore outgoing payments
        val debitWords = listOf(
            "debited",
            "sent",
            "paid",
            "payment sent",
            "money sent",
            "withdrawn",
            "भेजे",
            "भेजा",
            "कटे",
            "निकाले",
            "भुगतान किया"
        )

        if (debitWords.any {
                lowerText.contains(it)
            }) return

        // Incoming payment keywords
        val creditWords = listOf(
            "credited",
            "received",
            "payment received",
            "money received",
            "received from",
            "जमा",
            "प्राप्त",
            "मिले",
            "आया",
            "आए"
        )

        if (!creditWords.any {
                lowerText.contains(it)
            }) return

        // Extract payment amount
        val amountRegex = Regex(
            """(?:₹|INR|Rs\.?)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
            RegexOption.IGNORE_CASE
        )

        val amount = amountRegex.find(fullText)
            ?.groupValues
            ?.get(1)
            ?: return

        val now = SystemClock.elapsedRealtime()

        // Duplicate notification protection
        val uniqueMessage =
            "${sbn.packageName}:${sbn.key}:$fullText"

        if (
            uniqueMessage == lastMessage &&
            now - lastSpokenTime < 30000L
        ) return

        lastMessage = uniqueMessage
        lastSpokenTime = now

        // Speak payment amount
        if (ttsReady) {

            val speech =
                "आपके खाते में $amount रुपये प्राप्त हुए।"

            tts?.speak(
                speech,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "smart_udhar_payment_voice"
            )
        }
    }

    override fun onDestroy() {

        tts?.stop()
        tts?.shutdown()
        tts = null

        ttsReady = false

        super.onDestroy()
    }
}
