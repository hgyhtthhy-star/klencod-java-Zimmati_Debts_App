package com.tai.zimma;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int NAV_HOME = 0;
    private static final int NAV_CUSTOMERS = 1;
    private static final int NAV_HISTORY = 2;

    private final int NAVY = 0xFF101B2D;
    private final int NAVY_2 = 0xFF1A2A42;
    private final int TEAL = 0xFF13B8A6;
    private final int TEAL_DARK = 0xFF0D887F;
    private final int BG = 0xFFF3F6FA;
    private final int WHITE = 0xFFFFFFFF;
    private final int TEXT = 0xFF172338;
    private final int MUTED = 0xFF7B8798;
    private final int GREEN = 0xFF168A66;
    private final int ORANGE = 0xFFD58A28;
    private final int RED = 0xFFD65353;

    private DBHelper db;
    private SharedPreferences prefs;
    private Models.User user;
    private LinearLayout screenContent;
    private boolean registerMode = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        db = new DBHelper(this);
        prefs = getSharedPreferences("zimmiti_session", MODE_PRIVATE);
        long savedId = prefs.getLong("user_id", -1);
        if (savedId > 0) user = db.getUser(savedId);
        if (user == null) {
            prefs.edit().clear().apply();
            showAuth();
        } else {
            showDashboard();
        }
    }

    private void showAuth() {
        user = null;
        getWindow().setStatusBarColor(NAVY);
        getWindow().setNavigationBarColor(NAVY);
        LinearLayout page = column();
        page.setBackgroundColor(NAVY);
        setContentView(page);

        LinearLayout hero = column();
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(24), dp(30), dp(24), dp(24));
        TextView logo = text("ذ", 34, WHITE, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(round(TEAL, 26));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(78), dp(78));
        logoLp.bottomMargin = dp(14);
        hero.addView(logo, logoLp);
        hero.addView(text("ذمّتي", 29, WHITE, true));
        TextView slogan = text("دفتر ديونك… بترتيب يليق بشغلك", 14, 0xFFB9C8D8, false);
        slogan.setPadding(0, dp(5), 0, 0);
        hero.addView(slogan);
        page.addView(hero, new LinearLayout.LayoutParams(-1, dp(205)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout panel = column();
        panel.setPadding(dp(22), dp(24), dp(22), dp(28));
        panel.setBackground(round(BG, 28));
        TextView heading = text(registerMode ? "إنشاء حساب جديد" : "أهلاً بعودتك", 23, TEXT, true);
        panel.addView(heading);
        TextView caption = text(registerMode ? "افتح دفتر خاص بيك وخلي حساباتك منظمة" : "سجّل دخولك حتى تتابع حسابات زبائنك", 13, MUTED, false);
        caption.setPadding(0, dp(5), 0, dp(18));
        panel.addView(caption);

        LinearLayout modeRow = row();
        modeRow.setBackground(round(0xFFE7EDF3, 15));
        TextView loginTab = tabText("تسجيل الدخول", !registerMode);
        TextView registerTab = tabText("حساب جديد", registerMode);
        modeRow.addView(loginTab, new LinearLayout.LayoutParams(0, dp(44), 1));
        modeRow.addView(registerTab, new LinearLayout.LayoutParams(0, dp(44), 1));
        panel.addView(modeRow);
        loginTab.setOnClickListener(v -> { registerMode = false; showAuth(); });
        registerTab.setOnClickListener(v -> { registerMode = true; showAuth(); });

        EditText username = null;
        EditText mobile = null;
        EditText identifier = null;
        if (registerMode) {
            panel.addView(label("اسم المستخدم"));
            username = field("مثال: al_tai", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            panel.addView(username);
            panel.addView(label("رقم الموبايل"));
            mobile = field("07xxxxxxxxx", InputType.TYPE_CLASS_PHONE);
            panel.addView(mobile);
        } else {
            panel.addView(label("اسم المستخدم أو رقم الموبايل"));
            identifier = field("اكتب اسم المستخدم أو رقمك", InputType.TYPE_CLASS_TEXT);
            panel.addView(identifier);
        }
        panel.addView(label("كلمة المرور"));
        EditText password = field("ستة أحرف على الأقل", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        panel.addView(password);
        EditText confirm = null;
        if (registerMode) {
            panel.addView(label("تأكيد كلمة المرور"));
            confirm = field("أعد كتابة كلمة المرور", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            panel.addView(confirm);
        }

        final EditText fUsername = username;
        final EditText fMobile = mobile;
        final EditText fIdentifier = identifier;
        final EditText fConfirm = confirm;
        TextView submit = button(registerMode ? "إنشاء حسابي  ←" : "دخول إلى دفتري  ←", TEAL, WHITE);
        LinearLayout.LayoutParams submitLp = new LinearLayout.LayoutParams(-1, dp(54));
        submitLp.topMargin = dp(22);
        panel.addView(submit, submitLp);
        submit.setOnClickListener(v -> {
            String pass = password.getText().toString();
            if (registerMode) {
                String name = value(fUsername);
                String phone = value(fMobile);
                if (name.length() < 3) { toast("اسم المستخدم لازم يكون 3 أحرف أو أكثر"); return; }
                if (phone.replaceAll("\\D", "").length() < 7) { toast("تأكد من رقم الموبايل"); return; }
                if (pass.length() < 6) { toast("كلمة المرور لازم تكون 6 أحرف على الأقل"); return; }
                if (!pass.equals(value(fConfirm))) { toast("كلمتا المرور غير متطابقتين"); return; }
                long id = db.register(name, phone, pass);
                if (id == -2) { toast("اسم المستخدم مستخدم مسبقاً"); return; }
                if (id == -3) { toast("رقم الموبايل مسجل مسبقاً"); return; }
                if (id <= 0) { toast("تعذر إنشاء الحساب، حاول مرة ثانية"); return; }
                user = db.getUser(id);
                prefs.edit().putLong("user_id", id).apply();
                toast("تم إنشاء حسابك بنجاح");
                showDashboard();
            } else {
                String who = value(fIdentifier);
                if (who.isEmpty() || pass.isEmpty()) { toast("اكتب اسم المستخدم وكلمة المرور"); return; }
                Models.User found = db.authenticate(who, pass);
                if (found == null) { toast("بيانات الدخول غير صحيحة"); return; }
                user = found;
                prefs.edit().putLong("user_id", found.id).apply();
                showDashboard();
            }
        });

        TextView offline = text("🔒  بياناتك محفوظة على هذا الجهاز", 12, MUTED, false);
        offline.setGravity(Gravity.CENTER);
        offline.setPadding(0, dp(18), 0, 0);
        panel.addView(offline);
        scroll.addView(panel);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(-1, 0, 1);
        scrollLp.leftMargin = dp(12); scrollLp.rightMargin = dp(12);
        page.addView(scroll, scrollLp);
    }

    private TextView tabText(String value, boolean selected) {
        TextView v = text(value, 13, selected ? WHITE : MUTED, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(round(selected ? NAVY : 0x00FFFFFF, 12));
        return v;
    }

    private void showDashboard() {
        LinearLayout content = shell("الرئيسية", "ملخص دفتر الحسابات", true, NAV_HOME);
        content.addView(dashboardHero());
        addGap(content, 16);
        TextView statsTitle = text("نظرة سريعة", 17, TEXT, true);
        content.addView(statsTitle);
        addGap(content, 9);
        LinearLayout stats = row();
        stats.addView(statCard("الزبائن", String.valueOf(db.customerCount(user.id)), "👥", 0xFFEAF3FF), weightLp());
        stats.addView(statCard("المقبوض", money(db.totalPayments(user.id)), "✓", 0xFFE7F7F1), weightLp());
        content.addView(stats);
        addGap(content, 17);
        LinearLayout action = row();
        TextView add = button("＋  إضافة زبون جديد", TEAL, WHITE);
        action.addView(add, new LinearLayout.LayoutParams(-1, dp(52)));
        content.addView(action);
        add.setOnClickListener(v -> showCustomerForm(0));
        addGap(content, 20);
        LinearLayout headingRow = row();
        headingRow.addView(text("آخر الحركات", 17, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView seeAll = text("عرض الكل  ←", 12, TEAL_DARK, true);
        headingRow.addView(seeAll);
        seeAll.setOnClickListener(v -> showHistory());
        content.addView(headingRow);
        addGap(content, 8);
        List<Models.Txn> txns = db.getTransactions(user.id, 0, 5);
        if (txns.isEmpty()) content.addView(emptyCard("ماكو حركات لحد الآن", "أضف زبون وسجّل أول دين أو تسديد."));
        else for (Models.Txn txn : txns) content.addView(transactionCard(txn, false));
        addGap(content, 12);
    }

    private View dashboardHero() {
        LinearLayout card = column();
        card.setPadding(dp(19), dp(18), dp(19), dp(19));
        card.setBackground(gradient(NAVY, NAVY_2, 22));
        LinearLayout top = row();
        LinearLayout welcome = column();
        welcome.addView(text("مساء الخير، " + user.username, 17, WHITE, true));
        TextView sub = text("هاي لمحة عن حساباتك اليوم", 12, 0xFFC6D2DF, false);
        sub.setPadding(0, dp(5), 0, 0);
        welcome.addView(sub);
        top.addView(welcome, new LinearLayout.LayoutParams(0, -2, 1));
        TextView mark = text("ذ", 23, WHITE, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(round(0xFF28435B, 15));
        top.addView(mark, new LinearLayout.LayoutParams(dp(48), dp(48)));
        card.addView(top);
        addGap(card, 18);
        card.addView(text("إجمالي الديون المتبقية", 12, 0xFFC6D2DF, false));
        TextView total = text(money(db.totalBalance(user.id)), 29, WHITE, true);
        total.setPadding(0, dp(4), 0, dp(3));
        card.addView(total);
        card.addView(text("دينار عراقي  •  يتحدث تلقائياً بعد كل حركة", 11, 0xFF93A9BC, false));
        return card;
    }

    private View statCard(String title, String value, String icon, int tint) {
        LinearLayout card = column();
        card.setPadding(dp(13), dp(13), dp(13), dp(13));
        card.setBackground(round(WHITE, 18));
        TextView iconView = text(icon, 17, TEAL_DARK, true);
        iconView.setGravity(Gravity.CENTER);
        iconView.setBackground(round(tint, 12));
        card.addView(iconView, new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView amount = text(value, value.length() > 10 ? 14 : 18, TEXT, true);
        amount.setPadding(0, dp(10), 0, dp(2));
        card.addView(amount);
        card.addView(text(title, 11, MUTED, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(4); lp.rightMargin = dp(4);
        card.setLayoutParams(lp);
        return card;
    }

    private void showCustomers() { showCustomers(""); }

    private void showCustomers(String initialSearch) {
        LinearLayout content = shell("الزبائن", "كل الأشخاص المسجلين بدفترك", true, NAV_CUSTOMERS);
        EditText search = field("ابحث بالاسم أو رقم الموبايل 🔎", InputType.TYPE_CLASS_TEXT);
        content.addView(search);
        addGap(content, 12);
        LinearLayout list = column();
        content.addView(list);
        Runnable refresh = () -> {
            list.removeAllViews();
            List<Models.Customer> customers = db.getCustomers(user.id, value(search));
            if (customers.isEmpty()) {
                list.addView(emptyCard("ما لقينا زبائن", value(search).isEmpty() ? "اضغط إضافة زبون حتى تبدأ دفتر حساباتك." : "جرّب كلمة بحث ثانية."));
            } else {
                TextView count = text("عدد النتائج: " + customers.size(), 12, MUTED, false);
                count.setPadding(dp(2), dp(2), dp(2), dp(8));
                list.addView(count);
                for (Models.Customer customer : customers) list.addView(customerCard(customer));
            }
        };
        search.setText(initialSearch);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        refresh.run();
        TextView add = button("＋  إضافة زبون", TEAL, WHITE);
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(-1, dp(52));
        addLp.topMargin = dp(15);
        content.addView(add, addLp);
        add.setOnClickListener(v -> showCustomerForm(0));
    }

    private View customerCard(Models.Customer customer) {
        LinearLayout card = row();
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(round(WHITE, 17));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(9); card.setLayoutParams(lp);
        TextView avatar = text(initial(customer.name), 18, TEAL_DARK, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(round(0xFFE3F5F2, 14));
        card.addView(avatar, new LinearLayout.LayoutParams(dp(45), dp(45)));
        LinearLayout details = column();
        details.setPadding(dp(11), 0, dp(6), 0);
        details.addView(text(customer.name, 15, TEXT, true));
        TextView phone = text(customer.phone.isEmpty() ? "بدون رقم موبايل" : customer.phone, 11, MUTED, false);
        phone.setPadding(0, dp(4), 0, 0);
        details.addView(phone);
        card.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout balanceBox = column();
        balanceBox.setGravity(Gravity.CENTER);
        balanceBox.addView(text("المتبقي", 10, MUTED, false));
        TextView balance = text(money(customer.balance), 13, customer.balance > 0 ? ORANGE : GREEN, true);
        balance.setPadding(0, dp(4), 0, 0);
        balanceBox.addView(balance);
        card.addView(balanceBox);
        card.setOnClickListener(v -> showCustomerDetail(customer.id));
        return card;
    }

    private void showCustomerForm(long customerId) {
        Models.Customer existing = customerId > 0 ? db.getCustomer(user.id, customerId) : null;
        if (customerId > 0 && existing == null) { showCustomers(); return; }
        LinearLayout content = shell(customerId > 0 ? "تعديل بيانات زبون" : "زبون جديد", "أدخل المعلومات الأساسية", false, -1);
        TextView info = text("معلومات الزبون", 16, TEXT, true);
        content.addView(info);
        addGap(content, 10);
        content.addView(label("اسم الزبون *"));
        EditText name = field("الاسم الكامل", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        if (existing != null) name.setText(existing.name);
        content.addView(name);
        content.addView(label("رقم الموبايل"));
        EditText phone = field("07xxxxxxxxx (اختياري)", InputType.TYPE_CLASS_PHONE);
        if (existing != null) phone.setText(existing.phone);
        content.addView(phone);
        content.addView(label("ملاحظات"));
        EditText note = field("عنوان، تفاصيل أو ملاحظة…", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setMinLines(2); note.setGravity(Gravity.RIGHT | Gravity.TOP);
        if (existing != null) note.setText(existing.note);
        content.addView(note);
        EditText initialDebt = null;
        if (existing == null) {
            content.addView(label("دين سابق (اختياري)"));
            initialDebt = field("المبلغ بالدينار العراقي", InputType.TYPE_CLASS_NUMBER);
            content.addView(initialDebt);
            TextView hint = text("تگدر تتركه صفر وتضيف الديون لاحقاً من صفحة الزبون.", 11, MUTED, false);
            hint.setPadding(0, dp(7), 0, 0); content.addView(hint);
        }
        final EditText debtField = initialDebt;
        TextView save = button(customerId > 0 ? "حفظ التعديلات" : "حفظ الزبون", TEAL, WHITE);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(-1, dp(54)); saveLp.topMargin = dp(22);
        content.addView(save, saveLp);
        save.setOnClickListener(v -> {
            String customerName = value(name);
            if (customerName.length() < 2) { toast("اكتب اسم الزبون بشكل صحيح"); return; }
            if (customerId > 0) {
                db.updateCustomer(user.id, customerId, customerName, value(phone), value(note));
                toast("تم تحديث بيانات الزبون");
                showCustomerDetail(customerId);
            } else {
                long debt = 0;
                if (debtField != null && !value(debtField).isEmpty()) {
                    try { debt = Long.parseLong(value(debtField)); } catch (Exception e) { toast("المبلغ غير صحيح"); return; }
                    if (debt < 0) { toast("المبلغ ما يصير سالب"); return; }
                }
                long newId = db.addCustomer(user.id, customerName, value(phone), value(note));
                if (newId <= 0) { toast("تعذر حفظ الزبون"); return; }
                if (debt > 0) db.addTransaction(user.id, newId, "DEBT", debt, "رصيد افتتاحي");
                toast("انضاف الزبون إلى الدفتر");
                showCustomerDetail(newId);
            }
        });
        TextView cancel = button("رجوع بدون حفظ", 0xFFE5EBF1, TEXT);
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(-1, dp(48)); cancelLp.topMargin = dp(9);
        content.addView(cancel, cancelLp);
        cancel.setOnClickListener(v -> { if (existing != null) showCustomerDetail(customerId); else showCustomers(); });
    }

    private void showCustomerDetail(long customerId) {
        Models.Customer customer = db.getCustomer(user.id, customerId);
        if (customer == null) { showCustomers(); return; }
        LinearLayout content = shell("ملف الزبون", "تفاصيل الحساب والحركات", false, -1);
        LinearLayout identity = column();
        identity.setPadding(dp(17), dp(17), dp(17), dp(17));
        identity.setBackground(gradient(NAVY, NAVY_2, 20));
        LinearLayout top = row();
        TextView avatar = text(initial(customer.name), 23, WHITE, true);
        avatar.setGravity(Gravity.CENTER); avatar.setBackground(round(0xFF2D4B61, 17));
        top.addView(avatar, new LinearLayout.LayoutParams(dp(54), dp(54)));
        LinearLayout nameBox = column(); nameBox.setPadding(dp(12), dp(2), 0, 0);
        nameBox.addView(text(customer.name, 18, WHITE, true));
        nameBox.addView(text(customer.phone.isEmpty() ? "لا يوجد رقم موبايل" : customer.phone, 12, 0xFFC4D0DB, false));
        top.addView(nameBox, new LinearLayout.LayoutParams(0, -2, 1));
        identity.addView(top);
        addGap(identity, 16);
        identity.addView(text("الرصيد المتبقي على الزبون", 12, 0xFFB8C8D7, false));
        identity.addView(text(money(customer.balance), 28, WHITE, true));
        content.addView(identity);
        if (!customer.note.isEmpty()) {
            TextView noteText = text("📝  " + customer.note, 12, MUTED, false);
            noteText.setPadding(dp(4), dp(12), dp(4), dp(2)); content.addView(noteText);
        }
        addGap(content, 14);
        LinearLayout actions = row();
        TextView addDebt = button("＋  إضافة دين", ORANGE, WHITE);
        TextView addPayment = button("✓  تسجيل تسديد", GREEN, WHITE);
        actions.addView(addDebt, new LinearLayout.LayoutParams(0, dp(52), 1));
        LinearLayout.LayoutParams payLp = new LinearLayout.LayoutParams(0, dp(52), 1); payLp.leftMargin = dp(8);
        actions.addView(addPayment, payLp);
        content.addView(actions);
        addDebt.setOnClickListener(v -> showTransactionForm(customerId, "DEBT"));
        addPayment.setOnClickListener(v -> showTransactionForm(customerId, "PAYMENT"));
        addGap(content, 15);
        LinearLayout editRow = row();
        TextView edit = button("تعديل البيانات", 0xFFE4ECF2, TEXT);
        TextView delete = button("حذف الزبون", 0xFFFFE9E9, RED);
        editRow.addView(edit, new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(0, dp(44), 1); delLp.leftMargin = dp(8);
        editRow.addView(delete, delLp);
        content.addView(editRow);
        edit.setOnClickListener(v -> showCustomerForm(customerId));
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("حذف الزبون؟")
                .setMessage("راح تنحذف بيانات " + customer.name + " وكل الحركات المرتبطة بيه من هذا الجهاز.")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (d, w) -> {
                    db.deleteCustomer(user.id, customerId);
                    toast("تم حذف الزبون"); showCustomers();
                }).show());
        addGap(content, 20);
        content.addView(text("سجل الحركات", 17, TEXT, true));
        addGap(content, 9);
        List<Models.Txn> txns = db.getTransactions(user.id, customerId, 0);
        if (txns.isEmpty()) content.addView(emptyCard("ماكو حركات مسجلة", "أول دين أو تسديد راح يظهر هنا."));
        else for (Models.Txn txn : txns) content.addView(transactionCard(txn, true));
    }

    private void showTransactionForm(long customerId, String type) {
        Models.Customer customer = db.getCustomer(user.id, customerId);
        if (customer == null) { showCustomers(); return; }
        boolean debt = "DEBT".equals(type);
        LinearLayout content = shell(debt ? "إضافة دين" : "تسجيل تسديد", customer.name, false, -1);
        LinearLayout balanceCard = column(); balanceCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        balanceCard.setBackground(round(debt ? 0xFFFFF4E3 : 0xFFE7F7F0, 17));
        balanceCard.addView(text("الرصيد الحالي", 12, MUTED, false));
        balanceCard.addView(text(money(customer.balance), 23, debt ? ORANGE : GREEN, true));
        content.addView(balanceCard);
        addGap(content, 17);
        content.addView(label(debt ? "مبلغ الدين *" : "مبلغ التسديد *"));
        EditText amount = field("اكتب المبلغ بالدينار", InputType.TYPE_CLASS_NUMBER);
        content.addView(amount);
        content.addView(label("بيان الحركة (اختياري)"));
        EditText note = field(debt ? "مثلاً: بضاعة، سلفة…" : "مثلاً: تسديد نقدي…", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setMinLines(2); note.setGravity(Gravity.RIGHT | Gravity.TOP);
        content.addView(note);
        TextView save = button(debt ? "تأكيد إضافة الدين" : "تأكيد التسديد", debt ? ORANGE : GREEN, WHITE);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(-1, dp(54)); saveLp.topMargin = dp(22);
        content.addView(save, saveLp);
        save.setOnClickListener(v -> {
            long value;
            try { value = Long.parseLong(value(amount)); } catch (Exception e) { toast("اكتب مبلغ صحيح بالأرقام"); return; }
            if (value <= 0) { toast("المبلغ لازم يكون أكبر من صفر"); return; }
            Models.Customer fresh = db.getCustomer(user.id, customerId);
            if (!debt && value > fresh.balance) { toast("مبلغ التسديد أكبر من الدين المتبقي"); return; }
            if (db.addTransaction(user.id, customerId, type, value, value(note))) {
                toast(debt ? "تم تسجيل الدين" : "تم تسجيل التسديد");
                showCustomerDetail(customerId);
            } else toast("تعذر تسجيل الحركة");
        });
        TextView cancel = button("إلغاء", 0xFFE5EBF1, TEXT);
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(-1, dp(48)); cancelLp.topMargin = dp(9);
        content.addView(cancel, cancelLp);
        cancel.setOnClickListener(v -> showCustomerDetail(customerId));
    }

    private void showHistory() {
        LinearLayout content = shell("سجل الحركات", "كل الديون والتسديدات بالتاريخ", true, NAV_HISTORY);
        List<Models.Txn> txns = db.getTransactions(user.id, 0, 0);
        if (txns.isEmpty()) content.addView(emptyCard("السجل فارغ", "الحركات اللي تضيفها راح تظهر هنا."));
        else {
            TextView count = text("إجمالي الحركات: " + txns.size(), 12, MUTED, false);
            count.setPadding(0, 0, 0, dp(10)); content.addView(count);
            for (Models.Txn txn : txns) content.addView(transactionCard(txn, false));
        }
    }

    private View transactionCard(Models.Txn txn, boolean detail) {
        boolean debt = "DEBT".equals(txn.type);
        LinearLayout card = row();
        card.setPadding(dp(13), dp(12), dp(13), dp(12));
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(round(WHITE, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(8); card.setLayoutParams(lp);
        TextView icon = text(debt ? "＋" : "✓", 17, debt ? ORANGE : GREEN, true);
        icon.setGravity(Gravity.CENTER); icon.setBackground(round(debt ? 0xFFFFF1DA : 0xFFE4F6EE, 13));
        card.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout info = column(); info.setPadding(dp(10), 0, dp(6), 0);
        info.addView(text(detail ? (debt ? "دين مضاف" : "تسديد") : txn.customerName, 13, TEXT, true));
        String secondary = (detail ? "" : (debt ? "دين جديد" : "تسديد") + " • ") + date(txn.createdAt);
        if (!txn.note.isEmpty()) secondary += "\n" + txn.note;
        TextView sub = text(secondary, 10, MUTED, false); sub.setPadding(0, dp(3), 0, 0);
        info.addView(sub);
        card.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        TextView amount = text((debt ? "+ " : "− ") + money(txn.amount), 12, debt ? ORANGE : GREEN, true);
        card.addView(amount);
        if (!detail) card.setOnClickListener(v -> showCustomerDetail(txn.customerId));
        return card;
    }

    private View emptyCard(String title, String description) {
        LinearLayout card = column(); card.setGravity(Gravity.CENTER);
        card.setPadding(dp(20), dp(25), dp(20), dp(25)); card.setBackground(round(WHITE, 17));
        TextView symbol = text("✦", 25, TEAL, true); card.addView(symbol);
        TextView heading = text(title, 14, TEXT, true); heading.setPadding(0, dp(8), 0, dp(4)); card.addView(heading);
        card.addView(text(description, 11, MUTED, false));
        return card;
    }

    private LinearLayout shell(String title, String subtitle, boolean bottom, int activeTab) {
        getWindow().setStatusBarColor(NAVY);
        getWindow().setNavigationBarColor(NAVY);
        LinearLayout root = column(); root.setBackgroundColor(BG); setContentView(root);
        LinearLayout header = row(); header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(17), dp(14), dp(17), dp(14)); header.setBackgroundColor(NAVY);
        TextView logo = text("ذ", 18, WHITE, true); logo.setGravity(Gravity.CENTER); logo.setBackground(round(TEAL, 11));
        header.addView(logo, new LinearLayout.LayoutParams(dp(39), dp(39)));
        LinearLayout titleBox = column(); titleBox.setPadding(dp(10), 0, 0, 0);
        titleBox.addView(text(title, 16, WHITE, true));
        titleBox.addView(text(subtitle, 10, 0xFFB7C7D6, false));
        header.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));
        if (bottom) {
            TextView logout = text("⎋", 22, 0xFFD8E2EA, true); logout.setGravity(Gravity.CENTER);
            header.addView(logout, new LinearLayout.LayoutParams(dp(38), dp(39)));
            logout.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("تسجيل الخروج")
                    .setMessage("تريد تطلع من حسابك؟ بيانات الدفتر تبقى محفوظة على الجهاز.")
                    .setNegativeButton("بقاء", null).setPositiveButton("خروج", (d, w) -> {
                        prefs.edit().clear().apply(); user = null; showAuth();
                    }).show());
        } else {
            TextView back = text("‹", 28, WHITE, true); back.setGravity(Gravity.CENTER);
            header.addView(back, new LinearLayout.LayoutParams(dp(38), dp(39)));
            back.setOnClickListener(v -> {
                if (title.equals("ملف الزبون") || title.equals("تعديل بيانات زبون") || title.equals("إضافة دين") || title.equals("تسجيل تسديد")) showCustomers();
                else showDashboard();
            });
        }
        root.addView(header);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(false); scroll.setClipToPadding(false);
        screenContent = column(); screenContent.setPadding(dp(15), dp(16), dp(15), dp(20));
        scroll.addView(screenContent);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (bottom) root.addView(bottomBar(activeTab));
        return screenContent;
    }

    private View bottomBar(int active) {
        LinearLayout bar = row(); bar.setPadding(dp(5), dp(7), dp(5), dp(7)); bar.setBackgroundColor(WHITE);
        String[] labels = {"الرئيسية", "الزبائن", "السجل"};
        String[] icons = {"⌂", "♙", "◷"};
        for (int i = 0; i < labels.length; i++) {
            final int tab = i;
            LinearLayout item = column(); item.setGravity(Gravity.CENTER);
            int color = active == i ? TEAL_DARK : MUTED;
            TextView icon = text(icons[i], 20, color, true); icon.setGravity(Gravity.CENTER);
            TextView label = text(labels[i], 10, color, active == i); label.setPadding(0, dp(2), 0, 0);
            item.addView(icon); item.addView(label);
            bar.addView(item, new LinearLayout.LayoutParams(0, dp(48), 1));
            item.setOnClickListener(v -> {
                if (tab == NAV_HOME) showDashboard(); else if (tab == NAV_CUSTOMERS) showCustomers(); else showHistory();
            });
        }
        return bar;
    }

    private TextView label(String value) {
        TextView v = text(value, 12, TEXT, true);
        v.setPadding(dp(2), dp(16), dp(2), dp(7));
        return v;
    }

    private EditText field(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setSingleLine((inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0);
        input.setTextSize(14);
        input.setTextColor(TEXT);
        input.setHintTextColor(0xFF9AA6B5);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setBackground(round(WHITE, 13));
        input.setMinHeight(dp(49));
        input.setTextDirection(View.TEXT_DIRECTION_RTL);
        input.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        input.setLayoutParams(lp);
        return input;
    }

    private TextView button(String value, int backgroundColor, int textColor) {
        TextView v = text(value, 14, textColor, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(round(backgroundColor, 14));
        v.setClickable(true); v.setFocusable(true);
        return v;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        v.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        v.setTextDirection(View.TEXT_DIRECTION_RTL);
        return v;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return layout;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private GradientDrawable gradient(int first, int second, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{first, second});
        d.setCornerRadius(dp(radius)); return d;
    }

    private void addGap(LinearLayout parent, int height) {
        View gap = new View(this); parent.addView(gap, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private LinearLayout.LayoutParams weightLp() { return new LinearLayout.LayoutParams(0, -2, 1); }
    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }
    private String value(EditText input) { return input == null ? "" : input.getText().toString().trim(); }
    private String money(long amount) { return String.format(Locale.US, "%,d د.ع", amount); }
    private String initial(String name) { return name == null || name.trim().isEmpty() ? "؟" : name.trim().substring(0, 1); }
    private String date(long millis) { return new SimpleDateFormat("dd/MM/yyyy  hh:mm a", Locale.forLanguageTag("ar-IQ")).format(new Date(millis)); }
    private void toast(String value) { Toast.makeText(this, value, Toast.LENGTH_SHORT).show(); }

    @Override public void onBackPressed() {
        if (user == null) { super.onBackPressed(); return; }
        showDashboard();
    }
}