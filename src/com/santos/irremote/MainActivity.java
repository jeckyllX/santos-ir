package com.santos.irremote;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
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
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "santos_ir_prefs";
    private static final String KEY_LAST_PROFILE = "last_profile";
    private static final String KEY_CUSTOM_BUTTONS = "custom_buttons_json";

    private static final int BG_DARK = Color.parseColor("#0F172A");
    private static final int BG_CARD = Color.parseColor("#1E293B");
    private static final int BG_HEADER = Color.parseColor("#0B1120");
    private static final int TEXT_PRIMARY = Color.parseColor("#F8FAFC");
    private static final int TEXT_MUTED = Color.parseColor("#94A3B8");
    private static final int COLOR_ACCENT = Color.parseColor("#0284C7");
    private static final int COLOR_POWER = Color.parseColor("#DC2626");
    private static final int COLOR_WARN = Color.parseColor("#D97706");
    private static final int COLOR_OK = Color.parseColor("#10B981");
    private static final int COLOR_ERR = Color.parseColor("#EF4444");

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private List<IrDatabase.IrProfile> profiles;
    private LinearLayout contentContainer;
    private TextView statusText;
    private TextView protoText;
    private SharedPreferences prefs;
    private int currentProfileIdx = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        profiles = IrDatabase.getProfiles();
        currentProfileIdx = Math.min(prefs.getInt(KEY_LAST_PROFILE, 0), profiles.size());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);

        // Header bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(BG_HEADER);
        header.setPadding(dp(18), dp(12), dp(18), dp(12));

        TextView title = new TextView(this);
        title.setText("Santos IR");
        title.setTextColor(TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.rightMargin = dp(18);
        header.addView(title, titleLp);

        List<String> names = new ArrayList<String>();
        for (IrDatabase.IrProfile p : profiles) {
            names.add(p.category + "  •  " + p.name);
        }
        names.add("Custom  •  Raw / Pronto Hex");

        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                tv.setPadding(dp(10), dp(6), dp(10), dp(6));
                return tv;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setBackgroundColor(BG_CARD);
                tv.setTextColor(TEXT_PRIMARY);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                return tv;
            }
        };
        spinner.setAdapter(adapter);
        spinner.setBackground(roundBg(BG_CARD, dp(10)));
        spinner.setSelection(currentProfileIdx);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        header.addView(spinner, spLp);

        Button testBtn = makeButton("TEST IR", IrDatabase.Style.WARN);
        LinearLayout.LayoutParams testLp = new LinearLayout.LayoutParams(dp(110), dp(44));
        testLp.leftMargin = dp(12);
        testBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                transmit("TEST 38kHz", "38000,9000,4500,560,560");
            }
        });
        header.addView(testBtn, testLp);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Info / status bar
        LinearLayout infoBar = new LinearLayout(this);
        infoBar.setOrientation(LinearLayout.HORIZONTAL);
        infoBar.setGravity(Gravity.CENTER_VERTICAL);
        infoBar.setPadding(dp(18), dp(8), dp(18), dp(8));
        infoBar.setBackgroundColor(Color.parseColor("#131D31"));

        protoText = new TextView(this);
        protoText.setTextColor(TEXT_MUTED);
        protoText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        infoBar.addView(protoText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusText = new TextView(this);
        statusText.setText("Ready • " + IrTransmitter.IR_SEND_PATH);
        statusText.setTextColor(TEXT_MUTED);
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        infoBar.addView(statusText);

        root.addView(infoBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Scrollable button area
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(16), dp(12), dp(16), dp(24));
        scroll.addView(contentContainer);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                currentProfileIdx = pos;
                prefs.edit().putInt(KEY_LAST_PROFILE, pos).apply();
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

        Map<String, List<IrDatabase.IrButton>> groups = IrDatabase.groupBySection(profile.buttons);
        for (Map.Entry<String, List<IrDatabase.IrButton>> entry : groups.entrySet()) {
            TextView sec = new TextView(this);
            sec.setText(entry.getKey().toUpperCase());
            sec.setTextColor(TEXT_MUTED);
            sec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sec.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            secLp.topMargin = dp(10);
            secLp.bottomMargin = dp(6);
            secLp.leftMargin = dp(4);
            contentContainer.addView(sec, secLp);

            int cols = entry.getKey().equals("Navigation") ? 3
                    : entry.getKey().equals("Numbers") ? 5 : 4;
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(cols);
            grid.setUseDefaultMargins(false);

            for (final IrDatabase.IrButton btnData : entry.getValue()) {
                Button btn = makeButton(btnData.label, btnData.style);
                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        transmit(btnData.label, btnData.code);
                    }
                });
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = dp(58);
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                grid.addView(btn, lp);
            }
            contentContainer.addView(grid, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private void renderCustomTab() {
        contentContainer.removeAllViews();
        protoText.setText("Send raw sec_ir (<freq>,<p0>,<p1>,...) or Pronto Hex (0000 ...)");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBg(BG_CARD, dp(12)));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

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

        Button sendBtn = makeButton("SEND NOW", IrDatabase.Style.ACCENT);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        bLp.rightMargin = dp(8);
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String raw = parseCustomCode(codeInput.getText().toString());
                if (raw != null) {
                    transmit("Custom", raw);
                }
            }
        });
        row.addView(sendBtn, bLp);

        Button saveBtn = makeButton("SAVE BUTTON", IrDatabase.Style.NORMAL);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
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
        row.addView(saveBtn, sLp);

        card.addView(row, rowLp);
        contentContainer.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Saved custom buttons
        final List<IrDatabase.IrButton> saved = loadCustomButtons();
        if (!saved.isEmpty()) {
            TextView sec = new TextView(this);
            sec.setText("SAVED BUTTONS (long-press to delete)");
            sec.setTextColor(TEXT_MUTED);
            sec.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sec.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            secLp.topMargin = dp(16);
            secLp.bottomMargin = dp(6);
            contentContainer.addView(sec, secLp);

            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(4);
            for (int i = 0; i < saved.size(); i++) {
                final int idx = i;
                final IrDatabase.IrButton sb = saved.get(i);
                Button b = makeButton(sb.label, IrDatabase.Style.ACCENT);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        transmit(sb.label, sb.code);
                    }
                });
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
                lp.height = dp(58);
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                grid.addView(b, lp);
            }
            contentContainer.addView(grid, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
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
        statusText.setText("Sending " + label + "...");
        executor.execute(new Runnable() {
            @Override
            public void run() {
                final IrTransmitter.SendResult res = IrTransmitter.send(code);
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        setStatus(res.ok, label + ": " + res.message);
                    }
                });
            }
        });
    }

    private void setStatus(boolean ok, String msg) {
        statusText.setTextColor(ok ? COLOR_OK : COLOR_ERR);
        statusText.setText(msg);
    }

    private Button makeButton(String label, IrDatabase.Style style) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TEXT_PRIMARY);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false);
        int bg = BG_CARD;
        if (style == IrDatabase.Style.POWER) bg = COLOR_POWER;
        else if (style == IrDatabase.Style.ACCENT) bg = COLOR_ACCENT;
        else if (style == IrDatabase.Style.WARN) bg = COLOR_WARN;
        b.setBackground(roundBg(bg, dp(10)));
        return b;
    }

    private GradientDrawable roundBg(int color, int radiusPx) {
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
