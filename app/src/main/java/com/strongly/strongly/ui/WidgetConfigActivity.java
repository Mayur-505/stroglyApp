package com.strongly.strongly.ui;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.strongly.strongly.util.Prefs;
import com.strongly.strongly.util.ReminderScheduler;
import com.strongly.strongly.util.RoutineManager;
import com.strongly.strongly.util.StreakManager;
import com.strongly.strongly.widget.StronglyCompactWidgetProvider;
import com.strongly.strongly.widget.StronglyMicroWidgetProvider;
import com.strongly.strongly.widget.StronglySlimWidgetProvider;
import com.strongly.strongly.widget.StronglySquareWidgetProvider;
import com.strongly.strongly.widget.StronglyWidgetProvider;

import java.util.ArrayList;
import java.util.List;

/** Picker screen for choosing from 16 Home Screen Widget designs with size filters (1x1, 2x1, 2x2, 4x1, 4x2). */
public class WidgetConfigActivity extends AppCompatActivity {
    public static final String KEY_STYLE = "widget_style";
    public static final String STYLE_STREAK = "streak";
    public static final String STYLE_HUB = "hub";
    public static final String STYLE_MINIMAL = "minimal";
    public static final String STYLE_FOCUS = "focus";

    private static final String[] FILTERS = {"All (16)", "1×1", "2×1", "2×2", "4×1", "4×2"};

    private static final class WidgetOption {
        final String id, size, title, desc;
        WidgetOption(String id, String size, String title, String desc) {
            this.id = id; this.size = size; this.title = title; this.desc = desc;
        }
    }

    private final List<WidgetOption> allOptions = new ArrayList<>();
    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private String selectedStyle;
    private String selectedFilter = "All (16)";
    private LinearLayout root;

    private static final int LIME = Kit.LIME;
    private static final int INK = 0xFF141416;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtil.edgeToEdge(this);
        setResult(RESULT_CANCELED);

        initOptions();

        Intent in = getIntent();
        if (in != null && in.getExtras() != null) {
            appWidgetId = in.getExtras().getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            selectedStyle = Prefs.getString(KEY_STYLE + "_" + appWidgetId, Prefs.getString(KEY_STYLE, STYLE_STREAK));
            selectedFilter = "4×2";
        } else {
            selectedStyle = Prefs.getString(KEY_STYLE, STYLE_STREAK);
        }

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D0D0E);
        UiUtil.padForInsets(root, true, true);
        setContentView(root);
        render();
    }

    private void initOptions() {
        // 1x1 (3)
        allOptions.add(new WidgetOption("micro_neon", "1×1", "Neon Flame", "Tiny glowing streak & quick GO"));
        allOptions.add(new WidgetOption("micro_circle", "1×1", "Lime Badge", "High-contrast lime streak badge"));
        allOptions.add(new WidgetOption("micro_play", "1×1", "Quick Play", "1-tap play button icon"));
        // 2x1 (3)
        allOptions.add(new WidgetOption("compact_streak", "2×1", "Mini Streak", "Simple streak count & ▶ button"));
        allOptions.add(new WidgetOption("compact_action", "2×1", "Quick Start", "Neon gradient Train Now pill"));
        allOptions.add(new WidgetOption("compact_routine", "2×1", "My Routines", "1-tap jump to custom routines"));
        // 2x2 (3)
        allOptions.add(new WidgetOption("square_bento", "2×2", "Square Bento", "Streak, status, routines & Start"));
        allOptions.add(new WidgetOption("square_neon", "2×2", "Neon Pulse", "Big bold streak number & glow"));
        allOptions.add(new WidgetOption("square_week", "2×2", "Square Tracker", "Streak + 7-day weekly dots"));
        // 4x1 (3)
        allOptions.add(new WidgetOption("slim_bar", "4×1", "Slim Streak", "Clean single-row bar, easy to read"));
        allOptions.add(new WidgetOption("slim_pills", "4×1", "Action Pills", "Train, Routines & Saved shortcuts"));
        allOptions.add(new WidgetOption("slim_reminder", "4×1", "Reminder Bar", "Next reminder time + streak"));
        // 4x2 (4)
        allOptions.add(new WidgetOption(STYLE_STREAK, "4×2", "Streak & Week", "Daily streak + 7-day dots strip"));
        allOptions.add(new WidgetOption(STYLE_HUB, "4×2", "Quick Launch Hub", "Direct Train, Routines & Favorites"));
        allOptions.add(new WidgetOption(STYLE_MINIMAL, "4×2", "Minimal Neon", "Bold neon glow & streak counter"));
        allOptions.add(new WidgetOption(STYLE_FOCUS, "4×2", "Split Focus", "2-column streak box & reminder info"));
    }

    private int dp(float v) { return Kit.dp(this, v); }

    private void render() {
        root.removeAllViews();
        boolean isReconfig = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID;

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(20), dp(10), dp(20), dp(6));
        TextView back = Kit.circleIcon(this, Icons.ARROW_BACK_ROUNDED, 20, 38, 0xFF1D1D20, 0x1AFFFFFF);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(Kit.text(this, "Widget Gallery", 21, 800, 0xFFFFFFFF), Kit.lp(this, 0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) top.getChildAt(1).getLayoutParams()).weight = 1f;
        root.addView(top);

        root.addView(Kit.text(this, "Filter by size and pick a clean style for your Home Screen.", 13, 400, 0x8AFFFFFF),
                Kit.lp(this, -1, -2, 20, 0, 20, 12));

        // Size filter chips
        if (!isReconfig) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = new LinearLayout(this);
            chips.setPadding(dp(20), 0, dp(20), 0);
            for (String f : FILTERS) {
                boolean active = f.equals(selectedFilter);
                TextView chip = Kit.text(this, f, 12.5f, 800, active ? INK : 0xCCFFFFFF);
                chip.setBackground(Kit.rounded(this, active ? LIME : 0xFF161619, 16, 1, active ? LIME : 0x1AFFFFFF));
                chip.setPadding(dp(14), dp(8), dp(14), dp(8));
                chip.setOnClickListener(v -> {
                    selectedFilter = f;
                    render();
                });
                chips.addView(chip, Kit.lp(this, -2, -2, 0, 0, 8, 0));
            }
            hs.addView(chips);
            root.addView(hs, Kit.lp(this, -1, -2, 0, 0, 0, 12));
        }

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(4), dp(18), dp(20));

        String[] sizeOrder = isReconfig
                ? new String[]{"4×2"}
                : ("All (16)".equals(selectedFilter)
                        ? new String[]{"1×1", "2×1", "2×2", "4×1", "4×2"}
                        : new String[]{selectedFilter});

        for (String sz : sizeOrder) {
            List<WidgetOption> group = new ArrayList<>();
            for (WidgetOption opt : allOptions) {
                if (sz.equals(opt.size)) group.add(opt);
            }
            if (group.isEmpty()) continue;

            if ("All (16)".equals(selectedFilter) && !isReconfig) {
                col.addView(Kit.text(this, sizeHeader(sz), 14, 800, LIME), Kit.lp(this, -1, -2, 2, 6, 2, 10));
            }

            int cols = "1×1".equals(sz) ? 3 : (("2×1".equals(sz) || "2×2".equals(sz)) ? 2 : 1);
            for (int i = 0; i < group.size(); i += cols) {
                if (cols == 1) {
                    col.addView(optionWrapper(group.get(i), true), Kit.lp(this, -1, -2, 0, 0, 0, 12));
                } else {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    for (int c = 0; c < cols; c++) {
                        int idx = i + c;
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                        if (c < cols - 1) lp.setMarginEnd(dp(10));
                        if (idx < group.size()) {
                            row.addView(optionWrapper(group.get(idx), false), lp);
                        } else {
                            row.addView(new View(this), lp);
                        }
                    }
                    col.addView(row, Kit.lp(this, -1, -2, 0, 0, 0, 12));
                }
            }
        }

        sv.addView(col);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView apply = Kit.text(this, isReconfig ? "Save Widget Style" : "Add to Home Screen",
                15.5f, 800, INK);
        apply.setGravity(Gravity.CENTER);
        apply.setBackground(Kit.rounded(this, LIME, 27));
        apply.setOnClickListener(v -> applyAndPin());
        root.addView(apply, Kit.lp(this, -1, dp(52), 20, 10, 20, 18));
    }

    private static String sizeHeader(String sz) {
        switch (sz) {
            case "1×1": return "1×1 Mini Icons";
            case "2×1": return "2×1 Compact Bars";
            case "2×2": return "2×2 Square Cards";
            case "4×1": return "4×1 Slim Bars";
            default: return "4×2 Full Dashboards";
        }
    }

    private View optionWrapper(WidgetOption opt, boolean fullWidth) {
        boolean isSel = opt.id.equals(selectedStyle);
        boolean isMicro = "1×1".equals(opt.size);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackground(Kit.rounded(this, 0xFF161619, 18, isSel ? 1.8f : 1f, isSel ? LIME : 0x1AFFFFFF));
        wrap.setPadding(dp(fullWidth ? 14 : 10), dp(12), dp(fullWidth ? 14 : 10), dp(12));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Kit.text(this, opt.title, fullWidth ? 15 : (isMicro ? 12 : 13.5f), 800, isSel ? LIME : 0xFFFFFFFF);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleRow.addView(t);
        if (fullWidth) {
            TextView sizeBadge = Kit.text(this, opt.size, 10, 800, LIME);
            sizeBadge.setBackground(Kit.rounded(this, 0x1FA3D223, 8, 1, 0x44A3D223));
            sizeBadge.setPadding(dp(7), dp(2), dp(7), dp(2));
            titleRow.addView(sizeBadge, Kit.lp(this, -2, -2, 8, 0, 0, 0));
        }
        texts.addView(titleRow);

        if (fullWidth) {
            texts.addView(Kit.text(this, opt.desc, 12, 400, 0x8AFFFFFF), Kit.lp(this, -2, -2, 0, 2, 0, 0));
        }
        head.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView radio = Kit.circleIcon(this, isSel ? Icons.CHECK_ROUNDED : Icons.RADIO_OFF_ROUNDED,
                isMicro ? 13 : 15, isMicro ? 20 : 24, isSel ? LIME : 0xFF232328, isSel ? LIME : 0x33FFFFFF);
        radio.setTextColor(isSel ? INK : 0x66FFFFFF);
        head.addView(radio);
        wrap.addView(head, Kit.lp(this, -1, -2, 0, 0, 0, 10));

        wrap.addView(buildPreview(opt.id));
        wrap.setOnClickListener(v -> {
            selectedStyle = opt.id;
            render();
        });
        return wrap;
    }

    private View buildPreview(String id) {
        switch (id) {
            case "micro_neon": return previewMicroNeon();
            case "micro_circle": return previewMicroLime();
            case "micro_play": return previewMicroPlay();
            case "compact_streak": return previewCompactStreak();
            case "compact_action": return previewCompactAction("STRONGLY", "Train Now");
            case "compact_routine": return previewCompactAction("MY ROUTINES", "⚡ " + RoutineManager.getAll().size() + " Routines");
            case "square_bento": return previewSquareBento();
            case "square_neon": return previewSquareNeon();
            case "square_week": return previewSquareWeek();
            case "slim_bar": return previewSlimBar();
            case "slim_pills": return previewSlimPills();
            case "slim_reminder": return previewSlimReminder();
            case STYLE_HUB: return previewHub();
            case STYLE_MINIMAL: return previewMinimal();
            case STYLE_FOCUS: return previewFocus();
            default: return previewStreak();
        }
    }

    private View previewMicroNeon() {
        int streak = StreakManager.currentStreak();
        boolean done = StreakManager.isCompletedToday();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1E2B0E, 0xFF101013});
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1.2f), 0x88A3D223);
        box.setBackground(bg);
        box.addView(Kit.text(this, "🔥" + streak, 15, 900, 0xFFFFFFFF));
        box.addView(Kit.text(this, done ? "DONE ✓" : "GO ▶", 9, 800, LIME));
        row.addView(box, new LinearLayout.LayoutParams(dp(64), dp(64)));
        return row;
    }

    private View previewMicroLime() {
        int streak = StreakManager.currentStreak();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(Kit.rounded(this, LIME, 18));
        box.addView(Kit.text(this, "🔥" + streak, 16, 900, INK));
        box.addView(Kit.text(this, streak == 1 ? "DAY" : "DAYS", 9, 800, INK));
        row.addView(box, new LinearLayout.LayoutParams(dp(64), dp(64)));
        return row;
    }

    private View previewMicroPlay() {
        boolean done = StreakManager.isCompletedToday();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        TextView play = Kit.text(this, "▶", 13, 900, INK);
        play.setGravity(Gravity.CENTER);
        play.setBackground(Kit.rounded(this, LIME, 16));
        box.addView(play, new LinearLayout.LayoutParams(dp(32), dp(32)));
        box.addView(Kit.text(this, done ? "DONE ✓" : "TRAIN", 8.5f, 800, 0xFFFFFFFF), Kit.lp(this, -2, -2, 0, 3, 0, 0));
        row.addView(box, new LinearLayout.LayoutParams(dp(64), dp(64)));
        return row;
    }

    private View previewCompactStreak() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        card.setPadding(dp(16), dp(12), dp(14), dp(12));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(Kit.text(this, "🔥 " + streak, 18, 900, 0xFFFFFFFF));
        left.addView(Kit.text(this, doneToday ? "Done Today ✓" : "Day Streak", 11, 700, doneToday ? LIME : 0xB3FFFFFF));
        card.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView play = Kit.text(this, "▶", 13, 900, INK);
        play.setGravity(Gravity.CENTER);
        play.setBackground(Kit.rounded(this, LIME, 17));
        card.addView(play, new LinearLayout.LayoutParams(dp(34), dp(34)));
        return card;
    }

    private View previewCompactAction(String topLabel, String mainLabel) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1E2B0E, 0xFF101013});
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1.2f), 0x88A3D223);
        card.setBackground(bg);
        card.setPadding(dp(16), dp(12), dp(14), dp(12));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(Kit.text(this, topLabel, 9.5f, 800, LIME));
        left.addView(Kit.text(this, mainLabel, 14, 800, 0xFFFFFFFF), Kit.lp(this, -2, -2, 0, 2, 0, 0));
        card.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView play = Kit.text(this, "▶", 13, 900, INK);
        play.setGravity(Gravity.CENTER);
        play.setBackground(Kit.rounded(this, LIME, 17));
        card.addView(play, new LinearLayout.LayoutParams(dp(34), dp(34)));
        return card;
    }

    private View previewSquareBento() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        int routines = RoutineManager.getAll().size();
        LinearLayout row = new LinearLayout(this);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.addView(Kit.text(this, "STRONGLY", 10, 800, LIME));
        box.addView(Kit.text(this, "🔥 " + streak + (streak == 1 ? " Day" : " Days"), 18, 900, 0xFFFFFFFF),
                Kit.lp(this, -2, -2, 0, 6, 0, 2));
        box.addView(Kit.text(this, doneToday ? "✓ Done Today" : "Ready to Train", 11, 700, doneToday ? LIME : 0xB3FFFFFF));
        box.addView(Kit.text(this, routines + (routines == 1 ? " Routine" : " Routines"), 10, 400, 0x8AFFFFFF),
                Kit.lp(this, -2, -2, 0, 2, 0, 10));
        TextView btn = Kit.text(this, "Start ▶", 11.5f, 800, INK);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Kit.rounded(this, LIME, 14));
        btn.setPadding(0, dp(7), 0, dp(7));
        box.addView(btn, new LinearLayout.LayoutParams(-1, -2));

        row.addView(box, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private View previewSquareNeon() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        LinearLayout row = new LinearLayout(this);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1E2B0E, 0xFF101013});
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1.2f), 0x88A3D223);
        box.setBackground(bg);
        box.setPadding(dp(14), dp(14), dp(14), dp(14));
        box.addView(Kit.text(this, "STREAK", 10, 800, LIME));
        box.addView(Kit.text(this, String.valueOf(streak), 30, 900, 0xFFFFFFFF));
        box.addView(Kit.text(this, doneToday ? "LOCKED IN 🔒" : "READY TO SWEAT", 10, 700, doneToday ? LIME : 0xB3FFFFFF));
        TextView btn = Kit.text(this, "Train ▶", 11.5f, 800, INK);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Kit.rounded(this, LIME, 14));
        btn.setPadding(0, dp(7), 0, dp(7));
        box.addView(btn, Kit.lp(this, -1, -2, 0, 10, 0, 0));

        row.addView(box, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private View previewSquareWeek() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        boolean[] week = StreakManager.currentWeekStatuses();
        LinearLayout row = new LinearLayout(this);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.addView(Kit.text(this, "🔥 " + streak + (streak == 1 ? " Day" : " Days"), 15, 800, 0xFFFFFFFF));
        box.addView(Kit.text(this, doneToday ? "✓ Done Today" : "This Week", 11, 700, LIME));

        LinearLayout strip = new LinearLayout(this);
        strip.setGravity(Gravity.CENTER);
        String[] days = {"S", "M", "T", "W", "T", "F", "S"};
        for (int i = 0; i < 7; i++) {
            TextView d = Kit.text(this, days[i], 8, 800, week[i] ? INK : 0x99FFFFFF);
            d.setGravity(Gravity.CENTER);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(week[i] ? LIME : 0xFF28282E);
            d.setBackground(circle);
            strip.addView(d, Kit.lp(this, dp(16), dp(16), 0, 0, i == 6 ? 0 : 4, 0));
        }
        box.addView(strip, Kit.lp(this, -1, -2, 0, 10, 0, 10));

        TextView btn = Kit.text(this, "Start ▶", 11.5f, 800, INK);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Kit.rounded(this, LIME, 14));
        btn.setPadding(0, dp(7), 0, dp(7));
        box.addView(btn, new LinearLayout.LayoutParams(-1, -2));

        row.addView(box, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private View previewSlimBar() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        card.setPadding(dp(16), dp(12), dp(14), dp(12));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(Kit.text(this, "STRONGLY", 10, 800, LIME));
        String label = streak > 0
                ? "🔥 " + streak + (streak == 1 ? " Day Streak" : " Days Streak") + (doneToday ? " • Done ✓" : " • Ready")
                : "🔥 Start Your Streak Today";
        left.addView(Kit.text(this, label, 13.5f, 800, 0xFFFFFFFF), Kit.lp(this, -2, -2, 0, 2, 0, 0));
        card.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView btn = Kit.text(this, "Train ▶", 11.5f, 800, INK);
        btn.setBackground(Kit.rounded(this, LIME, 16));
        btn.setPadding(dp(14), dp(8), dp(14), dp(8));
        card.addView(btn);
        return card;
    }

    private View previewSlimPills() {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        card.setPadding(dp(10), dp(10), dp(10), dp(10));
        card.addView(hubTile("▶ Train", LIME, INK), new LinearLayout.LayoutParams(0, dp(38), 1f));
        card.addView(hubTile("⚡ Routines", 0xFF1C1C22, 0xFFFFFFFF), Kit.lp(this, 0, dp(38), 6, 0, 6, 0));
        ((LinearLayout.LayoutParams) card.getChildAt(1).getLayoutParams()).weight = 1f;
        card.addView(hubTile("♥ Saved", 0xFF1C1C22, 0xFFFFFFFF), new LinearLayout.LayoutParams(0, dp(38), 1f));
        return card;
    }

    private View previewSlimReminder() {
        int streak = StreakManager.currentStreak();
        String rem = ReminderScheduler.isEnabled() ? ReminderScheduler.formattedTime() : "Off";
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1E2B0E, 0xFF101013});
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1.2f), 0x88A3D223);
        card.setBackground(bg);
        card.setPadding(dp(16), dp(12), dp(14), dp(12));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(Kit.text(this, "⏰ Reminder: " + rem, 10.5f, 800, LIME));
        left.addView(Kit.text(this, "🔥 " + streak + (streak == 1 ? " Day Streak" : " Days Streak"), 13.5f, 800, 0xFFFFFFFF),
                Kit.lp(this, -2, -2, 0, 2, 0, 0));
        card.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView btn = Kit.text(this, "Start ▶", 11.5f, 800, INK);
        btn.setBackground(Kit.rounded(this, LIME, 16));
        btn.setPadding(dp(14), dp(8), dp(14), dp(8));
        card.addView(btn);
        return card;
    }

    private View previewStreak() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        boolean[] week = StreakManager.currentWeekStatuses();

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout top = new LinearLayout(this);
        top.addView(Kit.text(this, "STRONGLY", 10.5f, 800, LIME), new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(Kit.text(this, doneToday ? "✓ Done Today" : "Ready to Train", 10.5f, 700, doneToday ? LIME : 0xB3FFFFFF));
        card.addView(top);

        LinearLayout mid = new LinearLayout(this);
        mid.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        String sLabel = streak > 0 ? "🔥 " + streak + (streak == 1 ? " Day Streak" : " Days Streak") : "🔥 Start Your Streak";
        info.addView(Kit.text(this, sLabel, 15, 800, 0xFFFFFFFF));
        String rem = ReminderScheduler.isEnabled() ? ReminderScheduler.formattedTime() : "Off";
        info.addView(Kit.text(this, "Routines: " + RoutineManager.getAll().size() + " • Reminder: " + rem, 10.5f, 400, 0x8AFFFFFF));
        mid.addView(info, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView btn = Kit.text(this, "Start ▶", 11, 800, INK);
        btn.setBackground(Kit.rounded(this, LIME, 14));
        btn.setPadding(dp(12), dp(6), dp(12), dp(6));
        mid.addView(btn);
        card.addView(mid, Kit.lp(this, -1, -2, 0, 10, 0, 10));

        LinearLayout strip = new LinearLayout(this);
        strip.setGravity(Gravity.CENTER);
        strip.setBackground(Kit.rounded(this, 0xFF1C1C22, 12, 1, 0x1AFFFFFF));
        strip.setPadding(0, dp(6), 0, dp(6));
        String[] days = {"S", "M", "T", "W", "T", "F", "S"};
        for (int i = 0; i < 7; i++) {
            TextView d = Kit.text(this, days[i], 9.5f, 800, week[i] ? INK : 0x99FFFFFF);
            d.setGravity(Gravity.CENTER);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(week[i] ? LIME : 0xFF28282E);
            d.setBackground(circle);
            strip.addView(d, Kit.lp(this, dp(20), dp(20), 0, 0, i == 6 ? 0 : 6, 0));
        }
        card.addView(strip);
        return card;
    }

    private View previewHub() {
        int streak = StreakManager.currentStreak();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout top = new LinearLayout(this);
        top.addView(Kit.text(this, "STRONGLY HUB", 10.5f, 800, LIME), new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(Kit.text(this, "🔥 " + streak + " Day Streak", 11, 700, 0xFFFFFFFF));
        card.addView(top);
        card.addView(Kit.text(this, "Quick Launch • Jump straight in", 10.5f, 400, 0x8AFFFFFF),
                Kit.lp(this, -2, -2, 0, 3, 0, 10));

        LinearLayout row = new LinearLayout(this);
        row.addView(hubTile("▶\nTrain", LIME, INK), new LinearLayout.LayoutParams(0, dp(48), 1f));
        row.addView(hubTile("⚡\nRoutines", 0xFF1C1C22, 0xFFFFFFFF), Kit.lp(this, 0, dp(48), 8, 0, 8, 0));
        ((LinearLayout.LayoutParams) row.getChildAt(1).getLayoutParams()).weight = 1f;
        row.addView(hubTile("♥\nFavorites", 0xFF1C1C22, 0xFFFFFFFF), new LinearLayout.LayoutParams(0, dp(48), 1f));
        card.addView(row);
        return card;
    }

    private TextView hubTile(String label, int bgColor, int txtColor) {
        TextView t = Kit.text(this, label, 11, 800, txtColor);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Kit.rounded(this, bgColor, 12, bgColor == LIME ? 0 : 1, 0x1FFFFFFF));
        return t;
    }

    private View previewMinimal() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1E2B0E, 0xFF101013});
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1.2f), 0x88A3D223);
        card.setBackground(bg);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(Kit.text(this, "STRONGLY CLUB", 10, 800, LIME));
        left.addView(Kit.text(this, streak + (streak == 1 ? " DAY" : " DAYS"), 22, 900, 0xFFFFFFFF),
                Kit.lp(this, -2, -2, 0, 2, 0, 2));
        left.addView(Kit.text(this, doneToday ? "LOCKED IN 🔒" : "READY TO SWEAT", 10.5f, 700, doneToday ? LIME : 0xB3FFFFFF));
        card.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);
        String rem = ReminderScheduler.isEnabled() ? ReminderScheduler.formattedTime() : "Off";
        right.addView(Kit.text(this, "⏰ " + rem, 10.5f, 500, 0x99FFFFFF));
        TextView btn = Kit.text(this, "Train Now ▶", 11.5f, 800, INK);
        btn.setBackground(Kit.rounded(this, LIME, 16));
        btn.setPadding(dp(14), dp(8), dp(14), dp(8));
        right.addView(btn, Kit.lp(this, -2, -2, 0, 8, 0, 0));
        card.addView(right);
        return card;
    }

    private View previewFocus() {
        int streak = StreakManager.currentStreak();
        boolean doneToday = StreakManager.isCompletedToday();
        int routines = RoutineManager.getAll().size();
        String rem = ReminderScheduler.isEnabled() ? ReminderScheduler.formattedTime() : "Off";

        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Kit.rounded(this, 0xFF101013, 18, 1, 0x44A3D223));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1E2B0E, 0xFF101013});
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1.2f), 0x88A3D223);
        left.setBackground(bg);
        left.addView(Kit.text(this, "🔥 " + streak, 20, 900, 0xFFFFFFFF));
        left.addView(Kit.text(this, "STREAK", 9.5f, 800, LIME));
        card.addView(left, new LinearLayout.LayoutParams(dp(88), dp(88)));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.addView(Kit.text(this, doneToday ? "DONE TODAY ✓" : "TODAY'S FOCUS", 10, 800, LIME));
        right.addView(Kit.text(this, "⏰ Reminder: " + rem + "\n⚡ " + routines + (routines == 1 ? " Routine" : " Routines"),
                11, 500, 0xCCFFFFFF), Kit.lp(this, -2, -2, 0, 4, 0, 8));
        TextView btn = Kit.text(this, "Train Now ▶", 11.5f, 800, INK);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Kit.rounded(this, LIME, 14));
        btn.setPadding(0, dp(7), 0, dp(7));
        right.addView(btn, new LinearLayout.LayoutParams(-1, -2));

        card.addView(right, Kit.lp(this, 0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) card.getChildAt(1).getLayoutParams()).weight = 1f;
        return card;
    }

    private void applyAndPin() {
        Class<?> targetProvider;
        if (selectedStyle.startsWith("micro_")) {
            Prefs.putString(StronglyMicroWidgetProvider.PENDING_KEY, selectedStyle);
            targetProvider = StronglyMicroWidgetProvider.class;
        } else if (selectedStyle.startsWith("compact_")) {
            Prefs.putString(StronglyCompactWidgetProvider.PENDING_KEY, selectedStyle);
            targetProvider = StronglyCompactWidgetProvider.class;
        } else if (selectedStyle.startsWith("square_")) {
            Prefs.putString(StronglySquareWidgetProvider.PENDING_KEY, selectedStyle);
            targetProvider = StronglySquareWidgetProvider.class;
        } else if (selectedStyle.startsWith("slim_")) {
            Prefs.putString(StronglySlimWidgetProvider.PENDING_KEY, selectedStyle);
            targetProvider = StronglySlimWidgetProvider.class;
        } else {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                Prefs.putString(KEY_STYLE + "_" + appWidgetId, selectedStyle);
            } else {
                Prefs.putString("widget_style_pending", selectedStyle);
            }
            Prefs.putString(KEY_STYLE, selectedStyle);
            targetProvider = StronglyWidgetProvider.class;
        }
        StronglyWidgetProvider.refreshAll(this);

        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            Intent res = new Intent();
            res.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            setResult(RESULT_OK, res);
            finish();
            return;
        }

        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, targetProvider);
        if (mgr != null && mgr.isRequestPinAppWidgetSupported()) {
            mgr.requestPinAppWidget(provider, null, null);
        } else {
            Toast.makeText(this, "Style saved! Long-press Home Screen → Widgets → Strongly.", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
