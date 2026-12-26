package com.santos.irremote;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;

/**
 * Sends IR sequences to Samsung's /sys/class/sec/sec_ir/ir_send node.
 * Tries direct write first; falls back to `su -c` for rooted LineageOS.
 */
public final class IrTransmitter {

    public static final String IR_SEND_PATH = "/sys/class/sec/sec_ir/ir_send";
    public static final String IR_RESULT_PATH = "/sys/class/sec/sec_ir/ir_send_result";

    public static final class SendResult {
        public final boolean ok;
        public final String message;

        public SendResult(boolean ok, String message) {
            this.ok = ok;
            this.message = message;
        }
    }

    private IrTransmitter() {}

    public static SendResult send(String rawPattern) {
        String clean = rawPattern.trim().replaceAll("\\s+", "");
        if (!clean.matches("\\d+(,\\d+)+")) {
            return new SendResult(false, "Invalid pattern format (expected freq,p0,p1,...)");
        }

        // Convert microsecond durations to carrier cycles (pulses) for Samsung sec_ir.
        // Per LineageOS android_hardware_samsung consumerir.c (no MS_IR_SIGNAL):
        //   pulse_count = us / (1000000 / carrier_freq)
        String payload = toCarrierPulses(clean);

        // 1. Fast direct write (if app has system/write access)
        File node = new File(IR_SEND_PATH);
        if (node.canWrite()) {
            try {
                FileWriter fw = new FileWriter(node);
                fw.write(payload);
                fw.flush();
                fw.close();
                String res = readFile(IR_RESULT_PATH);
                return new SendResult("1".equals(res), "Direct write • result=" + res);
            } catch (Exception ignored) {
                // Fall through to su
            }
        }

        // 2. Root write via addonsu (`su -c`)
        try {
            String cmd = "printf '%s' '" + payload + "' > " + IR_SEND_PATH + " && cat " + IR_RESULT_PATH;
            Process proc = new ProcessBuilder("su", "-c", cmd)
                    .redirectErrorStream(true)
                    .start();
            BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream()));
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                if (out.length() > 0) out.append(' ');
                out.append(line.trim());
            }
            br.close();
            int rc = proc.waitFor();
            String outStr = out.toString().trim();
            if (rc == 0 && "1".equals(outStr)) {
                return new SendResult(true, "Sent ✓ (result=1)");
            }
            if (rc == 0 && outStr.isEmpty()) {
                return new SendResult(true, "Sent via root");
            }
            return new SendResult(false, "su rc=" + rc + " • " + (outStr.isEmpty() ? "denied? Enable Root access in Developer options" : outStr));
        } catch (Exception e) {
            return new SendResult(false, "Error: " + e.getMessage());
        }
    }

    private static String toCarrierPulses(String usPattern) {
        String[] parts = usPattern.split(",");
        int freq = Integer.parseInt(parts[0]);
        if (freq <= 0) return usPattern;
        double factor = 1000000.0 / freq;
        StringBuilder sb = new StringBuilder(usPattern.length());
        sb.append(freq);
        for (int i = 1; i < parts.length; i++) {
            long us = Long.parseLong(parts[i]);
            int pulses = (int) Math.max(1, Math.round(us / factor));
            sb.append(',').append(pulses);
        }
        return sb.toString();
    }

    private static String readFile(String path) {
        try {
            BufferedReader br = new BufferedReader(new FileReader(path));
            String line = br.readLine();
            br.close();
            return line == null ? "" : line.trim();
        } catch (Exception e) {
            return "?";
        }
    }
}
