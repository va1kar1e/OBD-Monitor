package com.example.oratelemetry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Read-only ORA Good Cat queries. B4 is the first byte after the 62 + two-byte DID response. */
final class OraProtocol {
    static final class Reading {
        final String key, label, unit, header, response, command;
        final int first, length;
        final double scale, offset, min, max;

        Reading(String key, String label, String unit, String header, String did,
                int first, int length, double scale, double offset, double min, double max) {
            this(key, label, unit, header, "22" + did, "62" + did, first, length, scale, offset, min, max);
        }

        Reading(String key, String label, String unit, String header, String command, String response,
                int first, int length, double scale, double offset, double min, double max) {
            this.key = key; this.label = label; this.unit = unit; this.header = header;
            this.response = response; this.command = command;
            this.first = first; this.length = length; this.scale = scale; this.offset = offset;
            this.min = min; this.max = max;
        }
    }

    static final Reading[] READINGS = {
        new Reading("soc", "แบตเตอรี่", "%", "78A", "D062", 4, 2, .1, 0, 0, 105),
        new Reading("energy", "พลังงานคงเหลือ", "kWh", "78A", "D062", 6, 2, .1, 0, 0, 90),
        new Reading("speed", "ความเร็ว", "km/h", "78A", "D001", 4, 2, 1.0 / 17.05, 0, 0, 200),
        new Reading("current", "กระแส HV", "A", "78A", "D061", 4, 2, -.1, 800, -1000, 1000),
        new Reading("voltage", "แรงดัน HV", "V", "78A", "D061", 6, 2, .1, 0, 0, 600),
        new Reading("battery_temp", "อุณหภูมิแบตเตอรี่", "°C", "78A", "D063", 5, 1, 1, -40, -40, 120),
        new Reading("coolant", "อุณหภูมิน้ำหล่อเย็น", "°C", "78A", "D031", 6, 2, .1, -40, -40, 120),
        new Reading("soh", "สุขภาพแบตเตอรี่", "%", "78B", "2051", 4, 2, .1, 0, 0, 105),
        new Reading("real_soc", "SoC จาก BMS", "%", "78B", "0308", 4, 2, .1, 0, 0, 105),
        new Reading("odometer", "เลขไมล์", "km", "78B", "D004", 4, 3, 1, 0, 0, 1000000),
        new Reading("cell_max", "เซลล์สูงสุด", "V", "78B", "2137", 4, 2, .001, 0, 0, 5),
        new Reading("cell_min", "เซลล์ต่ำสุด", "V", "78B", "2138", 4, 2, .001, 0, 0, 5),
        // Observed 2023 Good Cat reply: 62 02 10 AB 53 A5 52 B8 52 B7 52 00 00.
        // Pressure and temperature alternate. The four pressure bytes are B4/B6/B8/B10.
        new Reading("tire_fl", "ลมยางหน้าซ้าย", "psi", "76C", "0210", 4, 1, .2, -.22, 0, 80),
        new Reading("tire_fr", "ลมยางหน้าขวา", "psi", "76C", "0210", 6, 1, .2, -.22, 0, 80),
        new Reading("tire_rl", "ลมยางหลังซ้าย", "psi", "76C", "0210", 8, 1, .2, -.22, 0, 80),
        new Reading("tire_rr", "ลมยางหลังขวา", "psi", "76C", "0210", 10, 1, .2, -.22, 0, 80)
    };

    static final Reading[] STANDARD_READINGS = {
        new Reading("speed", "ความเร็ว", "km/h", "", "010D", "410D", 3, 1, 1, 0, 0, 255),
        new Reading("module_voltage", "แรงดันโมดูลควบคุม", "V", "", "0142", "4142", 3, 2, .001, 0, 0, 65.535),
        new Reading("ambient", "อุณหภูมิภายนอก", "°C", "", "0146", "4146", 3, 1, 1, -40, -40, 215),
        new Reading("coolant", "อุณหภูมิน้ำหล่อเย็น", "°C", "", "0105", "4105", 3, 1, 1, -40, -40, 215)
    };

    /** ELM may include CAN headers, line numbers and ISO-TP PCI bytes. */
    static byte[] payload(String raw, String expected) {
        if (raw == null) return null;
        StringBuilder merged = new StringBuilder();
        String[] lines = raw.toUpperCase(Locale.ROOT).replace('>', '\n').split("[\\r\\n]+");
        for (String source : lines) {
            boolean numbered = source.trim().matches("^[0-9A-F]+:.*");
            String line = source.trim().replaceFirst("^[0-9A-F]+:", "").trim();
            if (line.matches("^[0-9A-F]{3,8}\\s+.*")) line = line.replaceFirst("^[0-9A-F]{3,8}\\s+", "");
            line = line.replaceAll("[^0-9A-F]", "");
            if (line.length() < 4 || line.length() % 2 != 0) continue;
            // Single frame: byte 0 is payload length. First frame: 10 LL. Continuation: 2N.
            int pci = Integer.parseInt(line.substring(0, 2), 16);
            if (!numbered && pci <= 7 && line.length() >= 4) line = line.substring(2);
            else if (!numbered && (pci & 0xF0) == 0x10 && line.length() >= 6) line = line.substring(4);
            else if (!numbered && (pci & 0xF0) == 0x20 && line.length() >= 4) line = line.substring(2);
            merged.append(line);
        }
        String all = merged.toString();
        int start = all.indexOf(expected.toUpperCase(Locale.ROOT));
        if (start < 0) return null;
        all = all.substring(start);
        if (all.length() % 2 != 0) all = all.substring(0, all.length() - 1);
        byte[] bytes = new byte[all.length() / 2];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) Integer.parseInt(all.substring(i * 2, i * 2 + 2), 16);
        return bytes;
    }

    static Double decode(Reading reading, String raw) {
        byte[] bytes = payload(raw, reading.response);
        int at = reading.first - 1; // B4 maps to response byte index 3.
        if (bytes == null || bytes.length < at + reading.length) return null;
        long value = 0;
        for (int i = 0; i < reading.length; i++) value = (value << 8) | (bytes[at + i] & 0xff);
        double result = value * reading.scale + reading.offset;
        return Double.isFinite(result) && result >= reading.min && result <= reading.max ? result : null;
    }

    static List<Reading> uniqueQueries(Reading[] readings) {
        List<Reading> result = new ArrayList<>();
        for (Reading reading : readings) {
            boolean found = false;
            for (Reading previous : result) if (previous.header.equals(reading.header) && previous.command.equals(reading.command)) found = true;
            if (!found) result.add(reading);
        }
        return result;
    }
}
