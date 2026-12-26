package com.santos.irremote;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "santos_ir_prefs";
    private static final String KEY_LAST_PROFILE = "last_profile";
    private static final String KEY_LAST_DB_PATH = "last_db_path";
    private static final String KEY_CUSTOM_BUTTONS = "custom_buttons_json";

    private static final int BG_DARK = Color.parseColor("#0B1120");
    private static final int BG_PANEL = Color.parseColor("#111827");
    private static final int BG_BTN = Color.parseColor("#1E293B");
    private static final int BG_ROCKER = Color.parseColor("#172033");
    private static final int TEXT_PRIMARY = Color.parseColor("#F8FAFC");
    private static final int TEXT_MUTED = Color.parseColor("#94A3B8");
    private static final int COLOR_ACCENT = Color.parseColor("#0284C7");
    private static final int COLOR_POWER = Color.parseColor("#DC2626");
    private static final int COLOR_WARN = Color.parseColor("#D97706");
    private static final int COLOR_OK = Color.parseColor("#10B981");
    private static final int COLOR_ERR = Color.parseColor("#EF4444");
    private static final int COLOR_NETFLIX = Color.parseColor("#B91C1C");

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private List<IrDatabase.IrProfile> profiles;
    private List<IrdbParser.DbEntry> dbEntries = new ArrayList<IrdbParser.DbEntry>();
    private LinearLayout contentContainer;
    private TextView statusText;
    private TextView protoText;
    private Spinner headerSpinner;
    private TextView dbTitleView;
    private SharedPreferences prefs;
    private int currentProfileIdx = 0;
    private boolean showingDbProfile = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        profiles = IrDatabase.getProfiles();
        currentProfileIdx = Math.min(prefs.getInt(KEY_LAST_PROFILE, 0), profiles.size());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);

        // Compact top bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.parseColor("#070B14"));
        header.setPadding(dp(16), dp(10), dp(16), dp(10));

        TextView title = new TextView(this);
        title.setText("Santos IR");
        title.setTextColor(TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.rightMargin = dp(14);
        header.addView(title, titleLp);

        List<String> names = new ArrayList<String>();
        for (IrDatabase.IrProfile p : profiles) {
            names.add(p.category + "  •  " + p.name);
        }
        names.add("Custom  •  Raw / Pronto Hex");

        Spinner spinner = new Spinner(this);
        headerSpinner = spinner;
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                tv.setPadding(dp(12), dp(6), dp(12), dp(6));
                return tv;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setBackgroundColor(BG_BTN);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                return tv;
            }
        };
        spinner.setAdapter(adapter);
        spinner.setBackground(roundShape(BG_BTN, dp(10)));
        spinner.setSelection(currentProfileIdx);
        header.addView(spinner, new LinearLayout.LayoutParams(0, dp(42), 1f));

        final Button dbBtn = makePill("IR DB", IrDatabase.Style.ACCENT, 13, 10);
        LinearLayout.LayoutParams dbLp = new LinearLayout.LayoutParams(dp(96), dp(42));
        dbLp.leftMargin = dp(10);
        dbBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDbPickerDialog();
            }
        });
        header.addView(dbBtn, dbLp);

        Button testBtn = makePill("TEST", IrDatabase.Style.WARN, 13, 10);
        LinearLayout.LayoutParams testLp = new LinearLayout.LayoutParams(dp(74), dp(42));
        testLp.leftMargin = dp(8);
        testBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                transmit("TEST", "38000,9000,4500,560,560");
            }
        });
        header.addView(testBtn, testLp);

        // Load 1665-remote Flipper-IRDB index asynchronously
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final List<IrdbParser.DbEntry> loaded = IrdbParser.loadIndex(MainActivity.this);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        dbEntries = loaded;
                        dbBtn.setText("DB (" + loaded.size() + ")");
                        String lastPath = prefs.getString(KEY_LAST_DB_PATH, null);
                        if (lastPath != null && !lastPath.isEmpty()) {
                            for (IrdbParser.DbEntry e : loaded) {
                                if (lastPath.equals(e.path)) {
                                    openDbEntry(e, false);
                                    break;
                                }
                            }
                        }
                    }
                });
            }
        });

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Subtle status strip
        LinearLayout infoBar = new LinearLayout(this);
        infoBar.setOrientation(LinearLayout.HORIZONTAL);
        infoBar.setGravity(Gravity.CENTER_VERTICAL);
        infoBar.setPadding(dp(18), dp(6), dp(18), dp(6));
        infoBar.setBackgroundColor(Color.parseColor("#0D1526"));

        protoText = new TextView(this);
        protoText.setTextColor(TEXT_MUTED);
        protoText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        infoBar.addView(protoText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusText = new TextView(this);
        statusText.setText("● Ready");
        statusText.setTextColor(COLOR_OK);
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        statusText.setTypeface(null, Typeface.BOLD);
        infoBar.addView(statusText);

        root.addView(infoBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Main remote body
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(14), dp(12), dp(14), dp(18));
        scroll.addView(contentContainer);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (showingDbProfile) {
                    showingDbProfile = false;
                    return;
                }
                currentProfileIdx = pos;
                prefs.edit().putInt(KEY_LAST_PROFILE, pos).remove(KEY_LAST_DB_PATH).apply();
                if (pos < profiles.size()) {
                    renderProfile(profiles.get(pos));
                } else {
                    renderCustomTab();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void renderProfile(IrDatabase.IrProfile profile) {
        contentContainer.removeAllViews();
        protoText.setText(profile.protocolInfo);

        // AC / Lighting / Fan use clean grouped cards; TVs / Streaming / Projectors / Audio use real 3-column remote layout
        boolean isRemoteLayout = !profile.category.equals("A/C")
                && !profile.category.equals("Lighting")
                && !profile.category.equals("Fan");

        if (isRemoteLayout) {
            renderTvRemote(profile);
        } else {
            renderGroupedCards(profile);
        }
    }

    private void renderTvRemote(IrDatabase.IrProfile profile) {
        Map<String, IrDatabase.IrButton> byKey = new LinkedHashMap<String, IrDatabase.IrButton>();
        for (IrDatabase.IrButton b : profile.buttons) {
            byKey.put(b.label.toUpperCase(), b);
        }
        Set<IrDatabase.IrButton> used = new HashSet<IrDatabase.IrButton>();

        // 3-column physical remote layout
        LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        columns.setGravity(Gravity.TOP);

        // ─── LEFT PANEL: Power / Source / Mute + VOL/CH Rockers + Media ───
        LinearLayout left = makePanel();
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        leftLp.rightMargin = dp(10);

        // Top row: POWER | SOURCE | MUTE
        IrDatabase.IrButton pwr = take(byKey, used, "POWER", "POWER ON", "ON / OFF");
        IrDatabase.IrButton src = take(byKey, used, "SOURCE", "INPUT");
        IrDatabase.IrButton mute = take(byKey, used, "MUTE", "A/V MUTE");
        if (pwr != null || src != null || mute != null) {
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            if (pwr != null) addWeightedBtn(topRow, "POWER", pwr, IrDatabase.Style.POWER, 62, 1f, 0, dp(6));
            if (src != null) addWeightedBtn(topRow, "INPUT", src, IrDatabase.Style.WARN, 62, 0.8f, 0, mute != null ? dp(6) : 0);
            if (mute != null) addWeightedBtn(topRow, "MUTE", mute, IrDatabase.Style.NORMAL, 62, 0.8f, 0, 0);
            LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            trLp.bottomMargin = dp(14);
            left.addView(topRow, trLp);
        }

        // Real vertical VOL and CH rockers side by side
        IrDatabase.IrButton volUp = take(byKey, used, "VOL +");
        IrDatabase.IrButton volDn = take(byKey, used, "VOL -");
        IrDatabase.IrButton chUp = take(byKey, used, "CH +");
        IrDatabase.IrButton chDn = take(byKey, used, "CH -");
        if (volUp != null || volDn != null || chUp != null || chDn != null) {
            LinearLayout rockers = new LinearLayout(this);
            rockers.setOrientation(LinearLayout.HORIZONTAL);
            rockers.setGravity(Gravity.CENTER);
            if (volUp != null || volDn != null) {
                LinearLayout vRocker = makeRocker("VOL", volUp, volDn);
                LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                vLp.rightMargin = (chUp != null || chDn != null) ? dp(10) : 0;
                rockers.addView(vRocker, vLp);
            }
            if (chUp != null || chDn != null) {
                LinearLayout cRocker = makeRocker("CH", chUp, chDn);
                rockers.addView(cRocker, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(14);
            left.addView(rockers, rLp);
        }

        // Media transport strip
        IrDatabase.IrButton rew = take(byKey, used, "REW", "PREV");
        IrDatabase.IrButton play = take(byKey, used, "PLAY", "PLAY/PAUSE");
        IrDatabase.IrButton pause = take(byKey, used, "PAUSE");
        IrDatabase.IrButton ff = take(byKey, used, "FF", "NEXT");
        IrDatabase.IrButton stop = take(byKey, used, "STOP");
        if (rew != null || play != null || pause != null || ff != null || stop != null) {
            addSectionLabel(left, "MEDIA");
            LinearLayout media = new LinearLayout(this);
            media.setOrientation(LinearLayout.HORIZONTAL);
            if (rew != null) addWeightedBtn(media, "◀◀", rew, IrDatabase.Style.NORMAL, 54, 1f, 0, dp(4));
            if (play != null) addWeightedBtn(media, "▶", play, IrDatabase.Style.ACCENT, 54, 1f, 0, dp(4));
            if (pause != null) addWeightedBtn(media, "❚❚", pause, IrDatabase.Style.ACCENT, 54, 1f, 0, dp(4));
            if (stop != null) addWeightedBtn(media, "■", stop, IrDatabase.Style.WARN, 54, 1f, 0, dp(4));
            if (ff != null) addWeightedBtn(media, "▶▶", ff, IrDatabase.Style.NORMAL, 54, 1f, 0, 0);
            left.addView(media, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        // ─── CENTER PANEL: True 3×3 Cross D-Pad ───
        LinearLayout center = makePanel();
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams centerLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.05f);
        centerLp.rightMargin = dp(10);

        addSectionLabel(center, "NAVIGATION");

        IrDatabase.IrButton menu = take(byKey, used, "MENU", "SETTINGS", "HOME");
        IrDatabase.IrButton up = take(byKey, used, "UP");
        IrDatabase.IrButton exit = take(byKey, used, "EXIT", "HOME", "ESC", "INFO", "INFO *");
        IrDatabase.IrButton dLeft = take(byKey, used, "LEFT");
        IrDatabase.IrButton ok = take(byKey, used, "OK");
        IrDatabase.IrButton dRight = take(byKey, used, "RIGHT");
        IrDatabase.IrButton back = take(byKey, used, "BACK", "REPLAY", "ESC");
        IrDatabase.IrButton down = take(byKey, used, "DOWN");
        IrDatabase.IrButton info = take(byKey, used, "GUIDE", "INFO", "INFO *", "SUBTITLE", "FREEZE", "HOME");

        GridLayout dpad = new GridLayout(this);
        dpad.setColumnCount(3);
        dpad.setRowCount(3);

        addDpadCell(dpad, menu != null ? menu.label : "", menu, IrDatabase.Style.NORMAL, 10);
        addDpadCell(dpad, "▲", up, IrDatabase.Style.NORMAL, 22);
        addDpadCell(dpad, exit != null ? exit.label : "", exit, IrDatabase.Style.NORMAL, 10);

        addDpadCell(dpad, "◀", dLeft, IrDatabase.Style.NORMAL, 22);
        addDpadCell(dpad, "OK", ok, IrDatabase.Style.ACCENT, 40);
        addDpadCell(dpad, "▶", dRight, IrDatabase.Style.NORMAL, 22);

        addDpadCell(dpad, back != null ? "↩ " + back.label : "", back, IrDatabase.Style.NORMAL, 10);
        addDpadCell(dpad, "▼", down, IrDatabase.Style.NORMAL, 22);
        addDpadCell(dpad, info != null ? info.label : "", info, IrDatabase.Style.NORMAL, 10);

        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.bottomMargin = dp(12);
        center.addView(dpad, dLp);

        // Quick App buttons row (Netflix / YouTube)
        IrDatabase.IrButton netflix = take(byKey, used, "NETFLIX");
        IrDatabase.IrButton youtube = take(byKey, used, "YOUTUBE");
        if (netflix != null || youtube != null) {
            LinearLayout apps = new LinearLayout(this);
            apps.setOrientation(LinearLayout.HORIZONTAL);
            if (netflix != null) {
                Button nb = makeColoredPill("NETFLIX", COLOR_NETFLIX, 13, 10);
                nb.setOnClickListener(clickFor(netflix));
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, dp(48), 1f);
                nlp.rightMargin = youtube != null ? dp(8) : 0;
                apps.addView(nb, nlp);
            }
            if (youtube != null) {
                Button yb = makeColoredPill("YOUTUBE", COLOR_POWER, 13, 10);
                yb.setOnClickListener(clickFor(youtube));
                apps.addView(yb, new LinearLayout.LayoutParams(0, dp(48), 1f));
            }
            center.addView(apps, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        // ─── RIGHT PANEL: Numpad + Extras / Alt Codes ───
        LinearLayout right = makePanel();
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f);

        boolean hasNumbers = byKey.containsKey("1") && byKey.containsKey("0");
        if (hasNumbers) {
            addSectionLabel(right, "CHANNELS");
            GridLayout numpad = new GridLayout(this);
            numpad.setColumnCount(3);
            String[] keys = { "1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "" };
            for (String k : keys) {
                if (k.isEmpty()) {
                    View spacer = new View(this);
                    GridLayout.LayoutParams slp = new GridLayout.LayoutParams();
                    slp.width = 0;
                    slp.height = dp(52);
                    slp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                    slp.setMargins(dp(4), dp(4), dp(4), dp(4));
                    numpad.addView(spacer, slp);
                } else {
                    IrDatabase.IrButton nb = take(byKey, used, k);
                    Button btn = makePill(k, IrDatabase.Style.NORMAL, 18, 10);
                    if (nb != null) btn.setOnClickListener(clickFor(nb));
                    GridLayout.LayoutParams nlp = new GridLayout.LayoutParams();
                    nlp.width = 0;
                    nlp.height = dp(52);
                    nlp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                    nlp.setMargins(dp(4), dp(4), dp(4), dp(4));
                    numpad.addView(btn, nlp);
                }
            }
            LinearLayout.LayoutParams npLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            npLp.bottomMargin = dp(10);
            right.addView(numpad, npLp);
        }

        // Remaining buttons (Alt Power, HDMI inputs, Subtitle, etc.)
        List<IrDatabase.IrButton> extras = new ArrayList<IrDatabase.IrButton>();
        for (IrDatabase.IrButton b : profile.buttons) {
            if (!used.contains(b)) extras.add(b);
        }
        if (!extras.isEmpty()) {
            addSectionLabel(right, "MORE / ALT CODES");
            GridLayout exGrid = new GridLayout(this);
            exGrid.setColumnCount(2);
            for (IrDatabase.IrButton ex : extras) {
                Button eb = makePill(ex.label, ex.style, 12, 10);
                eb.setOnClickListener(clickFor(ex));
                GridLayout.LayoutParams elp = new GridLayout.LayoutParams();
                elp.width = 0;
                elp.height = dp(48);
                elp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                elp.setMargins(dp(4), dp(4), dp(4), dp(4));
                exGrid.addView(eb, elp);
            }
            right.addView(exGrid, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        columns.addView(left, leftLp);
        columns.addView(center, centerLp);
        if (hasNumbers || !extras.isEmpty()) {
            columns.addView(right, rightLp);
        }

        contentContainer.addView(columns, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void renderGroupedCards(IrDatabase.IrProfile profile) {
        Map<String, List<IrDatabase.IrButton>> groups = IrDatabase.groupBySection(profile.buttons);
        for (Map.Entry<String, List<IrDatabase.IrButton>> entry : groups.entrySet()) {
            LinearLayout card = makePanel();
            addSectionLabel(card, entry.getKey().toUpperCase());
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(4);
            for (IrDatabase.IrButton btnData : entry.getValue()) {
                Button btn = makePill(btnData.label, btnData.style, 14, 12);
                btn.setOnClickListener(clickFor(btnData));
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = dp(60);
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                grid.addView(btn, lp);
            }
            card.addView(grid, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = dp(12);
            contentContainer.addView(card, clp);
        }
    }

    private LinearLayout makeRocker(String title, IrDatabase.IrButton upBtn, IrDatabase.IrButton dnBtn) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackground(roundShape(BG_ROCKER, dp(28)));
        box.setPadding(dp(8), dp(10), dp(8), dp(10));

        Button plus = makePill("+", IrDatabase.Style.ACCENT, 26, 22);
        if (upBtn != null) plus.setOnClickListener(clickFor(upBtn));
        box.addView(plus, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));

        TextView lbl = new TextView(this);
        lbl.setText(title);
        lbl.setTextColor(TEXT_MUTED);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        lbl.setTypeface(null, Typeface.BOLD);
        lbl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
        box.addView(lbl, lblLp);

        Button minus = makePill("−", IrDatabase.Style.ACCENT, 26, 22);
        if (dnBtn != null) minus.setOnClickListener(clickFor(dnBtn));
        box.addView(minus, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));
        return box;
    }

    private void addDpadCell(GridLayout grid, String label, IrDatabase.IrButton data,
                             IrDatabase.Style style, int radiusDp) {
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = dp(82);
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));

        if (data == null) {
            grid.addView(new View(this), lp);
            return;
        }
        int sp = label.length() <= 2 ? 20 : 12;
        Button b = makePill(label, style, sp, radiusDp);
        b.setOnClickListener(clickFor(data));
        grid.addView(b, lp);
    }

    private IrDatabase.IrButton take(Map<String, IrDatabase.IrButton> map, Set<IrDatabase.IrButton> used, String... keys) {
        for (String k : keys) {
            IrDatabase.IrButton b = map.get(k);
            if (b != null && !used.contains(b)) {
                used.add(b);
                return b;
            }
        }
        return null;
    }

    private void addWeightedBtn(LinearLayout row, String label, IrDatabase.IrButton data,
                                IrDatabase.Style style, int heightDp, float weight, int leftMarginPx, int rightMarginPx) {
        Button b = makePill(label, style, 13, 12);
        b.setOnClickListener(clickFor(data));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(heightDp), weight);
        lp.leftMargin = leftMarginPx;
        lp.rightMargin = rightMarginPx;
        row.addView(b, lp);
    }

    private View.OnClickListener clickFor(final IrDatabase.IrButton b) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                transmit(b.label, b.code);
            }
        };
    }

    private void renderCustomTab() {
        contentContainer.removeAllViews();
        protoText.setText("Send raw sec_ir (<freq>,<p0>,<p1>,...) or Pronto Hex (0000 ...)");

        LinearLayout card = makePanel();
        final EditText nameInput = new EditText(this);
        nameInput.setHint("Button label (e.g. AC On)");
        nameInput.setTextColor(TEXT_PRIMARY);
        nameInput.setHintTextColor(TEXT_MUTED);
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        card.addView(nameInput);

        final EditText codeInput = new EditText(this);
        codeInput.setHint("Raw: 38000,9000,4500,560,560  OR  Pronto: 0000 006D ...");
        codeInput.setTextColor(TEXT_PRIMARY);
        codeInput.setHintTextColor(TEXT_MUTED);
        codeInput.setMinLines(2);
        card.addView(codeInput);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(10);

        Button sendBtn = makePill("SEND NOW", IrDatabase.Style.ACCENT, 14, 10);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        bLp.rightMargin = dp(8);
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String raw = parseCustomCode(codeInput.getText().toString());
                if (raw != null) transmit("Custom", raw);
            }
        });
        row.addView(sendBtn, bLp);

        Button saveBtn = makePill("SAVE BUTTON", IrDatabase.Style.NORMAL, 14, 10);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String label = nameInput.getText().toString().trim();
                String raw = parseCustomCode(codeInput.getText().toString());
                if (raw == null) return;
                if (label.isEmpty()) label = "Custom IR";
                saveCustomButton(label, raw);
                nameInput.setText("");
                codeInput.setText("");
                renderCustomTab();
            }
        });
        row.addView(saveBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));
        card.addView(row, rowLp);
        contentContainer.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final List<IrDatabase.IrButton> saved = loadCustomButtons();
        if (!saved.isEmpty()) {
            LinearLayout sc = makePanel();
            addSectionLabel(sc, "SAVED BUTTONS (LONG-PRESS TO DELETE)");
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(4);
            for (int i = 0; i < saved.size(); i++) {
                final int idx = i;
                final IrDatabase.IrButton sb = saved.get(i);
                Button b = makePill(sb.label, IrDatabase.Style.ACCENT, 14, 10);
                b.setOnClickListener(clickFor(sb));
                b.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        saved.remove(idx);
                        persistCustomButtons(saved);
                        renderCustomTab();
                        Toast.makeText(MainActivity.this, "Deleted " + sb.label, Toast.LENGTH_SHORT).show();
                        return true;
                    }
                });
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = dp(56);
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                grid.addView(b, lp);
            }
            sc.addView(grid, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sclp.topMargin = dp(12);
            contentContainer.addView(sc, sclp);
        }
    }

    private LinearLayout makePanel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setBackground(roundShape(BG_PANEL, dp(16)));
        p.setPadding(dp(12), dp(12), dp(12), dp(12));
        return p;
    }

    private void addSectionLabel(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(TEXT_MUTED);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        lp.leftMargin = dp(4);
        parent.addView(tv, lp);
    }

    private String parseCustomCode(String input) {
        String s = input.trim();
        if (s.isEmpty()) {
            setStatus(false, "Enter a raw or Pronto Hex code");
            return null;
        }
        try {
            if (s.startsWith("0000") || s.contains(" ")) {
                return IrEncoders.fromProntoHex(s);
            }
            return s;
        } catch (Exception e) {
            setStatus(false, "Bad code: " + e.getMessage());
            return null;
        }
    }

    private void saveCustomButton(String label, String code) {
        List<IrDatabase.IrButton> list = loadCustomButtons();
        list.add(new IrDatabase.IrButton(label, code, IrDatabase.Style.ACCENT, "Custom"));
        persistCustomButtons(list);
        setStatus(true, "Saved \"" + label + "\"");
    }

    private List<IrDatabase.IrButton> loadCustomButtons() {
        List<IrDatabase.IrButton> list = new ArrayList<IrDatabase.IrButton>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_CUSTOM_BUTTONS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new IrDatabase.IrButton(
                        o.getString("label"), o.getString("code"), IrDatabase.Style.ACCENT, "Custom"));
            }
        } catch (Exception ignored) {}
        return list;
    }

    private void persistCustomButtons(List<IrDatabase.IrButton> list) {
        try {
            JSONArray arr = new JSONArray();
            for (IrDatabase.IrButton b : list) {
                JSONObject o = new JSONObject();
                o.put("label", b.label);
                o.put("code", b.code);
                arr.put(o);
            }
            prefs.edit().putString(KEY_CUSTOM_BUTTONS, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void showDbPickerDialog() {
        if (dbEntries.isEmpty()) {
            Toast.makeText(this, "Loading IR database...", Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(BG_DARK);
        box.setPadding(dp(16), dp(14), dp(16), dp(10));

        final List<String> cats = IrdbParser.getCategories(dbEntries);
        List<String> catLabels = new ArrayList<String>();
        for (String c : cats) catLabels.add(c.replace('_', ' '));

        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setGravity(Gravity.CENTER_VERTICAL);

        final Spinner catSpinner = new Spinner(this);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, catLabels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                tv.setPadding(dp(10), dp(6), dp(10), dp(6));
                return tv;
            }
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setBackgroundColor(BG_BTN);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setPadding(dp(12), dp(10), dp(12), dp(10));
                return tv;
            }
        };
        catSpinner.setAdapter(catAdapter);
        catSpinner.setBackground(roundShape(BG_BTN, dp(8)));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(220), dp(42));
        cLp.rightMargin = dp(10);
        filterRow.addView(catSpinner, cLp);

        final EditText search = new EditText(this);
        search.setHint("Search brand or model (e.g. Hisense, Samsung, LG, Midea)...");
        search.setTextColor(TEXT_PRIMARY);
        search.setHintTextColor(TEXT_MUTED);
        search.setSingleLine(true);
        search.setBackground(roundShape(BG_BTN, dp(8)));
        search.setPadding(dp(12), dp(8), dp(12), dp(8));
        filterRow.addView(search, new LinearLayout.LayoutParams(0, dp(42), 1f));

        box.addView(filterRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView countText = new TextView(this);
        countText.setTextColor(TEXT_MUTED);
        countText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams cntLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cntLp.topMargin = dp(8);
        cntLp.bottomMargin = dp(6);
        box.addView(countText, cntLp);

        final List<IrdbParser.DbEntry> filtered = new ArrayList<IrdbParser.DbEntry>();
        final ArrayAdapter<IrdbParser.DbEntry> listAdapter = new ArrayAdapter<IrdbParser.DbEntry>(
                this, android.R.layout.simple_list_item_1, filtered) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                tv.setPadding(dp(10), dp(10), dp(10), dp(10));
                return tv;
            }
        };

        ListView lv = new ListView(this);
        lv.setAdapter(listAdapter);
        box.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));

        final Runnable refilter = new Runnable() {
            @Override
            public void run() {
                String cat = cats.get(catSpinner.getSelectedItemPosition());
                String q = search.getText().toString().trim().toLowerCase();
                filtered.clear();
                for (IrdbParser.DbEntry e : dbEntries) {
                    if (!"All".equals(cat) && !cat.equals(e.category)) continue;
                    if (!q.isEmpty()) {
                        String hay = (e.brand + " " + e.model + " " + e.category).toLowerCase();
                        if (!hay.contains(q)) continue;
                    }
                    filtered.add(e);
                }
                countText.setText(filtered.size() + " remote" + (filtered.size() == 1 ? "" : "s") + " found — tap to load");
                listAdapter.notifyDataSetChanged();
            }
        };

        catSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                refilter.run();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refilter.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        refilter.run();

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("Flipper-IRDB  •  " + dbEntries.size() + " Remotes")
                .setView(box)
                .setNegativeButton("Close", null)
                .create();

        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                IrdbParser.DbEntry chosen = filtered.get(position);
                dlg.dismiss();
                openDbEntry(chosen, true);
            }
        });

        dlg.show();
    }

    private void openDbEntry(final IrdbParser.DbEntry entry, final boolean savePref) {
        statusText.setTextColor(TEXT_MUTED);
        statusText.setText("● Loading " + entry.brand + "...");
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final IrDatabase.IrProfile profile = IrdbParser.loadProfile(MainActivity.this, entry);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (profile == null || profile.buttons.isEmpty()) {
                            setStatus(false, "● No supported signals in " + entry.model);
                            return;
                        }
                        if (savePref) {
                            prefs.edit().putString(KEY_LAST_DB_PATH, entry.path).apply();
                        }
                        showingDbProfile = true;
                        renderProfile(profile);
                        protoText.setText(profile.name + "  •  " + profile.protocolInfo);
                        setStatus(true, "● Loaded " + profile.buttons.size() + " buttons");
                    }
                });
            }
        });
    }

    private void transmit(final String label, final String code) {
        statusText.setTextColor(TEXT_MUTED);
        statusText.setText("● Sending " + label + "...");
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final IrTransmitter.SendResult res = IrTransmitter.send(code);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        setStatus(res.ok, "● " + label + " " + (res.ok ? "sent ✓" : res.message));
                    }
                });
            }
        });
    }

    private void setStatus(boolean ok, String msg) {
        statusText.setTextColor(ok ? COLOR_OK : COLOR_ERR);
        statusText.setText(msg);
    }

    private Button makePill(String label, IrDatabase.Style style, int textSp, int radiusDp) {
        int bg = BG_BTN;
        if (style == IrDatabase.Style.POWER) bg = COLOR_POWER;
        else if (style == IrDatabase.Style.ACCENT) bg = COLOR_ACCENT;
        else if (style == IrDatabase.Style.WARN) bg = COLOR_WARN;
        return makeColoredPill(label, bg, textSp, radiusDp);
    }

    private Button makeColoredPill(String label, int color, int textSp, int radiusDp) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TEXT_PRIMARY);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false);
        b.setPadding(dp(6), dp(4), dp(6), dp(4));
        GradientDrawable content = roundShape(color, dp(radiusDp));
        RippleDrawable ripple = new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#55FFFFFF")), content, null);
        b.setBackground(ripple);
        return b;
    }

    private GradientDrawable roundShape(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
