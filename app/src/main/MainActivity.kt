package com.example.dukaankhatapro

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color
import android.view.Gravity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 24)
            setBackgroundColor(Color.WHITE)
        }

        val title = TextView(this).apply {
            text = "Dukaan Khata Pro"
            textSize = 26f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "आपकी दुकान का डिजिटल उधार खाता"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 25)
        }

        val addCustomer = EditText(this).apply {
            hint = "ग्राहक का नाम"
        }

        val phone = EditText(this).apply {
            hint = "मोबाइल नंबर"
            inputType = 3
        }

        val addButton = Button(this).apply {
            text = "ग्राहक जोड़ें"
        }

        val customerList = TextView(this).apply {
            text = "ग्राहक सूची अभी खाली है"
            textSize = 18f
            setPadding(0, 25, 0, 10)
        }

        addButton.setOnClickListener {
            val name = addCustomer.text.toString().trim()
            val number = phone.text.toString().trim()

            if (name.isEmpty() || number.length != 10) {
                Toast.makeText(
                    this,
                    "सही नाम और 10 अंकों का मोबाइल नंबर डालें",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                customerList.text =
                    "ग्राहक: $name\nमोबाइल: $number"
                Toast.makeText(
                    this,
                    "ग्राहक जोड़ा गया",
                    Toast.LENGTH_SHORT
                ).show()

                addCustomer.text.clear()
                phone.text.clear()
            }
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(addCustomer)
        layout.addView(phone)
        layout.addView(addButton)
        layout.addView(customerList)

        setContentView(layout)
    }
}
