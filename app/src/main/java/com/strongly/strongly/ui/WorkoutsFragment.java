package com.strongly.strongly.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.strongly.strongly.model.CategoryWorkoutItem;
import com.strongly.strongly.model.CustomRoutine;
import com.strongly.strongly.model.ExploreItem;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;
import com.strongly.strongly.util.FavoritesManager;
import com.strongly.strongly.util.RoutineManager;
import com.strongly.strongly.util.Session;
import com.strongly.strongly.util.StreakManager;
import com.strongly.strongly.util.Tr;

import java.util.ArrayList;
import java.util.List;

/** Workouts tab: muscle groups, target focus and "guess you may need" carousels. */
public class WorkoutsFragment extends Fragment {
    private static final int LIME = Kit.LIME;

    private SwipeRefreshLayout refresh;
    private LinearLayout content;
    private List<ExploreItem> row1 = new ArrayList<>(), row2 = new ArrayList<>(), targets = new ArrayList<>(), needs = new ArrayList<>();
    private boolean loading = true;
    private String loadedLanguage;
    private CustomRoutine playingRoutine;

    private final ActivityResultLauncher<Intent> routinePreviewLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (!isAdded()) return;
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null && playingRoutine != null) {
                    int elapsed = result.getData().getIntExtra(ExercisePreviewActivity.EXTRA_ELAPSED, 0);
                    StreakManager.recordToday();
                    Intent summary = new Intent(requireContext(), WorkoutSummaryActivity.class);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_TITLE, playingRoutine.title);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_DAY, 1);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_ELAPSED, elapsed);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_EXERCISES, playingRoutine.exercises.size());
                    startActivity(summary);
                }
            });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        Context c = requireContext();
        refresh = new SwipeRefreshLayout(c);
        refresh.setColorSchemeColors(LIME);
        refresh.setProgressBackgroundColorSchemeColor(0xFF1E293B);
        ScrollView scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, Kit.dp(c, 10), 0, Kit.dp(c, 40));
        scroll.addView(content, new ViewGroup.LayoutParams(-1, -2));
        refresh.addView(scroll);
        refresh.setOnRefreshListener(this::fetch);
        loadedLanguage = Session.language();
        render();
        fetch();
        return refresh;
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) render();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (loadedLanguage != null && !loadedLanguage.equals(Session.language())) {
            loadedLanguage = Session.language();
            fetch();
        } else {
            render();
        }
    }

    private boolean hasData() { return !row1.isEmpty() || !row2.isEmpty() || !targets.isEmpty() || !needs.isEmpty(); }

    private List<ExploreItem> parse(JsonObject d, String key, String count, String img) {
        List<ExploreItem> out = new ArrayList<>();
        if (d.has(key) && d.get(key).isJsonArray()) {
            JsonArray a = d.getAsJsonArray(key);
            for (JsonElement e : a) if (e.isJsonObject()) out.add(ExploreItem.fromJson(e.getAsJsonObject(), count, img));
        }
        return out;
    }

    private void fetch() {
        if (!hasData()) { loading = true; render(); }
        ApiClient.get().get(ApiConstants.EXPLORE_WORKOUTS, null, r -> {
            if (!isAdded()) return;
            refresh.setRefreshing(false);
            if (r.isOk() && r.data != null && r.data.isJsonObject()) {
                JsonObject d = r.data.getAsJsonObject();
                row1 = parse(d, "muscleGroupsRow1", "10 Workouts", "assets/images/muscle_abs.jpg");
                row2 = parse(d, "muscleGroupsRow2", "10 Workouts", "assets/images/muscle_abs.jpg");
                targets = parse(d, "targetFocusList", "10 Workouts", "assets/images/target_lose_weight.jpg");
                needs = parse(d, "guessYouNeedList", "5 Workouts", "assets/images/need_hiit.jpg");
            } else {
                row1 = new ArrayList<>(); row2 = new ArrayList<>(); targets = new ArrayList<>(); needs = new ArrayList<>();
            }
            loading = false;
            render();
        });
    }

    // ------------------------------------------------------------------ rendering

    private void render() {
        Context c = requireContext();
        content.removeAllViews();

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(Kit.text(c, Tr.t("workouts"), 26, 800, 0xFFFFFFFF), new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(circleButton(c, Icons.SEARCH_ROUNDED, v -> startActivity(new Intent(c, WorkoutSearchActivity.class))));
        LinearLayout.LayoutParams second = Kit.lp(c, Kit.dp(c, 44), Kit.dp(c, 44), 10, 0, 0, 0);
        bar.addView(circleButton(c, Icons.TUNE_ROUNDED, v -> openCategory(null)), second);
        content.addView(bar, Kit.lp(c, -1, -2, 20, 0, 20, 0));

        View gap = new View(c);
        content.addView(gap, new LinearLayout.LayoutParams(-1, Kit.dp(c, 22)));

        savedSection(c);
        routinesSection(c);

        boolean has = hasData();
        if (loading && !has) {
            ProgressBar pb = new ProgressBar(c);
            pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(LIME));
            content.addView(Kit.centered(c, pb, 36, 36), Kit.lp(c, -1, -2, 0, 40, 0, 40));
        } else if (!has) {
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.addView(Icons.view(c, Icons.FITNESS_CENTER_ROUNDED, 56, 0x3DFFFFFF));
            col.addView(Kit.text(c, "No Workouts Available", 18, 700, 0xFFFFFFFF), Kit.lp(c, -2, -2, 0, 16, 0, 0));
            TextView d = Kit.text(c, "The database is currently empty. Workouts will appear here once added or seeded into the database.", 13, 400, 0x8AFFFFFF);
            d.setGravity(Gravity.CENTER);
            col.addView(d, Kit.lp(c, -2, -2, 0, 8, 0, 0));
            content.addView(col, Kit.lp(c, -1, -2, 24, 40, 24, 40));
        }

        if (!row1.isEmpty() || !row2.isEmpty()) {
            section(c, Tr.t("muscle_group"));
            LinearLayout rows = new LinearLayout(c);
            rows.setOrientation(LinearLayout.VERTICAL);
            if (!row1.isEmpty()) rows.addView(cardRow(c, row1, 0));
            if (!row2.isEmpty()) rows.addView(cardRow(c, row2, 0), Kit.lp(c, -2, -2, 0, 12, 0, 0));
            content.addView(hScroll(c, rows));
            content.addView(new View(c), new LinearLayout.LayoutParams(-1, Kit.dp(c, 26)));
            adSlot = com.strongly.strongly.ads.Ads.nativeSlot(requireActivity(), adSlot);
            content.addView(adSlot, Kit.lp(c, -1, -2, 20, 0, 20, 26));
        }
        if (!targets.isEmpty()) {
            section(c, Tr.t("focus_on_target"));
            LinearLayout row = new LinearLayout(c);
            for (ExploreItem it : targets) row.addView(targetCard(c, it), Kit.lp(c, -2, -2, 0, 0, 12, 0));
            content.addView(hScroll(c, row));
            content.addView(new View(c), new LinearLayout.LayoutParams(-1, Kit.dp(c, 26)));
        }
        if (!needs.isEmpty()) {
            section(c, Tr.t("guess_you_may_need"));
            LinearLayout row = new LinearLayout(c);
            for (ExploreItem it : needs) row.addView(needCard(c, it), Kit.lp(c, -2, -2, 0, 0, 12, 0));
            content.addView(hScroll(c, row));
        }
    }

    private android.widget.FrameLayout adSlot;

    private void savedSection(Context c) {
        List<CategoryWorkoutItem> saved = FavoritesManager.getAll();
        section(c, "Favorite Workouts");
        if (saved.isEmpty()) {
            LinearLayout empty = new LinearLayout(c);
            empty.setGravity(Gravity.CENTER_VERTICAL);
            empty.setBackground(Kit.rounded(c, 0xFF161619, 16, 1, 0x14FFFFFF));
            empty.setPadding(Kit.dp(c, 16), Kit.dp(c, 14), Kit.dp(c, 16), Kit.dp(c, 14));
            TextView heart = Icons.view(c, Icons.FAVORITE_ROUNDED, 20, LIME);
            empty.addView(heart);
            empty.addView(Kit.text(c, "Tap ♥ on any workout or plan to add it to favorites.", 13, 500, 0x8AFFFFFF),
                    Kit.lp(c, 0, -2, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) empty.getChildAt(1).getLayoutParams()).weight = 1f;
            content.addView(empty, Kit.lp(c, -1, -2, 20, 0, 20, 24));
            return;
        }
        LinearLayout row = new LinearLayout(c);
        for (int i = 0; i < saved.size(); i++) {
            row.addView(savedCard(c, saved.get(i)), Kit.lp(c, Kit.dp(c, 168), -2, 0, 0, i == saved.size() - 1 ? 0 : 12, 0));
        }
        content.addView(hScroll(c, row));
        content.addView(new View(c), new LinearLayout.LayoutParams(-1, Kit.dp(c, 24)));
    }

    private View savedCard(Context c, CategoryWorkoutItem item) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Kit.rounded(c, 0xFF161619, 16, 1, 0x33A3D223));
        card.setPadding(Kit.dp(c, 10), Kit.dp(c, 10), Kit.dp(c, 10), Kit.dp(c, 12));
        card.setOnClickListener(v -> CustomizationSheet.show(requireActivity(), item));

        FrameLayout media = new FrameLayout(c);
        ImageView img = new ImageView(c);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setBackground(Kit.rounded(c, 0xFF1B1B1D, 12));
        img.setClipToOutline(true);
        ImageLoader.load(img, item.imagePath, 0xFF1B1B1D);
        media.addView(img, new FrameLayout.LayoutParams(-1, Kit.dp(c, 96)));

        TextView heart = Kit.circleIcon(c, Icons.FAVORITE_ROUNDED, 15, 30, 0xCC141416, 0x55A3D223);
        heart.setTextColor(LIME);
        heart.setOnClickListener(v -> {
            FavoritesManager.toggle(item);
            render();
        });
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(Kit.dp(c, 30), Kit.dp(c, 30), Gravity.TOP | Gravity.END);
        hp.setMargins(0, Kit.dp(c, 6), Kit.dp(c, 6), 0);
        media.addView(heart, hp);
        card.addView(media, new LinearLayout.LayoutParams(-1, Kit.dp(c, 96)));

        TextView title = Kit.text(c, item.title, 14, 700, 0xFFFFFFFF);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(title, Kit.lp(c, -1, -2, 2, 10, 2, 2));
        card.addView(Kit.text(c, item.duration, 12, 500, LIME), Kit.lp(c, -1, -2, 2, 0, 2, 0));
        return card;
    }

    private void routinesSection(Context c) {
        List<CustomRoutine> routines = RoutineManager.getAll();
        boolean canAdd = RoutineManager.canCreateNew();

        LinearLayout header = new LinearLayout(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(Kit.text(c, "My Routines", 18, 700, 0xFFFFFFFF), new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout createBtn = new LinearLayout(c);
        createBtn.setGravity(Gravity.CENTER_VERTICAL);
        createBtn.setBackground(Kit.rounded(c, canAdd ? LIME : 0xFF1F2910, 14, 1, LIME));
        createBtn.setPadding(Kit.dp(c, 12), Kit.dp(c, 6), Kit.dp(c, 12), Kit.dp(c, 6));
        if (!canAdd) {
            createBtn.addView(Icons.view(c, Icons.LOCK_ROUNDED, 13, LIME), Kit.lp(c, -2, -2, 0, 0, 4, 0));
        }
        createBtn.addView(Kit.text(c, "+ Create", 12, 800, canAdd ? 0xFF141416 : LIME));
        createBtn.setOnClickListener(v -> openCreateRoutine(null));
        header.addView(createBtn);
        content.addView(header, Kit.lp(c, -1, -2, 20, 0, 20, 14));

        if (routines.isEmpty()) {
            LinearLayout empty = new LinearLayout(c);
            empty.setGravity(Gravity.CENTER_VERTICAL);
            empty.setBackground(Kit.rounded(c, 0xFF161619, 16, 1, 0x14FFFFFF));
            empty.setPadding(Kit.dp(c, 16), Kit.dp(c, 14), Kit.dp(c, 16), Kit.dp(c, 14));
            empty.addView(Icons.view(c, Icons.FITNESS_CENTER_ROUNDED, 22, LIME));
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(Kit.text(c, "Create Your Own Routine", 14, 700, 0xFFFFFFFF));
            col.addView(Kit.text(c, "Pick exercises & train your way (1 free)", 12, 400, 0x8AFFFFFF));
            empty.addView(col, Kit.lp(c, 0, -2, 12, 0, 8, 0));
            ((LinearLayout.LayoutParams) empty.getChildAt(1).getLayoutParams()).weight = 1f;
            empty.addView(Icons.view(c, Icons.CHEVRON_RIGHT_ROUNDED, 20, 0x61FFFFFF));
            empty.setOnClickListener(v -> openCreateRoutine(null));
            content.addView(empty, Kit.lp(c, -1, -2, 20, 0, 20, 24));
            return;
        }

        LinearLayout row = new LinearLayout(c);
        for (int i = 0; i < routines.size(); i++) {
            row.addView(routineCard(c, routines.get(i)),
                    Kit.lp(c, Kit.dp(c, 224), -2, 0, 0, i == routines.size() - 1 ? 0 : 12, 0));
        }
        content.addView(hScroll(c, row));
        content.addView(new View(c), new LinearLayout.LayoutParams(-1, Kit.dp(c, 24)));
    }

    private View routineCard(Context c, CustomRoutine r) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Kit.rounded(c, 0xFF161619, 18, 1, 0x33A3D223));
        card.setPadding(Kit.dp(c, 14), Kit.dp(c, 14), Kit.dp(c, 14), Kit.dp(c, 14));

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = Kit.text(c, "CUSTOM", 10, 800, 0xFF141416);
        badge.setBackground(Kit.rounded(c, LIME, 8));
        badge.setPadding(Kit.dp(c, 7), Kit.dp(c, 3), Kit.dp(c, 7), Kit.dp(c, 3));
        top.addView(badge);
        top.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView delBtn = Kit.circleIcon(c, Icons.DELETE_FOREVER_ROUNDED, 16, 30, 0xFF232328, 0x14FFFFFF);
        delBtn.setTextColor(0xFFFF6B6B);
        delBtn.setOnClickListener(v -> Dialogs.danger(c, Icons.DELETE_FOREVER_ROUNDED, "Delete Routine",
                "Delete \"" + r.title + "\"?", "Delete", () -> {
                    RoutineManager.delete(r.id);
                    render();
                }));
        top.addView(delBtn);
        card.addView(top);

        TextView title = Kit.text(c, r.title, 16, 800, 0xFFFFFFFF);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(title, Kit.lp(c, -1, -2, 0, 10, 0, 4));
        card.addView(Kit.text(c, r.exercises.size() + " exercises • ~" + r.estimatedMinutes() + " min", 12, 500, 0x8AFFFFFF));

        LinearLayout actions = new LinearLayout(c);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView playBtn = Kit.text(c, "Start", 13, 800, 0xFF141416);
        playBtn.setGravity(Gravity.CENTER);
        playBtn.setBackground(Kit.rounded(c, LIME, 14));
        playBtn.setPadding(0, Kit.dp(c, 8), 0, Kit.dp(c, 8));
        playBtn.setOnClickListener(v -> playRoutine(r));
        actions.addView(playBtn, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView editBtn = Kit.text(c, "Edit", 13, 700, 0xFFFFFFFF);
        editBtn.setGravity(Gravity.CENTER);
        editBtn.setBackground(Kit.rounded(c, 0xFF232328, 14, 1, 0x1FFFFFFF));
        editBtn.setPadding(Kit.dp(c, 14), Kit.dp(c, 8), Kit.dp(c, 14), Kit.dp(c, 8));
        editBtn.setOnClickListener(v -> openCreateRoutine(r.id));
        actions.addView(editBtn, Kit.lp(c, -2, -2, 8, 0, 0, 0));

        card.addView(actions, Kit.lp(c, -1, -2, 0, 14, 0, 0));
        return card;
    }

    private void openCreateRoutine(String editId) {
        Context c = requireContext();
        if (editId == null && !RoutineManager.canCreateNew()) {
            Toast.makeText(c, "Free users can create 1 custom routine. Upgrade to Premium for unlimited routines!", Toast.LENGTH_LONG).show();
            GoPremiumActivity.open(c);
            return;
        }
        Intent i = new Intent(c, CreateRoutineActivity.class);
        if (editId != null) i.putExtra(CreateRoutineActivity.EXTRA_ROUTINE_ID, editId);
        startActivity(i);
    }

    private void playRoutine(CustomRoutine r) {
        if (r.exercises.isEmpty()) return;
        playingRoutine = r;
        Intent i = new Intent(requireContext(), ExercisePreviewActivity.class);
        i.putExtra(ExercisePreviewActivity.EXTRA_DAY, 1);
        i.putExtra(ExercisePreviewActivity.EXTRA_TITLE, r.title);
        i.putExtra(ExercisePreviewActivity.EXTRA_INDEX, 0);
        i.putExtra(ExercisePreviewActivity.EXTRA_EXERCISES, r.exercises);
        routinePreviewLauncher.launch(i);
    }

    private void section(Context c, String title) {
        content.addView(Kit.text(c, title, 18, 700, 0xFFFFFFFF), Kit.lp(c, -2, -2, 20, 0, 20, 14));
    }

    private HorizontalScrollView hScroll(Context c, View inner) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        inner.setPadding(Kit.dp(c, 20), 0, Kit.dp(c, 20), 0);
        hs.addView(inner);
        return hs;
    }

    private LinearLayout cardRow(Context c, List<ExploreItem> items, int unused) {
        LinearLayout row = new LinearLayout(c);
        for (ExploreItem it : items) row.addView(muscleCard(c, it), Kit.lp(c, -2, -2, 0, 0, 12, 0));
        return row;
    }

    private View circleButton(Context c, int icon, View.OnClickListener click) {
        TextView t = Icons.view(c, icon, 20, 0xFFFFFFFF);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xFF1E293B);
        bg.setStroke(Kit.dp(c, 1), 0xFF334155);
        t.setBackground(bg);
        t.setLayoutParams(new LinearLayout.LayoutParams(Kit.dp(c, 44), Kit.dp(c, 44)));
        t.setOnClickListener(click);
        return t;
    }

    private View muscleCard(Context c, ExploreItem it) {
        FrameLayout inner = new FrameLayout(c);
        inner.setBackground(Kit.rounded(c, 0xFF1B1B1D, 15));
        inner.setClipToOutline(true);

        FrameLayout photo = new FrameLayout(c);
        ImageView img = new ImageView(c);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(img, it.imagePath, 0x00000000);
        photo.addView(img, new FrameLayout.LayoutParams(-1, -1));
        View blend = new View(c);
        blend.setBackground(Kit.stops(new int[]{0xFF1B1B1D, 0x001B1B1D}, new float[]{0f, 0.5f}, false));
        photo.addView(blend, new FrameLayout.LayoutParams(-1, -1));
        inner.addView(photo, new FrameLayout.LayoutParams(Kit.dp(c, 70), -1, Gravity.END));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Kit.dp(c, 14), Kit.dp(c, 14), 0, Kit.dp(c, 12));
        TextView title = Kit.text(c, it.title, 15, 800, 0xFFFFFFFF);
        title.setLineSpacing(0, 0.9f);
        col.addView(title);
        col.addView(new View(c), new LinearLayout.LayoutParams(-1, 0, 1f));
        col.addView(Kit.text(c, it.workoutCount, 11, 500, 0x99FFFFFF));
        inner.addView(col, new FrameLayout.LayoutParams(-1, -1));

        View card = Kit.gradientBorder(c, 16, inner, new FrameLayout.LayoutParams(Kit.dp(c, 143), Kit.dp(c, 88)));
        card.setOnClickListener(v -> openCategory(it.title));
        return card;
    }

    private View targetCard(Context c, ExploreItem it) {
        FrameLayout inner = new FrameLayout(c);
        inner.setBackground(Kit.rounded(c, 0xFF1B1B1D, 17));
        inner.setClipToOutline(true);
        ImageView img = new ImageView(c);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(img, it.imagePath, 0x00000000);
        inner.addView(img, new FrameLayout.LayoutParams(-1, -1));
        View shade = new View(c);
        shade.setBackground(Kit.stops(new int[]{0xA6000000, 0x33000000, 0xB3000000}, new float[]{0f, 0.45f, 1f}, true));
        inner.addView(shade, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Kit.dp(c, 14), Kit.dp(c, 14), Kit.dp(c, 14), Kit.dp(c, 14));
        TextView title = Kit.text(c, it.title, 14, 800, 0xFFFFFFFF);
        title.setLetterSpacing(0.035f);
        col.addView(title);
        col.addView(Kit.text(c, it.workoutCount, 11, 500, 0xB3FFFFFF), Kit.lp(c, -2, -2, 0, 4, 0, 0));
        inner.addView(col, new FrameLayout.LayoutParams(-1, -1));

        View card = Kit.gradientBorder(c, 18, inner, new FrameLayout.LayoutParams(Kit.dp(c, 173), Kit.dp(c, 123)));
        card.setOnClickListener(v -> openCategory(it.title));
        return card;
    }

    private View needCard(Context c, ExploreItem it) {
        LinearLayout card = new LinearLayout(c);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Kit.rounded(c, 0xFF1B1B1D, 16, 1, 0x1AFFFFFF));
        card.setPadding(Kit.dp(c, 10), Kit.dp(c, 10), Kit.dp(c, 10), Kit.dp(c, 10));
        card.setLayoutParams(new LinearLayout.LayoutParams(Kit.dp(c, 220), -2));

        ImageView img = new ImageView(c);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setBackground(Kit.rounded(c, 0xFF242426, 10));
        img.setClipToOutline(true);
        ImageLoader.load(img, it.imagePath, 0xFF242426);
        card.addView(img, new LinearLayout.LayoutParams(Kit.dp(c, 48), Kit.dp(c, 48)));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Kit.text(c, it.title, 14, 700, 0xFFFFFFFF));
        col.addView(Kit.text(c, it.workoutCount, 11, 500, 0x99FFFFFF), Kit.lp(c, -2, -2, 0, 3, 0, 0));
        card.addView(col, Kit.lp(c, 0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) col.getLayoutParams()).weight = 1f;

        card.setOnClickListener(v -> openCategory(it.title));
        return card;
    }

    private void openCategory(@Nullable String title) {
        Intent i = new Intent(requireContext(), CategoryWorkoutsActivity.class);
        if (title != null) i.putExtra(CategoryWorkoutsActivity.EXTRA_CATEGORY, title.replace("\n", " "));
        startActivity(i);
    }
}
