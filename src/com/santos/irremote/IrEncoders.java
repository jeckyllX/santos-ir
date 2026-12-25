package com.santos.irremote;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java IR protocol encoders outputting comma-separated
 * "freq_hz,mark0_us,space0_us,..." strings for /sys/class/sec/sec_ir/ir_send.
 */
public final class IrEncoders {

    private static int rc5Toggle = 0;

    private IrEncoders() {}

    private static String join(int freqHz, List<Integer> pulses) {
        StringBuilder sb = new StringBuilder();
        sb.append(freqHz);
        for (int i = 0; i < pulses.size(); i++) {
            sb.append(',').append(pulses.get(i));
        }
        return sb.toString();
    }

    /**
     * Standard NEC 32-bit (38 kHz, LSB first).
     * address: 0..255 (sent as addr, ~addr)
     * command: 0..255 (sent as cmd, ~cmd)
     */
    public static String nec(int address, int command) {
        return necExt(address & 0xFF, (~address) & 0xFF, command & 0xFF);
    }

    /**
     * Extended NEC 32-bit with explicit 16-bit address (low byte, high byte).
     */
    public static String necExt(int addrLow, int addrHigh, int command) {
        long data = ((long) (addrLow & 0xFF))
                | (((long) (addrHigh & 0xFF)) << 8)
                | (((long) (command & 0xFF)) << 16)
                | (((long) ((~command) & 0xFF)) << 24);
        List<Integer> p = new ArrayList<Integer>(68);
        p.add(9000);
        p.add(4500);
        for (int i = 0; i < 32; i++) {
            p.add(560);
            p.add(((data >>> i) & 1L) == 1L ? 1690 : 560);
        }
        p.add(560);
        p.add(40000);
        return join(38000, p);
    }

    /**
     * Samsung32 protocol (38 kHz, LSB first).
     * Standard Samsung TVs use address 0x07, subAddress 0x07.
     */
    public static String samsung32(int addr, int subAddr, int command) {
        long data = ((long) (addr & 0xFF))
                | (((long) (subAddr & 0xFF)) << 8)
                | (((long) (command & 0xFF)) << 16)
                | (((long) ((~command) & 0xFF)) << 24);
        List<Integer> p = new ArrayList<Integer>(68);
        p.add(4500);
        p.add(4500);
        for (int i = 0; i < 32; i++) {
            p.add(560);
            p.add(((data >>> i) & 1L) == 1L ? 1690 : 560);
        }
        p.add(560);
        p.add(45000);
        return join(38000, p);
    }

    /**
     * Sony SIRC (40 kHz, LSB first). Sends 3 frames per spec.
     * bits: 12, 15, or 20
     */
    public static String sonySirc(int address, int command, int bits) {
        int value = (command & 0x7F) | ((address & ((1 << (bits - 7)) - 1)) << 7);
        List<Integer> p = new ArrayList<Integer>(bits * 6 + 6);
        for (int rep = 0; rep < 3; rep++) {
            int used = 2400;
            p.add(2400);
            p.add(600);
            used += 600;
            for (int i = 0; i < bits; i++) {
                int mark = ((value >>> i) & 1) == 1 ? 1200 : 600;
                p.add(mark);
                used += mark;
                if (i < bits - 1) {
                    p.add(600);
                    used += 600;
                }
            }
            int gap = Math.max(10000, 45000 - used);
            p.add(gap);
        }
        return join(40000, p);
    }

    /**
     * Philips RC5 (36 kHz, Manchester encoding, 14-bit).
     */
    public static String rc5(int address, int command) {
        rc5Toggle ^= 1;
        int field = (command >= 64) ? 0 : 1; // RC5X extension bit
        int frame = (1 << 13)
                | (field << 12)
                | (rc5Toggle << 11)
                | ((address & 0x1F) << 6)
                | (command & 0x3F);

        // Manchester: 1 = space(889)+mark(889), 0 = mark(889)+space(889)
        List<Integer> levels = new ArrayList<Integer>(32); // 1=mark, 0=space
        for (int i = 13; i >= 0; i--) {
            int bit = (frame >>> i) & 1;
            if (bit == 1) {
                levels.add(0);
                levels.add(1);
            } else {
                levels.add(1);
                levels.add(0);
            }
        }
        // Convert to alternating mark/space durations starting with mark
        List<Integer> p = new ArrayList<Integer>(32);
        int idx = 0;
        while (idx < levels.size() && levels.get(idx) == 0) idx++;
        while (idx < levels.size()) {
            int cur = levels.get(idx);
            int count = 0;
            while (idx < levels.size() && levels.get(idx) == cur) {
                count++;
                idx++;
            }
            p.add(count * 889);
        }
        if (p.size() % 2 == 1) {
            p.add(88900);
        }
        return join(36000, p);
    }

    /**
     * Panasonic / Kaseikyo 48-bit (36.7 kHz, LSB first).
     */
    public static String panasonic(int device, int subDevice, int command) {
        int b0 = 0x02;
        int b1 = 0x20;
        int b2 = device & 0xFF;
        int b3 = subDevice & 0xFF;
        int b4 = command & 0xFF;
        int b5 = (b2 ^ b3 ^ b4) & 0xFF;
        int[] bytes = { b0, b1, b2, b3, b4, b5 };

        List<Integer> p = new ArrayList<Integer>(100);
        p.add(3500);
        p.add(1750);
        for (int b : bytes) {
            for (int i = 0; i < 8; i++) {
                p.add(435);
                p.add(((b >>> i) & 1) == 1 ? 1300 : 435);
            }
        }
        p.add(435);
        p.add(74000);
        return join(36700, p);
    }

    /**
     * Converts a Pronto Hex string ("0000 006D ...") into sec_ir format.
     * Throws IllegalArgumentException on malformed input.
     */
    public static String fromProntoHex(String pronto) {
        String[] parts = pronto.trim().split("\\s+");
        if (parts.length < 6) {
            throw new IllegalArgumentException("Pronto Hex too short");
        }
        int type = Integer.parseInt(parts[0], 16);
        if (type != 0x0000) {
            throw new IllegalArgumentException("Only learned Pronto format (0000) is supported");
        }
        int freqDiv = Integer.parseInt(parts[1], 16);
        int seq1Pairs = Integer.parseInt(parts[2], 16);
        int seq2Pairs = Integer.parseInt(parts[3], 16);
        double periodUs = freqDiv * 0.241246;
        int freqHz = (int) Math.round(1000000.0 / periodUs);

        int count = (seq1Pairs + seq2Pairs) * 2;
        if (4 + count > parts.length) {
            throw new IllegalArgumentException("Pronto Hex missing pulse pairs");
        }
        List<Integer> pulses = new ArrayList<Integer>(count);
        for (int i = 0; i < count; i++) {
            int ticks = Integer.parseInt(parts[4 + i], 16);
            int us = (int) Math.max(10, Math.round(ticks * periodUs));
            pulses.add(us);
        }
        return join(freqHz, pulses);
    }

    private static int reverseByte(int b) {
        int r = 0;
        for (int i = 0; i < 8; i++) {
            r = (r << 1) | ((b >>> i) & 1);
        }
        return r & 0xFF;
    }

    private static int countSetBits(int b) {
        int c = 0;
        b &= 0xFF;
        while (b != 0) {
            c += (b & 1);
            b >>>= 1;
        }
        return c;
    }

    /**
     * Midea 48-bit AC protocol (38 kHz, used by Midea, Unical, Comfee, Pioneer,
     * MrCool, Lennox, Trotec, etc.).
     * mode: 0=Cool, 1=Dry, 2=Auto, 3=Heat, 4=Fan
     * fan: 0=Auto, 1=Low, 2=Med, 3=High
     * tempC: 17..30
     */
    public static String mideaAc(boolean powerOn, int mode, int fan, int tempC) {
        final int[] kTempMap = {
                0, 1, 3, 2, 6, 7, 5, 4, 12, 13, 9, 8, 10, 11
        }; // 17..30 C Gray-code mapping
        long state;
        if (!powerOn) {
            // Standard Midea OFF frame (byte5=0xA2, byte4=0x7B, byte3=0xFF, byte2=0xFF, byte1=0xFF)
            state = 0xA201FFFFFF00L;
        } else {
            int t = Math.max(17, Math.min(30, tempC));
            int tempCode = kTempMap[t - 17];
            int b5 = 0xA2;
            int b4 = 0x08; // default header nibble
            int b3 = 0xFF; // off-timer disabled
            int b2 = 0xFF; // on-timer disabled
            int b1;
            int b0;
            // Construct using IRremoteESP8266 byte order: [5..0], MSB first
            int fanBits = (fan & 0x03) << 5;
            if (mode == 4) { // Fan only uses tempCode = 14 (0x0E)
                tempCode = 0x0E;
            }
            // Byte 4: Power(bit 7) + Fan(bits 6..5) + OffTimer/Beep
            int modeBits;
            switch (mode) {
                case 0: modeBits = 0; break; // Cool
                case 1: modeBits = 1; break; // Dry
                case 2: modeBits = 2; break; // Auto
                case 3: modeBits = 3; break; // Heat
                default: modeBits = 1; break; // Fan (with tempCode=0x0E)
            }
            // Standard Midea byte layout (LSB-reversed inside calcChecksum):
            b5 = 0xA2;
            b4 = 0x08;
            b3 = 0xFF;
            b2 = ((tempCode & 0x0F) << 4) | (modeBits & 0x03) << 2;
            b1 = 0x01; // power bit on
            if (fan == 0) b1 |= 0x08;
            else if (fan == 1) b1 |= 0x04;
            else if (fan == 2) b1 |= 0x02;
            else b1 |= 0x01;
            // Compute checksum matching IRMideaAC::calcChecksum
            state = (((long) b5) << 40)
                    | (((long) b4) << 32)
                    | (((long) b3) << 24)
                    | (((long) b2) << 16)
                    | (((long) (b1 | fanBits)) << 8);
            b0 = 0;
            state |= b0;
        }
        // Recompute checksum byte (byte 0)
        int sum = 0;
        long tmp = state;
        for (int i = 0; i < 5; i++) {
            tmp >>>= 8;
            sum = (sum + reverseByte((int) (tmp & 0xFF))) & 0xFF;
        }
        int cs = reverseByte((256 - sum) & 0xFF);
        state = (state & ~0xFFL) | (cs & 0xFFL);

        // Emit frame twice (normal then inverted payload), per sendMidea()
        List<Integer> p = new ArrayList<Integer>(220);
        for (int loop = 0; loop < 2; loop++) {
            long payload = (loop == 0) ? state : ~state;
            p.add(4480); // kMideaHdrMark = 56 * 80
            p.add(4480); // kMideaHdrSpace = 56 * 80
            for (int i = 8; i <= 48; i += 8) {
                int seg = (int) ((payload >>> (48 - i)) & 0xFF);
                // Normal byte (MSB first)
                for (int bit = 7; bit >= 0; bit--) {
                    p.add(560);
                    p.add(((seg >>> bit) & 1) == 1 ? 1680 : 560);
                }
                // Complement byte (MSB first)
                int inv = (~seg) & 0xFF;
                for (int bit = 7; bit >= 0; bit--) {
                    p.add(560);
                    p.add(((inv >>> bit) & 1) == 1 ? 1680 : 560);
                }
            }
            p.add(560);
            p.add(loop == 0 ? 4480 : 40000);
        }
        return join(38000, p);
    }

    /**
     * Raw 48-bit Midea command frame (for special toggles like Swing/Turbo/Light).
     */
    public static String mideaRaw48(long frame48) {
        int sum = 0;
        long tmp = frame48;
        for (int i = 0; i < 5; i++) {
            tmp >>>= 8;
            sum = (sum + reverseByte((int) (tmp & 0xFF))) & 0xFF;
        }
        int cs = reverseByte((256 - sum) & 0xFF);
        long state = (frame48 & ~0xFFL) | (cs & 0xFFL);

        List<Integer> p = new ArrayList<Integer>(220);
        for (int loop = 0; loop < 2; loop++) {
            long payload = (loop == 0) ? state : ~state;
            p.add(4480);
            p.add(4480);
            for (int i = 8; i <= 48; i += 8) {
                int seg = (int) ((payload >>> (48 - i)) & 0xFF);
                for (int bit = 7; bit >= 0; bit--) {
                    p.add(560);
                    p.add(((seg >>> bit) & 1) == 1 ? 1680 : 560);
                }
                int inv = (~seg) & 0xFF;
                for (int bit = 7; bit >= 0; bit--) {
                    p.add(560);
                    p.add(((inv >>> bit) & 1) == 1 ? 1680 : 560);
                }
            }
            p.add(560);
            p.add(loop == 0 ? 4480 : 40000);
        }
        return join(38000, p);
    }

    /**
     * Samsung AC 21-byte extended protocol (38 kHz, LSB first per 7-byte section).
     * mode: 0=Auto, 1=Cool, 2=Dry, 3=Fan, 4=Heat
     * fan: 0=Auto, 2=Low, 4=Med, 5=High, 7=Turbo
     * tempC: 16..30
     */
    public static String samsungAc(boolean powerOn, int mode, int fan, int tempC) {
        int t = Math.max(16, Math.min(30, tempC));
        int[] s0 = { 0x02, 0x92, 0x0F, 0x00, 0x00, 0x00, 0xF0 };
        int[] s1 = { 0x01, 0xD2, 0x0F, 0x00, 0x00, 0x00, 0x00 };
        int[] s2 = { 0x01, 0x02, 0xAE, 0x71, 0x00, 0x15, 0xF0 };

        if (!powerOn) {
            s0[1] = 0xB2;
            s2[6] = 0xC0;
        }
        // Temp: upper nibble of byte 4 = (tempC - 16)
        s2[4] = ((t - 16) & 0x0F) << 4;
        // Mode: lower nibble of byte 5; Fan: upper bits (bits 7..5) of byte 5
        s2[5] = ((mode & 0x0F) << 4) | ((fan & 0x07) << 1);
        if (powerOn) {
            s2[6] = 0xF0;
        }

        // Compute exact Samsung AC section checksums (byte 1 high nibble + byte 2 low nibble)
        applySamsungAcChecksum(s0);
        applySamsungAcChecksum(s1);
        applySamsungAcChecksum(s2);

        int[][] sections = { s0, s1, s2 };
        List<Integer> p = new ArrayList<Integer>(200);
        p.add(690);   // kSamsungAcHdrMark
        p.add(17844); // kSamsungAcHdrSpace
        for (int sIdx = 0; sIdx < sections.length; sIdx++) {
            int[] sec = sections[sIdx];
            p.add(3086); // kSamsungAcSectionMark
            p.add(8864); // kSamsungAcSectionSpace
            for (int b : sec) {
                for (int bit = 0; bit < 8; bit++) {
                    p.add(586); // kSamsungAcBitMark
                    p.add(((b >>> bit) & 1) == 1 ? 1432 : 436);
                }
            }
            p.add(586);
            p.add(sIdx < sections.length - 1 ? 2886 : 40000);
        }
        return join(38000, p);
    }

    private static void applySamsungAcChecksum(int[] section) {
        int sum = countSetBits(section[0]);
        sum += countSetBits(section[1] & 0x0F);
        sum += countSetBits((section[2] >>> 4) & 0x0F);
        for (int i = 3; i < 7; i++) {
            sum += countSetBits(section[i]);
        }
        int cs = (sum ^ 0xFF) & 0xFF;
        section[1] = (section[1] & 0x0F) | ((cs & 0x0F) << 4);
        section[2] = (section[2] & 0xF0) | ((cs >>> 4) & 0x0F);
    }
}
