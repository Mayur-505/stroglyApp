package com.strongly.strongly.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.strongly.strongly.billing.PremiumService;
import com.strongly.strongly.model.CustomRoutine;
import com.strongly.strongly.util.RoutineManager;
import com.strongly.strongly.util.StreakManager;

import java.util.List;

/** Full screen for managing and launching user-created custom workout routines. */
public class MyRoutinesActivity extends AppCompatActivity {
    private static final int LIME = Kit.LIME;
    private static final int INK = 0xFF141416;

    private LinearLayout root;
    private CustomRoutine playingRoutine;

    private final ActivityResultLauncher<Intent> previewLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && playingRoutine != null) {
                    int elapsed = result.getData().getIntExtra(ExercisePreviewActivity.EXTRA_ELAPSED, 0);
                    StreakManager.recordToday();
                    com.strongly.strongly.widget.StronglyWidgetProvider.refreshAll(this);
                    Intent summary = new Intent(this, WorkoutSummaryActivity.class);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_TITLE, playingRoutine.title);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_DAY, 1);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_ELAPSED, elapsed);
                    summary.putExtra(WorkoutSummaryActivity.EXTRA_EXERCISES, playingRoutine.exercises.size());
                    startActivity(summary);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtil.edgeToEdge(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D0D0E);
        UiUtil.padForInsets(root, true, true);
        setContentView(root);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private int dp(float v) { return Kit.dp(this, v); }

    private void render() {
        root.removeAllViews();
        List<CustomRoutine> routines = RoutineManager.getAll();
        boolean canAdd = RoutineManager.canCreateNew();
        boolean isPrem = PremiumService.get().isPremium();

        // Top bar
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(20), dp(10), dp(20), dp(10));
        TextView back = Kit.circleIcon(this, Icons.ARROW_BACK_ROUNDED, 20, 38, 0xFF1D1D20, 0x1AFFFFFF);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(Kit.text(this, "My Routines", 22, 800, 0xFFFFFFFF), Kit.lp(this, 0, -2, 12, 0, 12, 0));
        ((LinearLayout.LayoutParams) top.getChildAt(1).getLayoutParams()).weight = 1f;

        LinearLayout createBtn = new LinearLayout(this);
        createBtn.setGravity(Gravity.CENTER_VERTICAL);
        createBtn.setBackground(Kit.rounded(this, canAdd ? LIME : 0xFF1F2910, 16, 1, LIME));
        createBtn.setPadding(dp(12), dp(7), dp(12), dp(7));
        if (!canAdd) {
            createBtn.addView(Icons.view(this, Icons.LOCK_ROUNDED, 13, LIME), Kit.lp(this, -2, -2, 0, 0, 4, 0));
        }
        createBtn.addView(Kit.text(this, "+ Create", 13, 800, canAdd ? INK : LIME));
        createBtn.setOnClickListener(v -> openCreate(null));
        top.addView(createBtn);
        root.addView(top);

        // Plan tier status pill
        LinearLayout tier = new LinearLayout(this);
        tier.setGravity(Gravity.CENTER_VERTICAL);
        tier.setBackground(Kit.rounded(this, 0xFF161619, 14, 1, isPrem ? 0x44A3D223 : 0x14FFFFFF));
        tier.setPadding(dp(14), dp(10), dp(14), dp(10));
        tier.addView(Icons.view(this, isPrem ? Icons.WORKSPACE_PREMIUM_ROUNDED : Icons.BOLT_ROUNDED, 18, LIME));
        String tierMsg = isPrem
                ? "Premium Active • Unlimited Custom Routines"
                : routines.size() + " / " + RoutineManager.FREE_LIMIT + " Free Routine Used • Go Premium for Unlimited";
        tier.addView(Kit.text(this, tierMsg, 12.5f, 600, 0xCCFFFFFF), Kit.lp(this, 0, -2, 10, 0, 0, 0));
        ((LinearLayout.LayoutParams) tier.getChildAt(1).getLayoutParams()).weight = 1f;
        if (!isPrem) {
            tier.setOnClickListener(v -> GoPremiumActivity.open(this));
        }
        root.addView(tier, Kit.lp(this, -1, -2, 20, 6, 20, 14));

        if (routines.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(32), 0, dp(32), dp(40));
            empty.addView(Icons.view(this, Icons.FITNESS_CENTER_ROUNDED, 56, 0x3DFFFFFF));
            empty.addView(Kit.text(this, "No Custom Routines Yet", 19, 800, 0xFFFFFFFF), Kit.lp(this, -2, -2, 0, 16, 0, 6));
            TextView sub = Kit.text(this, "Pick exercises from the library and build your own personalized workout routine.", 13.5f, 400, 0x8AFFFFFF);
            sub.setGravity(Gravity.CENTER);
            empty.addView(sub, Kit.lp(this, -2, -2, 0, 0, 0, 22));

            TextView cta = Kit.text(this, "Create Routine", 15, 800, INK);
            cta.setBackground(Kit.rounded(this, LIME, 24));
            cta.setPadding(dp(26), dp(12), dp(26), dp(12));
            cta.setOnClickListener(v -> openCreate(null));
            empty.addView(cta);
            root.addView(empty, new LinearLayout.LayoutParams(-1, 0, 1f));
            return;
        }

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(4), dp(20), dp(24));
        for (CustomRoutine r : routines) {
            col.addView(routineCard(r), Kit.lp(this, -1, -2, 0, 0, 0, 14));
        }
        sv.addView(col);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    }

    private View routineCard(CustomRoutine r) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Kit.rounded(this, 0xFF161619, 18, 1, 0x33A3D223));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = Kit.text(this, "CUSTOM", 10, 800, INK);
        badge.setBackground(Kit.rounded(this, LIME, 8));
        badge.setPadding(dp(8), dp(3), dp(8), dp(3));
        top.addView(badge);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView delBtn = Kit.circleIcon(this, Icons.DELETE_FOREVER_ROUNDED, 17, 34, 0xFF232328, 0x14FFFFFF);
        delBtn.setTextColor(0xFFFF6B6B);
        delBtn.setOnClickListener(v -> Dialogs.danger(this, Icons.DELETE_FOREVER_ROUNDED, "Delete Routine",
                "Delete \"" + r.title + "\"?", "Delete", () -> {
                    RoutineManager.delete(r.id);
                    render();
                }));
        top.addView(delBtn);
        card.addView(top);

        card.addView(Kit.text(this, r.title, 18, 800, 0xFFFFFFFF), Kit.lp(this, -1, -2, 0, 12, 0, 4));
        card.addView(Kit.text(this, r.exercises.size() + " exercises • ~" + r.estimatedMinutes() + " min", 13, 500, 0x8AFFFFFF));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView playBtn = Kit.text(this, "Start Workout", 14, 800, INK);
        playBtn.setGravity(Gravity.CENTER);
        playBtn.setBackground(Kit.rounded(this, LIME, 16));
        playBtn.setPadding(0, dp(10), 0, dp(10));
        playBtn.setOnClickListener(v -> playRoutine(r));
        actions.addView(playBtn, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView editBtn = Kit.text(this, "Edit", 14, 700, 0xFFFFFFFF);
        editBtn.setGravity(Gravity.CENTER);
        editBtn.setBackground(Kit.rounded(this, 0xFF232328, 16, 1, 0x1FFFFFFF));
        editBtn.setPadding(dp(18), dp(10), dp(18), dp(10));
        editBtn.setOnClickListener(v -> openCreate(r.id));
        actions.addView(editBtn, Kit.lp(this, -2, -2, 10, 0, 0, 0));

        card.addView(actions, Kit.lp(this, -1, -2, 0, 16, 0, 0));
        return card;
    }

    private void openCreate(String editId) {
        if (editId == null && !RoutineManager.canCreateNew()) {
            Toast.makeText(this, "Free users can create 1 custom routine. Upgrade to Premium for unlimited routines!", Toast.LENGTH_LONG).show();
            GoPremiumActivity.open(this);
            return;
        }
        Intent i = new Intent(this, CreateRoutineActivity.class);
        if (editId != null) i.putExtra(CreateRoutineActivity.EXTRA_ROUTINE_ID, editId);
        startActivity(i);
    }

    private void playRoutine(CustomRoutine r) {
        if (r.exercises.isEmpty()) return;
        playingRoutine = r;
        Intent i = new Intent(this, ExercisePreviewActivity.class);
        i.putExtra(ExercisePreviewActivity.EXTRA_DAY, 1);
        i.putExtra(ExercisePreviewActivity.EXTRA_TITLE, r.title);
        i.putExtra(ExercisePreviewActivity.EXTRA_INDEX, 0);
        i.putExtra(ExercisePreviewActivity.EXTRA_EXERCISES, r.exercises);
        previewLauncher.launch(i);
    }
}
