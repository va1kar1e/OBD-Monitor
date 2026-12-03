package com.example.oratelemetry;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final String PRIVACY_URL = "https://siwanont.fyi/privacy-policy?app=obdmonitor";
    private static final int PERMISSION = 7;
    private static final int CREATE_JSON = 8;
    private final LinkedHashMap<String, TextView> values = new LinkedHashMap<>();
    private final LinkedHashMap<String, Double> latestReadings = new LinkedHashMap<>();
    private final StringBuilder log = new StringBuilder();
    private ElmClient elm;
    private TextView status;
    private String selectedAddress;
    private String profile;
    private String statusMessage = "ยังไม่เชื่อมต่อ";
    private boolean showingDashboard;
    private boolean connected;
    private boolean savedSohThisConnection;
    private double pendingSoh = -1;
    private double latestOdometer = -1;
    private String pendingExport;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) pendingExport = state.getString("pendingExport");
        getWindow().setStatusBarColor(0xfff5f8f8);
        getWindow().setNavigationBarColor(0xfff3f7f8);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        selectedAddress = getPreferences(0).getString("device", null);
        profile = getPreferences(0).getString("profile", null);
        boolean preview = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && getIntent().getBooleanExtra("storePreview", false);
        if (preview) {
            profile = "ora";
            showingDashboard = true;
            statusMessage = "ตัวอย่างข้อมูล · ยังไม่ได้เชื่อมต่อ OBD";
            String[] keys = {"soc", "soh", "real_soc", "energy", "voltage", "current", "battery_temp",
                    "coolant", "cell_max", "cell_min", "speed", "odometer", "tire_fl", "tire_fr", "tire_rl", "tire_rr"};
            double[] samples = {78.4, 97.8, 78.1, 45.3, 356.2, 0, 31.2,
                    33.5, 3.682, 3.671, 0, 25000, 35.2, 35.0, 36.0, 35.8};
            for (int i = 0; i < keys.length; i++) latestReadings.put(keys[i], samples[i]);
        }
        elm = new ElmClient(new ElmClient.Listener() {
            @Override public void status(String message) { runOnUiThread(() -> updateStatus(message)); }
            @Override public void reading(OraProtocol.Reading reading, double value) {
                runOnUiThread(() -> showReading(reading, value));
            }
            @Override public void raw(String line) {
                runOnUiThread(() -> {
                    log.append(line).append('\n');
                    if (log.length() > 12000) log.delete(0, log.length() - 8000);
                });
            }
        });
        draw();
        if (!preview && !hasPermission()) requestBluetoothPermission();
    }

    private void updateStatus(String message) {
        statusMessage = message;
        if (message.startsWith("เชื่อมต่อแล้ว")) {
            connected = true;
            if (!showingDashboard) { showingDashboard = true; draw(); return; }
        } else if (message.equals("ไม่ได้เชื่อมต่อ") || message.startsWith("เชื่อมต่อ/อ่านค่าไม่สำเร็จ")) {
            connected = false;
            if (showingDashboard) { showingDashboard = false; draw(); return; }
        }
        if (status != null) status.setText("●  " + message);
    }

    private void draw() {
        values.clear();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xfff3f7f8);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                top = bars.top; bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(0, top, 0, bottom);
            return insets;
        });
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(18), dp(16), dp(18), dp(24));
        scroll.addView(column);
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        hero.setBackground(shape(0xff102f3a, 24));
        column.addView(hero, new LinearLayout.LayoutParams(-1, -2));
        TextView eyebrow = text("OBD MONITOR", 12, 0xff79dbd8);
        eyebrow.setLetterSpacing(.1f);
        eyebrow.setTypeface(null, 1);
        hero.addView(eyebrow);
        TextView title = text(showingDashboard ? "ข้อมูลรถแบบเรียลไทม์" : "ตั้งค่าการเชื่อมต่อ", 25, Color.WHITE);
        title.setTypeface(null, 1);
        title.setPadding(0, dp(8), 0, dp(4));
        hero.addView(title);
        hero.addView(text("Bluetooth OBD2 · อ่านข้อมูลอย่างเดียว", 13, 0xffbfd6da));
        status = text("●  " + (profile == null ? "เลือกโปรไฟล์รถก่อนเชื่อมต่อ" : statusMessage), 14, 0xff9fe8dd);
        status.setPadding(0, dp(16), 0, dp(8));
        hero.addView(status);
        String profileName = "ora".equals(profile) ? "ORA Good Cat" : "standard".equals(profile) ? "OBD มาตรฐาน" : "แตะเพื่อเลือก";
        if (!showingDashboard) {
            Button profileButton = actionButton("โปรไฟล์: " + profileName + "  ▾", 0xff214b56, Color.WHITE, this::chooseProfile);
            hero.addView(profileButton, new LinearLayout.LayoutParams(-1, dp(48)));
        } else {
            TextView profileLabel = text("โปรไฟล์: " + profileName, 14, 0xffbfd6da);
            profileLabel.setPadding(0, dp(2), 0, 0);
            hero.addView(profileLabel);
        }
        if (showingDashboard && "ora".equals(profile)) {
            LinearLayout highlights = pairRow();
            addCard(highlights, "soc", true);
            addCard(highlights, "soh", true);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.topMargin = dp(14);
            hero.addView(highlights, params);
        } else if (showingDashboard && "standard".equals(profile)) {
            LinearLayout highlights = pairRow();
            addCard(highlights, "speed", true);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.topMargin = dp(14);
            hero.addView(highlights, params);
        }

        if (!showingDashboard) {
            section(column, "การเชื่อมต่อ");
            LinearLayout actions = pairRow();
            addAction(actions, "เลือก OBD", false, this::chooseDevice);
            addAction(actions, connected ? "ดูข้อมูล" : "เชื่อมต่อ", true,
                    connected ? () -> { showingDashboard = true; draw(); } : this::connect);
            column.addView(actions);
            if (connected) {
                Button disconnectButton = actionButton("ตัดการเชื่อมต่อ", 0xffe5ecee, 0xff31545d,
                        () -> { elm.disconnect(); connected = false; updateStatus("ไม่ได้เชื่อมต่อ"); draw(); });
                LinearLayout.LayoutParams disconnectParams = new LinearLayout.LayoutParams(-1, dp(48));
                disconnectParams.topMargin = dp(8);
                column.addView(disconnectButton, disconnectParams);
            }
            TextView setupNote = text("เมื่อเชื่อมต่อสำเร็จ แอปจะเปิดหน้าข้อมูลรถอัตโนมัติ", 14, 0xff587079);
            setupNote.setPadding(dp(4), dp(18), dp(4), dp(4));
            column.addView(setupNote);
            LinearLayout.LayoutParams privacyParams = new LinearLayout.LayoutParams(-1, dp(48));
            privacyParams.topMargin = dp(14);
            column.addView(actionButton("นโยบายความเป็นส่วนตัว", 0xffe5ecee, 0xff31545d,
                    this::showPrivacyPolicy), privacyParams);
            setContentView(scroll);
            return;
        }
        Button backButton = actionButton("← กลับไปหน้าตั้งค่า", 0xffe5ecee, 0xff31545d,
                () -> { showingDashboard = false; draw(); });
        LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(-1, dp(48));
        backParams.topMargin = dp(14);
        column.addView(backButton, backParams);
        if ("ora".equals(profile)) {
            section(column, "แบตเตอรี่และระบบไฟฟ้า");
            addPair(column, "real_soc", "energy");
            addPair(column, "voltage", "current");
            addPair(column, "battery_temp", "coolant");
            addPair(column, "cell_max", "cell_min");
            section(column, "การขับขี่");
            addPair(column, "speed", "odometer");
            section(column, "ลมยาง");
            addPair(column, "tire_fl", "tire_fr");
            addPair(column, "tire_rl", "tire_rr");
        } else if ("standard".equals(profile)) {
            section(column, "OBD มาตรฐาน");
            addPair(column, "module_voltage", "ambient");
            addPair(column, "coolant", null);
        }
        section(column, "ข้อมูลและการตรวจสอบ");
        column.addView(actionButton("ส่งออกข้อมูล JSON", 0xff007e83, Color.WHITE, this::exportJson));
        LinearLayout.LayoutParams privacyParams = new LinearLayout.LayoutParams(-1, dp(48));
        privacyParams.topMargin = dp(8);
        column.addView(actionButton("นโยบายความเป็นส่วนตัว", 0xffe5ecee, 0xff31545d,
                this::showPrivacyPolicy), privacyParams);
        if ("ora".equals(profile)) {
            LinearLayout.LayoutParams historyParams = new LinearLayout.LayoutParams(-1, dp(48));
            historyParams.topMargin = dp(8);
            column.addView(actionButton("ประวัติ SoH", 0xffe5ecee, 0xff31545d, this::showHistory), historyParams);
        }
        LinearLayout.LayoutParams logParams = new LinearLayout.LayoutParams(-1, dp(48));
        logParams.topMargin = dp(8);
        column.addView(actionButton("บันทึกคำตอบ OBD", 0xffe5ecee, 0xff31545d, this::showLog), logParams);
        TextView note = text("รองรับ ELM327 Bluetooth Classic ที่จับคู่แล้ว โปรไฟล์ OBD มาตรฐานแสดงเฉพาะ PID ที่รถตอบกลับ; ค่า SoC/SoH ต้องใช้โปรไฟล์เฉพาะรุ่น", 13, 0xff587079);
        note.setPadding(dp(4), dp(18), dp(4), dp(4));
        column.addView(note);
        setContentView(scroll);
    }

    private LinearLayout pairRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private void addPair(LinearLayout parent, String left, String right) {
        LinearLayout row = pairRow();
        addCard(row, left, false);
        if (right != null) addCard(row, right, false);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.bottomMargin = dp(10);
        parent.addView(row, layout);
    }

    private void addCard(LinearLayout parent, String key, boolean highlight) {
        OraProtocol.Reading reading = null;
        OraProtocol.Reading[] readings = "ora".equals(profile) ? OraProtocol.READINGS : OraProtocol.STANDARD_READINGS;
        for (OraProtocol.Reading candidate : readings) if (candidate.key.equals(key)) reading = candidate;
        if (reading == null) return;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(12), dp(14));
        card.setMinimumHeight(dp(92));
        card.setBackground(shape(highlight ? 0xff214b56 : Color.WHITE, 17));
        if (!highlight) card.setElevation(dp(2));
        TextView name = text(reading.label, 13, highlight ? 0xffb8d8d9 : 0xff627b83);
        Double cached = latestReadings.get(reading.key);
        TextView value = text(cached == null ? "— " + reading.unit : formatReading(reading, cached),
                highlight ? 25 : 20, highlight ? Color.WHITE : 0xff0b6570);
        value.setTypeface(null, 1);
        value.setPadding(0, dp(8), 0, 0);
        card.addView(name);
        card.addView(value);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -2, 1);
        layout.rightMargin = dp(8);
        parent.addView(card, layout);
        values.put(key, value);
    }

    private void addAction(LinearLayout row, String label, boolean primary, Runnable action) {
        Button button = actionButton(label, primary ? 0xff007e83 : 0xffe5ecee,
                primary ? Color.WHITE : 0xff31545d, action);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(50), 1);
        params.rightMargin = dp(8);
        row.addView(button, params);
    }

    private Button actionButton(String label, int fill, int foreground, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextSize(14);
        button.setTextColor(foreground);
        button.setBackground(shape(fill, 14));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(dp(radius));
        return result;
    }

    private void showReading(OraProtocol.Reading reading, double value) {
        latestReadings.put(reading.key, value);
        TextView view = values.get(reading.key);
        if (view != null) view.setText(formatReading(reading, value));
        if (reading.key.equals("odometer")) latestOdometer = value;
        if (reading.key.equals("soh")) pendingSoh = value;
        saveHistoryIfReady();
    }

    private String formatReading(OraProtocol.Reading reading, double value) {
        String pattern = reading.key.equals("odometer") ? "%.0f %s" :
                (reading.key.equals("cell_max") || reading.key.equals("cell_min")) ? "%.3f %s" : "%.1f %s";
        return String.format(Locale.getDefault(), pattern, value, reading.unit);
    }

    private void saveHistoryIfReady() {
        if (savedSohThisConnection || pendingSoh < 0 || latestOdometer < 0) return;
        try {
            JSONArray history = new JSONArray(getPreferences(0).getString("history", "[]"));
            if (history.length() > 0 && Math.abs(history.getJSONObject(history.length() - 1).optDouble("soh", -1) - pendingSoh) < .05) {
                savedSohThisConnection = true;
                return;
            }
            JSONObject entry = new JSONObject();
            entry.put("date", new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date()));
            entry.put("soh", pendingSoh);
            entry.put("km", latestOdometer);
            history.put(entry);
            getPreferences(0).edit().putString("history", history.toString()).apply();
            savedSohThisConnection = true;
        } catch (Exception ignored) { }
    }

    private void showHistory() {
        StringBuilder lines = new StringBuilder();
        try {
            JSONArray history = new JSONArray(getPreferences(0).getString("history", "[]"));
            for (int i = history.length() - 1; i >= 0; i--) {
                JSONObject item = history.getJSONObject(i);
                lines.append(item.optString("date")).append("   ")
                        .append(item.optDouble("soh")).append(" %");
                if (item.optDouble("km", -1) >= 0) lines.append("   ").append(item.optInt("km")).append(" km");
                lines.append('\n');
            }
        } catch (Exception ignored) { }
        UiDialogs.message(this, "ประวัติ SoH", "บันทึกค่าที่เปลี่ยนพร้อมเลขไมล์",
                lines.length() == 0 ? "ยังไม่มีข้อมูล" : lines.toString(), false, null, null);
    }

    private void showLog() {
        UiDialogs.message(this, "คำตอบ OBD ล่าสุด", "ข้อมูลดิบสำหรับตรวจสอบเซ็นเซอร์",
                log.length() == 0 ? "ยังไม่มีข้อมูล" : log.toString(), true, null, null);
    }

    private void showPrivacyPolicy() {
        UiDialogs.message(this, "นโยบายความเป็นส่วนตัว", "OBD Monitor · Siwanont",
                "แอปอ่านข้อมูลรถผ่าน Bluetooth และเก็บอุปกรณ์ที่เลือกกับประวัติ SoH ในเครื่อง ไม่ส่งข้อมูลให้ผู้พัฒนา ไม่มีโฆษณาหรือระบบวิเคราะห์การใช้งาน ไฟล์ JSON จะบันทึกเฉพาะเมื่อคุณเลือกส่งออกและเลือกตำแหน่งเอง อ่านนโยบายฉบับเต็มได้ที่เว็บไซต์",
                false, "อ่านฉบับเต็ม", () -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))));
    }

    private void exportJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("schemaVersion", 1);
            root.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(new Date()));
            root.put("profile", profile);
            root.put("connected", connected);
            root.put("status", statusMessage);
            JSONObject readings = new JSONObject();
            OraProtocol.Reading[] definitions = "ora".equals(profile) ? OraProtocol.READINGS : OraProtocol.STANDARD_READINGS;
            for (OraProtocol.Reading reading : definitions) {
                Double value = latestReadings.get(reading.key);
                if (value == null) continue;
                JSONObject item = new JSONObject();
                item.put("label", reading.label);
                int decimals = reading.key.equals("odometer") ? 0 :
                        (reading.key.equals("cell_max") || reading.key.equals("cell_min")) ? 3 : 1;
                item.put("value", BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP));
                item.put("unit", reading.unit);
                readings.put(reading.key, item);
            }
            root.put("readings", readings);
            root.put("sohHistory", "ora".equals(profile)
                    ? new JSONArray(getPreferences(0).getString("history", "[]")) : new JSONArray());
            root.put("rawObdLog", log.toString());
            pendingExport = root.toString(2);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "obd-" +
                    new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".json");
            startActivityForResult(intent, CREATE_JSON);
        } catch (Exception error) {
            UiDialogs.message(this, "ส่งออกไม่สำเร็จ", "สร้างข้อมูล JSON ไม่ได้",
                    String.valueOf(error.getMessage()), false, null, null);
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != CREATE_JSON) return;
        if (resultCode != RESULT_OK || data == null || data.getData() == null || pendingExport == null) {
            pendingExport = null;
            return;
        }
        Uri destination = data.getData();
        try (OutputStream output = getContentResolver().openOutputStream(destination)) {
            if (output == null) throw new IllegalStateException("เปิดไฟล์ปลายทางไม่ได้");
            output.write(pendingExport.getBytes(StandardCharsets.UTF_8));
            UiDialogs.message(this, "บันทึก JSON แล้ว", "ส่งออกข้อมูลรถสำเร็จ",
                    "ไฟล์ประกอบด้วยค่าล่าสุด ประวัติ SoH และคำตอบ OBD ดิบ", false, null, null);
        } catch (Exception error) {
            UiDialogs.message(this, "บันทึกไม่สำเร็จ", "เขียนไฟล์ JSON ไม่ได้",
                    String.valueOf(error.getMessage()), false, null, null);
        } finally {
            pendingExport = null;
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("pendingExport", pendingExport);
        super.onSaveInstanceState(state);
    }

    private void chooseProfile() {
        String[] choices = {"ORA Good Cat", "OBD มาตรฐาน (รถรุ่นอื่น)"};
        UiDialogs.choices(this, "เลือกโปรไฟล์รถ", "เลือกชุดคำสั่งอ่านข้อมูลที่ตรงกับรถ",
                choices, "ora".equals(profile) ? 0 : "standard".equals(profile) ? 1 : -1,
                which -> {
                    elm.disconnect();
                    connected = false;
                    latestReadings.clear();
                    statusMessage = "ยังไม่เชื่อมต่อ";
                    profile = which == 0 ? "ora" : "standard";
                    getPreferences(0).edit().putString("profile", profile).apply();
                    draw();
                }, null, null);
    }

    @SuppressLint("MissingPermission")
    private void chooseDevice() {
        if (!hasPermission()) { requestBluetoothPermission(); return; }
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) { status.setText("มือถือเครื่องนี้ไม่มี Bluetooth"); return; }
        if (!adapter.isEnabled()) { startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); return; }
        ArrayList<BluetoothDevice> devices = new ArrayList<>(adapter.getBondedDevices());
        if (devices.isEmpty()) {
            UiDialogs.message(this, "ยังไม่พบ OBD", "ไม่มีอะแดปเตอร์ที่จับคู่ไว้",
                    "จับคู่ OBD ในการตั้งค่า Bluetooth แล้วกลับมาเลือกอีกครั้ง", false,
                    "เปิดการตั้งค่า", () -> startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
            return;
        }
        String[] labels = new String[devices.size()];
        for (int i = 0; i < devices.size(); i++) labels[i] = devices.get(i).getName() + "\n" + devices.get(i).getAddress();
        int selected = -1;
        for (int i = 0; i < devices.size(); i++) if (devices.get(i).getAddress().equals(selectedAddress)) selected = i;
        UiDialogs.choices(this, "เลือกอะแดปเตอร์ OBD", "อุปกรณ์ที่จับคู่กับโทรศัพท์แล้ว",
                labels, selected, which -> {
                    selectedAddress = devices.get(which).getAddress();
                    getPreferences(0).edit().putString("device", selectedAddress).apply();
                    status.setText("●  เลือก " + devices.get(which).getName());
                }, "ตั้งค่า Bluetooth", () -> startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
    }

    @SuppressLint("MissingPermission")
    private void connect() {
        if (profile == null) { chooseProfile(); return; }
        if (!hasPermission()) { requestBluetoothPermission(); return; }
        if (selectedAddress == null) { chooseDevice(); return; }
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) { status.setText("มือถือเครื่องนี้ไม่มี Bluetooth"); return; }
        if (!adapter.isEnabled()) { startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); return; }
        savedSohThisConnection = false;
        pendingSoh = -1;
        latestOdometer = -1;
        latestReadings.clear();
        log.setLength(0);
        try { elm.connect(adapter.getRemoteDevice(selectedAddress), "ora".equals(profile)); }
        catch (Exception error) { status.setText("อะแดปเตอร์ไม่ถูกต้อง: " + error.getMessage()); }
    }

    private boolean hasPermission() {
        return Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestBluetoothPermission() {
        if (Build.VERSION.SDK_INT >= 31) requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, PERMISSION);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == PERMISSION && !hasPermission()) status.setText("ต้องอนุญาต Bluetooth เพื่อเชื่อมต่อ OBD");
    }

    @Override protected void onDestroy() { elm.disconnect(); super.onDestroy(); }

    @Override public void onBackPressed() {
        if (showingDashboard) { showingDashboard = false; draw(); }
        else super.onBackPressed();
    }

    private void section(LinearLayout parent, String title) {
        TextView label = text(title, 18, 0xff102c33);
        label.setTypeface(null, 1);
        label.setPadding(0, dp(20), 0, dp(10));
        parent.addView(label);
    }

    private TextView text(String value, int size, int color) {
        TextView result = new TextView(this);
        result.setText(value);
        result.setTextSize(size);
        result.setTextColor(color);
        return result;
    }

    private int dp(int value) { return (int) (getResources().getDisplayMetrics().density * value + .5f); }
}
