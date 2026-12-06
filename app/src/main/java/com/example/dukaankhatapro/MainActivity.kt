package com.example.dukaankhatapro

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var database: DatabaseHelper
    private lateinit var nameInput: EditText
    private lateinit var phoneInput: EditText
    private lateinit var amountInput: EditText
    private lateinit var balanceText: TextView
    private var selectedPhone: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        database = DatabaseHelper(this)

        nameInput = findViewById(R.id.customerName)
        phoneInput = findViewById(R.id.customerPhone)
        amountInput = findViewById(R.id.amountInput)
        balanceText = findViewById(R.id.balanceText)

        val addCustomer: Button = findViewById(R.id.addCustomer)
        val addUdhar: Button = findViewById(R.id.addUdhar)
        val addJama: Button = findViewById(R.id.addJama)

        addCustomer.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val phone = phoneInput.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "नाम और मोबाइल नंबर भरें", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (database.addCustomer(name, phone)) {
                selectedPhone = phone
                updateBalance()
                Toast.makeText(this, "ग्राहक जुड़ गया", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "ग्राहक पहले से मौजूद है", Toast.LENGTH_SHORT).show()
            }
        }

        addUdhar.setOnClickListener { addEntry("UDHAR") }
        addJama.setOnClickListener { addEntry("JAMA") }
    }

    private fun addEntry(type: String) {
        if (selectedPhone.isEmpty()) {
            Toast.makeText(this, "पहले ग्राहक जोड़ें", Toast.LENGTH_SHORT).show()
            return
        }

        val amountText = amountInput.text.toString().trim()
        if (amountText.isEmpty()) return

        val amount = amountText.toDoubleOrNull() ?: return
        if (amount <= 0) return

        if (type == "JAMA" && amount > database.getBalance(selectedPhone)) {
            Toast.makeText(this, "जमा रकम बाकी से अधिक है", Toast.LENGTH_SHORT).show()
            return
        }

        val date = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(Date())
        val saved = database.addTransaction(selectedPhone, type, amount, date, "")

        if (saved) {
            amountInput.setText("")
            updateBalance()
        }
    }

    private fun updateBalance() {
        val balance = database.getBalance(selectedPhone)
        balanceText.text = "कुल बाकी: ₹" + String.format(Locale.getDefault(), "%.2f", balance)
    }
}
