package com.tai.zimma;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

class DBHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "zimmiti_local.db";
    private static final int DB_VERSION = 1;

    DBHelper(Context context) { super(context, DB_NAME, null, DB_VERSION); }

    @Override public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL COLLATE NOCASE UNIQUE, mobile TEXT NOT NULL UNIQUE, salt TEXT NOT NULL, password_hash TEXT NOT NULL, created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE customers (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, name TEXT NOT NULL, phone TEXT, note TEXT, created_at INTEGER NOT NULL, FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)");
        db.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, customer_id INTEGER NOT NULL, type TEXT NOT NULL CHECK(type IN ('DEBT','PAYMENT')), amount INTEGER NOT NULL CHECK(amount > 0), note TEXT, created_at INTEGER NOT NULL, FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE, FOREIGN KEY(customer_id) REFERENCES customers(id) ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX idx_customers_user ON customers(user_id)");
        db.execSQL("CREATE INDEX idx_transactions_user_date ON transactions(user_id, created_at DESC)");
        db.execSQL("CREATE INDEX idx_transactions_customer ON transactions(customer_id, created_at DESC)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Increment DB_VERSION and add explicit migrations here when the schema changes.
    }

    long register(String username, String mobile, String password) {
        if (usernameExists(username)) return -2;
        if (mobileExists(mobile)) return -3;
        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        String salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP);
        String hash = hashPassword(password, saltBytes);
        ContentValues cv = new ContentValues();
        cv.put("username", username.trim());
        cv.put("mobile", mobile.trim());
        cv.put("salt", salt);
        cv.put("password_hash", hash);
        cv.put("created_at", System.currentTimeMillis());
        try {
            return getWritableDatabase().insertOrThrow("users", null, cv);
        } catch (Exception e) {
            return -1;
        }
    }

    private boolean usernameExists(String username) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id FROM users WHERE username=? COLLATE NOCASE LIMIT 1", new String[]{username.trim()})) {
            return c.moveToFirst();
        }
    }

    private boolean mobileExists(String mobile) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id FROM users WHERE mobile=? LIMIT 1", new String[]{mobile.trim()})) {
            return c.moveToFirst();
        }
    }

    Models.User authenticate(String identifier, String password) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,username,mobile,salt,password_hash FROM users WHERE username=? COLLATE NOCASE OR mobile=? LIMIT 1",
                new String[]{identifier.trim(), identifier.trim()})) {
            if (!c.moveToFirst()) return null;
            byte[] salt = Base64.decode(c.getString(3), Base64.NO_WRAP);
            String candidate = hashPassword(password, salt);
            if (!constantTimeEquals(candidate, c.getString(4))) return null;
            return new Models.User(c.getLong(0), c.getString(1), c.getString(2));
        } catch (Exception e) {
            return null;
        }
    }

    Models.User getUser(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id,username,mobile FROM users WHERE id=?", new String[]{String.valueOf(userId)})) {
            if (c.moveToFirst()) return new Models.User(c.getLong(0), c.getString(1), c.getString(2));
        }
        return null;
    }

    long addCustomer(long userId, String name, String phone, String note) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId); cv.put("name", name.trim()); cv.put("phone", phone.trim());
        cv.put("note", note.trim()); cv.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("customers", null, cv);
    }

    boolean updateCustomer(long userId, long customerId, String name, String phone, String note) {
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim()); cv.put("phone", phone.trim()); cv.put("note", note.trim());
        return getWritableDatabase().update("customers", cv, "id=? AND user_id=?", new String[]{String.valueOf(customerId), String.valueOf(userId)}) > 0;
    }

    boolean deleteCustomer(long userId, long customerId) {
        return getWritableDatabase().delete("customers", "id=? AND user_id=?", new String[]{String.valueOf(customerId), String.valueOf(userId)}) > 0;
    }

    Models.Customer getCustomer(long userId, long customerId) {
        String sql = "SELECT c.id,c.name,IFNULL(c.phone,''),IFNULL(c.note,'')," + balanceExpression() +
                " AS balance FROM customers c WHERE c.user_id=? AND c.id=?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(userId), String.valueOf(customerId)})) {
            if (c.moveToFirst()) return new Models.Customer(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4));
        }
        return null;
    }

    List<Models.Customer> getCustomers(long userId, String search) {
        List<Models.Customer> out = new ArrayList<>();
        String sql = "SELECT c.id,c.name,IFNULL(c.phone,''),IFNULL(c.note,'')," + balanceExpression() +
                " AS balance FROM customers c WHERE c.user_id=? AND (c.name LIKE ? OR IFNULL(c.phone,'') LIKE ?) ORDER BY c.name COLLATE NOCASE";
        String needle = "%" + (search == null ? "" : search.trim()) + "%";
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(userId), needle, needle})) {
            while (c.moveToNext()) out.add(new Models.Customer(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4)));
        }
        return out;
    }

    private String balanceExpression() {
        return "IFNULL((SELECT SUM(CASE WHEN t.type='DEBT' THEN t.amount ELSE -t.amount END) FROM transactions t WHERE t.customer_id=c.id),0)";
    }

    boolean addTransaction(long userId, long customerId, String type, long amount, String note) {
        if (amount <= 0 || !("DEBT".equals(type) || "PAYMENT".equals(type))) return false;
        if (getCustomer(userId, customerId) == null) return false;
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId); cv.put("customer_id", customerId); cv.put("type", type);
        cv.put("amount", amount); cv.put("note", note.trim()); cv.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("transactions", null, cv) > 0;
    }

    long customerCount(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM customers WHERE user_id=?", new String[]{String.valueOf(userId)})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    long totalBalance(long userId) {
        String sql = "SELECT IFNULL(SUM(CASE WHEN t.type='DEBT' THEN t.amount ELSE -t.amount END),0) FROM transactions t WHERE t.user_id=?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(userId)})) { return c.moveToFirst() ? c.getLong(0) : 0; }
    }

    long totalPayments(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT IFNULL(SUM(amount),0) FROM transactions WHERE user_id=? AND type='PAYMENT'", new String[]{String.valueOf(userId)})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    List<Models.Txn> getTransactions(long userId, long customerId, int limit) {
        List<Models.Txn> out = new ArrayList<>();
        String sql = "SELECT t.id,t.customer_id,c.name,t.type,t.amount,IFNULL(t.note,''),t.created_at FROM transactions t JOIN customers c ON c.id=t.customer_id WHERE t.user_id=?";
        List<String> args = new ArrayList<>(); args.add(String.valueOf(userId));
        if (customerId > 0) { sql += " AND t.customer_id=?"; args.add(String.valueOf(customerId)); }
        sql += " ORDER BY t.created_at DESC,t.id DESC";
        if (limit > 0) sql += " LIMIT " + limit;
        try (Cursor c = getReadableDatabase().rawQuery(sql, args.toArray(new String[0]))) {
            while (c.moveToNext()) out.add(new Models.Txn(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3), c.getLong(4), c.getString(5), c.getLong(6)));
        }
        return out;
    }

    private String hashPassword(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120000, 256);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            return Base64.encodeToString(factory.generateSecret(spec).getEncoded(), Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing is unavailable", e);
        } finally { spec.clearPassword(); }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        byte[] x = a.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] y = b.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (x.length != y.length) return false;
        int diff = 0;
        for (int i = 0; i < x.length; i++) diff |= x[i] ^ y[i];
        return diff == 0;
    }
}
