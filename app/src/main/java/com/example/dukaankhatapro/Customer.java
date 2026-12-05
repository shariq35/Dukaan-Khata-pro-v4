
package com.example.dukaankhatapro;

public class Customer {
    public String name;
    public String phone;
    public double totalUdhar;
    public double totalJama;

    public Customer(String name, String phone) {
        this.name = name;
        this.phone = phone;
        this.totalUdhar = 0;
        this.totalJama = 0;
    }

    public double getBalance() {
        return totalUdhar - totalJama;
    }

    public void addUdhar(double amount) {
        if (amount > 0) {
            totalUdhar += amount;
        }
    }

    public void addJama(double amount) {
        if (amount > 0 && amount <= getBalance()) {
            totalJama += amount;
        }
    }
}
