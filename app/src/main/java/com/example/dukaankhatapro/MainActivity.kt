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
import android.os.StrictMode
import android.telephony.SmsManager
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    private var selectedPhone: String = ""
    private var selectedName: String = ""

    private val customerDisplayList = ArrayList<String>()
    private val customerPhoneList = ArrayList<String>()
    private val customerNameList = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        val builder = StrictMode.VmPolicy.Builder()
        StrictMode.setVmPolicy(builder.build())

        database = DatabaseHelper(this)

        // PIN LOCK
        lockScreenLayout = findViewById(R.id.lockScreenLayout)
        mainAppScroll = findViewById(R.id.mainAppScroll)
        pinInput = findViewById(R.id.pinInput)
        unlockButton = findViewById(R.id.unlockButton)
        lockSubtitle = findViewById(R.id.lockSubtitle)

        val prefs = getSharedPreferences(
            "DukaanPrefs",
            Context.MODE_PRIVATE
        )

        val savedPin = prefs.getString("APP_PIN", "")

        if (savedPin.isNullOrEmpty()) {
            lockSubtitle.text = "नया 4-अंकों का पासवर्ड (PIN) बनाएं"
            unlockButton.text = "पासवर्ड सेट करें"
        }

        unlockButton.setOnClickListener {

            val enteredPin = pinInput.text.toString().trim()

            if (enteredPin.length != 4) {
                Toast.makeText(
                    this,
                    "कृपया 4 अंकों का PIN डालें",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val currentSavedPin = prefs.getString("APP_PIN", "")

            if (currentSavedPin.isNullOrEmpty()) {

                prefs.edit()
                    .putString("APP_PIN", enteredPin)
                    .apply()

                Toast.makeText(
                    this,
                    "पासवर्ड सुरक्षित हो गया!",
                    Toast.LENGTH_SHORT
                ).show()

                openMainApp()

            } else if (enteredPin == currentSavedPin) {

                openMainApp()

            } else {

                pinInput.setText("")

                Toast.makeText(
                    this,
                    "गलत पासवर्ड! दोबारा प्रयास करें",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // MAIN APP VIEWS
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

        // BUTTONS
        val addCustomer: Button =
            findViewById(R.id.addCustomer)

        val addUdhar: Button =
            findViewById(R.id.addUdhar)

        val addJama: Button =
            findViewById(R.id.addJama)

        val whatsappReminder: Button =
            findViewById(R.id.whatsappReminder)

        val sharePdfButton: Button =
            findViewById(R.id.sharePdfButton)

        // LOAD CUSTOMERS
        loadCustomers("")

        // ADD CUSTOMER
        addCustomer.setOnClickListener {

            val name = nameInput.text.toString().trim()
            val phone = phoneInput.text.toString().trim()

            if (name.isEmpty() || phone.length != 10 ||
                !phone.all { it.isDigit() }) {

                Toast.makeText(
                    this,
                    "सही नाम और 10 अंकों का मोबाइल नंबर भरें",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            if (database.addCustomer(name, phone)) {

                nameInput.setText("")
                phoneInput.setText("")

                selectCustomer(name, phone)

                loadCustomers(
                    searchInput.text.toString().trim()
                )

                Toast.makeText(
                    this,
                    "ग्राहक जुड़ गया",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                Toast.makeText(
                    this,
                    "यह नंबर पहले से जुड़ा है",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // SEARCH CUSTOMER
        searchInput.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                loadCustomers(s.toString().trim())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // SELECT CUSTOMER
        customerListView.setOnItemClickListener {
                _, _, position, _ ->

            selectCustomer(
                customerNameList[position],
                customerPhoneList[position]
            )
        }

        // ADD UDHAAR
        addUdhar.setOnClickListener {
            addEntry("UDHAR")
        }

        // ADD JAMA
        addJama.setOnClickListener {
            addEntry("JAMA")
        }

        // WHATSAPP REMINDER
        whatsappReminder.setOnClickListener {

            if (selectedPhone.isEmpty()) {

                Toast.makeText(
                    this,
                    "पहले ग्राहक चुनें",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val balance = String.format(
                Locale.getDefault(),
                "%.2f",
                database.getBalance(selectedPhone)
            )

            val message =
                "प्रिय ग्राहक $selectedName जी, Dukaan Khata Pro के अनुसार आपका कुल बकाया ₹$balance है। धन्यवाद!"

            try {

                val cleanPhone =
                    selectedPhone.filter { it.isDigit() }

                val whatsappPhone =
                    if (cleanPhone.length == 10) {
                        "91$cleanPhone"
                    } else {
                        cleanPhone
                    }

                val url =
                    "https://wa.me/$whatsappPhone?text=${Uri.encode(message)}"

                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
                )

                startActivity(intent)

            } catch (e: Exception) {

                Toast.makeText(
                    this,
                    "WhatsApp नहीं खुल सका",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // SHARE PDF
        sharePdfButton.setOnClickListener {

            if (selectedPhone.isEmpty()) {

                Toast.makeText(
                    this,
                    "पहले ग्राहक चुनें",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            generateAndSharePdf()
        }
    }

    // OPEN MAIN APP
    private fun openMainApp() {

        lockScreenLayout.visibility = View.GONE
        mainAppScroll.visibility = View.VISIBLE

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

            if (checkSelfPermission(
                    Manifest.permission.SEND_SMS
                ) != PackageManager.PERMISSION_GRANTED
            ) {

                requestPermissions(
                    arrayOf(Manifest.permission.SEND_SMS),
                    101
                )
            }
        }
    }

    // SELECT CUSTOMER
    private fun selectCustomer(name: String, phone: String) {

        selectedName = name
        selectedPhone = phone

        selectedCustomerSection.visibility = View.VISIBLE

        selectedCustomerTitle.text =
            "ग्राहक: $name ($phone)"

        updateBalanceAndHistory()
    }

    // LOAD CUSTOMERS
    private fun loadCustomers(query: String) {

        customerDisplayList.clear()
        customerPhoneList.clear()
        customerNameList.clear()

        var totalMarket = 0.0

        val cursor = database.getCustomers()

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

                if (
                    query.isEmpty() ||
                    name.contains(query, ignoreCase = true) ||
                    phone.contains(query)
                ) {

                    val formattedBal = String.format(
                        Locale.getDefault(),
                        "%.2f",
                        balance
                    )

                    customerDisplayList.add(
                        "👤 $name ($phone)\n    कुल बाकी: ₹$formattedBal"
                    )

                    customerNameList.add(name)
                    customerPhoneList.add(phone)
                }

            } while (cursor.moveToNext())
        }

        cursor.close()

        totalMarketBalance.text =
            "बाज़ार में कुल उधार: ₹" +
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

    // ADD TRANSACTION
    private fun addEntry(type: String) {

        if (selectedPhone.isEmpty()) {

            Toast.makeText(
                this,
                "पहले ग्राहक चुनें",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val amountText =
            amountInput.text.toString().trim()

        val note =
            noteInput.text.toString().trim()

        val amount =
            amountText.toDoubleOrNull()

        if (amount == null || amount <= 0) {

            Toast.makeText(
                this,
                "सही रकम दर्ज करें",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (
            type == "JAMA" &&
            amount > database.getBalance(selectedPhone)
        ) {

            Toast.makeText(
                this,
                "जमा रकम कुल बाकी से अधिक है",
                Toast.LENGTH_SHORT
            ).show()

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

        if (saved) {

            amountInput.setText("")
            noteInput.setText("")

            updateBalanceAndHistory()

            loadCustomers(
                searchInput.text.toString().trim()
            )

            val newBalance = String.format(
                Locale.getDefault(),
                "%.2f",
                database.getBalance(selectedPhone)
            )

            val actionText =
                if (type == "UDHAR") {
                    "उधार दर्ज हुआ"
                } else {
                    "जमा प्राप्त हुआ"
                }

            Toast.makeText(
                this,
                "$actionText!",
                Toast.LENGTH_SHORT
            ).show()

            // AUTO SMS
            if (autoSmsCheckbox.isChecked) {

                val smsMessage =
                    "प्रिय ग्राहक $selectedName जी, Dukaan Khata Pro में ₹$amount की एंट्री हुई है। $actionText ($date)। आपका कुल बाकी ₹$newBalance है। धन्यवाद!"

                sendFreeSmsAlert(
                    selectedPhone,
                    smsMessage
                )
            }
        }
    }

    // SEND SMS
    private fun sendFreeSmsAlert(
        phone: String,
        message: String
    ) {

        try {

            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                checkSelfPermission(
                    Manifest.permission.SEND_SMS
                ) != PackageManager.PERMISSION_GRANTED
            ) {

                Toast.makeText(
                    this,
                    "SMS भेजने की अनुमति दें",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            val smsManager = SmsManager.getDefault()

            smsManager.sendTextMessage(
                phone,
                null,
                message,
                null,
                null
            )

            Toast.makeText(
                this,
                "ग्राहक को SMS भेज दिया गया",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "SMS नहीं जा सका। SIM या बैलेंस जांचें",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // UPDATE BALANCE AND HISTORY
    private fun updateBalanceAndHistory() {

        val balance =
            database.getBalance(selectedPhone)

        balanceText.text =
            "कुल बाकी: ₹" +
                    String.format(
                        Locale.getDefault(),
                        "%.2f",
                        balance
                    )

        val historyList = ArrayList<String>()

        val cursor =
            database.getTransactions(selectedPhone)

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

                val label =
                    if (type == "UDHAR") {
                        "🔴 उधार (+)"
                    } else {
                        "🟢 जमा (-)"
                    }

                val noteText =
                    if (note.isNotEmpty()) {
                        "\nनोट: $note"
                    } else {
                        ""
                    }

                historyList.add(
                    "$label : ₹$amount  |  $date$noteText"
                )

            } while (cursor.moveToNext())
        }

        cursor.close()

        transactionListView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            historyList
        )
    }

    // GENERATE AND SHARE PDF
    private fun generateAndSharePdf() {

        try {

            val pdfDocument = PdfDocument()

            val pageInfo =
                PdfDocument.PageInfo.Builder(
                    595,
                    842,
                    1
                ).create()

            val page =
                pdfDocument.startPage(pageInfo)

            val canvas = page.canvas
            val paint = Paint()

            paint.textSize = 20f
            paint.isFakeBoldText = true

            canvas.drawText(
                "Dukaan Khata Pro - ग्राहक खाता विवरण",
                40f,
                50f,
                paint
            )

            paint.textSize = 14f
            paint.isFakeBoldText = false

            canvas.drawText(
                "प्रिय ग्राहक: $selectedName",
                40f,
                85f,
                paint
            )

            canvas.drawText(
                "मोबाइल नंबर: $selectedPhone",
                40f,
                105f,
                paint
            )

            val balance = String.format(
                Locale.getDefault(),
                "%.2f",
                database.getBalance(selectedPhone)
            )

            paint.isFakeBoldText = true

            canvas.drawText(
                "कुल बाकी राशि: ₹$balance",
                40f,
                130f,
                paint
            )

            canvas.drawLine(
                40f,
                145f,
                550f,
                145f,
                paint
            )

            paint.isFakeBoldText = false
            paint.textSize = 12f

            var yPos = 170f

            val cursor =
                database.getTransactions(selectedPhone)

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

                    val label =
                        if (type == "UDHAR") {
                            "उधार (+)"
                        } else {
                            "जमा (-)"
                        }

                    canvas.drawText(
                        "$date | $label 
