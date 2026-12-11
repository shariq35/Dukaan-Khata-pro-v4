package com.example.dukaankhatapro

import com.example.smartudharkhata.R
import android.Manifest
import android.app.Activity
import android.app.AlertDialog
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
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts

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

    private lateinit var whatsappReminder: Button
    private lateinit var smsReminder: Button
    private lateinit var sharePdfButton: Button

    private var selectedCustomerId = ""
    private var selectedPhone = ""
    private var selectedName = ""

    private val customerDisplayList = ArrayList<String>()
    private val customerIdList = ArrayList<String>()
    private val customerPhoneList = ArrayList<String>()
    private val customerNameList = ArrayList<String>()

    private val smsPermissionCode = 101
    private val BACKUP_REQUEST = 102
    private val RESTORE_REQUEST = 103
    private lateinit var customerPhoto: ImageView
    private val PICK_CUSTOMER_PHOTO = 104
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        database = DatabaseHelper(this)

        lockScreenLayout = findViewById(R.id.lockScreenLayout)
        mainAppScroll = findViewById(R.id.mainAppScroll)
        pinInput = findViewById(R.id.pinInput)
        unlockButton = findViewById(R.id.unlockButton)
        lockSubtitle = findViewById(R.id.lockSubtitle)

        val prefs = getSharedPreferences("DukaanPrefs", Context.MODE_PRIVATE)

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

            if (currentHash.isNullOrEmpty() && previousPin.isNullOrEmpty()) {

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

        selectedCustomerTitle = findViewById(R.id.selectedCustomerTitle)
        selectedCustomerSection = findViewById(R.id.selectedCustomerSection)

        customerListView = findViewById(R.id.customerListView)
        transactionListView = findViewById(R.id.transactionListView)
        autoSmsCheckbox = findViewById(R.id.autoSmsCheckbox)

        val addCustomer: Button = findViewById(R.id.addCustomer)
        val addUdhar: Button = findViewById(R.id.addUdhar)
        val addJama: Button = findViewById(R.id.addJama)

        whatsappReminder = findViewById(R.id.whatsappReminder)
        smsReminder = findViewById(R.id.smsReminder)
        sharePdfButton = findViewById(R.id.sharePdfButton)

        val voiceAlertButton: Button = findViewById(R.id.btnVoiceAlert)
        val permanentDeleteButton: Button = findViewById(R.id.permanentDeleteButton)
        val closeCustomerButton: Button = findViewById(R.id.closeCustomerButton)
        val editCustomerButton: Button = findViewById(R.id.editCustomerButton)
        val closedCustomersButton: Button = findViewById(R.id.closedCustomersButton)
        val deleteHistoryButton: Button = findViewById(R.id.deleteHistoryButton)
        val backupButton: Button = findViewById(R.id.backupButton)
        val restoreButton: Button = findViewById(R.id.restoreButton)

             customerPhoto = findViewById(R.id.customerPhoto)

        val chooseCustomerPhotoButton: Button =
             findViewById(R.id.chooseCustomerPhotoButton)

                     chooseCustomerPhotoButton.setOnClickListener {
            if (selectedCustomerId.isEmpty()) {
                showMessage("पहले ग्राहक चुनें")
            } else {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }
                startActivityForResult(intent, PICK_CUSTOMER_PHOTO)
            }
                     }
                     
        
        loadCustomers("")
                     closedCustomersButton.setOnClickListener {
            showClosedCustomers()
                     }
                        editCustomerButton.setOnClickListener {

            if (selectedCustomerId.isEmpty()) {
                showMessage("पहले ग्राहक चुनें")
                return@setOnClickListener
            }

            val nameInputBox = android.widget.EditText(this)
            nameInputBox.setText(selectedName)
            nameInputBox.hint = "नया ग्राहक नाम"

            AlertDialog.Builder(this)
                .setTitle("ग्राहक का नाम बदलें")
                .setView(nameInputBox)
                .setNegativeButton("रद्द करें", null)
                .setPositiveButton("सेव करें") { _, _ ->

                    val newName = nameInputBox.text.toString().trim()

                    if (newName.isEmpty()) {
                        showMessage("ग्राहक का नाम खाली नहीं हो सकता")
                    } else {

                        database.updateCustomerName(
                            selectedCustomerId,
                            newName
                        )

                        selectedName = newName

                        selectCustomer(
                            selectedName,
                            selectedPhone,
                            selectedCustomerId
                        )

                        loadCustomers(searchInput.text.toString().trim())

                        showMessage("ग्राहक का नाम बदल गया")
                    }
                }
                .show()
                        }
                                permanentDeleteButton.setOnClickListener {
            if (selectedCustomerId.isEmpty()) {
                showMessage("पहले ग्राहक चुनें")
                return@setOnClickListener
            }

            val balance = database.getBalance(selectedCustomerId)

            if (kotlin.math.abs(balance) > 0.001) {
                showMessage("पहले ग्राहक का पूरा बकाया जमा करें")
                return@setOnClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("ग्राहक हमेशा के लिए डिलीट करें?")
                .setMessage("इस ग्राहक का खाता और पूरी हिस्ट्री हमेशा के लिए हट जाएगी। यह वापस नहीं आएगा।")
                .setNegativeButton("रद्द करें", null)
                .setPositiveButton("हाँ, हमेशा के लिए डिलीट करें") { _, _ ->
                    val deleted = database.deleteCustomerPermanently(selectedCustomerId)

                    if (deleted) {
                        selectedCustomerId = ""
                        selectedName = ""
                        selectedPhone = ""
                        selectedCustomerSection.visibility = View.GONE
                        loadCustomers(searchInput.text.toString().trim())
                        showMessage("ग्राहक और उसकी हिस्ट्री डिलीट हो गई")
                    } else {
                        showMessage("डिलीट नहीं हुआ। पहले बकाया जाँचें")
                    }
                }
                .show()
                                }
                                                   
        addCustomer.setOnClickListener {
                         
            val name = nameInput.text.toString().trim()
            val phone = phoneInput.text.toString().trim()

            if (name.isEmpty()) {
                showMessage("ग्राहक का नाम भरें")
                return@setOnClickListener
            }

            if (phone.isNotEmpty() &&
                !phone.matches(Regex("[6-9]\\d{9}"))) {
                showMessage("सही 10 अंकों का मोबाइल नंबर भरें")
                return@setOnClickListener
            }

            val newId = database.addCustomerWithId(name, phone)

            if (newId != -1L) {

                nameInput.setText("")
                phoneInput.setText("")

                selectCustomer(
                    name,
                    phone,
                    newId.toString()
                )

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
                customerPhoneList[position],
                customerIdList[position]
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

        smsReminder.setOnClickListener {
            sendSmsReminder()
        }

        sharePdfButton.setOnClickListener {
            if (selectedCustomerId.isEmpty()) {
                showMessage("पहले ग्राहक चुनें")
            } else {
                generateAndSharePdf()
            }
        }

        voiceAlertButton.setOnClickListener {
            openPaymentNotificationSettings()
        }
                         closeCustomerButton.setOnClickListener {

            if (selectedCustomerId.isEmpty()) {
                showMessage("पहले ग्राहक चुनें")
                return@setOnClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("खाता बंद करें?")
                .setMessage("ग्राहक मुख्य सूची से हट जाएगा। उसका बकाया और पुरानी हिस्ट्री सुरक्षित रहेगी।")
                .setNegativeButton("नहीं", null)
                .setPositiveButton("हाँ, बंद करें") { _, _ ->

                    database.closeCustomerAccount(selectedCustomerId.toInt())

                    selectedCustomerId = ""
                    selectedName = ""
                    selectedPhone = ""

                    selectedCustomerSection.visibility = View.GONE

                    loadCustomers(searchInput.text.toString().trim())

                    showMessage("ग्राहक का खाता बंद हो गया")
                }
                .show()
                         }
                         

          deleteHistoryButton.setOnClickListener {

           if (selectedCustomerId.isEmpty()) {
        showMessage("पहले ग्राहक चुनें")
        return@setOnClickListener
    }

    AlertDialog.Builder(this)
        .setTitle("पूरी हिस्ट्री मिटाएं?")
        .setMessage("इस ग्राहक के सभी लेन-देन हमेशा के लिए हट जाएंगे।")
        .setNegativeButton("नहीं", null)
        .setPositiveButton("हाँ, डिलीट करें") { _, _ ->

            database.deleteCustomerHistory(selectedCustomerId)

            updateBalanceAndHistory()
            loadCustomers(searchInput.text.toString().trim())

            showMessage("पूरी हिस्ट्री डिलीट हो गई")
        }
        .show()
}
           backupButton.setOnClickListener {
       createBackupFile()
}

        restoreButton.setOnClickListener {
      chooseBackupFile()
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

    private fun selectCustomer(
        name: String,
        phone: String,
        customerId: String
    ) {

        selectedName = name
        selectedPhone = phone
        selectedCustomerId = customerId
    
    val savedPhoto = database.getCustomerPhoto(selectedCustomerId)

           if (!savedPhoto.isNullOrEmpty()) {
    val photoUri = Uri.parse(savedPhoto)
      try {
        customerPhoto.setImageURI(photoUri)
        customerPhoto.visibility = View.VISIBLE
    } catch (_: Exception) {
        customerPhoto.visibility = View.GONE
    }
          } else {
            customerPhoto.setImageDrawable(null)
             customerPhoto.visibility = View.GONE
}
        
        selectedCustomerSection.visibility = View.VISIBLE

        selectedCustomerTitle.text =
            if (phone.isEmpty()) {
                "ग्राहक: $name (मोबाइल नहीं है)"
            } else {
                "ग्राहक: $name ($phone)"
            }

        whatsappReminder.isEnabled = phone.isNotEmpty()
        smsReminder.isEnabled = phone.isNotEmpty()

        updateBalanceAndHistory()
    }

    private fun loadCustomers(query: String) {

        customerDisplayList.clear()
        customerIdList.clear()
        customerPhoneList.clear()
        customerNameList.clear()

        var totalMarket = 0.0

        val cursor = database.getCustomers()

        try {
            if (cursor.moveToFirst()) {
                do {

                    val id = cursor.getString(
                        cursor.getColumnIndexOrThrow("id")
                    )

                    val name = cursor.getString(
                        cursor.getColumnIndexOrThrow("name")
                    )

                    val phone = cursor.getString(
                        cursor.getColumnIndexOrThrow("phone")
                    ) ?: ""

                    val balance = database.getBalance(id)

                    totalMarket += balance

                    if (query.isEmpty() ||
                        name.contains(query, ignoreCase = true) ||
                        phone.contains(query)) {

                        val phoneText = if (phone.isEmpty()) {
                            "मोबाइल नहीं है"
                        } else {
                            phone
                        }

                        customerDisplayList.add(
                            "👤 $name ($phoneText)\nकुल बाकी: ₹" +
                                String.format(
                                    Locale.getDefault(),
                                    "%.2f",
                                    balance
                                )
                        )

                        customerIdList.add(id)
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

        if (selectedCustomerId.isEmpty()) {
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
            amount > database.getBalance(selectedCustomerId)) {

            showMessage("जमा रकम कुल बाकी से अधिक है")
            return
        }

        val date = SimpleDateFormat(
            "dd-MM-yyyy hh:mm a",
            Locale.getDefault()
        ).format(Date())

        val saved = database.addTransaction(
            selectedCustomerId,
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

        val newBalance = database.getBalance(selectedCustomerId)

        val actionText = if (type == "UDHAR") {
            "नया उधार जोड़ा गया"
        } else {
            "रकम जमा की गई"
        }

        showMessage("$actionText। बाकी ₹$newBalance")

        if (autoSmsCheckbox.isChecked && selectedPhone.isNotEmpty()) {

            val smsMessage =
                "प्रिय ग्राहक,\n" +
                "$selectedName जी, आपके खाते में ₹$amount की एंट्री हुई है।\n" +
                "$actionText\n" +
                "दिनांक: $date\n" +
                "कुल बाकी: ₹" +
                String.format(
                    Locale.getDefault(),
                    "%.2f",
                    newBalance
                ) +
                "\nSmart Udhar Khata"

            sendFreeSmsAlert(selectedPhone, smsMessage)
        }
    }

    private fun sendFreeSmsAlert(phone: String, message: String) {

        if (phone.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            checkSelfPermission(Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED) {

            showMessage("SMS अनुमति नहीं मिली")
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

    private fun sendSmsReminder() {

        if (selectedPhone.isEmpty()) {
            showMessage("इस ग्राहक का मोबाइल नंबर उपलब्ध नहीं है")
            return
        }

        val balance = String.format(
            Locale.getDefault(),
            "%.2f",
            database.getBalance(selectedCustomerId)
        )

        val message =
            "प्रिय ग्राहक,\n" +
            "$selectedName जी, आपके खाते का कुल बकाया ₹$balance है।\n" +
            "Smart Udhar Khata\nधन्यवाद।"

        try {

            val intent = Intent(
                Intent.ACTION_SENDTO,
                Uri.parse("smsto:${selectedPhone}")
            )

            intent.putExtra("sms_body", message)

            startActivity(intent)

        } catch (e: Exception) {
            showMessage("SMS ऐप नहीं खुल सका")
        }
    }

    private fun sendWhatsAppReminder() {

        if (selectedPhone.isEmpty()) {
            showMessage("ग्राहक का मोबाइल नंबर नहीं है")
            return
        }

        val balance = String.format(
            Locale.getDefault(),
            "%.2f",
            database.getBalance(selectedCustomerId)
        )

        val message =
            "प्रिय ग्राहक,\n" +
            "$selectedName जी, Smart Udhar Khata के अनुसार " +
            "आपका कुल बकाया ₹$balance है।\n" +
            "धन्यवाद।"

        val cleanPhone = selectedPhone.filter { it.isDigit() }
        val whatsappPhone = "91$cleanPhone"

        try {

            val url =
                "https://wa.me/$whatsappPhone?text=${Uri.encode(message)}"

            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            )

        } catch (e: Exception) {
            showMessage("WhatsApp लिंक नहीं खुल सका")
        }
    }

    private fun updateBalanceAndHistory() {

        if (selectedCustomerId.isEmpty()) return

        val balance = database.getBalance(selectedCustomerId)

        balanceText.text =
            "कुल बाकी: ₹" +
                String.format(Locale.getDefault(), "%.2f", balance)

        val historyList = ArrayList<String>()
        val transactionIdList = ArrayList<Int>()
        val cursor = database.getTransactions(selectedCustomerId)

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
                    val transactionId = cursor.getInt(
                         cursor.getColumnIndexOrThrow("id")
                    )

                       transactionIdList.add(transactionId)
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

                transactionListView.setOnItemLongClickListener { _, _, position, _ ->

            val transactionId = transactionIdList[position]

                 AlertDialog.Builder(this)
                   .setTitle("लेन-देन हटाएं?")
                   .setMessage("क्या आप यह एंट्री हमेशा के लिए हटाना चाहते हैं?")
                   .setNegativeButton("नहीं", null)
                   .setPositiveButton("हटाएं") { _, _ ->

            database.deleteTransaction(transactionId)

            updateBalanceAndHistory()
            loadCustomers(searchInput.text.toString().trim())

            showMessage("लेन-देन हटा दिया गया")
        }
        .show()

    true
}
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
                    pageWidth,
                    pageHeight,
                    pageNumber++
                ).create()

                return pdf.startPage(info)
            }

            page = startNewPage()
            canvas = page.canvas

            paint.textSize = 19f
            paint.isFakeBoldText = true

            canvas.drawText(
                "Smart Udhar Khata - ग्राहक खाता",
                margin,
                50f,
                paint
            )

            paint.textSize = 13f
            paint.isFakeBoldText = false

            canvas.drawText(
                "प्रिय ग्राहक, $selectedName",
                margin,
                85f,
                paint
            )

            val phoneText = if (selectedPhone.isEmpty()) {
                "मोबाइल: उपलब्ध नहीं"
            } else {
                "मोबाइल: $selectedPhone"
            }

            canvas.drawText(
                phoneText,
                margin,
                108f,
                paint
            )

            val balance = String.format(
                Locale.getDefault(),
                "%.2f",
                database.getBalance(selectedCustomerId)
            )

            paint.isFakeBoldText = true

            canvas.drawText(
                "कुल बाकी: Rs. $balance",
                margin,
                135f,
                paint
            )

            canvas.drawLine(
                margin,
                150f,
                pageWidth - margin,
                150f,
                paint
            )

            paint.isFakeBoldText = false
            paint.textSize = 11f

            var y = 175f

            val cursor = database.getTransactions(selectedCustomerId)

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
                            margin,
                            y,
                            paint
                        )

                        y += 18f

                        if (note.isNotEmpty()) {

                            canvas.drawText(
                                "Note: $note",
                                margin + 10f,
                                y,
                                paint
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
                "SmartKhata_${selectedCustomerId}.pdf"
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

            showMessage(
                "PDF बनाने या शेयर करने में समस्या: ${e.message}"
            )

        } finally {
            pdf.close()
        }
   }
        
    private fun createBackupFile() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, "SmartUdharKhata_Backup.db")
        }
        startActivityForResult(intent, BACKUP_REQUEST)
    }

    private fun chooseBackupFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, RESTORE_REQUEST)
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == BACKUP_REQUEST &&
            resultCode == RESULT_OK &&
            data?.data != null
        ) {
            try {
                database.close()

                val dbFile = getDatabasePath("dukaan_khata.db")

                contentResolver.openOutputStream(data.data!!)?.use { output ->
                    dbFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }

                database = DatabaseHelper(this)
                showMessage("Backup सफलतापूर्वक सेव हो गया")
            } catch (e: Exception) {
                database = DatabaseHelper(this)
                showMessage("Backup में समस्या: ${e.message}")
            }
        } else if (requestCode == RESTORE_REQUEST &&
            resultCode == RESULT_OK &&
            data?.data != null
        ) {
            try {
                database.close()

                val dbFile = getDatabasePath("dukaan_khata.db")

                contentResolver.openInputStream(data.data!!)?.use { input ->
                    dbFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                database = DatabaseHelper(this)
                updateBalanceAndHistory()
                loadCustomers(searchInput.text.toString().trim())
                showMessage("Backup सफलतापूर्वक रिस्टोर हो गया")
            } catch (e: Exception) {
                database = DatabaseHelper(this)
                showMessage("Restore में समस्या: ${e.message}")
            }
       } else if (requestCode == PICK_CUSTOMER_PHOTO && resultCode == RESULT_OK) {
            val uri = data?.data
            if (uri != null && selectedCustomerId.isNotEmpty()) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }

                val saved = database.updateCustomerPhoto(
                    selectedCustomerId,
                    uri.toString()
                )

                if (saved) {
                    customerPhoto.setImageURI(uri)
                    customerPhoto.visibility = View.VISIBLE
                    showMessage("ग्राहक की फोटो सेव हो गई")
                } else {
                    showMessage("फोटो सेव नहीं हुई")
                }
            }
            
        }
  }
                          private fun showClosedCustomers() {
        val cursor = database.getClosedCustomers()
        val closedList = mutableListOf<Triple<Int, String, String>>()

        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val name = cursor.getString(cursor.getColumnIndexOrThrow("name")) ?: ""
                val phone = cursor.getString(cursor.getColumnIndexOrThrow("phone")) ?: ""
                closedList.add(Triple(id, name, phone))
            } while (cursor.moveToNext())
        }
        cursor.close()

        if (closedList.isEmpty()) {
            showMessage("कोई भी बंद खाता नहीं मिला")
            return
        }

        val items = closedList.map { "${it.second} (${if (it.third.isEmpty()) "बिना नंबर" else it.third})" }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("बंद किए गए खाते (Closed Accounts)")
            .setItems(items) { _, which ->
                val selected = closedList[which]
                val customerId = selected.first
                val customerName = selected.second

                AlertDialog.Builder(this)
                    .setTitle(customerName)
                    .setMessage("क्या आप इस ग्राहक का खाता दोबारा चालू करना चाहते हैं?")
                    .setNegativeButton("रद्द करें", null)
                    .setPositiveButton("हाँ, चालू करें") { _, _ ->
                        database.reopenCustomerAccount(customerId)
                        loadCustomers(searchInput.text.toString().trim())
                        showMessage("खाता दोबारा चालू हो गया")
                    }
                               
                    .setNeutralButton("हमेशा के लिए डिलीट") { _, _ ->
                        val balance = database.getBalance(customerId.toString())

                        if (kotlin.math.abs(balance) > 0.001) {
                            showMessage("पहले पूरा बकाया जमा करें")
                        } else {
                            AlertDialog.Builder(this)
                                .setTitle("स्थायी रूप से डिलीट करें?")
                                .setMessage("इस ग्राहक का खाता और पूरी हिस्ट्री हमेशा के लिए मिट जाएगी।")
                                .setNegativeButton("रद्द करें", null)
                                .setPositiveButton("हाँ, डिलीट करें") { _, _ ->
                                    val deleted = database.deleteCustomerPermanently(customerId.toString())
                                    if (deleted) {
                                        loadCustomers(searchInput.text.toString().trim())
                                        showMessage("बंद ग्राहक डिलीट हो गया")
                                    } else {
                                        showMessage("डिलीट नहीं हुआ")
                                    }
                                }
                                .show()
                        }
                                        }
                                   .show()
                                   
            }
            .setNegativeButton("बंद करें", null)
            .show()
    }
                                               
}
