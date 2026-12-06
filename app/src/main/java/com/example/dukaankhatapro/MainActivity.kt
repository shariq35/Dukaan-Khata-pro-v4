package com.example.dukaankhatapro

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var database: DatabaseHelper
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

    private var selectedPhone: String = ""
    private var selectedName: String = ""

    private val customerDisplayList = ArrayList<String>()
    private val customerPhoneList = ArrayList<String>()
    private val customerNameList = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        database = DatabaseHelper(this)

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

        val addCustomer: Button = findViewById(R.id.addCustomer)
        val addUdhar: Button = findViewById(R.id.addUdhar)
        val addJama: Button = findViewById(R.id.addJama)
        val whatsappReminder: Button = findViewById(R.id.whatsappReminder)

        loadCustomers("")

        addCustomer.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val phone = phoneInput.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "नाम और मोबाइल नंबर भरें", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (database.addCustomer(name, phone)) {
                nameInput.setText("")
                phoneInput.setText("")
                selectCustomer(name, phone)
                loadCustomers(searchInput.text.toString().trim())
                Toast.makeText(this, "ग्राहक जुड़ गया", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "यह मोबाइल नंबर पहले से जुड़ा है", Toast.LENGTH_SHORT).show()
            }
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                loadCustomers(s.toString().trim())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        customerListView.setOnItemClickListener { _, _, position, _ ->
            val name = customerNameList[position]
            val phone = customerPhoneList[position]
            selectCustomer(name, phone)
        }

        addUdhar.setOnClickListener { addEntry("UDHAR") }
        addJama.setOnClickListener { addEntry("JAMA") }

        whatsappReminder.setOnClickListener {
            if (selectedPhone.isEmpty()) return@setOnClickListener
            val balance = database.getBalance(selectedPhone)
            val formattedBalance = String.format(Locale.getDefault(), "%.2f", balance)
            val message = "नमस्ते $selectedName जी, Dukaan Khata Pro के अनुसार आपका कुल बकाया ₹$formattedBalance है। कृपया जल्द भुगतान करें। धन्यवाद!"

            try {
                val cleanPhone = if (selectedPhone.length == 10) "91$selectedPhone" else selectedPhone
                val url = "https://whatsapp.com" + URLEncoder.encode(message, "UTF-8")
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "WhatsApp नहीं मिला", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun selectCustomer(name: String, phone: String) {
        selectedName = name
        selectedPhone = phone
        selectedCustomerSection.visibility = View.VISIBLE
        selectedCustomerTitle.text = "ग्राहक: $name ($phone)"
        updateBalanceAndHistory()
    }

    private fun loadCustomers(query: String) {
        customerDisplayList.clear()
        customerPhoneList.clear()
        customerNameList.clear()

        var totalMarket = 0.0
        val cursor = database.getCustomers()

        if (cursor.moveToFirst()) {
            do {
                val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                val phone = cursor.getString(cursor.getColumnIndexOrThrow("phone"))
                val balance = database.getBalance(phone)
                totalMarket += balance

                if (query.isEmpty() || name.contains(query, ignoreCase = true) || phone.contains(query)) {
                    val formattedBal = String.format(Locale.getDefault(), "%.2f", balance)
                    customerDisplayList.add("$name ($phone)\nबाकी: ₹$formattedBal")
                    customerNameList.add(name)
                    customerPhoneList.add(phone)
                }
            } while (cursor.moveToNext())
        }
        cursor.close()

        totalMarketBalance.text = "बाज़ार में कुल उधार: ₹" + String.format(Locale.getDefault(), "%.2f", totalMarket)
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, customerDisplayList)
        customerListView.adapter = adapter
    }

    private fun addEntry(type: String) {
        if (selectedPhone.isEmpty()) {
            Toast.makeText(this, "पहले ऊपर से कोई ग्राहक चुनें", Toast.LENGTH_SHORT).show()
            return
        }

        val amountText = amountInput.text.toString().trim()
        val note = noteInput.text.toString().trim()
        if (amountText.isEmpty()) {
            Toast.makeText(this, "रकम डालें", Toast.LENGTH_SHORT).show()
            return
        }

        val amount = amountText.toDoubleOrNull() ?: return
        if (amount <= 0) return

        if (type == "JAMA" && amount > database.getBalance(selectedPhone)) {
            Toast.makeText(this, "जमा रकम कुल बाकी से अधिक है", Toast.LENGTH_SHORT).show()
            return
        }

        val date = SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault()).format(Date())
        val saved = database.addTransaction(selectedPhone, type, amount, date, note)

        if (saved) {
            amountInput.setText("")
            noteInput.setText("")
            updateBalanceAndHistory()
            loadCustomers(searchInput.text.toString().trim())
            Toast.makeText(this, "हिसाब दर्ज हो गया", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateBalanceAndHistory() {
        val balance = database.getBalance(selectedPhone)
        balanceText.text = "कुल बाकी: ₹" + String.format(Locale.getDefault(), "%.2f", balance)

        val historyList = ArrayList<String>()
        val cursor = database.getTransactions(selectedPhone)
        if (cursor.moveToFirst()) {
            do {
                val type = cursor.getString(cursor.getColumnIndexOrThrow("type"))
                val amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount"))
                val date = cursor.getString(cursor.getColumnIndexOrThrow("date")) ?: ""
                val note = cursor.getString(cursor.getColumnIndexOrThrow("note")) ?: ""

                val label = if (type == "UDHAR") "उधार (+)" else "जमा (-)"
                val noteText = if (note.isNotEmpty()) "\nनोट: $note" else ""
                historyList.add("$label : ₹$amount  |  $date$noteText")
            } while (cursor.moveToNext())
        }
        cursor.close()

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, historyList)
        transactionListView.adapter = adapter
    }
}
