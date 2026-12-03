package com.example.oratelemetry;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** One background thread owns the socket and sends only AT configuration and UDS read-data (22) requests. */
final class ElmClient {
    interface Listener {
        void status(String message);
        void reading(OraProtocol.Reading reading, double value);
        void raw(String line);
    }

    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private final Listener listener;
    private volatile boolean active;
    private volatile long epoch;
    private volatile BluetoothSocket socket;
    private Thread thread;

    ElmClient(Listener listener) { this.listener = listener; }

    @SuppressLint("MissingPermission")
    synchronized void connect(BluetoothDevice device, boolean oraProfile) {
        disconnect();
        active = true;
        long token = ++epoch;
        thread = new Thread(() -> run(device, token, oraProfile), "obd-reader");
        thread.start();
    }

    synchronized void disconnect() {
        active = false;
        epoch++;
        BluetoothSocket current = socket;
        socket = null;
        if (current != null) try { current.close(); } catch (Exception ignored) { }
    }

    @SuppressLint("MissingPermission")
    private void run(BluetoothDevice device, long token, boolean oraProfile) {
        String failure = null;
        try {
            listener.status("กำลังเชื่อมต่อ " + device.getName());
            BluetoothSocket connected = device.createInsecureRfcommSocketToServiceRecord(SPP);
            socket = connected;
            connected.connect();
            InputStream input = connected.getInputStream();
            OutputStream output = connected.getOutputStream();
            listener.status("เชื่อมต่อแล้ว · เริ่มอ่านค่า OBD");
            for (String command : new String[]{"ATZ", "ATE0", "ATL0", "ATS0", "ATH0", oraProfile ? "ATSP6" : "ATSP0", "ATAT1", "ATCAF1"}) {
                if (!active || token != epoch) return;
                transact(input, output, command, command.equals("ATZ") ? 3500 : 2000);
            }
            OraProtocol.Reading[] readings = oraProfile ? OraProtocol.READINGS : OraProtocol.STANDARD_READINGS;
            List<OraProtocol.Reading> queries = OraProtocol.uniqueQueries(readings);
            String header = "";
            boolean legacy = false;
            while (active && token == epoch) {
                int decoded = 0;
                for (OraProtocol.Reading query : queries) {
                    if (!active || token != epoch) break;
                    if (!query.header.isEmpty() && !query.header.equals(header)) {
                        header = query.header;
                        transact(input, output, "ATSH" + header, 1800);
                        if (!legacy && oraProfile) {
                            transact(input, output, "ATFCSH" + header, 1800);
                            transact(input, output, "ATFCSM1", 1800);
                            String reply = header.equals("78A") ? "7CA" : header.equals("76C") ? "7AC" : "7CB";
                            transact(input, output, "ATCRA" + reply, 1800);
                        }
                    }
                    if (oraProfile && !legacy && query.command.equals("22D062")) transact(input, output, "ATFCSD300000", 1800);
                    String sent = legacy ? "03" + query.command : query.command;
                    String response = transact(input, output, sent, 3500);
                    listener.raw(query.command + " → " + response.trim().replace('\r', ' '));
                    for (OraProtocol.Reading reading : readings) {
                        if (!reading.header.equals(query.header) || !reading.command.equals(query.command)) continue;
                        Double value = OraProtocol.decode(reading, response);
                        if (value != null) { decoded++; listener.reading(reading, value); }
                    }
                }
                if (oraProfile && decoded == 0 && !legacy) {
                    listener.status("ลองโหมด ELM327 แบบแอปเดิม");
                    transact(input, output, "ATCAF0", 1800);
                    transact(input, output, "ATAL", 1800);
                    legacy = true;
                    header = "";
                }
                Thread.sleep(800);
            }
        } catch (Exception error) {
            if (active && token == epoch) failure = "เชื่อมต่อ/อ่านค่าไม่สำเร็จ: " + error.getMessage();
        } finally {
            if (token == epoch) {
                disconnect();
                listener.status(failure == null ? "ไม่ได้เชื่อมต่อ" : failure);
            }
        }
    }

    private String transact(InputStream input, OutputStream output, String command, long timeoutMs) throws Exception {
        while (input.available() > 0) input.read();
        output.write((command + "\r").getBytes(StandardCharsets.US_ASCII));
        output.flush();
        StringBuilder result = new StringBuilder();
        long deadline = System.currentTimeMillis() + timeoutMs;
        byte[] buffer = new byte[256];
        while (active && System.currentTimeMillis() < deadline) {
            int count = input.available();
            if (count > 0) {
                int read = input.read(buffer, 0, Math.min(buffer.length, count));
                if (read < 0) throw new java.io.IOException("Bluetooth ปิดการเชื่อมต่อ");
                result.append(new String(buffer, 0, read, StandardCharsets.US_ASCII));
                if (result.indexOf(">") >= 0) return result.toString();
            } else Thread.sleep(20);
        }
        if (!active) throw new InterruptedException("หยุดอ่านค่า");
        return result.toString();
    }
}
