package com.santos.irremote;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Curated built-in IR device mappings covering major TV, Streaming,
 * Audio, Projector, and Lighting/Fan brands using real protocol timings.
 */
public final class IrDatabase {

    public enum Style {
        NORMAL, POWER, ACCENT, WARN
    }

    public static final class IrButton {
        public final String label;
        public final String code;
        public final Style style;
        public final String group;

        public IrButton(String label, String code, Style style, String group) {
            this.label = label;
            this.code = code;
            this.style = style;
            this.group = group;
        }
    }

    public static final class IrProfile {
        public final String name;
        public final String category;
        public final String protocolInfo;
        public final List<IrButton> buttons;

        public IrProfile(String name, String category, String protocolInfo, List<IrButton> buttons) {
            this.name = name;
            this.category = category;
            this.protocolInfo = protocolInfo;
            this.buttons = buttons;
        }
    }

    private IrDatabase() {}

    public static List<IrProfile> getProfiles() {
        List<IrProfile> list = new ArrayList<IrProfile>();
        list.add(samsungTv());
        list.add(lgTv());
        list.add(sonyTv());
        list.add(tclTv());
        list.add(panasonicTv());
        list.add(philipsTv());
        list.add(toshibaTv());
        list.add(tclGenericNecTv());
        list.add(samsungAc());
        list.add(unicalMideaAc());
        list.add(roku());
        list.add(xiaomiBox());
        list.add(genericSoundbar());
        list.add(yamahaReceiver());
        list.add(epsonProjector());
        list.add(benqProjector());
        list.add(genericFan());
        list.add(rgbLedStrip());
        return list;
    }

    public static Map<String, List<IrButton>> groupBySection(List<IrButton> buttons) {
        Map<String, List<IrButton>> map = new LinkedHashMap<String, List<IrButton>>();
        for (IrButton b : buttons) {
            List<IrButton> g = map.get(b.group);
            if (g == null) {
                g = new ArrayList<IrButton>();
                map.put(b.group, g);
            }
            g.add(b);
        }
        return map;
    }

    private static IrProfile samsungTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.samsung32(0x07, 0x07, 0x02), Style.POWER, "Main"));
        b.add(new IrButton("SOURCE", IrEncoders.samsung32(0x07, 0x07, 0x01), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.samsung32(0x07, 0x07, 0x0F), Style.WARN, "Main"));
        b.add(new IrButton("INFO", IrEncoders.samsung32(0x07, 0x07, 0x1F), Style.NORMAL, "Main"));

        b.add(new IrButton("VOL +", IrEncoders.samsung32(0x07, 0x07, 0x07), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.samsung32(0x07, 0x07, 0x0B), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.samsung32(0x07, 0x07, 0x12), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.samsung32(0x07, 0x07, 0x10), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("MENU", IrEncoders.samsung32(0x07, 0x07, 0x1A), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.samsung32(0x07, 0x07, 0x60), Style.NORMAL, "Navigation"));
        b.add(new IrButton("HOME", IrEncoders.samsung32(0x07, 0x07, 0x79), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.samsung32(0x07, 0x07, 0x65), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.samsung32(0x07, 0x07, 0x68), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.samsung32(0x07, 0x07, 0x62), Style.NORMAL, "Navigation"));
        b.add(new IrButton("BACK", IrEncoders.samsung32(0x07, 0x07, 0x58), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.samsung32(0x07, 0x07, 0x61), Style.NORMAL, "Navigation"));
        b.add(new IrButton("EXIT", IrEncoders.samsung32(0x07, 0x07, 0x2D), Style.NORMAL, "Navigation"));

        b.add(new IrButton("REW", IrEncoders.samsung32(0x07, 0x07, 0x45), Style.NORMAL, "Media"));
        b.add(new IrButton("PLAY", IrEncoders.samsung32(0x07, 0x07, 0x47), Style.ACCENT, "Media"));
        b.add(new IrButton("PAUSE", IrEncoders.samsung32(0x07, 0x07, 0x4A), Style.ACCENT, "Media"));
        b.add(new IrButton("FF", IrEncoders.samsung32(0x07, 0x07, 0x48), Style.NORMAL, "Media"));
        b.add(new IrButton("STOP", IrEncoders.samsung32(0x07, 0x07, 0x46), Style.WARN, "Media"));

        int[] numCmds = { 0x04, 0x05, 0x06, 0x08, 0x09, 0x0A, 0x0C, 0x0D, 0x0E, 0x11 };
        String[] numLbls = { "1", "2", "3", "4", "5", "6", "7", "8", "9", "0" };
        for (int i = 0; i < numCmds.length; i++) {
            b.add(new IrButton(numLbls[i], IrEncoders.samsung32(0x07, 0x07, numCmds[i]), Style.NORMAL, "Numbers"));
        }
        return new IrProfile("Samsung TV", "TV", "Samsung32 • 38 kHz • addr 0x0707", b);
    }

    private static IrProfile lgTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.nec(0x04, 0x08), Style.POWER, "Main"));
        b.add(new IrButton("INPUT", IrEncoders.nec(0x04, 0x0B), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.nec(0x04, 0x09), Style.WARN, "Main"));
        b.add(new IrButton("INFO", IrEncoders.nec(0x04, 0xAA), Style.NORMAL, "Main"));

        b.add(new IrButton("VOL +", IrEncoders.nec(0x04, 0x02), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.nec(0x04, 0x03), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.nec(0x04, 0x00), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.nec(0x04, 0x01), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("SETTINGS", IrEncoders.nec(0x04, 0x43), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.nec(0x04, 0x40), Style.NORMAL, "Navigation"));
        b.add(new IrButton("HOME", IrEncoders.nec(0x04, 0x7C), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.nec(0x04, 0x07), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.nec(0x04, 0x44), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.nec(0x04, 0x06), Style.NORMAL, "Navigation"));
        b.add(new IrButton("BACK", IrEncoders.nec(0x04, 0x28), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.nec(0x04, 0x41), Style.NORMAL, "Navigation"));
        b.add(new IrButton("EXIT", IrEncoders.nec(0x04, 0x5B), Style.NORMAL, "Navigation"));

        b.add(new IrButton("REW", IrEncoders.nec(0x04, 0x8F), Style.NORMAL, "Media"));
        b.add(new IrButton("PLAY", IrEncoders.nec(0x04, 0xB0), Style.ACCENT, "Media"));
        b.add(new IrButton("PAUSE", IrEncoders.nec(0x04, 0xBA), Style.ACCENT, "Media"));
        b.add(new IrButton("FF", IrEncoders.nec(0x04, 0x8E), Style.NORMAL, "Media"));
        b.add(new IrButton("STOP", IrEncoders.nec(0x04, 0xB1), Style.WARN, "Media"));

        for (int i = 1; i <= 9; i++) {
            b.add(new IrButton(String.valueOf(i), IrEncoders.nec(0x04, 0x10 + i), Style.NORMAL, "Numbers"));
        }
        b.add(new IrButton("0", IrEncoders.nec(0x04, 0x10), Style.NORMAL, "Numbers"));
        return new IrProfile("LG TV", "TV", "NEC • 38 kHz • addr 0x04FB", b);
    }

    private static IrProfile sonyTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.sonySirc(0x01, 0x15, 12), Style.POWER, "Main"));
        b.add(new IrButton("INPUT", IrEncoders.sonySirc(0x01, 0x25, 12), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.sonySirc(0x01, 0x14, 12), Style.WARN, "Main"));
        b.add(new IrButton("INFO", IrEncoders.sonySirc(0x01, 0x3A, 12), Style.NORMAL, "Main"));

        b.add(new IrButton("VOL +", IrEncoders.sonySirc(0x01, 0x12, 12), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.sonySirc(0x01, 0x13, 12), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.sonySirc(0x01, 0x10, 12), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.sonySirc(0x01, 0x11, 12), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("MENU", IrEncoders.sonySirc(0x01, 0x60, 12), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.sonySirc(0x01, 0x74, 12), Style.NORMAL, "Navigation"));
        b.add(new IrButton("HOME", IrEncoders.sonySirc(0x01, 0x60, 12), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.sonySirc(0x01, 0x34, 12), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.sonySirc(0x01, 0x65, 12), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.sonySirc(0x01, 0x33, 12), Style.NORMAL, "Navigation"));
        b.add(new IrButton("BACK", IrEncoders.sonySirc(0x97, 0x23, 15), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.sonySirc(0x01, 0x75, 12), Style.NORMAL, "Navigation"));

        for (int i = 1; i <= 9; i++) {
            b.add(new IrButton(String.valueOf(i), IrEncoders.sonySirc(0x01, i - 1, 12), Style.NORMAL, "Numbers"));
        }
        b.add(new IrButton("0", IrEncoders.sonySirc(0x01, 0x09, 12), Style.NORMAL, "Numbers"));
        return new IrProfile("Sony TV", "TV", "Sony SIRC 12/15-bit • 40 kHz", b);
    }

    private static IrProfile panasonicTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.panasonic(0x80, 0x00, 0x3D), Style.POWER, "Main"));
        b.add(new IrButton("INPUT", IrEncoders.panasonic(0x80, 0x00, 0x05), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.panasonic(0x80, 0x00, 0x32), Style.WARN, "Main"));
        b.add(new IrButton("INFO", IrEncoders.panasonic(0x80, 0x00, 0x39), Style.NORMAL, "Main"));

        b.add(new IrButton("VOL +", IrEncoders.panasonic(0x80, 0x00, 0x20), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.panasonic(0x80, 0x00, 0x21), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.panasonic(0x80, 0x00, 0x34), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.panasonic(0x80, 0x00, 0x35), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("MENU", IrEncoders.panasonic(0x80, 0x00, 0x52), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.panasonic(0x80, 0x00, 0x4A), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.panasonic(0x80, 0x00, 0x4E), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.panasonic(0x80, 0x00, 0x49), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.panasonic(0x80, 0x00, 0x4F), Style.NORMAL, "Navigation"));
        b.add(new IrButton("BACK", IrEncoders.panasonic(0x80, 0x00, 0xD4), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.panasonic(0x80, 0x00, 0x4B), Style.NORMAL, "Navigation"));
        b.add(new IrButton("EXIT", IrEncoders.panasonic(0x80, 0x00, 0xD3), Style.NORMAL, "Navigation"));

        for (int i = 1; i <= 9; i++) {
            b.add(new IrButton(String.valueOf(i), IrEncoders.panasonic(0x80, 0x00, 0x0F + i), Style.NORMAL, "Numbers"));
        }
        b.add(new IrButton("0", IrEncoders.panasonic(0x80, 0x00, 0x19), Style.NORMAL, "Numbers"));
        return new IrProfile("Panasonic TV", "TV", "Kaseikyo 48-bit • 36.7 kHz", b);
    }

    private static IrProfile philipsTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.rc5(0x00, 0x0C), Style.POWER, "Main"));
        b.add(new IrButton("SOURCE", IrEncoders.rc5(0x00, 0x38), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.rc5(0x00, 0x0D), Style.WARN, "Main"));
        b.add(new IrButton("INFO", IrEncoders.rc5(0x00, 0x0F), Style.NORMAL, "Main"));

        b.add(new IrButton("VOL +", IrEncoders.rc5(0x00, 0x10), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.rc5(0x00, 0x11), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.rc5(0x00, 0x20), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.rc5(0x00, 0x21), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("MENU", IrEncoders.rc5(0x00, 0x14), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.rc5(0x00, 0x50), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.rc5(0x00, 0x55), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.rc5(0x00, 0x57), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.rc5(0x00, 0x56), Style.NORMAL, "Navigation"));
        b.add(new IrButton("BACK", IrEncoders.rc5(0x00, 0x0A), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.rc5(0x00, 0x51), Style.NORMAL, "Navigation"));

        for (int i = 0; i <= 9; i++) {
            b.add(new IrButton(String.valueOf(i), IrEncoders.rc5(0x00, i), Style.NORMAL, "Numbers"));
        }
        return new IrProfile("Philips TV", "TV", "RC5 • 36 kHz • addr 0x00", b);
    }

    private static IrProfile tclGenericNecTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        // Verified from Flipper-IRDB Hisense_55E7KQ / 32A4HAU / 65K3300UW / EN3Y39H / K321UW
        b.add(new IrButton("POWER", IrEncoders.necExt(0x00, 0xBF, 0x0D), Style.POWER, "Main"));
        b.add(new IrButton("SOURCE", IrEncoders.necExt(0x00, 0xBF, 0x12), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.necExt(0x00, 0xBF, 0x0E), Style.WARN, "Main"));
        b.add(new IrButton("GUIDE", IrEncoders.necExt(0x00, 0xBF, 0x1D), Style.NORMAL, "Main"));

        b.add(new IrButton("VOL +", IrEncoders.necExt(0x00, 0xBF, 0x44), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.necExt(0x00, 0xBF, 0x43), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.necExt(0x00, 0xBF, 0x4A), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.necExt(0x00, 0xBF, 0x4B), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("MENU", IrEncoders.necExt(0x00, 0xBF, 0x14), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.necExt(0x00, 0xBF, 0x16), Style.NORMAL, "Navigation"));
        b.add(new IrButton("EXIT", IrEncoders.necExt(0x00, 0xBF, 0x48), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.necExt(0x00, 0xBF, 0x19), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.necExt(0x00, 0xBF, 0x15), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.necExt(0x00, 0xBF, 0x18), Style.NORMAL, "Navigation"));
        b.add(new IrButton("SUBTITLE", IrEncoders.necExt(0x00, 0xBF, 0x1F), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.necExt(0x00, 0xBF, 0x17), Style.NORMAL, "Navigation"));
        b.add(new IrButton("YOUTUBE", IrEncoders.necExt(0x00, 0xBF, 0xAA), Style.POWER, "Navigation"));

        b.add(new IrButton("REW", IrEncoders.necExt(0x00, 0xBF, 0x58), Style.NORMAL, "Media & Apps"));
        b.add(new IrButton("PLAY", IrEncoders.necExt(0x00, 0xBF, 0xA8), Style.ACCENT, "Media & Apps"));
        b.add(new IrButton("PAUSE", IrEncoders.necExt(0x00, 0xBF, 0xA9), Style.ACCENT, "Media & Apps"));
        b.add(new IrButton("FF", IrEncoders.necExt(0x00, 0xBF, 0x59), Style.NORMAL, "Media & Apps"));
        b.add(new IrButton("STOP", IrEncoders.necExt(0x00, 0xBF, 0x5A), Style.WARN, "Media & Apps"));
        b.add(new IrButton("NETFLIX", IrEncoders.necExt(0x00, 0xBF, 0x2D), Style.POWER, "Media & Apps"));

        b.add(new IrButton("PWR US (04FB 08)", IrEncoders.nec(0x04, 0x08), Style.WARN, "Alt Power Codes"));
        b.add(new IrButton("PWR (04FB 70)", IrEncoders.nec(0x04, 0x70), Style.WARN, "Alt Power Codes"));
        b.add(new IrButton("PWR (00FF 08)", IrEncoders.nec(0x00, 0x08), Style.WARN, "Alt Power Codes"));

        // Verified from Flipper-IRDB Hisense_32A4HAU / Hisense_65K3300UW
        for (int i = 1; i <= 9; i++) {
            b.add(new IrButton(String.valueOf(i), IrEncoders.necExt(0x00, 0xBF, i), Style.NORMAL, "Numbers"));
        }
        b.add(new IrButton("0", IrEncoders.necExt(0x00, 0xBF, 0x00), Style.NORMAL, "Numbers"));
        return new IrProfile("Hisense TV (EU 0x00BF)", "TV", "NEC Ext • 38 kHz • addr 0x00BF (Flipper-IRDB)", b);
    }

    private static IrProfile roku() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.necExt(0xC7, 0xEA, 0xE8), Style.POWER, "Main"));
        b.add(new IrButton("HOME", IrEncoders.necExt(0xC7, 0xEA, 0xC0), Style.ACCENT, "Main"));
        b.add(new IrButton("BACK", IrEncoders.necExt(0xC7, 0xEA, 0x66), Style.NORMAL, "Main"));
        b.add(new IrButton("INFO *", IrEncoders.necExt(0xC7, 0xEA, 0x61), Style.NORMAL, "Main"));

        b.add(new IrButton("UP", IrEncoders.necExt(0xC7, 0xEA, 0x19), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.necExt(0xC7, 0xEA, 0x1E), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.necExt(0xC7, 0xEA, 0x2A), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.necExt(0xC7, 0xEA, 0x2D), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.necExt(0xC7, 0xEA, 0x33), Style.NORMAL, "Navigation"));

        b.add(new IrButton("REPLAY", IrEncoders.necExt(0xC7, 0xEA, 0x78), Style.NORMAL, "Media"));
        b.add(new IrButton("REW", IrEncoders.necExt(0xC7, 0xEA, 0x2C), Style.NORMAL, "Media"));
        b.add(new IrButton("PLAY/PAUSE", IrEncoders.necExt(0xC7, 0xEA, 0x4C), Style.ACCENT, "Media"));
        b.add(new IrButton("FF", IrEncoders.necExt(0xC7, 0xEA, 0xAA), Style.NORMAL, "Media"));

        b.add(new IrButton("VOL +", IrEncoders.necExt(0xC7, 0xEA, 0xF0), Style.ACCENT, "Volume"));
        b.add(new IrButton("VOL -", IrEncoders.necExt(0xC7, 0xEA, 0xF1), Style.ACCENT, "Volume"));
        b.add(new IrButton("MUTE", IrEncoders.necExt(0xC7, 0xEA, 0xF2), Style.WARN, "Volume"));
        return new IrProfile("Roku", "Streaming", "NEC Ext • 38 kHz • addr 0xEAC7", b);
    }

    private static IrProfile xiaomiBox() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.necExt(0x80, 0x7F, 0x0A), Style.POWER, "Main"));
        b.add(new IrButton("HOME", IrEncoders.necExt(0x80, 0x7F, 0x10), Style.ACCENT, "Main"));
        b.add(new IrButton("BACK", IrEncoders.necExt(0x80, 0x7F, 0x11), Style.NORMAL, "Main"));
        b.add(new IrButton("MENU", IrEncoders.necExt(0x80, 0x7F, 0x0B), Style.NORMAL, "Main"));

        b.add(new IrButton("UP", IrEncoders.necExt(0x80, 0x7F, 0x06), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.necExt(0x80, 0x7F, 0x04), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.necExt(0x80, 0x7F, 0x05), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.necExt(0x80, 0x7F, 0x03), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.necExt(0x80, 0x7F, 0x02), Style.NORMAL, "Navigation"));

        b.add(new IrButton("VOL +", IrEncoders.necExt(0x80, 0x7F, 0x08), Style.ACCENT, "Volume"));
        b.add(new IrButton("VOL -", IrEncoders.necExt(0x80, 0x7F, 0x09), Style.ACCENT, "Volume"));
        return new IrProfile("Xiaomi Mi Box / TV", "Streaming", "NEC Ext • 38 kHz • addr 0x7F80", b);
    }

    private static IrProfile genericSoundbar() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.nec(0x00, 0x45), Style.POWER, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.nec(0x00, 0x47), Style.WARN, "Main"));
        b.add(new IrButton("INPUT", IrEncoders.nec(0x00, 0x46), Style.WARN, "Main"));
        b.add(new IrButton("VOL +", IrEncoders.nec(0x00, 0x15), Style.ACCENT, "Audio"));
        b.add(new IrButton("VOL -", IrEncoders.nec(0x00, 0x07), Style.ACCENT, "Audio"));
        b.add(new IrButton("PLAY/PAUSE", IrEncoders.nec(0x00, 0x43), Style.ACCENT, "Media"));
        b.add(new IrButton("PREV", IrEncoders.nec(0x00, 0x44), Style.NORMAL, "Media"));
        b.add(new IrButton("NEXT", IrEncoders.nec(0x00, 0x40), Style.NORMAL, "Media"));
        return new IrProfile("Generic Soundbar / Audio", "Audio", "NEC • 38 kHz • addr 0x00FF", b);
    }

    private static IrProfile epsonProjector() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.necExt(0x83, 0x55, 0x90), Style.POWER, "Main"));
        b.add(new IrButton("SOURCE", IrEncoders.necExt(0x83, 0x55, 0x9B), Style.WARN, "Main"));
        b.add(new IrButton("A/V MUTE", IrEncoders.necExt(0x83, 0x55, 0x9E), Style.WARN, "Main"));
        b.add(new IrButton("FREEZE", IrEncoders.necExt(0x83, 0x55, 0x92), Style.NORMAL, "Main"));
        b.add(new IrButton("MENU", IrEncoders.necExt(0x83, 0x55, 0x8C), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.necExt(0x83, 0x55, 0xA0), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.necExt(0x83, 0x55, 0xA2), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.necExt(0x83, 0x55, 0xA4), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.necExt(0x83, 0x55, 0xA3), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.necExt(0x83, 0x55, 0xA1), Style.NORMAL, "Navigation"));
        b.add(new IrButton("ESC", IrEncoders.necExt(0x83, 0x55, 0x9D), Style.NORMAL, "Navigation"));
        b.add(new IrButton("VOL +", IrEncoders.necExt(0x83, 0x55, 0x95), Style.ACCENT, "Volume"));
        b.add(new IrButton("VOL -", IrEncoders.necExt(0x83, 0x55, 0x96), Style.ACCENT, "Volume"));
        return new IrProfile("Epson Projector", "Projector", "NEC Ext • 38 kHz • addr 0x5583", b);
    }

    private static IrProfile rgbLedStrip() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("ON", IrEncoders.nec(0x00, 0x07), Style.ACCENT, "Power & Bright"));
        b.add(new IrButton("OFF", IrEncoders.nec(0x00, 0x06), Style.POWER, "Power & Bright"));
        b.add(new IrButton("BRIGHT +", IrEncoders.nec(0x00, 0x05), Style.NORMAL, "Power & Bright"));
        b.add(new IrButton("BRIGHT -", IrEncoders.nec(0x00, 0x04), Style.NORMAL, "Power & Bright"));
        b.add(new IrButton("RED", IrEncoders.nec(0x00, 0x09), Style.WARN, "Colors"));
        b.add(new IrButton("GREEN", IrEncoders.nec(0x00, 0x08), Style.NORMAL, "Colors"));
        b.add(new IrButton("BLUE", IrEncoders.nec(0x00, 0x0A), Style.ACCENT, "Colors"));
        b.add(new IrButton("WHITE", IrEncoders.nec(0x00, 0x0B), Style.NORMAL, "Colors"));
        b.add(new IrButton("FLASH", IrEncoders.nec(0x00, 0x0F), Style.NORMAL, "Modes"));
        b.add(new IrButton("STROBE", IrEncoders.nec(0x00, 0x13), Style.NORMAL, "Modes"));
        b.add(new IrButton("FADE", IrEncoders.nec(0x00, 0x17), Style.NORMAL, "Modes"));
        b.add(new IrButton("SMOOTH", IrEncoders.nec(0x00, 0x1B), Style.NORMAL, "Modes"));
        return new IrProfile("24-Key RGB LED Strip", "Lighting", "NEC • 38 kHz • addr 0x00FF", b);
    }

    private static IrProfile tclTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.necExt(0xC7, 0xEA, 0xE8), Style.POWER, "Main"));
        b.add(new IrButton("SOURCE", IrEncoders.necExt(0xC7, 0xEA, 0x74), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.necExt(0xC7, 0xEA, 0xDF), Style.WARN, "Main"));
        b.add(new IrButton("HOME", IrEncoders.necExt(0xC7, 0xEA, 0xC0), Style.NORMAL, "Main"));

        b.add(new IrButton("POWER ON", IrEncoders.necExt(0xC7, 0xEA, 0xE7), Style.ACCENT, "Inputs & Power"));
        b.add(new IrButton("POWER OFF", IrEncoders.necExt(0xC7, 0xEA, 0xE9), Style.POWER, "Inputs & Power"));
        b.add(new IrButton("HDMI 1", IrEncoders.necExt(0xC7, 0xEA, 0xDE), Style.NORMAL, "Inputs & Power"));
        b.add(new IrButton("HDMI 2", IrEncoders.necExt(0xC7, 0xEA, 0xDD), Style.NORMAL, "Inputs & Power"));

        b.add(new IrButton("VOL +", IrEncoders.necExt(0xC7, 0xEA, 0xF0), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.necExt(0xC7, 0xEA, 0xEF), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.necExt(0xC7, 0xEA, 0xEE), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.necExt(0xC7, 0xEA, 0xED), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("INFO *", IrEncoders.necExt(0xC7, 0xEA, 0x61), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.necExt(0xC7, 0xEA, 0x19), Style.NORMAL, "Navigation"));
        b.add(new IrButton("BACK", IrEncoders.necExt(0xC7, 0xEA, 0x66), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.necExt(0xC7, 0xEA, 0x1E), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.necExt(0xC7, 0xEA, 0x2A), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.necExt(0xC7, 0xEA, 0x2D), Style.NORMAL, "Navigation"));
        b.add(new IrButton("REPLAY", IrEncoders.necExt(0xC7, 0xEA, 0x78), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.necExt(0xC7, 0xEA, 0x33), Style.NORMAL, "Navigation"));
        b.add(new IrButton("PLAY/PAUSE", IrEncoders.necExt(0xC7, 0xEA, 0x4C), Style.ACCENT, "Navigation"));
        return new IrProfile("TCL TV", "TV", "NEC Ext • 38 kHz • addr 0xEAC7", b);
    }

    private static IrProfile toshibaTv() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.nec(0x40, 0x12), Style.POWER, "Main"));
        b.add(new IrButton("INPUT", IrEncoders.nec(0x40, 0x0F), Style.WARN, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.nec(0x40, 0x10), Style.WARN, "Main"));
        b.add(new IrButton("MENU", IrEncoders.nec(0x40, 0x5B), Style.NORMAL, "Main"));

        b.add(new IrButton("VOL +", IrEncoders.nec(0x40, 0x1A), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("VOL -", IrEncoders.nec(0x40, 0x1E), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH +", IrEncoders.nec(0x40, 0x1B), Style.ACCENT, "Volume & Channel"));
        b.add(new IrButton("CH -", IrEncoders.nec(0x40, 0x1F), Style.ACCENT, "Volume & Channel"));

        b.add(new IrButton("UP", IrEncoders.nec(0x40, 0x19), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.nec(0x40, 0x21), Style.ACCENT, "Navigation"));
        b.add(new IrButton("BACK", IrEncoders.nec(0x40, 0x3B), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.nec(0x40, 0x42), Style.NORMAL, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.nec(0x40, 0x1D), Style.NORMAL, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.nec(0x40, 0x40), Style.NORMAL, "Navigation"));
        return new IrProfile("Toshiba TV", "TV", "NEC • 38 kHz • addr 0x40BF", b);
    }

    private static IrProfile samsungAc() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("OFF", IrEncoders.samsungAc(false, 1, 0, 24), Style.POWER, "Power & Auto"));
        b.add(new IrButton("ON AUTO 25°", IrEncoders.samsungAc(true, 0, 0, 25), Style.ACCENT, "Power & Auto"));
        b.add(new IrButton("DRY 24°", IrEncoders.samsungAc(true, 2, 0, 24), Style.WARN, "Power & Auto"));
        b.add(new IrButton("FAN ONLY", IrEncoders.samsungAc(true, 3, 2, 24), Style.NORMAL, "Power & Auto"));

        b.add(new IrButton("COOL 20°", IrEncoders.samsungAc(true, 1, 0, 20), Style.ACCENT, "Cool Mode (Auto Fan)"));
        b.add(new IrButton("COOL 22°", IrEncoders.samsungAc(true, 1, 0, 22), Style.ACCENT, "Cool Mode (Auto Fan)"));
        b.add(new IrButton("COOL 24°", IrEncoders.samsungAc(true, 1, 0, 24), Style.ACCENT, "Cool Mode (Auto Fan)"));
        b.add(new IrButton("COOL 26°", IrEncoders.samsungAc(true, 1, 0, 26), Style.ACCENT, "Cool Mode (Auto Fan)"));

        b.add(new IrButton("HEAT 20°", IrEncoders.samsungAc(true, 4, 0, 20), Style.WARN, "Heat Mode (Auto Fan)"));
        b.add(new IrButton("HEAT 21°", IrEncoders.samsungAc(true, 4, 0, 21), Style.WARN, "Heat Mode (Auto Fan)"));
        b.add(new IrButton("HEAT 22°", IrEncoders.samsungAc(true, 4, 0, 22), Style.WARN, "Heat Mode (Auto Fan)"));
        b.add(new IrButton("HEAT 24°", IrEncoders.samsungAc(true, 4, 0, 24), Style.WARN, "Heat Mode (Auto Fan)"));

        b.add(new IrButton("COOL 23° LOW", IrEncoders.samsungAc(true, 1, 2, 23), Style.NORMAL, "Cool Fan Speeds"));
        b.add(new IrButton("COOL 23° MED", IrEncoders.samsungAc(true, 1, 4, 23), Style.NORMAL, "Cool Fan Speeds"));
        b.add(new IrButton("COOL 23° HIGH", IrEncoders.samsungAc(true, 1, 5, 23), Style.NORMAL, "Cool Fan Speeds"));
        b.add(new IrButton("COOL 22° TURBO", IrEncoders.samsungAc(true, 1, 7, 22), Style.ACCENT, "Cool Fan Speeds"));
        return new IrProfile("Samsung AC", "A/C", "Samsung AC 21-byte • 38 kHz • checksummed", b);
    }

    private static IrProfile unicalMideaAc() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("OFF", IrEncoders.mideaAc(false, 0, 0, 24), Style.POWER, "Power & Auto"));
        b.add(new IrButton("ON AUTO 24°", IrEncoders.mideaAc(true, 2, 0, 24), Style.ACCENT, "Power & Auto"));
        b.add(new IrButton("DRY 24°", IrEncoders.mideaAc(true, 1, 0, 24), Style.WARN, "Power & Auto"));
        b.add(new IrButton("FAN ONLY", IrEncoders.mideaAc(true, 4, 2, 24), Style.NORMAL, "Power & Auto"));

        b.add(new IrButton("COOL 20°", IrEncoders.mideaAc(true, 0, 0, 20), Style.ACCENT, "Cool Mode (Auto Fan)"));
        b.add(new IrButton("COOL 22°", IrEncoders.mideaAc(true, 0, 0, 22), Style.ACCENT, "Cool Mode (Auto Fan)"));
        b.add(new IrButton("COOL 24°", IrEncoders.mideaAc(true, 0, 0, 24), Style.ACCENT, "Cool Mode (Auto Fan)"));
        b.add(new IrButton("COOL 26°", IrEncoders.mideaAc(true, 0, 0, 26), Style.ACCENT, "Cool Mode (Auto Fan)"));

        b.add(new IrButton("HEAT 20°", IrEncoders.mideaAc(true, 3, 0, 20), Style.WARN, "Heat Mode (Auto Fan)"));
        b.add(new IrButton("HEAT 21°", IrEncoders.mideaAc(true, 3, 0, 21), Style.WARN, "Heat Mode (Auto Fan)"));
        b.add(new IrButton("HEAT 22°", IrEncoders.mideaAc(true, 3, 0, 22), Style.WARN, "Heat Mode (Auto Fan)"));
        b.add(new IrButton("HEAT 24°", IrEncoders.mideaAc(true, 3, 0, 24), Style.WARN, "Heat Mode (Auto Fan)"));

        b.add(new IrButton("SWING", IrEncoders.mideaRaw48(0xA201FFFFFF00L), Style.NORMAL, "Toggles"));
        b.add(new IrButton("SWING STEP", IrEncoders.mideaRaw48(0xA201FFFF7D00L), Style.NORMAL, "Toggles"));
        b.add(new IrButton("TURBO", IrEncoders.mideaRaw48(0xA208FFFFFF00L), Style.ACCENT, "Toggles"));
        b.add(new IrButton("LIGHT", IrEncoders.mideaRaw48(0xA208FFFF7D00L), Style.NORMAL, "Toggles"));
        return new IrProfile("Unical / Midea AC", "A/C", "Midea 48-bit • 38 kHz • RG57/RG10", b);
    }

    private static IrProfile yamahaReceiver() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.nec(0x7E, 0x2A), Style.POWER, "Main"));
        b.add(new IrButton("ON", IrEncoders.nec(0x7E, 0x7E), Style.ACCENT, "Main"));
        b.add(new IrButton("STANDBY", IrEncoders.nec(0x7E, 0x7F), Style.POWER, "Main"));
        b.add(new IrButton("MUTE", IrEncoders.nec(0x5E, 0xA2), Style.WARN, "Main"));
        b.add(new IrButton("VOL +", IrEncoders.nec(0x5E, 0xA0), Style.ACCENT, "Volume & Inputs"));
        b.add(new IrButton("VOL -", IrEncoders.nec(0x5E, 0xA1), Style.ACCENT, "Volume & Inputs"));
        b.add(new IrButton("HDMI 1", IrEncoders.nec(0x5E, 0xE7), Style.NORMAL, "Volume & Inputs"));
        b.add(new IrButton("HDMI 2", IrEncoders.nec(0x5E, 0xE8), Style.NORMAL, "Volume & Inputs"));
        return new IrProfile("Yamaha AV Receiver", "Audio", "NEC • 38 kHz • addr 0x7E / 0x5E", b);
    }

    private static IrProfile benqProjector() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("POWER", IrEncoders.nec(0x00, 0x02), Style.POWER, "Main"));
        b.add(new IrButton("POWER ON", IrEncoders.nec(0x00, 0x4F), Style.ACCENT, "Main"));
        b.add(new IrButton("POWER OFF", IrEncoders.nec(0x00, 0x4E), Style.POWER, "Main"));
        b.add(new IrButton("BLANK", IrEncoders.nec(0x00, 0x0B), Style.WARN, "Main"));
        b.add(new IrButton("MENU", IrEncoders.nec(0x00, 0x0A), Style.NORMAL, "Navigation"));
        b.add(new IrButton("UP", IrEncoders.nec(0x00, 0x0B), Style.NORMAL, "Navigation"));
        b.add(new IrButton("EXIT", IrEncoders.nec(0x00, 0x0E), Style.NORMAL, "Navigation"));
        b.add(new IrButton("LEFT", IrEncoders.nec(0x00, 0x0D), Style.NORMAL, "Navigation"));
        b.add(new IrButton("OK", IrEncoders.nec(0x00, 0x0F), Style.ACCENT, "Navigation"));
        b.add(new IrButton("RIGHT", IrEncoders.nec(0x00, 0x0C), Style.NORMAL, "Navigation"));
        b.add(new IrButton("SOURCE", IrEncoders.nec(0x00, 0x04), Style.WARN, "Navigation"));
        b.add(new IrButton("DOWN", IrEncoders.nec(0x00, 0x09), Style.NORMAL, "Navigation"));
        return new IrProfile("BenQ Projector", "Projector", "NEC • 38 kHz • addr 0x00FF", b);
    }

    private static IrProfile genericFan() {
        List<IrButton> b = new ArrayList<IrButton>();
        b.add(new IrButton("ON / OFF", IrEncoders.nec(0x00, 0x45), Style.POWER, "Fan Controls"));
        b.add(new IrButton("SPEED", IrEncoders.nec(0x00, 0x47), Style.ACCENT, "Fan Controls"));
        b.add(new IrButton("SWING", IrEncoders.nec(0x00, 0x46), Style.NORMAL, "Fan Controls"));
        b.add(new IrButton("TIMER", IrEncoders.nec(0x00, 0x44), Style.WARN, "Fan Controls"));
        b.add(new IrButton("MODE", IrEncoders.nec(0x00, 0x40), Style.NORMAL, "Fan Controls"));
        b.add(new IrButton("SPEED +", IrEncoders.nec(0x00, 0x15), Style.ACCENT, "Fan Controls"));
        b.add(new IrButton("SPEED -", IrEncoders.nec(0x00, 0x07), Style.ACCENT, "Fan Controls"));
        return new IrProfile("Generic Oscillating Fan", "Fan", "NEC • 38 kHz • addr 0x00FF", b);
    }
}
