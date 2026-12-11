package com.example.dukaankhatapro;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "dukaan_khata.db";
    private static final int DB_VERSION = 5;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
           "CREATE TABLE customers (" +
          "id INTEGER PRIMARY KEY AUTOINCREMENT," +
           "name TEXT NOT NULL," +
           "phone TEXT," +  
            "photo_uri TEXT," +
          "is_active INTEGER NOT NULL DEFAULT 1)"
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
            "customer_name TEXT NOT NULL DEFAULT ''," +
            "type TEXT NOT NULL," +
            "amount REAL NOT NULL," +
            "date TEXT," +
            "note TEXT)"
        );
    }

    @Override
    public void onUpgrade(
        SQLiteDatabase db,
        int oldVersion,
        int newVersion
    ) {

        if (oldVersion < 2) {

            db.beginTransaction();

            try {

                db.execSQL(
                    "ALTER TABLE customers RENAME TO customers_old"
                );

                db.execSQL(
                    "CREATE TABLE customers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL," +
                    "phone TEXT)"
                );

                db.execSQL(
                    "INSERT INTO customers (id, name, phone) " +
                    "SELECT id, name, phone FROM customers_old"
                );

                db.execSQL(
                    "CREATE UNIQUE INDEX idx_customer_phone " +
                    "ON customers(phone) " +
                    "WHERE phone IS NOT NULL AND phone != ''"
                );

                db.execSQL(
                    "ALTER TABLE transactions " +
                    "ADD COLUMN customer_id TEXT"
                );

                db.execSQL(
                    "UPDATE transactions SET customer_id = (" +
                    "SELECT CAST(customers.id AS TEXT) " +
                    "FROM customers " +
                    "WHERE customers.phone = transactions.customer_phone)"
                );

                db.execSQL(
                    "UPDATE transactions SET customer_id = customer_phone " +
                    "WHERE customer_id IS NULL"
                );

                db.execSQL("DROP TABLE customers_old");

                db.setTransactionSuccessful();

            } finally {
                db.endTransaction();
            }
        }

        if (oldVersion < 3) {

            db.beginTransaction();

            try {

                db.execSQL(
                    "ALTER TABLE transactions " +
                    "ADD COLUMN customer_name TEXT NOT NULL DEFAULT ''"
                );

                db.execSQL(
                    "UPDATE transactions SET customer_name = (" +
                    "SELECT name FROM customers " +
                    "WHERE CAST(customers.id AS TEXT) = transactions.customer_id) " +
                    "WHERE customer_name = ''"
                );

                db.setTransactionSuccessful();

            } finally {
                db.endTransaction();
            }
        }

        if (oldVersion < 4) {

            db.execSQL(
                "ALTER TABLE customers " +
                "ADD COLUMN is_active INTEGER NOT NULL DEFAULT 1"
            );
        }
          if (oldVersion < 5) {

    db.execSQL(
        "ALTER TABLE customers " +
        "ADD COLUMN photo_uri TEXT"
    );
          }
        
    }

    // ग्राहक जोड़ना
    public long addCustomerWithId(String name, String phone) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("phone", phone == null ? "" : phone);
        values.put("is_active", 1);

        return db.insert("customers", null, values);
    }

    public boolean addCustomer(String name, String phone) {
        return addCustomerWithId(name, phone) != -1;
    }

    // ग्राहक का नाम प्राप्त करना
    public String getCustomerName(String customerId) {

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
            "SELECT name FROM customers WHERE id=?",
            new String[]{customerId}
        );

        String name = "";

        try {
            if (cursor.moveToFirst()) {
                name = cursor.getString(0);
            }
        } finally {
            cursor.close();
        }

        return name;
    }

    // ग्राहक का नाम Edit करना
    public boolean updateCustomerName(
        String customerId,
        String newName
    ) {

        if (newName == null || newName.trim().isEmpty()) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("name", newName.trim());

        return db.update(
            "customers",
            values,
            "id=?",
            new String[]{customerId}
        ) > 0;
    }
             // ग्राहक की फोटो सेव करना
public boolean updateCustomerPhoto(String customerId, String photoUri) {

    SQLiteDatabase db = getWritableDatabase();

    ContentValues values = new ContentValues();
    values.put("photo_uri", photoUri);

    return db.update(
        "customers",
        values,
        "id=?",
        new String[]{customerId}
    ) > 0;
}

// ग्राहक की फोटो प्राप्त करना
public String getCustomerPhoto(String customerId) {

    SQLiteDatabase db = getReadableDatabase();

    Cursor cursor = db.rawQuery(
        "SELECT photo_uri FROM customers WHERE id=?",
        new String[]{customerId}
    );

    String photoUri = null;

    try {
        if (cursor.moveToFirst()) {
            photoUri = cursor.getString(0);
        }
    } finally {
        cursor.close();
    }

    return photoUri;
}
    
    // नया लेन-देन जोड़ना
    public boolean addTransaction(
        String customerId,
        String type,
        double amount,
        String date,
        String note
    ) {

        if (amount <= 0 ||
            Double.isNaN(amount) ||
            Double.isInfinite(amount)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        String customerName = getCustomerName(customerId);

        ContentValues values = new ContentValues();

        values.put("customer_id", customerId);
        values.put("customer_phone", "");
        values.put("customer_name", customerName);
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

    // ग्राहक की पूरी हिस्ट्री
    public Cursor getTransactions(String customerId) {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
            "SELECT * FROM transactions " +
            "WHERE customer_id=? ORDER BY id DESC",
            new String[]{customerId}
        );
    }

    // चालू ग्राहकों की सूची
    public Cursor getCustomers() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
            "SELECT * FROM customers " +
            "WHERE is_active=1 ORDER BY name ASC",
            null
        );
    }

    // बंद ग्राहकों की अलग सूची
    public Cursor getClosedCustomers() {

        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
            "SELECT * FROM customers " +
            "WHERE is_active=0 ORDER BY name ASC",
            null
        );
    }

    // ग्राहक का खाता बंद करना
    public void closeCustomerAccount(int customerId) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("is_active", 0);

        db.update(
            "customers",
            values,
            "id=?",
            new String[]{String.valueOf(customerId)}
        );
    }

    // पुराने MainActivity कोड के लिए
    // अब ग्राहक डिलीट नहीं होगा, सिर्फ बंद होगा
    public void deleteCustomerOnly(int customerId) {
        closeCustomerAccount(customerId);
    }

    // बंद खाता दोबारा चालू करना
    public void reopenCustomerAccount(int customerId) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("is_active", 1);

        db.update(
            "customers",
            values,
            "id=?",
            new String[]{String.valueOf(customerId)}
        );
    }

    // ग्राहक को स्थायी रूप से हटाना
    // केवल पूरा हिसाब शून्य होने पर
    public boolean deleteCustomerPermanently(String customerId) {

        if (Math.abs(getBalance(customerId)) > 0.001) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        db.beginTransaction();

        try {

            db.delete(
                "transactions",
                "customer_id=?",
                new String[]{customerId}
            );

            int deleted = db.delete(
                "customers",
                "id=?",
                new String[]{customerId}
            );

            db.setTransactionSuccessful();

            return deleted > 0;

        } finally {
            db.endTransaction();
        }
    }

    // किसी एक ट्रांजैक्शन को हटाना
    public void deleteTransaction(int transactionId) {

        SQLiteDatabase db = getWritableDatabase();

        db.delete(
            "transactions",
            "id=?",
            new String[]{String.valueOf(transactionId)}
        );
    }

    // किसी ग्राहक की पूरी हिस्ट्री हटाना
    public void deleteCustomerHistory(String customerId) {

        SQLiteDatabase db = getWritableDatabase();

        db.delete(
            "transactions",
            "customer_id=?",
            new String[]{customerId}
        );
    }
}
