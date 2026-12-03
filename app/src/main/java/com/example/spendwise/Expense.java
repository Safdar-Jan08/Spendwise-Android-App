package com.example.spendwise;

public class Expense {
    public final long id;
    public final String title;
    public final double amount;
    public final String category;
    public final String date;
    public final String note;

    public Expense(long id, String title, double amount, String category, String date, String note) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.note = note;
    }
}