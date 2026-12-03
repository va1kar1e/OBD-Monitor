package com.example.oratelemetry;

public final class ProtocolCheck {
    public static void main(String[] args) {
        check("soc", "7CA 07 62 D0 62 02 45 01 4A >", 58.1);
        check("soh", "05 62 20 51 03 E8 >", 100.0);
        check("odometer", "7CB 06 62 D0 04 00 05 42 >", 1346.0);
        check("cell_max", "05 62 21 37 0F A0 >", 4.0);
        String observedTires = "00B\r0:620210AB53A5\r1:52B852B7520000\r>";
        check("tire_fl", observedTires, 33.98);
        check("tire_fr", observedTires, 32.78);
        check("tire_rl", observedTires, 36.58);
        check("tire_rr", observedTires, 36.38);
        checkStandard("speed", "7E8 03 41 0D 32 >", 50);
        checkStandard("module_voltage", "04 41 42 35 98 >", 13.72);
        if (OraProtocol.payload("NO DATA >", "62D062") != null) throw new AssertionError("NO DATA accepted");
        System.out.println("Protocol checks passed");
    }

    private static void check(String key, String raw, double expected) {
        for (OraProtocol.Reading reading : OraProtocol.READINGS) {
            if (!reading.key.equals(key)) continue;
            Double value = OraProtocol.decode(reading, raw);
            if (value == null || Math.abs(value - expected) > .001) throw new AssertionError(key + ": " + value);
            return;
        }
        throw new AssertionError("Missing " + key);
    }

    private static void checkStandard(String key, String raw, double expected) {
        for (OraProtocol.Reading reading : OraProtocol.STANDARD_READINGS) {
            if (!reading.key.equals(key)) continue;
            Double value = OraProtocol.decode(reading, raw);
            if (value == null || Math.abs(value - expected) > .001) throw new AssertionError(key + ": " + value);
            return;
        }
        throw new AssertionError("Missing " + key);
    }
}
