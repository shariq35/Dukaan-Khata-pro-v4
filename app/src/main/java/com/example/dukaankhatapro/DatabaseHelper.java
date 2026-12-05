
package com.example.dukaankhatapro;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "dukaan_khata.db";
    private static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL(
            "CREATE TABLE customers (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "name TEXT NOT NULL," +
            "phone TEXT NOT NULL UNIQUE)"
        );

        db.execSQL(
            "CREATE TABLE transactions (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "customer_phone TEXT NOT NULL," +
            "type TEXT NOT NULL," +
            "amount REAL NOT NULL," +
            "date TEXT," +
            "note TEXT)"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {
    }

    public boolean addCustomer(String name, String phone) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("phone", phone);

        return db.insert("customers", null, values) != -1;
    }

    public boolean addTransaction(String phone,
                                  String type,
                                  double amount,
                                  String date,
                                  String note) {

        if (amount <= 0) return false;

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("customer_phone", phone);
        values.put("type", type);
        values.put("amount", amount);
        values.put("date", date);
        values.put("note", note);

        return db.insert("transactions", null, values) != -1;
    }

    public double getBalance(String phone) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
            "SELECT " +
            "COALESCE(SUM(CASE WHEN type='UDHAR' " +
            "THEN amount ELSE 0 END),0) - " +
            "COALESCE(SUM(CASE WHEN type='JAMA' " +
            "THEN amount ELSE 0 END),0) " +
            "FROM transactions WHERE customer_phone=?",
            new String[]{phone}
        );

        double balance = 0;

        if (cursor.moveToFirst()) {
            balance = cursor.getDouble(0);
        }

        cursor.close();
        return balance;
    }

    public Cursor getTransactions(String phone) {
        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
            "SELECT * FROM transactions " +
            "WHERE customer_phone=? ORDER BY id DESC",
            new String[]{phone}
        );
    }

    public Cursor getCustomers() {
        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
            "SELECT * FROM customers ORDER BY name ASC",
            null
        );
    }
}
