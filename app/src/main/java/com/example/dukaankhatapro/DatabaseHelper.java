package com.example.dukaankhatapro;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "dukaan_khata.db";
    private static final int DB_VERSION = 2;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
            "CREATE TABLE customers (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "name TEXT NOT NULL," +
            "phone TEXT)"
        );

        db.execSQL(
            "CREATE UNIQUE INDEX idx_customer_phone " +
            "ON customers(phone) " +
            "WHERE phone IS NOT NULL AND phone != ''"
        );

        db.execSQL(
            "CREATE TABLE transactions (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "customer_id TEXT NOT NULL," +
            "customer_phone TEXT NOT NULL DEFAULT ''," +
            "type TEXT NOT NULL," +
            "amount REAL NOT NULL," +
            "date TEXT," +
            "note TEXT)"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {

        if (oldVersion < 2) {

            db.beginTransaction();

            try {

                // पुरानी ग्राहक टेबल सुरक्षित रखें
                db.execSQL(
                    "ALTER TABLE customers RENAME TO customers_old"
                );

                // नई ग्राहक टेबल
                db.execSQL(
                    "CREATE TABLE customers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL," +
                    "phone TEXT)"
                );

                // पुराने ग्राहक वापस जोड़ें
                db.execSQL(
                    "INSERT INTO customers (id, name, phone) " +
                    "SELECT id, name, phone FROM customers_old"
                );

                // खाली नंबर वाले ग्राहक भी जुड़ सकेंगे
                db.execSQL(
                    "CREATE UNIQUE INDEX idx_customer_phone " +
                    "ON customers(phone) " +
                    "WHERE phone IS NOT NULL AND phone != ''"
                );

                // पुराने लेन-देन में ग्राहक ID जोड़ें
                db.execSQL(
                    "ALTER TABLE transactions " +
                    "ADD COLUMN customer_id TEXT"
                );

                // पुराने नंबर से ग्राहक की ID पहचानें
                db.execSQL(
                    "UPDATE transactions SET customer_id = (" +
                    "SELECT CAST(customers.id AS TEXT) " +
                    "FROM customers " +
                    "WHERE customers.phone = transactions.customer_phone" +
                    ")"
                );

                // जिनका मिलान नहीं हुआ, उनके लिए पुराना नंबर रखें
                db.execSQL(
                    "UPDATE transactions " +
                    "SET customer_id = customer_phone " +
                    "WHERE customer_id IS NULL"
                );

                // पुरानी ग्राहक टेबल हटाएँ
                db.execSQL(
                    "DROP TABLE customers_old"
                );

                db.setTransactionSuccessful();

            } finally {
                db.endTransaction();
            }
        }
    }

    // ग्राहक जोड़ना और उसकी अलग ID प्राप्त करना
    public long addCustomerWithId(String name, String phone) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("name", name);
        values.put("phone", phone == null ? "" : phone);

        return db.insert("customers", null, values);
    }

    // पुराने कोड के लिए सुविधा
    public boolean addCustomer(String name, String phone) {

        return addCustomerWithId(name, phone) != -1;
    }

    // नया लेन-देन जोड़ना
    public boolean addTransaction(
            String customerId,
            String type,
            double amount,
            String date,
            String note) {

        if (amount <= 0 ||
            Double.isNaN(amount) ||
            Double.isInfinite(amount)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("customer_id", customerId);

        // पुराने डेटाबेस के अनिवार्य कॉलम के लिए
        values.put("customer_phone", "");

        values.put("type", type);
        values.put("amount", amount);
        values.put("date", date);
        values.put("note", note);

        return db.insert("transactions", null, values) != -1;
    }

    // ग्राहक का कुल बाकी
    public double getBalance(String customerId) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
            "SELECT " +
            "COALESCE(SUM(CASE WHEN type='UDHAR' " +
            "THEN amount ELSE 0 END),0) - " +
            "COALESCE(SUM(CASE WHEN type='JAMA' " +
            "THEN amount ELSE 0 END),0) " +
            "FROM transactions WHERE customer_id=?",

            new String[]{customerId}
        );

        double balance = 0;

        try {
            if (cursor.moveToFirst()) {
                balance = cursor.getDouble(0);
            }
        } finally {
            cursor.close();
        }

        return balance;
    }

    // ग्राहक की पूरी लेन-देन हिस्ट्री
    public Cursor getTransactions(String customerId) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
            "SELECT * FROM transactions " +
            "WHERE customer_id=? ORDER BY id DESC",

            new String[]{customerId}
        );
    }

    // सभी ग्राहकों की सूची
    public Cursor getCustomers() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
            "SELECT * FROM customers ORDER BY name ASC",
            null
        );
    }
}
