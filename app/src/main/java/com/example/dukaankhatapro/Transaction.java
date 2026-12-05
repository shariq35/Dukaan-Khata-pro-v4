
package com.example.dukaankhatapro;

public class Transaction {
    public String customerPhone;
    public String type;
    public double amount;
    public String date;
    public String note;

    public Transaction(String customerPhone, String type,
                       double amount, String date, String note) {
        this.customerPhone = customerPhone;
        this.type = type;
        this.amount = amount;
        this.date = date;
        this.note = note;
    }
}
