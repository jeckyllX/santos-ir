package com.santos.irremote;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Loads and parses the bundled Flipper-IRDB archive (assets/irdb.zip + assets/irdb_index.tsv).
 */
public final class IrdbParser {

    public static final class DbEntry {
        public final String category;
        public final String brand;
        public final String model;
        public final String path;

        public DbEntry(String category, String brand, String model, String path) {
            this.category = category;
            this.brand = brand;
            this.model = model;
            this.path = path;
        }

        public String displayCategory() {
            return category.replace('_', ' ');
        }

        @Override
        public String toString() {
            return brand + " — " + model + "  [" + displayCategory() + "]";
        }
    }

    private IrdbParser() {}

    public static List<DbEntry> loadIndex(Context ctx) {
        List<DbEntry> out = new ArrayList<DbEntry>(1800);
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(ctx.getAssets().open("irdb_index.tsv"), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\t");
                if (parts.length == 4) {
                    out.add(new DbEntry(parts[0], parts[1], parts[2], parts[3]));
                }
            }
        } catch (Exception ignored) {
        } finally {
            try { if (br != null) br.close(); } catch (Exception ignored) {}
        }
        return out;
    }

    public static List<String> getCategories(List<DbEntry> entries) {
        Set<String> cats = new LinkedHashSet<String>();
        cats.add("All");
        for (DbEntry e : entries) {
            cats.add(e.category);
        }
        List<String> list = new ArrayList<String>(cats);
        if (list.size() > 2) {
            Collections.sort(list.subList(1, list.size()));
        }
        return list;
    }

    public static IrDatabase.IrProfile loadProfile(Context ctx, DbEntry entry) {
        String content = readZipEntry(ctx, entry.path);
        if (content == null || content.isEmpty()) return null;

        List<IrDatabase.IrButton> buttons = new ArrayList<IrDatabase.IrButton>();
        String curName = null;
        String curType = null;
        String curProto = null;
        String curAddr = null;
        String curCmd = null;
        int curFreq = 38000;
        String curData = null;
        int parsedCount = 0;
        int rawCount = 0;

        String[] lines = content.split("\r?\n");
        for (int i = 0; i <= lines.length; i++) {
            String line = (i < lines.length) ? lines[i].trim() : "#";
            if (line.startsWith("#") || line.isEmpty()) {
                if (curName != null && curType != null) {
                    String encoded = encodeSignal(curType, curProto, curAddr, curCmd, curFreq, curData);
                    if (encoded != null) {
                        if ("raw".equalsIgnoreCase(curType)) rawCount++;
                        else parsedCount++;
                        String label = normalizeLabel(curName);
                        IrDatabase.Style style = classifyStyle(label);
                        String group = classifyGroup(label);
                        buttons.add(new IrDatabase.IrButton(label, encoded, style, group));
                    }
                    curName = curType = curProto = curAddr = curCmd = curData = null;
                    curFreq = 38000;
                }
                continue;
            }
            int colon = line.indexOf(':');
            if (colon < 0) continue;
            String k = line.substring(0, colon).trim().toLowerCase();
            String v = line.substring(colon + 1).trim();
            if ("name".equals(k)) curName = v;
            else if ("type".equals(k)) curType = v;
            else if ("protocol".equals(k)) curProto = v;
            else if ("address".equals(k)) curAddr = v;
            else if ("command".equals(k)) curCmd = v;
            else if ("frequency".equals(k)) {
                try { curFreq = Integer.parseInt(v); } catch (Exception ignored) {}
            } else if ("data".equals(k)) curData = v;
        }

        String cat = mapCategory(entry.category);
        String info = "IRDB • " + entry.displayCategory() + " • " + buttons.size()
                + " cmds (" + parsedCount + " parsed, " + rawCount + " raw)";
        return new IrDatabase.IrProfile(entry.brand + " " + entry.model, cat, info, buttons);
    }

    private static String mapCategory(String c) {
        if ("ACs".equals(c)) return "A/C";
        if ("LED_Lighting".equals(c)) return "Lighting";
        if ("Fans".equals(c)) return "Fan";
        if ("TVs".equals(c) || "Universal_TV_Remotes".equals(c) || "Monitors".equals(c)) return "TV";
        return c.replace('_', ' ');
    }

    private static String readZipEntry(Context ctx, String targetPath) {
        InputStream raw = null;
        ZipInputStream zis = null;
        try {
            raw = ctx.getAssets().open("irdb.zip");
            zis = new ZipInputStream(raw);
            ZipEntry ze;
            while ((ze = zis.getNextEntry()) != null) {
                if (targetPath.equals(ze.getName())) {
                    StringBuilder sb = new StringBuilder();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = zis.read(buf)) > 0) {
                        sb.append(new String(buf, 0, n, "UTF-8"));
                    }
                    return sb.toString();
                }
            }
        } catch (Exception ignored) {
        } finally {
            try { if (zis != null) zis.close(); } catch (Exception ignored) {}
            try { if (raw != null) raw.close(); } catch (Exception ignored) {}
        }
        return null;
    }

    private static String encodeSignal(String type, String proto, String addrStr, String cmdStr,
                                       int freq, String rawData) {
        try {
            if ("raw".equalsIgnoreCase(type)) {
                if (rawData == null || rawData.isEmpty()) return null;
                String[] parts = rawData.trim().split("\\s+");
                if (parts.length < 4) return null;
                StringBuilder sb = new StringBuilder();
                sb.append(freq > 0 ? freq : 38000);
                // Cap huge multi-repeat raw dumps to keep sec_ir buffer happy
                int limit = Math.min(parts.length, 260);
                for (int i = 0; i < limit; i++) {
                    int val = Integer.parseInt(parts[i]);
                    if (val < 1) val = 10;
                    sb.append(',').append(val);
                }
                return sb.toString();
            }
            if (!"parsed".equalsIgnoreCase(type) || proto == null || addrStr == null || cmdStr == null) {
                return null;
            }
            int[] a = parseHexBytes(addrStr);
            int[] c = parseHexBytes(cmdStr);
            if (a.length == 0 || c.length == 0) return null;

            String p = proto.trim();
            if ("NEC".equalsIgnoreCase(p)) {
                return IrEncoders.nec(a[0], c[0]);
            } else if ("NECext".equalsIgnoreCase(p)) {
                int a1 = (a.length > 1) ? a[1] : ((~a[0]) & 0xFF);
                return IrEncoders.necExt(a[0], a1, c[0]);
            } else if ("Samsung32".equalsIgnoreCase(p)) {
                return IrEncoders.samsung32(a[0], a[0], c[0]);
            } else if ("SIRC".equalsIgnoreCase(p)) {
                return IrEncoders.sonySirc(a[0], c[0], 12);
            } else if ("SIRC15".equalsIgnoreCase(p)) {
                return IrEncoders.sonySirc(a[0], c[0], 15);
            } else if ("SIRC20".equalsIgnoreCase(p)) {
                int addr20 = a[0] | ((a.length > 1 ? a[1] : 0) << 8);
                return IrEncoders.sonySirc(addr20, c[0], 20);
            } else if ("RC5".equalsIgnoreCase(p) || "RC5X".equalsIgnoreCase(p)) {
                return IrEncoders.rc5(a[0], c[0]);
            } else if ("Kaseikyo".equalsIgnoreCase(p)) {
                int sub = (a.length > 1) ? a[1] : 0;
                return IrEncoders.panasonic(a[0], sub, c[0]);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static int[] parseHexBytes(String s) {
        String[] parts = s.trim().split("\\s+");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = Integer.parseInt(parts[i], 16) & 0xFF;
        }
        return out;
    }

    private static String normalizeLabel(String raw) {
        String s = raw.trim().replace('_', ' ');
        String u = s.toUpperCase();
        if (u.equals("VOL UP") || u.equals("VOLUME UP") || u.equals("VOL+")) return "VOL +";
        if (u.equals("VOL DN") || u.equals("VOL DOWN") || u.equals("VOLUME DOWN") || u.equals("VOL-")) return "VOL -";
        if (u.equals("CH NEXT") || u.equals("CH UP") || u.equals("CHANNEL UP") || u.equals("CH+")) return "CH +";
        if (u.equals("CH PREV") || u.equals("CH DN") || u.equals("CH DOWN") || u.equals("CHANNEL DOWN") || u.equals("CH-")) return "CH -";
        if (u.equals("FAST FO") || u.equals("FAST FORWARD") || u.equals("FFWD")) return "FF";
        if (u.equals("FAST BA") || u.equals("REWIND")) return "REW";
        if (u.equals("PWR") || u.equals("POWER")) return "POWER";
        if (u.equals("ENTER") || u.equals("SELECT") || u.equals("OK")) return "OK";
        if (u.equals("RETURN") || u.equals("BACK")) return "BACK";
        if (u.equals("SRC") || u.equals("SOURCE")) return "SOURCE";
        if (u.equals("INPUT")) return "INPUT";
        if (u.equals("MUTE")) return "MUTE";
        if (u.equals("UP")) return "UP";
        if (u.equals("DOWN")) return "DOWN";
        if (u.equals("LEFT")) return "LEFT";
        if (u.equals("RIGHT")) return "RIGHT";
        if (u.equals("MENU")) return "MENU";
        if (u.equals("HOME")) return "HOME";
        if (u.equals("EXIT")) return "EXIT";
        if (u.equals("INFO")) return "INFO";
        if (u.equals("GUIDE")) return "GUIDE";
        if (u.equals("PLAY")) return "PLAY";
        if (u.equals("PAUSE")) return "PAUSE";
        if (u.equals("STOP")) return "STOP";
        if (u.equals("NETFLIX")) return "NETFLIX";
        if (u.equals("YOUTUBE")) return "YOUTUBE";
        return s.toUpperCase();
    }

    private static IrDatabase.Style classifyStyle(String label) {
        if (label.contains("POWER") || label.equals("OFF") || label.equals("STANDBY")) return IrDatabase.Style.POWER;
        if (label.equals("MUTE") || label.equals("SOURCE") || label.equals("INPUT") || label.equals("STOP")) return IrDatabase.Style.WARN;
        if (label.startsWith("VOL") || label.startsWith("CH") || label.equals("OK")
                || label.equals("PLAY") || label.equals("PAUSE") || label.equals("ON")) return IrDatabase.Style.ACCENT;
        return IrDatabase.Style.NORMAL;
    }

    private static String classifyGroup(String label) {
        if (label.equals("POWER") || label.equals("ON") || label.equals("OFF") || label.equals("MUTE")
                || label.equals("SOURCE") || label.equals("INPUT")) return "Main";
        if (label.startsWith("VOL") || label.startsWith("CH")) return "Volume & Channel";
        if (label.equals("UP") || label.equals("DOWN") || label.equals("LEFT") || label.equals("RIGHT")
                || label.equals("OK") || label.equals("MENU") || label.equals("HOME") || label.equals("BACK")
                || label.equals("EXIT")) return "Navigation";
        if (label.length() == 1 && Character.isDigit(label.charAt(0))) return "Numbers";
        return "Controls";
    }
}
