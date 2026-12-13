package com.example.planner2027;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int SCREEN_CALENDAR = 0;
    private static final int SCREEN_DAY = 1;
    private static final int SCREEN_GOALS = 2;

    private final int NAVY = Color.rgb(21, 52, 81);
    private final int PALE = Color.rgb(239, 245, 250);
    private SharedPreferences prefs;
    private LinearLayout root;
    private int selectedMonth = 0;
    private int selectedDay = 1;
    private int currentScreen = SCREEN_CALENDAR;
    private Runnable saveCurrent = null; // saves whatever screen is open (null on calendar)
    private final String[] months = new DateFormatSymbols(Locale.ENGLISH).getMonths();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("planner2027", MODE_PRIVATE);
        showCalendar();
    }

    // Auto-save when the app goes to background or is closed
    @Override protected void onPause() {
        super.onPause();
        if (saveCurrent != null) saveCurrent.run();
    }

    // Back button: go to calendar (saving first) instead of closing the app
    @Override public void onBackPressed() {
        if (currentScreen != SCREEN_CALENDAR) {
            goToCalendar();
        } else {
            super.onBackPressed();
        }
    }

    private void goToCalendar() {
        if (saveCurrent != null) saveCurrent.run();
        showCalendar();
    }

    // ---------- helpers ----------

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private GradientDrawable bg(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(10));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private LinearLayout base(String title) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(248, 250, 252));
        // Keep content clear of the status bar / navigation bar (Android 15 edge-to-edge)
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(),
                    0, insets.getSystemWindowInsetBottom());
            return insets;
        });
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(28));
        scroll.addView(root);
        setContentView(scroll);
        scroll.requestApplyInsets();
        TextView heading = text(title, 25, NAVY, true);
        heading.setGravity(Gravity.CENTER);
        root.addView(heading, new LinearLayout.LayoutParams(-1, dp(54)));
        return root;
    }

    // ---------- calendar screen ----------

    private void showCalendar() {
        currentScreen = SCREEN_CALENDAR;
        saveCurrent = null;
        base("2027 Daily Planner");
        TextView sub = text("MONTHLY CALENDAR  •  TAP A DATE TO PLAN", 11, Color.DKGRAY, true);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub, new LinearLayout.LayoutParams(-1, dp(34)));

        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, monthNames());
        spinner.setAdapter(adapter);
        spinner.setSelection(selectedMonth);
        root.addView(spinner, new LinearLayout.LayoutParams(-1, dp(52)));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> p) {}
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (selectedMonth != pos) { selectedMonth = pos; showCalendar(); }
            }
        });

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(7);
        grid.setBackground(bg(Color.WHITE, Color.LTGRAY));
        String[] days = {"SUN","MON","TUE","WED","THU","FRI","SAT"};
        for (String day : days) {
            TextView h = text(day, 11, Color.WHITE, true);
            h.setGravity(Gravity.CENTER);
            h.setBackgroundColor(NAVY);
            GridLayout.LayoutParams hp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            hp.width = 0; hp.height = dp(42);
            grid.addView(h, hp);
        }
        Calendar c = Calendar.getInstance();
        c.set(2027, selectedMonth, 1);
        int offset = c.get(Calendar.DAY_OF_WEEK) - 1;
        int count = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int i = 0; i < offset; i++) addDayCell(grid, "");
        for (int day = 1; day <= count; day++) addDayCell(grid, String.valueOf(day));
        int remainder = (7 - ((offset + count) % 7)) % 7;
        for (int i = 0; i < remainder; i++) addDayCell(grid, "");
        root.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        TextView hint = text("Select any date to open its hourly planner (6:00 AM–10:00 PM).", 13, Color.DKGRAY, false);
        hint.setPadding(dp(4), dp(20), dp(4), dp(12));
        root.addView(hint);
        addButton(root, "Open today's planner", () -> {
            Calendar now = Calendar.getInstance();
            if (now.get(Calendar.YEAR) == 2027 && now.get(Calendar.MONTH) == selectedMonth)
                selectedDay = now.get(Calendar.DAY_OF_MONTH);
            showDay();
        });
        addButton(root, "2027 Goals & Monthly Notes", this::showGoals);
    }

    private String[] monthNames() {
        String[] a = new String[12];
        for (int i = 0; i < 12; i++) a[i] = months[i] + " 2027";
        return a;
    }

    private void addDayCell(GridLayout grid, String value) {
        TextView cell = text(value, 16, NAVY, true);
        cell.setGravity(Gravity.CENTER);
        cell.setBackground(bg(value.isEmpty() ? PALE : Color.WHITE, Color.rgb(220, 228, 235)));
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0; lp.height = dp(52);
        lp.setMargins(dp(1), dp(1), dp(1), dp(1));
        grid.addView(cell, lp);
        if (!value.isEmpty()) cell.setOnClickListener(v -> {
            selectedDay = Integer.parseInt(value);
            showDay();
        });
    }

    private void addButton(LinearLayout parent, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setBackground(bg(NAVY, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
        lp.setMargins(0, dp(8), 0, dp(8));
        parent.addView(b, lp);
        b.setOnClickListener(v -> action.run());
    }

    // ---------- day screen ----------

    private void showDay() {
        currentScreen = SCREEN_DAY;
        Calendar date = Calendar.getInstance();
        date.set(2027, selectedMonth, selectedDay);
        String dateKey = String.format(Locale.US, "2027-%02d-%02d", selectedMonth + 1, selectedDay);
        base(new java.text.SimpleDateFormat("EEEE, dd MMMM", Locale.ENGLISH).format(date.getTime()));
        TextView year = text("2027  •  HOURLY DAILY PLAN", 12, Color.GRAY, true);
        root.addView(year);

        EditText priorities = new EditText(this);
        priorities.setSingleLine(false);
        priorities.setHint("Top 3 priorities for today");
        priorities.setText(prefs.getString(dateKey + "_priorities", ""));
        root.addView(priorities, new LinearLayout.LayoutParams(-1, dp(58)));

        EditText[] entries = new EditText[16];
        CheckBox[] checks = new CheckBox[16];
        LinearLayout table = new LinearLayout(this);
        table.setOrientation(LinearLayout.VERTICAL);
        table.setBackground(bg(Color.WHITE, Color.LTGRAY));
        for (int i = 0; i < 16; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(2), dp(8), dp(2));
            if (i % 2 == 0) row.setBackgroundColor(PALE);
            int hour = i + 6;
            String from = String.format(Locale.US, "%d:00 %s", hour % 12 == 0 ? 12 : hour % 12, hour < 12 ? "AM" : "PM");
            String to = String.format(Locale.US, "%d:00 %s", (hour + 1) % 12 == 0 ? 12 : (hour + 1) % 12, hour + 1 < 12 ? "AM" : "PM");
            TextView time = text(from + "–" + to, 11, NAVY, true);
            row.addView(time, new LinearLayout.LayoutParams(dp(94), dp(48)));
            EditText task = new EditText(this);
            task.setSingleLine(true);
            task.setTextSize(14);
            task.setHint("Add task / appointment");
            task.setText(prefs.getString(dateKey + "_task_" + i, ""));
            entries[i] = task;
            row.addView(task, new LinearLayout.LayoutParams(0, dp(48), 1));
            CheckBox done = new CheckBox(this);
            done.setButtonTintList(android.content.res.ColorStateList.valueOf(NAVY));
            done.setChecked(prefs.getBoolean(dateKey + "_done_" + i, false));
            checks[i] = done;
            row.addView(done);
            table.addView(row);
            View divider = new View(this);
            divider.setBackgroundColor(Color.rgb(220, 228, 235));
            table.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        root.addView(table);

        EditText notes = new EditText(this);
        notes.setMinLines(3);
        notes.setGravity(Gravity.TOP);
        notes.setHint("Notes and reminders");
        notes.setText(prefs.getString(dateKey + "_notes", ""));
        root.addView(notes, new LinearLayout.LayoutParams(-1, dp(90)));

        // Used by the Save button, Back button, navigation and onPause
        saveCurrent = () -> {
            SharedPreferences.Editor e = prefs.edit();
            e.putString(dateKey + "_priorities", priorities.getText().toString());
            e.putString(dateKey + "_notes", notes.getText().toString());
            for (int i = 0; i < 16; i++) {
                e.putString(dateKey + "_task_" + i, entries[i].getText().toString());
                e.putBoolean(dateKey + "_done_" + i, checks[i].isChecked());
            }
            e.apply();
        };

        addButton(root, "Save daily plan", () -> {
            saveCurrent.run();
            Toast.makeText(this, "Plan saved on this device", Toast.LENGTH_SHORT).show();
        });
        addButton(root, "Back to monthly calendar", this::goToCalendar);
    }

    // ---------- goals screen ----------

    private void showGoals() {
        currentScreen = SCREEN_GOALS;
        base("2027 Goals Tracker");
        String[] categories = {"Health & Fitness", "Learning & Skills", "Career & Work",
                "Finance & Savings", "Personal Life", "Other Goals"};
        EditText[] fields = new EditText[categories.length];
        for (int i = 0; i < categories.length; i++) {
            TextView label = text(categories[i], 16, NAVY, true);
            root.addView(label, new LinearLayout.LayoutParams(-1, dp(32)));
            fields[i] = new EditText(this);
            fields[i].setHint("Write your goal");
            fields[i].setText(prefs.getString("goal_" + i, ""));
            root.addView(fields[i], new LinearLayout.LayoutParams(-1, dp(52)));
        }

        saveCurrent = () -> {
            SharedPreferences.Editor e = prefs.edit();
            for (int i = 0; i < fields.length; i++)
                e.putString("goal_" + i, fields[i].getText().toString());
            e.apply();
        };

        addButton(root, "Save 2027 goals", () -> {
            saveCurrent.run();
            Toast.makeText(this, "Goals saved on this device", Toast.LENGTH_SHORT).show();
        });
        addButton(root, "Back to calendar", this::goToCalendar);
    }
}
