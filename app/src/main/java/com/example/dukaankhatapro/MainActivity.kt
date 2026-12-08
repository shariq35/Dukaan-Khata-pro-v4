
package com.example.dukaankhatapro

import com.example.smartudharkhata.R
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.telephony.SmsManager
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.security.MessageDigest

class MainActivity : Activity() {

    private lateinit var database: DatabaseHelper

    private lateinit var lockScreenLayout: LinearLayout
    private lateinit var mainAppScroll: ScrollView
    private lateinit var pinInput: EditText
    private lateinit var unlockButton: Button
    private lateinit var lockSubtitle: TextView

    private lateinit var nameInput: EditText
    private lateinit var phoneInput: EditText
    private lateinit var searchInput: EditText
    private lateinit var amountInput: EditText
    private lateinit var noteInput: EditText

    private lateinit var balanceText: TextView
    private lateinit var totalMarketBalance: TextView
    private lateinit var selectedCustomerTitle: TextView
    private lateinit var selectedCustomerSection: LinearLayout

    private lateinit var customerListView: ListView
    private lateinit var transactionListView: ListView
    private lateinit var autoSmsCheckbox: CheckBox

    private var selectedPhone = ""
    private var selectedName = ""

    private val customerDisplayList = ArrayList<String>()
    private val customerPhoneList = ArrayList<String>()
    private val customerNameList = ArrayList<String>()

    private val smsPermissionCode = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        database = DatabaseHelper(this)

        lockScreenLayout = findViewById(R.id.lockScreenLayout)
        mainAppScroll = findViewById(R.id.mainAppScroll)
        pinInput = findViewById(R.id.pinInput)
        unlockButton = findViewById(R.id.unlockButton)
        lockSubtitle = findViewById(R.id.lockSubtitle)

        val prefs = getSharedPreferences(
            "SmartUdharPrefs",
            Context.MODE_PRIVATE
        )

        val savedHash = prefs.getString("APP_PIN_HASH", "")
        val oldPin = prefs.getString("APP_PIN", "")

        if (savedHash.isNullOrEmpty() && oldPin.isNullOrEmpty()) {
            lockSubtitle.text = "नया 4-अंकों का PIN बनाएं"
            unlockButton.text = "PIN सेट करें"
        } else {
            lockSubtitle.text = "अपना 4-अंकों का PIN डालें"
            unlockButton.text = "खाता खोलें"
        }

        unlockButton.setOnClickListener {
            val enteredPin = pinInput.text.toString().trim()

            if (!enteredPin.matches(Regex("\\d{4}"))) {
                showMessage("कृपया 4 अंकों का PIN डालें")
                return@setOnClickListener
            }

            val currentHash = prefs.getString("APP_PIN_HASH", "")
            val previousPin = prefs.getString("APP_PIN", "")

            if (currentHash.isNullOrEmpty() &&
                previousPin.isNullOrEmpty()) {

                prefs.edit()
                    .putString("APP_PIN_HASH", hashPin(enteredPin))
                    .apply()

                showMessage("PIN सुरक्षित हो गया")
                openMainApp()

            } else if (
                (!currentHash.isNullOrEmpty() &&
                    hashPin(enteredPin) == currentHash) ||
                (!previousPin.isNullOrEmpty() &&
                    enteredPin == previousPin)
            ) {

                // पुराने PIN को नए hash format में बदलें
                if (currentHash.isNullOrEmpty()) {
                    prefs.edit()
                        .putString("APP_PIN_HASH", hashPin(enteredPin))
                        .remove("APP_PIN")
                        .apply()
                }

                openMainApp()

            } else {
                pinInput.setText("")
                showMessage("गलत PIN")
            }
        }

        nameInput = findViewById(R.id.customerName)
        phoneInput = findViewById(R.id.customerPhone)
        searchInput = findViewById(R.id.searchCustomer)
        amountInput = findViewById(R.id.amountInput)
        noteInput = findViewById(R.id.noteInput)

        balanceText = findViewById(R.id.balanceText)
        totalMarketBalance = findViewById(R.id.totalMarketBalance)

        selectedCustomerTitle =
            findViewById(R.id.selectedCustomerTitle)

        selectedCustomerSection =
            findViewById(R.id.selectedCustomerSection)

        customerListView =
            findViewById(R.id.customerListView)

        transactionListView =
            findViewById(R.id.transactionListView)

        autoSmsCheckbox =
            findViewById(R.id.autoSmsCheckbox)

        val addCustomer: Button = findViewById(R.id.addCustomer)
        val addUdhar: Button = findViewById(R.id.addUdhar)
        val addJama: Button = findViewById(R.id.addJama)

        val whatsappReminder: Button =
            findViewById(R.id.whatsappReminder)

        val sharePdfButton: Button =
            findViewById(R.id.sharePdfButton)

        val voiceAlertButton: Button =
            findViewById(R.id.btnVoiceAlert)

        loadCustomers("")

        addCustomer.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val phone = phoneInput.text.toString().trim()

            if (name.isEmpty()) {
                showMessage("ग्राहक का नाम भरें")
                return@setOnClickListener
            }

            if (!phone.matches(Regex("[6-9]\\d{9}"))) {
                showMessage("सही 10 अंकों का मोबाइल नंबर भरें")
                return@setOnClickListener
            }

            if (database.addCustomer(name, phone)) {
                nameInput.setText("")
                phoneInput.setText("")

                selectCustomer(name, phone)
                loadCustomers(searchInput.text.toString().trim())

                showMessage("ग्राहक सुरक्षित हो गया")
            } else {
                showMessage("यह मोबाइल नंबर पहले से जुड़ा है")
            }
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                loadCustomers(s.toString().trim())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        customerListView.setOnItemClickListener { _, _, position, _ ->
            selectCustomer(
                customerNameList[position],
                customerPhoneList[position]
            )
        }

        addUdhar.setOnClickListener {
            addEntry("UDHAR")
        }

        addJama.setOnClickListener {
            addEntry("JAMA")
        }

        whatsappReminder.setOnClickListener {
            sendWhatsAppReminder()
        }

        sharePdfButton.setOnClickListener {
            if (selectedPhone.isEmpty()) {
                showMessage("पहले ग्राहक चुनें")
            } else {
                generateAndSharePdf()
            }
        }

        voiceAlertButton.setOnClickListener {
            openPaymentNotificationSettings()
        }
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray(Charsets.UTF_8))

        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun openMainApp() {
        lockScreenLayout.visibility = View.GONE
        mainAppScroll.visibility = View.VISIBLE

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            checkSelfPermission(Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(Manifest.permission.SEND_SMS),
                smsPermissionCode
            )
        }
    }

    private fun selectCustomer(name: String, phone: String) {
        selectedName = name
        selectedPhone = phone

        selectedCustomerSection.visibility = View.VISIBLE

        selectedCustomerTitle.text =
            "ग्राहक: $name ($phone)"

        updateBalanceAndHistory()
    }

    private fun loadCustomers(query: String) {
        customerDisplayList.clear()
        customerPhoneList.clear()
        customerNameList.clear()

        var totalMarket = 0.0

        val cursor = database.getCustomers()

        try {
            if (cursor.moveToFirst()) {
                do {
                    val name = cursor.getString(
                        cursor.getColumnIndexOrThrow("name")
                    )

                    val phone = cursor.getString(
                        cursor.getColumnIndexOrThrow("phone")
                    )

                    val balance = database.getBalance(phone)
                    totalMarket += balance

                    if (query.isEmpty() ||
                        name.contains(query, ignoreCase = true) ||
                        phone.contains(query)) {

                        customerDisplayList.add(
                            "👤 $name ($phone)\nकुल बाकी: ₹" +
                                String.format(
                                    Locale.getDefault(),
                                    "%.2f",
                                    balance
                                )
                        )

                        customerNameList.add(name)
                        customerPhoneList.add(phone)
                    }

                } while (cursor.moveToNext())
            }
        } finally {
            cursor.close()
        }

        totalMarketBalance.text =
            "बाज़ार में कुल बाकी: ₹" +
                String.format(
                    Locale.getDefault(),
                    "%.2f",
                    totalMarket
                )

        customerListView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            customerDisplayList
        )
    }

    private fun addEntry(type: String) {
        if (selectedPhone.isEmpty()) {
            showMessage("पहले ग्राहक चुनें")
            return
        }

        val amount = amountInput.text.toString()
            .trim()
            .toDoubleOrNull()

        val note = noteInput.text.toString().trim()

        if (amount == null || amount <= 0 ||
            amount.isNaN() || amount.isInfinite()) {
            showMessage("सही रकम दर्ज करें")
            return
        }

        if (type == "JAMA" &&
            amount > database.getBalance(selectedPhone)) {
            showMessage("जमा रकम कुल बाकी से अधिक है")
            return
        }

        val date = SimpleDateFormat(
            "dd-MM-yyyy hh:mm a",
            Locale.getDefault()
        ).format(Date())

        val saved = database.addTransaction(
            selectedPhone,
            type,
            amount,
            date,
            note
        )

        if (!saved) {
            showMessage("लेन-देन सेव नहीं हुआ")
            return
        }

        amountInput.setText("")
        noteInput.setText("")

        updateBalanceAndHistory()
        loadCustomers(searchInput.text.toString().trim())

        val newBalance = database.getBalance(selectedPhone)

        val actionText = if (type == "UDHAR") {
            "नया उधार जोड़ा गया"
        } else {
            "रकम जमा की गई"
        }

        showMessage("$actionText। बाकी ₹$newBalance")

        if (autoSmsCheckbox.isChecked) {
            val smsMessage =
                "प्रिय ग्राहक,\n" +
                "$selectedName जी, आपके खाते में ₹$amount की " +
                "एंट्री हुई है।\n" +
                "$actionText\n" +
                "दिनांक: $date\n" +
                "कुल बाकी: ₹" +
                String.format(Locale.getDefault(), "%.2f", newBalance) +
                "\nSmart Udhar Khata"

            sendFreeSmsAlert(selectedPhone, smsMessage)
        }
    }

    private fun sendFreeSmsAlert(phone: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            checkSelfPermission(Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED) {

            showMessage("SMS अनुमति नहीं मिली। फोन Settings में अनुमति दें।")
            return
        }

        try {
            val smsManager = if (Build.VERSION.SDK_INT >= 31) {
                getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val parts = smsManager.divideMessage(message)

            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(
                    phone, null, parts, null, null
                )
            } else {
                smsManager.sendTextMessage(
                    phone, null, message, null, null
                )
            }

            showMessage("SMS भेजने का अनुरोध किया गया")

        } catch (e: Exception) {
            showMessage("SMS नहीं भेजा जा सका। SIM और अनुमति जाँचें।")
        }
    }

    private fun sendWhatsAppReminder() {
        if (selectedPhone.isEmpty()) {
            showMessage("पहले ग्राहक चुनें")
            return
        }

        val balance = String.format(
            Locale.getDefault(),
            "%.2f",
            database.getBalance(selectedPhone)
        )

        val message =
            "प्रिय ग्राहक,\n" +
            "$selectedName जी, Smart Udhar Khata के अनुसार " +
            "आपका कुल बकाया ₹$balance है।\n" +
            "धन्यवाद।"

        val cleanPhone = selectedPhone.filter { it.isDigit() }
        val whatsappPhone = "91$cleanPhone"

        try {
            val url = "https://wa.me/$whatsappPhone?text=${Uri.encode(message)}"

            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            )
        } catch (e: Exception) {
            showMessage("WhatsApp लिंक नहीं खुल सका")
        }
    }

    private fun updateBalanceAndHistory() {
        if (selectedPhone.isEmpty()) return

        val balance = database.getBalance(selectedPhone)

        balanceText.text =
            "कुल बाकी: ₹" +
                String.format(Locale.getDefault(), "%.2f", balance)

        val historyList = ArrayList<String>()
        val cursor = database.getTransactions(selectedPhone)

        try {
            if (cursor.moveToFirst()) {
                do {
                    val type = cursor.getString(
                        cursor.getColumnIndexOrThrow("type")
                    )

                    val amount = cursor.getDouble(
                        cursor.getColumnIndexOrThrow("amount")
                    )

                    val date = cursor.getString(
                        cursor.getColumnIndexOrThrow("date")
                    ) ?: ""

                    val note = cursor.getString(
                        cursor.getColumnIndexOrThrow("note")
                    ) ?: ""

                    val label = if (type == "UDHAR") {
                        "🔴 उधार (+)"
                    } else {
                        "🟢 जमा (-)"
                    }

                    historyList.add(
                        "$label ₹$amount | $date" +
                            if (note.isNotEmpty()) "\nनोट: $note" else ""
                    )

                } while (cursor.moveToNext())
            }
        } finally {
            cursor.close()
        }

        transactionListView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            historyList
        )
    }

    private fun openPaymentNotificationSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            )

            showMessage(
                "अगले चरण में UPI भुगतान की आवाज़ वाली Service जोड़ेंगे"
            )
        } catch (e: Exception) {
            showMessage("Notification Access सेटिंग नहीं खुल सकी")
        }
    }

    private fun generateAndSharePdf() {
        val pdf = PdfDocument()

        try {
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f
            var pageNumber = 1
            var page: PdfDocument.Page
            var canvas: android.graphics.Canvas
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            fun startNewPage(): PdfDocument.Page {
                val info = PdfDocument.PageInfo.Builder(
                    pageWidth, pageHeight, pageNumber++
                ).create()

                return pdf.startPage(info)
            }

            page = startNewPage()
            canvas = page.canvas

            paint.textSize = 19f
            paint.isFakeBoldText = true
            canvas.drawText(
                "Smart Udhar Khata - ग्राहक खाता",
                margin, 50f, paint
            )

            paint.textSize = 13f
            paint.isFakeBoldText = false

            canvas.drawText(
                "प्रिय ग्राहक, $selectedName",
                margin, 85f, paint
            )

            canvas.drawText(
                "मोबाइल: $selectedPhone",
                margin, 108f, paint
            )

            val balance = String.format(
                Locale.getDefault(),
                "%.2f",
                database.getBalance(selectedPhone)
            )

            paint.isFakeBoldText = true
            canvas.drawText(
                "कुल बाकी: Rs. $balance",
                margin, 135f, paint
            )

            canvas.drawLine(
                margin, 150f, pageWidth - margin, 150f, paint
            )

            paint.isFakeBoldText = false
            paint.textSize = 11f

            var y = 175f

            val cursor = database.getTransactions(selectedPhone)

            try {
                if (cursor.moveToFirst()) {
                    do {
                        if (y > pageHeight - 55f) {
                            pdf.finishPage(page)
                            page = startNewPage()
                            canvas = page.canvas
                            y = 50f
                        }

                        val type = cursor.getString(
                            cursor.getColumnIndexOrThrow("type")
                        )

                        val amount = cursor.getDouble(
                            cursor.getColumnIndexOrThrow("amount")
                        )

                        val date = cursor.getString(
                            cursor.getColumnIndexOrThrow("date")
                        ) ?: ""

                        val note = cursor.getString(
                            cursor.getColumnIndexOrThrow("note")
                        ) ?: ""

                        val label = if (type == "UDHAR") {
                            "UDHAR (+)"
                        } else {
                            "JAMA (-)"
                        }

                        canvas.drawText(
                            "$date | $label | Rs. $amount",
                            margin, y, paint
                        )
                        y += 18f

                        if (note.isNotEmpty()) {
                            canvas.drawText(
                                "Note: $note",
                                margin + 10f, y, paint
                            )
                            y += 18f
                        }

                    } while (cursor.moveToNext())
                }
            } finally {
                cursor.close()
            }

            pdf.finishPage(page)

            val folder = getExternalFilesDir(
                Environment.DIRECTORY_DOCUMENTS
            ) ?: filesDir

            if (!folder.exists()) folder.mkdirs()

            val file = File(
                folder,
                "SmartKhata_${selectedPhone}.pdf"
            )

            FileOutputStream(file).use {
                pdf.writeTo(it)
            }

            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.provider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Smart Udhar Khata - $selectedName"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(
                Intent.createChooser(shareIntent, "PDF शेयर करें")
            )

        } catch (e: Exception) {
            showMessage("PDF बनाने या शेयर करने में समस्या: ${e.message}")
        } finally {
            pdf.close()
        }
    }
}
