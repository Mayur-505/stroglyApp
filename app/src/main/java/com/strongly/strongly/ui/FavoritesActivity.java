package com.strongly.strongly.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.strongly.strongly.model.CategoryWorkoutItem;
import com.strongly.strongly.util.FavoritesManager;

import java.util.List;

/** Full screen displaying all user's favorite/saved workouts. */
public class FavoritesActivity extends AppCompatActivity {
    private static final int LIME = Kit.LIME;
    private static final int INK = 0xFF141416;

    private LinearLayout root;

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
        List<CategoryWorkoutItem> saved = FavoritesManager.getAll();

        // Top bar
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(20), dp(10), dp(20), dp(10));
        TextView back = Kit.circleIcon(this, Icons.ARROW_BACK_ROUNDED, 20, 38, 0xFF1D1D20, 0x1AFFFFFF);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(Kit.text(this, "Favorite Workouts", 22, 800, 0xFFFFFFFF), Kit.lp(this, 0, -2, 12, 0, 12, 0));
        ((LinearLayout.LayoutParams) top.getChildAt(1).getLayoutParams()).weight = 1f;

        TextView count = Kit.text(this, saved.size() + " Saved", 12, 800, LIME);
        count.setBackground(Kit.rounded(this, 0x1FA3D223, 14, 1, 0x44A3D223));
        count.setPadding(dp(12), dp(6), dp(12), dp(6));
        top.addView(count);
        root.addView(top);

        if (saved.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(32), 0, dp(32), dp(40));
            empty.addView(Icons.view(this, Icons.FAVORITE_ROUNDED, 56, 0x3DFFFFFF));
            empty.addView(Kit.text(this, "No Favorite Workouts Yet", 19, 800, 0xFFFFFFFF), Kit.lp(this, -2, -2, 0, 16, 0, 6));
            TextView sub = Kit.text(this, "Tap the ♥ icon on any workout or plan to save it here for quick access.", 13.5f, 400, 0x8AFFFFFF);
            sub.setGravity(Gravity.CENTER);
            empty.addView(sub, Kit.lp(this, -2, -2, 0, 0, 0, 22));

            TextView cta = Kit.text(this, "Explore Workouts", 15, 800, INK);
            cta.setBackground(Kit.rounded(this, LIME, 24));
            cta.setPadding(dp(26), dp(12), dp(26), dp(12));
            cta.setOnClickListener(v -> {
                startActivity(new Intent(this, CategoryWorkoutsActivity.class));
                finish();
            });
            empty.addView(cta);
            root.addView(empty, new LinearLayout.LayoutParams(-1, 0, 1f));
            return;
        }

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(8), dp(20), dp(24));
        for (CategoryWorkoutItem item : saved) {
            col.addView(WorkoutTile.build(this, item, v -> CustomizationSheet.show(this, item)),
                    Kit.lp(this, -1, -2, 0, 0, 0, 12));
        }
        sv.addView(col);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    }
}
