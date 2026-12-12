package com.strongly.strongly.ui;

import android.Manifest;
import android.content.Intent;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.PaintDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.strongly.strongly.R;
import com.strongly.strongly.model.CategoryWorkoutItem;
import com.strongly.strongly.model.CustomRoutine;
import com.strongly.strongly.model.WorkoutCategory;
import com.strongly.strongly.model.WorkoutItem;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;
import com.strongly.strongly.util.FavoritesManager;
import com.strongly.strongly.util.ReminderScheduler;
import com.strongly.strongly.util.RoutineManager;
import com.strongly.strongly.util.Session;
import com.strongly.strongly.util.Tr;

import java.util.ArrayList;
import java.util.List;

/** Home tab: greeting, featured workout, quick categories, recommended workouts. */
public class HomeFragment extends Fragment {
    private static final int LIME = 0xFFA3D223;

    private SwipeRefreshLayout refresh;
    private LinearLayout content;

    private WorkoutItem featured;
    private List<WorkoutCategory> categories = new ArrayList<>();
    private List<WorkoutItem> recommended = new ArrayList<>();
    private String selectedCategoryId = "";
    private boolean loading = true;
    private String loadedLanguage;
    private int pendingReminderHour = 7;
    private int pendingReminderMinute = 0;

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!isAdded()) return;
                ReminderSheet.handlePermissionResult(requireContext(), granted,
                        pendingReminderHour, pendingReminderMinute, this::render);
            });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        refresh = new SwipeRefreshLayout(requireContext());
        refresh.setColorSchemeColors(LIME);
        refresh.setProgressBackgroundColorSchemeColor(0xFF1E293B);
        ScrollView scroll = new ScrollView(requireContext());
        scroll.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(requireContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(10), 0, dp(10));
        scroll.addView(content, new ViewGroup.LayoutParams(-1, -2));
        refresh.addView(scroll);
        refresh.setOnRefreshListener(this::fetch);
        loadedLanguage = Session.language();
        loadFallbackData();
        loading = false;
        render();
        fetch();
        return refresh;
    }

    private void loadFallbackData() {
        if (featured == null) {
            featured = new WorkoutItem("full_body_burn", "Full Body\nBurn", "30 MIN", "280 KCAL", "BEGINNER",
                    "assets/images/featured_workout.jpg", true);
        }
        if (categories.isEmpty()) {
            categories.add(new WorkoutCategory("home_workout", "Home Workout", Icons.HOME_ROUNDED));
            categories.add(new WorkoutCategory("gym_workout", "Gym Workout", Icons.FITNESS_CENTER_ROUNDED));
            categories.add(new WorkoutCategory("fat_burn", "Fat Burn", Icons.FIRE_ROUNDED));
            categories.add(new WorkoutCategory("strength", "Strength", Icons.BOLT_ROUNDED));
            categories.add(new WorkoutCategory("yoga", "Yoga", Icons.SELF_IMPROVEMENT_ROUNDED));
            selectedCategoryId = "home_workout";
        }
        if (recommended.isEmpty()) {
            recommended.add(new WorkoutItem("fat_burn_20", "20 MIN FAT BURN", "20 min", "210 kcal", "BEGINNER",
                    "assets/images/workout_fat_burn.jpg", false));
            recommended.add(new WorkoutItem("abs_and_core", "ABS & CORE", "15 min", "150 kcal", "BEGINNER",
                    "assets/images/workout_abs_core.jpg", false));
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            render();
            if (loadedLanguage != null && !loadedLanguage.equals(Session.language())) {
                loadedLanguage = Session.language();
                fetch();
            }
        }
    }
    public void onResume() {
        super.onResume();
        render();
        // Flutter re-fetches when the language changes
        if (loadedLanguage != null && !loadedLanguage.equals(Session.language())) {
            loadedLanguage = Session.language();
            fetch();
        }
    }

    private int dp(float v) { return UiUtil.dp(requireContext(), v); }

    // ------------------------------------------------------------------ data

    private void fetch() {
        ApiClient.get().get(ApiConstants.HOME_FEED, null, r -> {
            if (!isAdded()) return;
            refresh.setRefreshing(false);
            if (r.isOk() && r.data != null && r.data.isJsonObject()) {
                JsonObject d = r.data.getAsJsonObject();
                WorkoutItem f = d.has("featuredWorkout") && d.get("featuredWorkout").isJsonObject()
                        ? WorkoutItem.fromJson(d.getAsJsonObject("featuredWorkout")) : null;
                if (f != null) featured = f;

                List<WorkoutCategory> cats = new ArrayList<>();
                if (d.has("categories") && d.get("categories").isJsonArray()) {
                    for (JsonElement e : d.getAsJsonArray("categories"))
                        if (e.isJsonObject()) cats.add(WorkoutCategory.fromJson(e.getAsJsonObject()));
                }
                if (!cats.isEmpty()) {
                    categories = cats;
                    if (selectedCategoryId.isEmpty()) selectedCategoryId = categories.get(0).id;
                }

                List<WorkoutItem> recs = new ArrayList<>();
                if (d.has("recommendedWorkouts") && d.get("recommendedWorkouts").isJsonArray()) {
                    JsonArray a = d.getAsJsonArray("recommendedWorkouts");
                    for (JsonElement e : a) if (e.isJsonObject()) recs.add(WorkoutItem.fromJson(e.getAsJsonObject()));
                }
                if (!recs.isEmpty()) recommended = recs;
            } else {
                if (featured == null && categories.isEmpty() && recommended.isEmpty()) {
                    loadFallbackData();
                }
            }
            loading = false;
            render();
        });
    }

    // ------------------------------------------------------------------ rendering

    private TextView text(String s, float sp, int weight, int color) {
        TextView t = new TextView(requireContext());
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        UiUtil.weight(t, weight);
        return t;
    }

    private LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    // Slots are kept between renders so rebuilding the list never requests the same ads again.
    private final java.util.List<FrameLayout> adSlots = new java.util.ArrayList<>();
    private int adIndex;

    private void addNativeAd(int top) {
        FrameLayout existing = adIndex < adSlots.size() ? adSlots.get(adIndex) : null;
        FrameLayout slot = com.strongly.strongly.ads.Ads.nativeSlot(requireActivity(), existing);
        if (existing == null) adSlots.add(slot);
        adIndex++;
        content.addView(slot, lp(-1, -2, 20, top, 20, 14));
    }

    private void render() {
        content.removeAllViews();
        adIndex = 0;
        boolean empty = featured == null && categories.isEmpty() && recommended.isEmpty();

        LinearLayout topBar = new LinearLayout(requireContext());
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = new TextView(requireContext());
        logo.setText("STRONGLY");
        logo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lozange_no_commercial));
        logo.setTextColor(LIME);
        logo.setTextSize(24);
        logo.setLetterSpacing(-0.05f);
        topBar.addView(logo, new LinearLayout.LayoutParams(0, -2, 1f));

        if (!ReminderScheduler.isEnabled()) {
            LinearLayout remPill = new LinearLayout(requireContext());
            remPill.setGravity(Gravity.CENTER_VERTICAL);
            remPill.setBackground(Kit.rounded(requireContext(), 0xFF1A2210, 18, 1, 0x66A3D223));
            remPill.setPadding(dp(11), dp(6), dp(12), dp(6));
            remPill.addView(Icons.view(requireContext(), Icons.ACCESS_TIME_ROUNDED, 14, LIME));
            remPill.addView(text("Set Reminder", 11.5f, 700, LIME), lp(-2, -2, 5, 0, 0, 0));
            remPill.setOnClickListener(v -> ReminderSheet.show(requireContext(), true, (h, m) -> {
                pendingReminderHour = h;
                pendingReminderMinute = m;
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }, this::render));
            topBar.addView(remPill);
        }
        content.addView(topBar, lp(-1, -2, 20, 0, 20, 0));

        String name = Session.userName() != null ? Session.userName() : "Alex";
        LinearLayout greet = new LinearLayout(requireContext());
        greet.setOrientation(LinearLayout.VERTICAL);
        greet.addView(text(Tr.t("good_morning") + ", " + name + " 👋", 24, 800, 0xFFFFFFFF));
        greet.addView(text(Tr.t("ready_to_sweat"), 14, 400, 0x99FFFFFF), lp(-2, -2, 0, 4, 0, 0));
        content.addView(greet, lp(-1, -2, 20, 16, 20, 0));

        content.addView(streakCard(), lp(-1, -2, 20, 14, 20, 0));
        content.addView(bentoQuickHub(), lp(-1, -2, 20, 12, 20, 0));

        View gap = new View(requireContext());
        content.addView(gap, lp(-1, dp(18), 0, 0, 0, 0));

        if (loading && empty) {
            ProgressBar pb = new ProgressBar(requireContext());
            pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(LIME));
            FrameLayout w = new FrameLayout(requireContext());
            w.addView(pb, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER));
            content.addView(w, lp(-1, -2, 0, 40, 0, 40));
        } else if (empty) {
            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.addView(Icons.view(requireContext(), Icons.FITNESS_CENTER_ROUNDED, 56, 0x3DFFFFFF));
            col.addView(text("No Workouts Found", 18, 700, 0xFFFFFFFF), lp(-2, -2, 0, 16, 0, 0));
            TextView d = text("The database is currently empty. Run database seed or add workouts from the backend to display them here.",
                    13, 400, 0x8AFFFFFF);
            d.setGravity(Gravity.CENTER);
            col.addView(d, lp(-2, -2, 0, 8, 0, 0));
            content.addView(col, lp(-1, -2, 24, 40, 24, 40));
        }

        if (featured != null) {
            content.addView(featuredCard(featured), lp(-1, -2, 20, 0, 20, 0));
            addNativeAd(18); // right under the featured workout
        }

        if (!categories.isEmpty()) {
            content.addView(categoriesSection(), lp(-1, -2, 0, 24, 0, 0));
            addNativeAd(18); // under the categories
        }

        if (!recommended.isEmpty()) {
            LinearLayout header = new LinearLayout(requireContext());
            header.setGravity(Gravity.CENTER_VERTICAL);
            TextView h = text(Tr.t("recommended_for_you"), 18, 700, 0xFFFFFFFF);
            h.setSingleLine();
            h.setEllipsize(android.text.TextUtils.TruncateAt.END);
            header.addView(h, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView all = text(Tr.t("see_all"), 13, 600, LIME);
            all.setPadding(dp(4), dp(4), dp(4), dp(4));
            all.setOnClickListener(v -> openCategories(null));
            header.addView(all);
            content.addView(header, lp(-1, -2, 20, 24, 20, 14));

            int n = 0;
            for (WorkoutItem w : recommended) {
                content.addView(recommendedCard(w), lp(-1, -2, 20, 0, 20, 14));
                // a native ad after the 2nd workout, then after every 3 more (and at the end of a short list)
                if (++n == 2 || (n > 2 && (n - 2) % 3 == 0) || (n == recommended.size() && n < 2)) addNativeAd(0);
            }
        }
        content.addView(new View(requireContext()), lp(-1, dp(10), 0, 0, 0, 0));
    }

    private View streakCard() {
        int streak = com.strongly.strongly.util.StreakManager.currentStreak();
        boolean doneToday = com.strongly.strongly.util.StreakManager.isCompletedToday();
        boolean[] week = com.strongly.strongly.util.StreakManager.currentWeekStatuses();

        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(Kit.rounded(requireContext(), 0xFF161619, 18, 1, doneToday ? 0x55A3D223 : 0x14FFFFFF));

        FrameLayout fireBox = new FrameLayout(requireContext());
        fireBox.setBackground(Kit.rounded(requireContext(), doneToday ? 0x26A3D223 : 0x14FFFFFF, 14));
        fireBox.addView(Icons.view(requireContext(), Icons.FIRE_ROUNDED, 22, doneToday ? LIME : 0x8AFFFFFF),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        card.addView(fireBox, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout info = new LinearLayout(requireContext());
        info.setOrientation(LinearLayout.VERTICAL);
        String title = streak > 0
                ? streak + (streak == 1 ? " Day Streak" : " Days Streak")
                : "Start Your Streak";
        String sub = doneToday
                ? "Today's workout completed!"
                : (streak > 0 ? "Train today to keep it alive" : "Complete 1 workout today");
        info.addView(text(title, 15, 800, 0xFFFFFFFF));
        info.addView(text(sub, 12, 400, doneToday ? LIME : 0x8AFFFFFF), lp(-2, -2, 0, 2, 0, 0));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, -2, 1f);
        ilp.setMarginStart(dp(12));
        card.addView(info, ilp);

        LinearLayout dots = new LinearLayout(requireContext());
        dots.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"S", "M", "T", "W", "T", "F", "S"};
        for (int i = 0; i < 7; i++) {
            LinearLayout dayCol = new LinearLayout(requireContext());
            dayCol.setOrientation(LinearLayout.VERTICAL);
            dayCol.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView lbl = text(labels[i], 9, 600, week[i] ? LIME : 0x66FFFFFF);
            dayCol.addView(lbl);
            View dot = new View(requireContext());
            dot.setBackground(Kit.rounded(requireContext(), week[i] ? LIME : 0xFF28282D, 4));
            dayCol.addView(dot, lp(-1, -1, 0, 4, 0, 0));
            dot.getLayoutParams().width = dp(8);
            dot.getLayoutParams().height = dp(8);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) dlp.setMarginStart(dp(4));
            dots.addView(dayCol, dlp);
        }
        card.addView(dots);
        return card;
    }

    private View bentoQuickHub() {
        List<CustomRoutine> routines = RoutineManager.getAll();
        List<CategoryWorkoutItem> saved = FavoritesManager.getAll();

        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);

        // Left Bento: My Routines
        LinearLayout left = new LinearLayout(requireContext());
        left.setOrientation(LinearLayout.VERTICAL);
        left.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable leftBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF1A2210, 0xFF161619}
        );
        leftBg.setCornerRadius(dp(18));
        leftBg.setStroke(dp(1), 0x44A3D223);
        left.setBackground(leftBg);

        LinearLayout lTop = new LinearLayout(requireContext());
        lTop.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout lIcon = new FrameLayout(requireContext());
        lIcon.setBackground(Kit.rounded(requireContext(), 0x26A3D223, 10));
        lIcon.addView(Icons.view(requireContext(), Icons.FITNESS_CENTER_ROUNDED, 18, LIME),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        lTop.addView(lIcon, new LinearLayout.LayoutParams(dp(34), dp(34)));
        lTop.addView(new View(requireContext()), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView lPill = text(routines.isEmpty() ? "+ Create" : "Open", 11, 800, 0xFF141416);
        lPill.setBackground(Kit.rounded(requireContext(), LIME, 10));
        lPill.setPadding(dp(9), dp(4), dp(9), dp(4));
        lTop.addView(lPill);
        left.addView(lTop);

        left.addView(text("My Routines", 15, 800, 0xFFFFFFFF), lp(-2, -2, 0, 12, 0, 2));
        String rSub = routines.isEmpty()
                ? "Build your own (1 free)"
                : routines.size() + (routines.size() == 1 ? " Custom Routine" : " Custom Routines");
        left.addView(text(rSub, 11.5f, 500, 0x8AFFFFFF));
        left.setOnClickListener(v -> startActivity(new Intent(requireContext(), MyRoutinesActivity.class)));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, -2, 1f);
        llp.setMarginEnd(dp(10));
        row.addView(left, llp);

        // Right Bento: Favorites
        LinearLayout right = new LinearLayout(requireContext());
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(dp(14), dp(14), dp(14), dp(14));
        right.setBackground(Kit.rounded(requireContext(), 0xFF161619, 18, 1, 0x1AFFFFFF));

        LinearLayout rTop = new LinearLayout(requireContext());
        rTop.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout rIcon = new FrameLayout(requireContext());
        rIcon.setBackground(Kit.rounded(requireContext(), 0x26A3D223, 10));
        rIcon.addView(Icons.view(requireContext(), Icons.FAVORITE_ROUNDED, 18, LIME),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        rTop.addView(rIcon, new LinearLayout.LayoutParams(dp(34), dp(34)));
        rTop.addView(new View(requireContext()), new LinearLayout.LayoutParams(0, 1, 1f));
        rTop.addView(Icons.view(requireContext(), Icons.CHEVRON_RIGHT_ROUNDED, 18, 0x66FFFFFF));
        right.addView(rTop);

        right.addView(text("Favorites", 15, 800, 0xFFFFFFFF), lp(-2, -2, 0, 12, 0, 2));
        String fSub = saved.isEmpty()
                ? "Tap ♥ to save"
                : saved.size() + (saved.size() == 1 ? " Saved Workout" : " Saved Workouts");
        right.addView(text(fSub, 11.5f, 500, saved.isEmpty() ? 0x8AFFFFFF : LIME));
        right.setOnClickListener(v -> startActivity(new Intent(requireContext(), FavoritesActivity.class)));
        row.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));

        return row;
    }

    private GradientDrawable borderGradient(float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFA3D223, 0x00A3D223});
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private View badge(Integer icon, String label) {
        LinearLayout b = new LinearLayout(requireContext());
        b.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x8C000000);
        bg.setCornerRadius(dp(16));
        bg.setStroke(Math.max(1, dp(0.8f)), 0x2EFFFFFF);
        b.setBackground(bg);
        b.setPadding(dp(10), dp(5), dp(10), dp(5));
        if (icon != null) {
            b.addView(Icons.view(requireContext(), icon, 12, 0xFFFFFFFF));
        }
        TextView t = text(label, 11, 700, 0xFFFFFFFF);
        t.setLetterSpacing(0.055f);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        if (icon != null) tp.setMarginStart(dp(4));
        b.addView(t, tp);
        return b;
    }

    private View featuredCard(WorkoutItem w) {
        FrameLayout outer = new FrameLayout(requireContext());
        outer.setPadding(dp(1), dp(1), dp(1), dp(1));
        outer.setBackground(borderGradient(24));

        FrameLayout inner = new FrameLayout(requireContext());
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(0xFF1B1B1D);
        fill.setCornerRadius(dp(23));
        inner.setBackground(fill);
        inner.setClipToOutline(true);
        outer.addView(inner, new FrameLayout.LayoutParams(-1, dp(330)));

        TopCropImageView img = new TopCropImageView(requireContext());
        ImageLoader.load(img, w.imagePath, 0xFF1E2616);
        inner.addView(img, new FrameLayout.LayoutParams(-1, -1));

        View overlay = new View(requireContext());
        PaintDrawable shade = new PaintDrawable();
        shade.setShape(new android.graphics.drawable.shapes.RectShape());
        shade.setShaderFactory(new ShapeDrawable.ShaderFactory() {
            @Override public Shader resize(int width, int height) {
                return new LinearGradient(0, 0, 0, height, new int[]{0x59000000, 0x26000000, 0xE6000000},
                        new float[]{0f, 0.35f, 0.9f}, Shader.TileMode.CLAMP);
            }
        });
        overlay.setBackground(shade);
        inner.addView(overlay, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(18), dp(18), dp(18));
        inner.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout badges = new LinearLayout(requireContext());
        if (w.level != null) badges.addView(badge(null, w.level), lp(-2, -2, 0, 0, 8, 0));
        badges.addView(badge(Icons.TIMER_OUTLINED, w.duration), lp(-2, -2, 0, 0, 8, 0));
        badges.addView(badge(Icons.FIRE_OUTLINED, w.calories));
        col.addView(badges);

        View spacer = new View(requireContext());
        col.addView(spacer, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView title = text(w.title, 34, 900, 0xFFFFFFFF);
        title.setLetterSpacing(-0.015f);
        title.setLineSpacing(0, 0.86f);
        col.addView(title);

        LinearLayout btn = new LinearLayout(requireContext());
        btn.setGravity(Gravity.CENTER);
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(LIME);
        bb.setCornerRadius(dp(24));
        btn.setBackground(bb);
        btn.addView(text("Start Workout", 15, 800, 0xFF000000));
        TextView arrow = Icons.view(requireContext(), Icons.ARROW_FORWARD_ROUNDED, 18, 0xFF000000);
        btn.addView(arrow, lp(-2, -2, 6, 0, 0, 0));
        btn.setOnClickListener(v -> openPlan(w));
        col.addView(btn, lp(-1, dp(48), 0, 16, 0, 0));
        return outer;
    }

    private View categoriesSection() {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(requireContext());
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView h = text(Tr.t("quick_categories"), 18, 700, 0xFFFFFFFF);
        h.setSingleLine();
        h.setEllipsize(android.text.TextUtils.TruncateAt.END);
        header.addView(h, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView all = text(Tr.t("see_all"), 13, 600, LIME);
        all.setPadding(dp(4), dp(4), dp(4), dp(4));
        all.setOnClickListener(v -> openCategories(null));
        header.addView(all);
        col.addView(header, lp(-1, -2, 20, 0, 20, 14));

        HorizontalScrollView hs = new HorizontalScrollView(requireContext());
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(requireContext());
        row.setPadding(dp(20), 0, dp(20), 0);
        for (WorkoutCategory c : categories) {
            boolean sel = c.id.equals(selectedCategoryId);
            LinearLayout chip = new LinearLayout(requireContext());
            chip.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(sel ? LIME : 0xFF1B1B1D);
            bg.setCornerRadius(dp(24));
            bg.setStroke(dp(1), sel ? LIME : 0x1FFFFFFF);
            chip.setBackground(bg);
            chip.setPadding(dp(16), 0, dp(16), 0);
            chip.addView(Icons.view(requireContext(), c.icon, 16, sel ? 0xFF000000 : 0xB3FFFFFF));
            chip.addView(text(c.name, 13, sel ? 700 : 600, sel ? 0xFF000000 : 0xFFFFFFFF), lp(-2, -2, 8, 0, 0, 0));
            chip.setOnClickListener(v -> {
                selectedCategoryId = c.id;
                render();
                openCategories(c.name);
            });
            row.addView(chip, lp(-2, dp(42), 0, 0, 10, 0));
        }
        hs.addView(row);
        col.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        return col;
    }

    private View recommendedCard(WorkoutItem w) {
        FrameLayout outer = new FrameLayout(requireContext());
        outer.setPadding(dp(1), dp(1), dp(1), dp(1));
        outer.setBackground(borderGradient(20));

        LinearLayout inner = new LinearLayout(requireContext());
        inner.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(0xFF1B1B1D);
        fill.setCornerRadius(dp(19));
        inner.setBackground(fill);
        inner.setClipToOutline(true);
        outer.addView(inner, new FrameLayout.LayoutParams(-1, -2));

        FrameLayout media = new FrameLayout(requireContext());
        ImageView img = new ImageView(requireContext());
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(img, w.imagePath, 0xFF222818);
        media.addView(img, new FrameLayout.LayoutParams(-1, dp(125)));

        boolean isFav = FavoritesManager.isFavorite(w.id);
        TextView heart = Kit.circleIcon(requireContext(), Icons.FAVORITE_ROUNDED, 16, 34,
                isFav ? 0xCC141416 : 0x99141416, isFav ? 0x66A3D223 : 0x26FFFFFF);
        heart.setTextColor(isFav ? LIME : 0xCCFFFFFF);
        heart.setOnClickListener(v -> {
            FavoritesManager.togglePlan(w.id, w.title.replace('\n', ' '), w.imagePath, w.duration);
            render();
        });
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.TOP | Gravity.END);
        hp.setMargins(0, dp(10), dp(10), 0);
        media.addView(heart, hp);
        inner.addView(media, new LinearLayout.LayoutParams(-1, dp(125)));

        LinearLayout d = new LinearLayout(requireContext());
        d.setOrientation(LinearLayout.VERTICAL);
        d.setPadding(dp(14), dp(14), dp(14), dp(14));
        TextView title = text(w.title, 15, 700, 0xFFFFFFFF);
        title.setLetterSpacing(0.033f);
        d.addView(title);
        LinearLayout meta = new LinearLayout(requireContext());
        meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.addView(Icons.view(requireContext(), Icons.TIMER_OUTLINED, 13, LIME));
        meta.addView(text(w.duration, 12, 500, 0xB3FFFFFF), lp(-2, -2, 4, 0, 0, 0));
        meta.addView(Icons.view(requireContext(), Icons.FIRE_OUTLINED, 13, LIME), lp(-2, -2, 14, 0, 0, 0));
        meta.addView(text(w.calories, 12, 500, 0xB3FFFFFF), lp(-2, -2, 4, 0, 0, 0));
        d.addView(meta, lp(-2, -2, 0, 6, 0, 0));
        inner.addView(d);

        outer.setOnClickListener(v -> openPlan(w));
        return outer;
    }

    // ------------------------------------------------------------------ navigation (targets not ported yet)

    private void openPlan(WorkoutItem w) {
        Intent i = new Intent(requireContext(), PlanDetailActivity.class);
        i.putExtra(PlanDetailActivity.EXTRA_PLAN_ID, w.id);
        i.putExtra(PlanDetailActivity.EXTRA_TITLE, w.title);
        i.putExtra(PlanDetailActivity.EXTRA_HERO, w.imagePath);
        startActivity(i);
    }

    private void openCategories(String initialCategory) {
        Intent i = new Intent(requireContext(), CategoryWorkoutsActivity.class);
        if (initialCategory != null) i.putExtra(CategoryWorkoutsActivity.EXTRA_CATEGORY, initialCategory);
        startActivity(i);
    }
}
