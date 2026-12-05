
package com.example.dukaankhatapro;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    DatabaseHelper database;
    EditText nameInput, phoneInput, amountInput;
    TextView balanceText;
    String selectedPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        database = new DatabaseHelper(this);

        nameInput = findViewById(R.id.customerName);
        phoneInput = findViewById(R.id.customerPhone);
        amountInput = findViewById(R.id.amountInput);
        balanceText = findViewById(R.id.balanceText);

        Button addCustomer = findViewById(R.id.addCustomer);
        Button addUdhar = findViewById(R.id.addUdhar);
        Button addJama = findViewById(R.id.addJama);

        addCustomer.setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            String phone = phoneInput.getText().toString().trim();

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "नाम और मोबाइल नंबर भरें",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            if (database.addCustomer(name, phone)) {
                selectedPhone = phone;
                updateBalance();
                Toast.makeText(this, "ग्राहक जुड़ गया",
                    Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "ग्राहक पहले से मौजूद है",
                    Toast.LENGTH_SHORT).show();
            }
        });

        addUdhar.setOnClickListener(v -> addEntry("UDHAR"));
        addJama.setOnClickListener(v -> addEntry("JAMA"));
    }

    private void addEntry(String type) {
        if (selectedPhone.isEmpty()) {
            Toast.makeText(this, "पहले ग्राहक जोड़ें",
                Toast.LENGTH_SHORT).show();
            return;
        }

        String amountText = amountInput.getText().toString().trim();

        if (amountText.isEmpty()) return;

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            return;
        }

        if (amount <= 0) return;

        if (type.equals("JAMA") &&
            amount > database.getBalance(selectedPhone)) {
            Toast.makeText(this, "जमा रकम बाकी से अधिक है",
                Toast.LENGTH_SHORT).show();
            return;
        }

        String date = new SimpleDateFormat(
            "dd-MM-yyyy HH:mm", Locale.getDefault()
        ).format(new Date());

        boolean saved = database.addTransaction(
            selectedPhone, type, amount, date, ""
        );

        if (saved) {
            amountInput.setText("");
            updateBalance();
        }
    }

    private void updateBalance() {
        double balance = database.getBalance(selectedPhone);
        balanceText.setText(
            "कुल बाकी: ₹" + String.format(Locale.getDefault(),
            "%.2f", balance)
        );
    }
}
