package com.strongly.strongly.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.strongly.strongly.model.ProgressModels;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;
import com.strongly.strongly.util.Session;
import com.strongly.strongly.util.StepCounterManager;
import com.strongly.strongly.util.Tr;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Progress tab: week strip, stat cards, steps gauge and weekly charts. */
public class ProgressFragment extends Fragment {
    private SwipeRefreshLayout refresh;
    private LinearLayout content;

    private List<ProgressModels.DayStatus> weekDays = new ArrayList<>();
    private ProgressModels.Stat workout = new ProgressModels.Stat("Workout", "min", "0", "0");
    private ProgressModels.Stat calories = new ProgressModels.Stat("Calories", "cal", "0", "0");
    private ProgressModels.Stat weight = new ProgressModels.Stat("Weight", "lbs", "0", "0");
    private int currentSteps = 0, targetSteps = 6000;
    private ProgressModels.Chart workoutChart = ProgressModels.Chart.empty("Workout", "0 min");
    private ProgressModels.Chart calorieChart = ProgressModels.Chart.empty("Calories", "0 Calories");
    private boolean chartsLocked = false;
    private String loadedLanguage;

    private final ActivityResultLauncher<String> activityPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!isAdded()) return;
                if (granted) {
                    startStepSensor();
                    Toast.makeText(requireContext(), "Live step counter enabled!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Permission denied. You can still log steps manually.", Toast.LENGTH_SHORT).show();
                }
                showStepsSheet();
            });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        Context c = requireContext();
        refresh = new SwipeRefreshLayout(c);
        refresh.setColorSchemeColors(0xFFCEFF00);
        refresh.setProgressBackgroundColorSchemeColor(0xFF161619);
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Kit.dp(c, 20), Kit.dp(c, 10), Kit.dp(c, 20), Kit.dp(c, 30));
        sv.addView(content, new ViewGroup.LayoutParams(-1, -2));
        refresh.addView(sv);
        refresh.setOnRefreshListener(this::fetchDashboard);
        weekDays = defaultWeekDays();
        loadedLanguage = Session.language();
        currentSteps = StepCounterManager.getTodaySteps();
        targetSteps = StepCounterManager.getGoal();
        render();
        fetchDashboard();
        return refresh;
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) {
            StepCounterManager.stopListening(getContext());
        } else {
            startStepSensor();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        startStepSensor();
        if (chartsLocked && com.strongly.strongly.billing.PremiumService.get().isPremium()) fetchDashboard();
        if (loadedLanguage != null && !loadedLanguage.equals(Session.language())) {
            loadedLanguage = Session.language();
            fetchDashboard();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        StepCounterManager.stopListening(getContext());
    }

    private void startStepSensor() {
        if (!isAdded()) return;
        currentSteps = Math.max(currentSteps, StepCounterManager.getTodaySteps());
        targetSteps = StepCounterManager.getGoal();
        StepCounterManager.startListening(requireContext(), steps -> {
            if (!isAdded()) return;
            currentSteps = steps;
            render();
        });
    }

    // ------------------------------------------------------------------ data

    private List<ProgressModels.DayStatus> defaultWeekDays() {
        String[] names = {"S", "M", "T", "W", "T", "F", "S"};
        Calendar today = Calendar.getInstance();
        Calendar sunday = (Calendar) today.clone();
        sunday.add(Calendar.DAY_OF_MONTH, -(today.get(Calendar.DAY_OF_WEEK) - 1));
        List<ProgressModels.DayStatus> out = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            Calendar d = (Calendar) sunday.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            boolean isToday = d.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH)
                    && d.get(Calendar.MONTH) == today.get(Calendar.MONTH);
            out.add(new ProgressModels.DayStatus(names[i], String.valueOf(d.get(Calendar.DAY_OF_MONTH)), false, isToday));
        }
        return out;
    }

    /** Called by the host when the tab is selected (Flutter's ProgressScreenState.fetchDashboard). */
    public void fetchDashboard() {
        if (!isAdded()) return;
        ApiClient.get().get(ApiConstants.PROGRESS_DASHBOARD, null, r -> {
            if (!isAdded()) return;
            refresh.setRefreshing(false);
            JsonObject d = r.isOk() && r.data != null && r.data.isJsonObject() ? r.data.getAsJsonObject() : new JsonObject();
            JsonObject stats = obj(d, "stats"), charts = obj(d, "charts");

            chartsLocked = d.has("chartsLocked") && !d.get("chartsLocked").isJsonNull() && d.get("chartsLocked").getAsBoolean();
            List<ProgressModels.DayStatus> days = new ArrayList<>();
            if (d.has("weekDays") && d.get("weekDays").isJsonArray())
                for (JsonElement e : d.getAsJsonArray("weekDays")) if (e.isJsonObject()) days.add(ProgressModels.DayStatus.fromJson(e.getAsJsonObject()));
            weekDays = days.isEmpty() ? defaultWeekDays() : days;

            workout = stats.has("workout") && stats.get("workout").isJsonObject()
                    ? ProgressModels.Stat.fromJson(stats.getAsJsonObject("workout")) : new ProgressModels.Stat("Workout", "min", "0", "0");
            calories = stats.has("calories") && stats.get("calories").isJsonObject()
                    ? ProgressModels.Stat.fromJson(stats.getAsJsonObject("calories")) : new ProgressModels.Stat("Calories", "cal", "0", "0");
            weight = stats.has("weight") && stats.get("weight").isJsonObject()
                    ? ProgressModels.Stat.fromJson(stats.getAsJsonObject("weight")) : new ProgressModels.Stat("Weight", "lbs", "0", "0");

            if (stats.has("steps") && stats.get("steps").isJsonObject()) {
                JsonObject s = stats.getAsJsonObject("steps");
                int srvSteps = intOf(s, "currentSteps", 0);
                StepCounterManager.mergeServerSteps(srvSteps);
                currentSteps = Math.max(srvSteps, StepCounterManager.getTodaySteps());
                targetSteps = StepCounterManager.getGoal();
            } else {
                currentSteps = StepCounterManager.getTodaySteps();
                targetSteps = StepCounterManager.getGoal();
            }

            workoutChart = charts.has("workoutChart") && charts.get("workoutChart").isJsonObject()
                    ? ProgressModels.Chart.fromJson(charts.getAsJsonObject("workoutChart")) : ProgressModels.Chart.empty("Workout", "0 min");
            calorieChart = charts.has("calorieChart") && charts.get("calorieChart").isJsonObject()
                    ? ProgressModels.Chart.fromJson(charts.getAsJsonObject("calorieChart")) : ProgressModels.Chart.empty("Calories", "0 Calories");
            render();
        });
    }

    private static JsonObject obj(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonObject() ? o.getAsJsonObject(k) : new JsonObject();
    }

    private static int intOf(JsonObject o, String k, int def) {
        if (!o.has(k) || o.get(k).isJsonNull()) return def;
        try { return o.get(k).getAsInt(); } catch (Exception e) {
            try { return Integer.parseInt(o.get(k).getAsString()); } catch (Exception e2) { return def; }
        }
    }

    // ------------------------------------------------------------------ rendering

    private void onStepsTapped() {
        Context c = requireContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !StepCounterManager.hasPermission(c)) {
            activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION);
            return;
        }
        showStepsSheet();
    }

    private void showStepsSheet() {
        Context c = requireContext();
        BottomSheetDialog dialog = new BottomSheetDialog(c);
        LinearLayout sheet = new LinearLayout(c);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF161619);
        float rad = Kit.dp(c, 26);
        bg.setCornerRadii(new float[]{rad, rad, rad, rad, 0, 0, 0, 0});
        sheet.setBackground(bg);
        sheet.setPadding(Kit.dp(c, 20), Kit.dp(c, 22), Kit.dp(c, 20), Kit.dp(c, 28));

        boolean liveActive = StepCounterManager.hasPermission(c) && StepCounterManager.hasHardwareSensor(c);
        TextView statusPill = Kit.text(c, liveActive ? "● Live Step Sensor Active" : "● Manual Step Logging Mode",
                11, 800, liveActive ? Kit.LIME : 0xCCFFFFFF);
        statusPill.setBackground(Kit.rounded(c, liveActive ? 0x1FA3D223 : 0xFF232328, 12, 1, liveActive ? 0x55A3D223 : 0x1FFFFFFF));
        statusPill.setPadding(Kit.dp(c, 10), Kit.dp(c, 4), Kit.dp(c, 10), Kit.dp(c, 4));
        sheet.addView(statusPill, Kit.lp(c, -2, -2, 0, 0, 0, 12));

        TextView countTv = Kit.text(c, currentSteps + " / " + targetSteps + " steps", 22, 800, 0xFFFFFFFF);
        sheet.addView(countTv);
        TextView kcalTv = Kit.text(c, "~" + Math.round(currentSteps * 0.04f) + " kcal burned walking today", 13, 500, 0x8AFFFFFF);
        sheet.addView(kcalTv, Kit.lp(c, -2, -2, 0, 4, 0, 18));

        sheet.addView(Kit.text(c, "Daily Step Goal", 14, 700, 0xFFFFFFFF), Kit.lp(c, -2, -2, 0, 0, 0, 10));
        LinearLayout goalsRow = new LinearLayout(c);
        int[] goals = {4000, 6000, 8000, 10000};
        TextView[] goalChips = new TextView[goals.length];
        for (int i = 0; i < goals.length; i++) {
            final int g = goals[i];
            boolean sel = g == targetSteps;
            TextView chip = Kit.text(c, (g / 1000) + "k", 13, 800, sel ? 0xFF141416 : 0xCCFFFFFF);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Kit.rounded(c, sel ? Kit.LIME : 0xFF232328, 14, 1, sel ? Kit.LIME : 0x1FFFFFFF));
            chip.setPadding(0, Kit.dp(c, 10), 0, Kit.dp(c, 10));
            chip.setOnClickListener(v -> {
                StepCounterManager.setGoal(g);
                targetSteps = g;
                countTv.setText(currentSteps + " / " + targetSteps + " steps");
                for (int j = 0; j < goals.length; j++) {
                    boolean active = goals[j] == targetSteps;
                    goalChips[j].setBackground(Kit.rounded(c, active ? Kit.LIME : 0xFF232328, 14, 1, active ? Kit.LIME : 0x1FFFFFFF));
                    goalChips[j].setTextColor(active ? 0xFF141416 : 0xCCFFFFFF);
                }
                render();
            });
            goalChips[i] = chip;
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i < goals.length - 1) glp.setMarginEnd(Kit.dp(c, 8));
            goalsRow.addView(chip, glp);
        }
        sheet.addView(goalsRow, Kit.lp(c, -1, -2, 0, 0, 0, 18));

        sheet.addView(Kit.text(c, "Quick Add Steps", 14, 700, 0xFFFFFFFF), Kit.lp(c, -2, -2, 0, 0, 0, 10));
        LinearLayout addRow = new LinearLayout(c);
        int[] adds = {500, 1000};
        for (int i = 0; i < adds.length; i++) {
            final int delta = adds[i];
            TextView btn = Kit.text(c, "+" + delta + " Steps", 13.5f, 800, Kit.LIME);
            btn.setGravity(Gravity.CENTER);
            btn.setBackground(Kit.rounded(c, 0xFF1F2910, 16, 1, 0x66A3D223));
            btn.setPadding(0, Kit.dp(c, 12), 0, Kit.dp(c, 12));
            btn.setOnClickListener(v -> {
                currentSteps = StepCounterManager.addManualSteps(delta);
                countTv.setText(currentSteps + " / " + targetSteps + " steps");
                kcalTv.setText("~" + Math.round(currentSteps * 0.04f) + " kcal burned walking today");
                render();
            });
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i == 0) alp.setMarginEnd(Kit.dp(c, 10));
            addRow.addView(btn, alp);
        }
        sheet.addView(addRow, Kit.lp(c, -1, -2, 0, 0, 0, 18));

        TextView done = Kit.text(c, "Done", 15, 800, 0xFF141416);
        done.setGravity(Gravity.CENTER);
        done.setBackground(Kit.rounded(c, Kit.LIME, 25));
        done.setOnClickListener(v -> dialog.dismiss());
        sheet.addView(done, new LinearLayout.LayoutParams(-1, Kit.dp(c, 50)));

        dialog.setContentView(sheet);
        View s = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (s != null) s.setBackgroundColor(0x00000000);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.show();
    }

    private void openDetail(boolean history) {
        Intent i = new Intent(requireContext(), ProgressDetailActivity.class);
        i.putExtra(ProgressDetailActivity.EXTRA_HISTORY, history);
        startActivity(i);
    }

    private void unlockCharts(View v) {
        GoPremiumActivity.open(requireContext());
    }

    private android.widget.FrameLayout adSlot;

    private void render() {
        Context c = requireContext();
        content.removeAllViews();

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Kit.text(c, Tr.t("progress_title"), 26, 800, 0xFFFFFFFF));
        content.addView(top, new LinearLayout.LayoutParams(-1, -2));

        content.addView(ProgressCards.weeklyCalendar(c, weekDays, v -> openDetail(true)), Kit.lp(c, -1, -2, 0, 18, 0, 0));

        LinearLayout row1 = new LinearLayout(c);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.addView(ProgressCards.statCard(c, workout, v -> openDetail(false)), new LinearLayout.LayoutParams(0, -2, 1f));
        row1.addView(ProgressCards.statCard(c, calories, v -> openDetail(false)), Kit.lp(c, 0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) row1.getChildAt(1).getLayoutParams()).weight = 1f;
        content.addView(row1, Kit.lp(c, -1, -2, 0, 14, 0, 0));

        LinearLayout row2 = new LinearLayout(c);
        row2.setGravity(Gravity.CENTER_VERTICAL);
        row2.addView(ProgressCards.statCard(c, weight, v -> openDetail(false)), new LinearLayout.LayoutParams(0, -2, 1f));
        row2.addView(ProgressCards.stepsCard(c, currentSteps, targetSteps, v -> onStepsTapped()), Kit.lp(c, 0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) row2.getChildAt(1).getLayoutParams()).weight = 1f;
        content.addView(row2, Kit.lp(c, -1, -2, 0, 12, 0, 0));

        adSlot = com.strongly.strongly.ads.Ads.nativeSlot(requireActivity(), adSlot);
        content.addView(adSlot, Kit.lp(c, -1, -2, 0, 14, 0, 0));

        content.addView(ProgressCards.premiumLock(c, ProgressCards.barChart(c, workoutChart, v -> openDetail(false)),
                chartsLocked, this::unlockCharts), Kit.lp(c, -1, -2, 0, 14, 0, 0));
        content.addView(ProgressCards.premiumLock(c, ProgressCards.barChart(c, calorieChart, v -> openDetail(false)),
                chartsLocked, this::unlockCharts), Kit.lp(c, -1, -2, 0, 14, 0, 0));
    }
}
