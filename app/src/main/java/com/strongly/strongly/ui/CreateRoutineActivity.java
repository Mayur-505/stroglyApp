package com.strongly.strongly.ui;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.strongly.strongly.model.CustomRoutine;
import com.strongly.strongly.model.PlanModels;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;
import com.strongly.strongly.util.RoutineManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Builder screen for creating or editing a custom workout routine from the exercise library. */
public class CreateRoutineActivity extends AppCompatActivity {
    public static final String EXTRA_ROUTINE_ID = "routineId";
    private static final int LIME = Kit.LIME;
    private static final int INK = 0xFF141416;
    private static final String[] AREAS = {"All", "Abs", "Chest", "Legs", "Arms", "Back", "Shoulders", "Full Body"};

    private String editingId;
    private final List<PlanModels.Exercise> allExercises = new ArrayList<>();
    private final ArrayList<PlanModels.Exercise> selected = new ArrayList<>();
    private final Set<String> selectedIds = new HashSet<>();

    private String selectedArea = "All";
    private String searchQuery = "";
    private boolean loading = true;

    private EditText nameInput;
    private TextView selectedSummary;
    private TextView reorderBtn;
    private LinearLayout selectedChipsRow;
    private HorizontalScrollView selectedChipsScroll;
    private LinearLayout areaChipsRow;
    private LinearLayout exerciseListCol;
    private ProgressBar loader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtil.edgeToEdge(this);

        editingId = getIntent().getStringExtra(EXTRA_ROUTINE_ID);
        CustomRoutine existing = editingId != null ? RoutineManager.findById(editingId) : null;
        if (existing == null && !RoutineManager.canCreateNew()) {
            GoPremiumActivity.open(this);
            finish();
            return;
        }
        if (existing != null) {
            selected.addAll(existing.exercises);
            for (PlanModels.Exercise e : existing.exercises) selectedIds.add(e.id);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D0D0E);
        UiUtil.padForInsets(root, true, true);

        // Top bar
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(10), dp(16), dp(10));
        TextView back = Kit.circleIcon(this, Icons.ARROW_BACK_ROUNDED, 20, 38, 0xFF1D1D20, 0x1AFFFFFF);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(Kit.text(this, existing != null ? "Edit Routine" : "Create Routine", 20, 800, 0xFFFFFFFF),
                Kit.lp(this, 0, -2, 12, 0, 12, 0));
        ((LinearLayout.LayoutParams) top.getChildAt(1).getLayoutParams()).weight = 1f;

        TextView saveBtn = Kit.text(this, "Save", 14, 800, INK);
        saveBtn.setBackground(Kit.rounded(this, LIME, 18));
        saveBtn.setPadding(dp(18), dp(9), dp(18), dp(9));
        saveBtn.setOnClickListener(v -> saveRoutine());
        top.addView(saveBtn);
        root.addView(top);

        // Routine Name input
        nameInput = new EditText(this);
        nameInput.setHint("Routine name (e.g. Morning Core)");
        nameInput.setHintTextColor(0x66FFFFFF);
        nameInput.setTextColor(0xFFFFFFFF);
        nameInput.setTextSize(15);
        nameInput.setSingleLine(true);
        nameInput.setBackground(Kit.rounded(this, 0xFF161619, 14, 1, 0x1FFFFFFF));
        nameInput.setPadding(dp(16), dp(13), dp(16), dp(13));
        if (existing != null) nameInput.setText(existing.title);
        root.addView(nameInput, Kit.lp(this, -1, -2, 20, 4, 20, 10));

        // Selected summary + Reorder button + removable chips
        LinearLayout summaryRow = new LinearLayout(this);
        summaryRow.setGravity(Gravity.CENTER_VERTICAL);
        selectedSummary = Kit.text(this, "", 13, 700, LIME);
        summaryRow.addView(selectedSummary, new LinearLayout.LayoutParams(0, -2, 1f));
        reorderBtn = Kit.text(this, "⇅ Reorder", 12, 800, LIME);
        reorderBtn.setBackground(Kit.rounded(this, 0xFF1F2910, 12, 1, 0x66A3D223));
        reorderBtn.setPadding(dp(10), dp(5), dp(10), dp(5));
        reorderBtn.setOnClickListener(v -> showReorderSheet());
        summaryRow.addView(reorderBtn);
        root.addView(summaryRow, Kit.lp(this, -1, -2, 20, 0, 20, 8));

        selectedChipsScroll = new HorizontalScrollView(this);
        selectedChipsScroll.setHorizontalScrollBarEnabled(false);
        selectedChipsRow = new LinearLayout(this);
        selectedChipsRow.setPadding(dp(20), 0, dp(20), 0);
        selectedChipsScroll.addView(selectedChipsRow);
        root.addView(selectedChipsScroll, Kit.lp(this, -1, -2, 0, 0, 0, 10));

        // Search exercises
        EditText searchInput = new EditText(this);
        searchInput.setHint("Search exercises...");
        searchInput.setHintTextColor(0x66FFFFFF);
        searchInput.setTextColor(0xFFFFFFFF);
        searchInput.setTextSize(14);
        searchInput.setSingleLine(true);
        searchInput.setBackground(Kit.rounded(this, 0xFF161619, 14, 1, 0x14FFFFFF));
        searchInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                renderExercises();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        root.addView(searchInput, Kit.lp(this, -1, -2, 20, 0, 20, 10));

        // Target area chips
        HorizontalScrollView areaHs = new HorizontalScrollView(this);
        areaHs.setHorizontalScrollBarEnabled(false);
        areaChipsRow = new LinearLayout(this);
        areaChipsRow.setPadding(dp(20), 0, dp(20), 0);
        areaHs.addView(areaChipsRow);
        root.addView(areaHs, Kit.lp(this, -1, -2, 0, 0, 0, 10));

        // Exercise list area
        FrameLayout listWrap = new FrameLayout(this);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        exerciseListCol = new LinearLayout(this);
        exerciseListCol.setOrientation(LinearLayout.VERTICAL);
        exerciseListCol.setPadding(dp(20), dp(4), dp(20), dp(24));
        sv.addView(exerciseListCol);
        listWrap.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        loader = new ProgressBar(this);
        loader.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(LIME));
        listWrap.addView(loader, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER));
        root.addView(listWrap, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root);
        renderSelectedHeader();
        renderAreaChips();
        fetchExercises();
    }

    private int dp(float v) { return Kit.dp(this, v); }

    private void fetchExercises() {
        Map<String, String> q = new HashMap<>();
        q.put("limit", "100");
        ApiClient.get().get(ApiConstants.EXERCISES, q, r -> {
            if (isFinishing() || isDestroyed()) return;
            loading = false;
            loader.setVisibility(View.GONE);
            allExercises.clear();
            if (r.isOk() && r.data != null && r.data.isJsonArray()) {
                for (JsonElement el : r.data.getAsJsonArray()) {
                    if (el.isJsonObject()) {
                        allExercises.add(PlanModels.Exercise.fromJson(el.getAsJsonObject()));
                    }
                }
            }
            renderExercises();
        });
    }

    private void renderSelectedHeader() {
        selectedSummary.setText(selected.isEmpty()
                ? "Select exercises below (0 selected)"
                : selected.size() + (selected.size() == 1 ? " exercise selected" : " exercises selected"));
        if (reorderBtn != null) {
            reorderBtn.setVisibility(selected.size() >= 2 ? View.VISIBLE : View.GONE);
        }

        selectedChipsRow.removeAllViews();
        selectedChipsScroll.setVisibility(selected.isEmpty() ? View.GONE : View.VISIBLE);
        for (int i = 0; i < selected.size(); i++) {
            final PlanModels.Exercise ex = selected.get(i);
            LinearLayout chip = new LinearLayout(this);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setBackground(Kit.rounded(this, 0xFF1F2910, 16, 1, 0x66A3D223));
            chip.setPadding(dp(10), dp(6), dp(8), dp(6));
            chip.addView(Kit.text(this, (i + 1) + ". " + ex.title, 12, 600, LIME));
            chip.addView(Icons.view(this, Icons.CLOSE_ROUNDED, 14, LIME), Kit.lp(this, -2, -2, 6, 0, 0, 0));
            chip.setOnClickListener(v -> toggleExercise(ex));
            selectedChipsRow.addView(chip, Kit.lp(this, -2, -2, 0, 0, 8, 0));
        }
    }

    private void renderAreaChips() {
        areaChipsRow.removeAllViews();
        for (String area : AREAS) {
            boolean active = area.equals(selectedArea);
            TextView chip = Kit.text(this, area, 12.5f, 700, active ? INK : 0xCCFFFFFF);
            chip.setBackground(Kit.rounded(this, active ? LIME : 0xFF161619, 16, 1, active ? LIME : 0x14FFFFFF));
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            chip.setOnClickListener(v -> {
                selectedArea = area;
                renderAreaChips();
                renderExercises();
            });
            areaChipsRow.addView(chip, Kit.lp(this, -2, -2, 0, 0, 8, 0));
        }
    }

    private void renderExercises() {
        exerciseListCol.removeAllViews();
        if (loading) return;

        List<PlanModels.Exercise> filtered = new ArrayList<>();
        for (PlanModels.Exercise e : allExercises) {
            boolean areaOk = "All".equals(selectedArea)
                    || (e.targetArea != null && e.targetArea.toLowerCase(Locale.ROOT).contains(selectedArea.toLowerCase(Locale.ROOT)));
            boolean searchOk = searchQuery.isEmpty()
                    || (e.title != null && e.title.toLowerCase(Locale.ROOT).contains(searchQuery))
                    || (e.targetArea != null && e.targetArea.toLowerCase(Locale.ROOT).contains(searchQuery));
            if (areaOk && searchOk) filtered.add(e);
        }

        if (filtered.isEmpty()) {
            TextView empty = Kit.text(this, "No matching exercises found.", 14, 500, 0x8AFFFFFF);
            empty.setGravity(Gravity.CENTER);
            exerciseListCol.addView(empty, Kit.lp(this, -1, -2, 0, 32, 0, 0));
            return;
        }

        for (PlanModels.Exercise ex : filtered) {
            boolean isAdded = selectedIds.contains(ex.id);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Kit.rounded(this, 0xFF161619, 16, 1, isAdded ? 0x55A3D223 : 0x10FFFFFF));
            row.setPadding(dp(10), dp(10), dp(12), dp(10));

            FrameLayout thumb = new FrameLayout(this);
            thumb.setBackground(Kit.rounded(this, 0xFFFFFFFF, 12));
            thumb.setClipToOutline(true);
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ImageLoader.load(img, ex.imagePath, 0xFFFFFFFF);
            thumb.addView(img, new FrameLayout.LayoutParams(-1, -1));
            row.addView(thumb, new LinearLayout.LayoutParams(dp(52), dp(52)));

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            TextView t = Kit.text(this, ex.title, 14.5f, 700, 0xFFFFFFFF);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            info.addView(t);
            info.addView(Kit.text(this, ex.targetArea + " • " + ex.duration, 12, 500, 0x8AFFFFFF),
                    Kit.lp(this, -2, -2, 0, 3, 0, 0));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, -2, 1f);
            ilp.setMarginStart(dp(12));
            ilp.setMarginEnd(dp(10));
            row.addView(info, ilp);

            TextView btn = Kit.text(this, isAdded ? "✓ Added" : "+ Add", 12, 800, isAdded ? INK : LIME);
            btn.setBackground(Kit.rounded(this, isAdded ? LIME : 0xFF232818, 14, 1, isAdded ? LIME : 0x40A3D223));
            btn.setPadding(dp(12), dp(7), dp(12), dp(7));
            row.addView(btn);

            row.setOnClickListener(v -> toggleExercise(ex));
            exerciseListCol.addView(row, Kit.lp(this, -1, -2, 0, 0, 0, 10));
        }
    }

    private void showReorderSheet() {
        if (selected.isEmpty()) return;
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF161619);
        float rad = dp(26);
        bg.setCornerRadii(new float[]{rad, rad, rad, rad, 0, 0, 0, 0});
        sheet.setBackground(bg);
        sheet.setPadding(dp(20), dp(22), dp(20), dp(28));

        sheet.addView(Kit.text(this, "Reorder Exercises", 19, 800, 0xFFFFFFFF));
        sheet.addView(Kit.text(this, "Drag ☰ or hold any row to reorder.", 13, 400, 0x8AFFFFFF),
                Kit.lp(this, -2, -2, 0, 4, 0, 14));

        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);

        final ItemTouchHelper[] touchHelperRef = new ItemTouchHelper[1];
        final RecyclerView.Adapter<?>[] adapterRef = new RecyclerView.Adapter<?>[1];

        RecyclerView.Adapter<RecyclerView.ViewHolder> adapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout row = new LinearLayout(CreateRoutineActivity.this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(Kit.rounded(CreateRoutineActivity.this, 0xFF1F1F24, 14, 1, 0x14FFFFFF));
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(-1, -2);
                lp.bottomMargin = dp(8);
                row.setLayoutParams(lp);

                TextView num = Kit.text(CreateRoutineActivity.this, "1", 13, 800, INK);
                num.setGravity(Gravity.CENTER);
                num.setBackground(Kit.rounded(CreateRoutineActivity.this, LIME, 12));
                row.addView(num, new LinearLayout.LayoutParams(dp(24), dp(24)));

                TextView title = Kit.text(CreateRoutineActivity.this, "", 14, 700, 0xFFFFFFFF);
                title.setSingleLine(true);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
                tlp.setMarginStart(dp(10));
                tlp.setMarginEnd(dp(8));
                row.addView(title, tlp);

                TextView rem = Kit.text(CreateRoutineActivity.this, "✕", 12, 800, 0xFFFF6B6B);
                rem.setGravity(Gravity.CENTER);
                rem.setBackground(Kit.rounded(CreateRoutineActivity.this, 0xFF2C1818, 10));
                row.addView(rem, Kit.lp(CreateRoutineActivity.this, dp(32), dp(32), 0, 0, 8, 0));

                TextView drag = Kit.text(CreateRoutineActivity.this, "☰", 16, 700, 0x99FFFFFF);
                drag.setGravity(Gravity.CENTER);
                row.addView(drag, new LinearLayout.LayoutParams(dp(34), dp(34)));

                return new RecyclerView.ViewHolder(row) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                LinearLayout row = (LinearLayout) holder.itemView;
                TextView num = (TextView) row.getChildAt(0);
                TextView title = (TextView) row.getChildAt(1);
                TextView rem = (TextView) row.getChildAt(2);
                TextView drag = (TextView) row.getChildAt(3);

                PlanModels.Exercise ex = selected.get(position);
                num.setText(String.valueOf(position + 1));
                title.setText(ex.title);

                rem.setOnClickListener(v -> {
                    int pos = holder.getBindingAdapterPosition();
                    if (pos == RecyclerView.NO_POSITION) return;
                    PlanModels.Exercise target = selected.get(pos);
                    toggleExercise(target);
                    if (selected.isEmpty()) {
                        dialog.dismiss();
                    } else {
                        notifyDataSetChanged();
                    }
                });

                drag.setOnTouchListener((v, event) -> {
                    if (event.getActionMasked() == MotionEvent.ACTION_DOWN && touchHelperRef[0] != null) {
                        touchHelperRef[0].startDrag(holder);
                    }
                    return false;
                });
            }

            @Override
            public int getItemCount() {
                return selected.size();
            }
        };

        adapterRef[0] = adapter;
        rv.setAdapter(adapter);

        ItemTouchHelper touchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean isLongPressDragEnabled() {
                return true;
            }

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                int from = viewHolder.getBindingAdapterPosition();
                int to = target.getBindingAdapterPosition();
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false;
                java.util.Collections.swap(selected, from, to);
                adapter.notifyItemMoved(from, to);
                return true;
            }

            @Override
            public void onSelectedChanged(RecyclerView.ViewHolder viewHolder, int actionState) {
                super.onSelectedChanged(viewHolder, actionState);
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                    viewHolder.itemView.setBackground(Kit.rounded(CreateRoutineActivity.this, 0xFF282E1C, 14, 1.5f, LIME));
                    viewHolder.itemView.setScaleX(1.02f);
                    viewHolder.itemView.setScaleY(1.02f);
                }
            }

            @Override
            public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                super.clearView(recyclerView, viewHolder);
                viewHolder.itemView.setBackground(Kit.rounded(CreateRoutineActivity.this, 0xFF1F1F24, 14, 1, 0x14FFFFFF));
                viewHolder.itemView.setScaleX(1f);
                viewHolder.itemView.setScaleY(1f);
                adapter.notifyDataSetChanged();
                renderSelectedHeader();
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {}
        });
        touchHelperRef[0] = touchHelper;
        touchHelper.attachToRecyclerView(rv);

        sheet.addView(rv, new LinearLayout.LayoutParams(-1, Math.min(dp(340), dp(selected.size() * 64))));

        TextView done = Kit.text(this, "Done", 15, 800, INK);
        done.setGravity(Gravity.CENTER);
        done.setBackground(Kit.rounded(this, LIME, 25));
        done.setOnClickListener(v -> dialog.dismiss());
        sheet.addView(done, Kit.lp(this, -1, dp(50), 0, 14, 0, 0));

        dialog.setContentView(sheet);
        View s = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (s != null) s.setBackgroundColor(0x00000000);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setDraggable(false);
        dialog.show();
    }

    private void toggleExercise(PlanModels.Exercise ex) {
        if (selectedIds.contains(ex.id)) {
            selectedIds.remove(ex.id);
            for (int i = 0; i < selected.size(); i++) {
                if (ex.id.equals(selected.get(i).id)) {
                    selected.remove(i);
                    break;
                }
            }
        } else {
            selectedIds.add(ex.id);
            selected.add(ex);
        }
        renderSelectedHeader();
        renderExercises();
    }

    private void saveRoutine() {
        String name = nameInput.getText() != null ? nameInput.getText().toString().trim() : "";
        if (name.isEmpty()) {
            Toast.makeText(this, "Please enter a routine name.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selected.isEmpty()) {
            Toast.makeText(this, "Please add at least 1 exercise.", Toast.LENGTH_SHORT).show();
            return;
        }
        String id = editingId != null ? editingId : ("routine_" + UUID.randomUUID().toString().substring(0, 8));
        RoutineManager.save(new CustomRoutine(id, name, new ArrayList<>(selected)));
        Toast.makeText(this, "Routine saved!", Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK, new Intent());
        finish();
    }
}
