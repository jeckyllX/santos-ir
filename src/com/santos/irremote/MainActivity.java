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
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "santos_ir_prefs";
    private static final String KEY_FAVORITES = "favorites_json";
    private static final String KEY_LAST_ID = "last_remote_id";
    private static final String KEY_CUSTOM_BUTTONS = "custom_buttons_json";

    private static final String ID_CUSTOM = "custom:raw";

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

    /** Unified entry for Favorites, Built-in profiles, Flipper-IRDB remotes, and Custom tab. */
    private static final class RemoteRef {
        final String id;       // "builtin:0", "db:<path>", or "custom:raw"
        final String label;
        final String category;
        final IrdbParser.DbEntry dbEntry;
        final int builtinIdx;

        RemoteRef(String id, String label, String category, int builtinIdx, IrdbParser.DbEntry dbEntry) {
            this.id = id;
            this.label = label;
            this.category = category;
            this.builtinIdx = builtinIdx;
            this.dbEntry = dbEntry;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private List<IrDatabase.IrProfile> builtinProfiles;
    private List<IrdbParser.DbEntry> dbEntries = new ArrayList<IrdbParser.DbEntry>();
    private List<RemoteRef> favorites = new ArrayList<RemoteRef>();

    private LinearLayout contentContainer;
    private TextView statusText;
    private TextView protoText;
    private Spinner favSpinner;
    private ArrayAdapter<RemoteRef> favAdapter;
    private Button starBtn;
    private Button browseBtn;
    private SharedPreferences prefs;

    private String currentId = "builtin:5"; // Hisense TV (EU 0x00BF)
    private boolean suppressSpinnerCallback = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        builtinProfiles = IrDatabase.getProfiles();
        favorites = loadFavorites();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);

        // Single clean top bar: Title | Favorites dropdown | ★ | Browse ALL | SCAN
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.parseColor("#070B14"));
        header.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView title = new TextView(this);
        title.setText("Santos IR");
        title.setTextColor(TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.rightMargin = dp(12);
        header.addView(title, titleLp);

        favSpinner = new Spinner(this);
        favAdapter = new ArrayAdapter<RemoteRef>(this, android.R.layout.simple_spinner_item, favorites) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                tv.setSingleLine(true);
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
        favSpinner.setAdapter(favAdapter);
        favSpinner.setBackground(roundShape(BG_BTN, dp(10)));
        header.addView(favSpinner, new LinearLayout.LayoutParams(0, dp(42), 1f));

        starBtn = makePill("★", IrDatabase.Style.WARN, 18, 10);
        LinearLayout.LayoutParams starLp = new LinearLayout.LayoutParams(dp(46), dp(42));
        starLp.leftMargin = dp(8);
        starBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleFavoriteCurrent();
            }
        });
        header.addView(starBtn, starLp);

        browseBtn = makePill("ALL", IrDatabase.Style.ACCENT, 13, 10);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(dp(106), dp(42));
        brLp.leftMargin = dp(8);
        browseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showUnifiedBrowser();
            }
        });
        header.addView(browseBtn, brLp);

        Button scanBtn = makePill("SCAN", IrDatabase.Style.NORMAL, 13, 10);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(dp(74), dp(42));
        scLp.leftMargin = dp(8);
        scanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAutoScanDialog();
            }
        });
        header.addView(scanBtn, scLp);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Status strip
        LinearLayout infoBar = new LinearLayout(this);
        infoBar.setOrientation(LinearLayout.HORIZONTAL);
        infoBar.setGravity(Gravity.CENTER_VERTICAL);
        infoBar.setPadding(dp(16), dp(6), dp(16), dp(6));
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

        // Body
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(14), dp(12), dp(14), dp(18));
        scroll.addView(contentContainer);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        favSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (suppressSpinnerCallback || pos < 0 || pos >= favorites.size()) return;
                openRemote(favorites.get(pos), false);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Open last used remote right away
        currentId = prefs.getString(KEY_LAST_ID, findDefaultHisenseId());
        RemoteRef initial = findInFavorites(currentId);
        if (initial != null) {
            selectSpinnerById(initial.id);
            openRemote(initial, false);
        } else if (!favorites.isEmpty()) {
            openRemote(favorites.get(0), false);
        }

        // Load 1,665 Flipper-IRDB index in background
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final List<IrdbParser.DbEntry> loaded = IrdbParser.loadIndex(MainActivity.this);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        dbEntries = loaded;
                        int total = builtinProfiles.size() + loaded.size();
                        browseBtn.setText("ALL (" + total + ")");
                        if (currentId.startsWith("db:")) {
                            String path = currentId.substring(3);
                            for (IrdbParser.DbEntry e : loaded) {
                                if (path.equals(e.path)) {
                                    RemoteRef ref = new RemoteRef(currentId, e.brand + " " + e.model, e.displayCategory(), -1, e);
                                    openRemote(ref, false);
                                    break;
                                }
                            }
                        }
                    }
                });
            }
        });
    }

    private String findDefaultHisenseId() {
        for (int i = 0; i < builtinProfiles.size(); i++) {
            if (builtinProfiles.get(i).name.toLowerCase().contains("hisense")) {
                return "builtin:" + i;
            }
        }
        return "builtin:0";
    }

    private List<RemoteRef> loadFavorites() {
        List<RemoteRef> list = new ArrayList<RemoteRef>();
        String raw = prefs.getString(KEY_FAVORITES, null);
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    String id = o.getString("id");
                    String label = o.getString("label");
                    String cat = o.optString("cat", "Remote");
                    if (id.startsWith("builtin:")) {
                        int idx = Integer.parseInt(id.substring(8));
                        if (idx >= 0 && idx < builtinProfiles.size()) {
                            list.add(new RemoteRef(id, label, cat, idx, null));
                        }
                    } else if (id.startsWith("db:")) {
                        String path = id.substring(3);
                        String brand = o.optString("brand", label);
                        String model = o.optString("model", "");
                        IrdbParser.DbEntry de = new IrdbParser.DbEntry(cat, brand, model, path);
                        list.add(new RemoteRef(id, label, cat, -1, de));
                    } else if (ID_CUSTOM.equals(id)) {
                        list.add(new RemoteRef(id, label, "Custom", -1, null));
                    }
                }
            } catch (Exception ignored) {}
        }
        if (list.isEmpty()) {
            // Sensible default favorites: Hisense TV, Samsung TV, Samsung AC, Unical/Midea AC, TCL TV, Custom
            for (int i = 0; i < builtinProfiles.size(); i++) {
                IrDatabase.IrProfile p = builtinProfiles.get(i);
                String n = p.name.toLowerCase();
                if (n.contains("hisense") || n.equals("samsung tv") || n.equals("samsung ac")
                        || n.contains("unical") || n.equals("tcl tv")) {
                    list.add(new RemoteRef("builtin:" + i, p.name, p.category, i, null));
                }
            }
            list.add(new RemoteRef(ID_CUSTOM, "Custom / Raw / Pronto", "Custom", -1, null));
            saveFavorites(list);
        }
        return list;
    }

    private void saveFavorites(List<RemoteRef> list) {
        try {
            JSONArray arr = new JSONArray();
            for (RemoteRef r : list) {
                JSONObject o = new JSONObject();
                o.put("id", r.id);
                o.put("label", r.label);
                o.put("cat", r.category);
                if (r.dbEntry != null) {
                    o.put("brand", r.dbEntry.brand);
                    o.put("model", r.dbEntry.model);
                }
                arr.put(o);
            }
            prefs.edit().putString(KEY_FAVORITES, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    private RemoteRef findInFavorites(String id) {
        for (RemoteRef r : favorites) {
            if (r.id.equals(id)) return r;
        }
        return null;
    }

    private void selectSpinnerById(String id) {
        for (int i = 0; i < favorites.size(); i++) {
            if (favorites.get(i).id.equals(id)) {
                suppressSpinnerCallback = true;
                favSpinner.setSelection(i);
                suppressSpinnerCallback = false;
                return;
            }
        }
    }

    private void updateStarButton() {
        boolean isFav = findInFavorites(currentId) != null;
        starBtn.setText(isFav ? "★" : "☆");
        GradientDrawable content = roundShape(isFav ? COLOR_WARN : BG_BTN, dp(10));
        starBtn.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#55FFFFFF")), content, null));
    }

    private RemoteRef lastOpenedRef = null;

    private void toggleFavoriteCurrent() {
        if (lastOpenedRef == null) return;
        RemoteRef existing = findInFavorites(currentId);
        if (existing != null) {
            if (favorites.size() <= 1) {
                Toast.makeText(this, "Keep at least 1 favorite", Toast.LENGTH_SHORT).show();
                return;
            }
            favorites.remove(existing);
            saveFavorites(favorites);
            favAdapter.notifyDataSetChanged();
            setStatus(true, "● Removed from ★ Favorites");
        } else {
            favorites.add(0, lastOpenedRef);
            saveFavorites(favorites);
            favAdapter.notifyDataSetChanged();
            selectSpinnerById(lastOpenedRef.id);
            setStatus(true, "● Added to ★ Favorites");
        }
        updateStarButton();
    }

    private void addAndSelectFavorite(RemoteRef ref) {
        if (findInFavorites(ref.id) == null) {
            favorites.add(0, ref);
            saveFavorites(favorites);
            favAdapter.notifyDataSetChanged();
        }
        selectSpinnerById(ref.id);
        openRemote(ref, true);
    }

    private void openRemote(final RemoteRef ref, boolean saveLast) {
        lastOpenedRef = ref;
        currentId = ref.id;
        if (saveLast) {
            prefs.edit().putString(KEY_LAST_ID, ref.id).apply();
        }
        updateStarButton();

        if (ID_CUSTOM.equals(ref.id)) {
            renderCustomTab();
            return;
        }
        if (ref.builtinIdx >= 0 && ref.builtinIdx < builtinProfiles.size()) {
            renderProfile(builtinProfiles.get(ref.builtinIdx));
            return;
        }
        if (ref.dbEntry != null) {
            statusText.setTextColor(TEXT_MUTED);
            statusText.setText("● Loading " + ref.label + "...");
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    final IrDatabase.IrProfile profile = IrdbParser.loadProfile(MainActivity.this, ref.dbEntry);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (profile == null || profile.buttons.isEmpty()) {
                                setStatus(false, "● No supported signals in " + ref.label);
                                return;
                            }
                            renderProfile(profile);
                            protoText.setText(ref.label + "  •  " + profile.protocolInfo);
                            setStatus(true, "● Loaded " + profile.buttons.size() + " buttons");
                        }
                    });
                }
            });
        }
    }

    private void showUnifiedBrowser() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(BG_DARK);
        box.setPadding(dp(16), dp(14), dp(16), dp(10));

        final List<String> cats = new ArrayList<String>();
        cats.add("All");
        cats.add("Built-in");
        for (String c : IrdbParser.getCategories(dbEntries)) {
            if (!"All".equals(c)) cats.add(c);
        }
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
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(200), dp(42));
        cLp.rightMargin = dp(10);
        filterRow.addView(catSpinner, cLp);

        final EditText search = new EditText(this);
        search.setHint("Search brand or model (Samsung, Hisense, Midea, LG...)");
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

        final List<RemoteRef> filtered = new ArrayList<RemoteRef>();
        final ArrayAdapter<RemoteRef> listAdapter = new ArrayAdapter<RemoteRef>(
                this, android.R.layout.simple_list_item_1, filtered) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                RemoteRef r = filtered.get(position);
                String star = findInFavorites(r.id) != null ? "★ " : "";
                tv.setText(star + r.label + "   [" + r.category + "]");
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

                // Built-in profiles + Custom
                if ("All".equals(cat) || "Built-in".equals(cat)) {
                    for (int i = 0; i < builtinProfiles.size(); i++) {
                        IrDatabase.IrProfile p = builtinProfiles.get(i);
                        String hay = (p.name + " " + p.category + " built-in").toLowerCase();
                        if (q.isEmpty() || hay.contains(q)) {
                            filtered.add(new RemoteRef("builtin:" + i, p.name, "Built-in • " + p.category, i, null));
                        }
                    }
                    if (q.isEmpty() || "custom raw pronto".contains(q)) {
                        filtered.add(new RemoteRef(ID_CUSTOM, "Custom / Raw / Pronto Hex", "Custom", -1, null));
                    }
                }
                // Flipper-IRDB
                if (!"Built-in".equals(cat)) {
                    for (IrdbParser.DbEntry e : dbEntries) {
                        if (!"All".equals(cat) && !cat.equals(e.category)) continue;
                        if (!q.isEmpty()) {
                            String hay = (e.brand + " " + e.model + " " + e.category).toLowerCase();
                            if (!hay.contains(q)) continue;
                        }
                        filtered.add(new RemoteRef("db:" + e.path, e.brand + " " + e.model, e.displayCategory(), -1, e));
                    }
                }
                countText.setText(filtered.size() + " remote" + (filtered.size() == 1 ? "" : "s") + " — tap to open (use ★ to pin)");
                listAdapter.notifyDataSetChanged();
            }
        };

        catSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) { refilter.run(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refilter.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        refilter.run();

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("All Remotes  •  " + (builtinProfiles.size() + dbEntries.size()))
                .setView(box)
                .setNegativeButton("Close", null)
                .create();

        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                RemoteRef chosen = filtered.get(position);
                dlg.dismiss();
                openRemote(chosen, true);
                selectSpinnerById(chosen.id);
            }
        });
        dlg.show();
    }

    /**
     * Auto-Scan Power detector: cycles through deduplicated POWER codes for
     * a chosen category/brand so you can find a matching remote without knowing the model.
     */
    private void showAutoScanDialog() {
        final AtomicBoolean scanning = new AtomicBoolean(false);
        final RemoteRef[] matchedRef = new RemoteRef[1];

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(BG_DARK);
        box.setPadding(dp(18), dp(14), dp(18), dp(12));

        TextView note = new TextView(this);
        note.setText("GT-P5210 has no IR receiver, so Auto-Scan tests unique POWER codes from the database every 1.3s. Point at your device and tap IT WORKED! as soon as it reacts.");
        note.setTextColor(TEXT_MUTED);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        box.addView(note);

        final List<String> cats = IrdbParser.getCategories(dbEntries);
        List<String> catLabels = new ArrayList<String>();
        for (String c : cats) catLabels.add(c.replace('_', ' '));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(10);

        final Spinner catSp = new Spinner(this);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, catLabels) {
            @Override public View getView(int pos, View cv, ViewGroup p) {
                TextView tv = (TextView) super.getView(pos, cv, p);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setPadding(dp(10), dp(6), dp(10), dp(6));
                return tv;
            }
            @Override public View getDropDownView(int pos, View cv, ViewGroup p) {
                TextView tv = (TextView) super.getDropDownView(pos, cv, p);
                tv.setBackgroundColor(BG_BTN);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setPadding(dp(12), dp(10), dp(12), dp(10));
                return tv;
            }
        };
        catSp.setAdapter(catAdapter);
        catSp.setBackground(roundShape(BG_BTN, dp(8)));
        int tvIdx = cats.indexOf("TVs");
        if (tvIdx >= 0) catSp.setSelection(tvIdx);
        LinearLayout.LayoutParams cspLp = new LinearLayout.LayoutParams(dp(180), dp(42));
        cspLp.rightMargin = dp(10);
        row.addView(catSp, cspLp);

        final EditText brandFilter = new EditText(this);
        brandFilter.setHint("Optional brand filter (e.g. Samsung, Unical, LG)");
        brandFilter.setTextColor(TEXT_PRIMARY);
        brandFilter.setHintTextColor(TEXT_MUTED);
        brandFilter.setSingleLine(true);
        brandFilter.setBackground(roundShape(BG_BTN, dp(8)));
        brandFilter.setPadding(dp(12), dp(8), dp(12), dp(8));
        row.addView(brandFilter, new LinearLayout.LayoutParams(0, dp(42), 1f));
        box.addView(row, rLp);

        final TextView prog = new TextView(this);
        prog.setText("Ready to scan");
        prog.setTextColor(TEXT_PRIMARY);
        prog.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        prog.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.topMargin = dp(16);
        pLp.bottomMargin = dp(12);
        box.addView(prog, pLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button startStop = makePill("START SCAN", IrDatabase.Style.ACCENT, 14, 10);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        sLp.rightMargin = dp(8);
        btnRow.addView(startStop, sLp);

        final Button workedBtn = makePill("IT WORKED! SAVE ★", IrDatabase.Style.POWER, 14, 10);
        workedBtn.setEnabled(false);
        btnRow.addView(workedBtn, new LinearLayout.LayoutParams(0, dp(52), 1f));
        box.addView(btnRow);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("Auto-Scan Power Codes")
                .setView(box)
                .setNegativeButton("Close", null)
                .create();

        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialog) {
                scanning.set(false);
            }
        });

        startStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (scanning.get()) {
                    scanning.set(false);
                    startStop.setText("START SCAN");
                    return;
                }
                final String cat = cats.get(catSp.getSelectedItemPosition());
                final String bf = brandFilter.getText().toString().trim().toLowerCase();
                scanning.set(true);
                startStop.setText("STOP");
                workedBtn.setEnabled(true);
                prog.setText("Building unique POWER list...");

                executor.execute(new Runnable() {
                    @Override
                    public void run() {
                        Set<String> seenCodes = new HashSet<String>();
                        List<RemoteRef> refs = new ArrayList<RemoteRef>();
                        List<String> codes = new ArrayList<String>();

                        for (IrdbParser.DbEntry e : dbEntries) {
                            if (!"All".equals(cat) && !cat.equals(e.category)) continue;
                            if (!bf.isEmpty() && !(e.brand + " " + e.model).toLowerCase().contains(bf)) continue;
                            IrDatabase.IrProfile p = IrdbParser.loadProfile(MainActivity.this, e);
                            if (p == null) continue;
                            for (IrDatabase.IrButton b : p.buttons) {
                                if (b.label.equals("POWER") || b.label.equals("OFF")) {
                                    if (seenCodes.add(b.code)) {
                                        refs.add(new RemoteRef("db:" + e.path, e.brand + " " + e.model, e.displayCategory(), -1, e));
                                        codes.add(b.code);
                                    }
                                    break;
                                }
                            }
                            if (!scanning.get()) break;
                            if (codes.size() >= 120) break;
                        }

                        for (int i = 0; i < codes.size() && scanning.get(); i++) {
                            final int idx = i;
                            final RemoteRef r = refs.get(i);
                            final int total = codes.size();
                            matchedRef[0] = r;
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    prog.setText("Testing " + (idx + 1) + "/" + total + ": " + r.label);
                                }
                            });
                            IrTransmitter.send(codes.get(i));
                            try { Thread.sleep(1300); } catch (InterruptedException ignored) { break; }
                        }

                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (scanning.get()) {
                                    scanning.set(false);
                                    startStop.setText("START SCAN");
                                    prog.setText(codes.isEmpty() ? "No matching POWER codes found." : "Scan finished (" + codes.size() + " tested).");
                                }
                            }
                        });
                    }
                });
            }
        });

        workedBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                scanning.set(false);
                if (matchedRef[0] != null) {
                    dlg.dismiss();
                    addAndSelectFavorite(matchedRef[0]);
                    setStatus(true, "● Saved " + matchedRef[0].label + " to ★ Favorites!");
                }
            }
        });

        dlg.show();
    }

    private void renderProfile(IrDatabase.IrProfile profile) {
        contentContainer.removeAllViews();
        protoText.setText(profile.protocolInfo);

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
            String k = b.label.toUpperCase();
            if (!byKey.containsKey(k)) {
                byKey.put(k, b);
            }
        }
        Set<IrDatabase.IrButton> used = new HashSet<IrDatabase.IrButton>();

        LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        columns.setGravity(Gravity.TOP);

        // LEFT: Power/Source/Mute + VOL/CH Rockers + Media
        LinearLayout left = makePanel();
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        leftLp.rightMargin = dp(10);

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

        // CENTER: True 3×3 Cross D-Pad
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

        // RIGHT: Numpad + Extras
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
        box.addView(lbl, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)));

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
