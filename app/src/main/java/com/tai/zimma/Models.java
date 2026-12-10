package com.tai.zimma;

class Models {
    static class User {
        long id;
        String username;
        String mobile;
        User(long id, String username, String mobile) {
            this.id = id;
            this.username = username;
            this.mobile = mobile;
        }
    }

    static class Customer {
        long id;
        String name;
        String phone;
        String note;
        long balance;
        Customer(long id, String name, String phone, String note, long balance) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.note = note;
            this.balance = balance;
        }
    }

    static class Txn {
        long id;
        long customerId;
        String customerName;
        String type;
        long amount;
        String note;
        long createdAt;
        Txn(long id, long customerId, String customerName, String type, long amount, String note, long createdAt) {
            this.id = id;
            this.customerId = customerId;
            this.customerName = customerName;
            this.type = type;
            this.amount = amount;
            this.note = note;
            this.createdAt = createdAt;
        }
    }
}
