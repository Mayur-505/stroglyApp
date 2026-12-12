package com.strongly.strongly.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.strongly.strongly.util.Session;
import com.strongly.strongly.util.StreakManager;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Celebratory post-workout summary with Gen-Z Workout Receipt, Classic card, and 9:16 IG Story export. */
public class WorkoutSummaryActivity extends AppCompatActivity {
    public static final String EXTRA_TITLE = "workoutTitle";
    public static final String EXTRA_DAY = "dayNumber";
    public static final String EXTRA_ELAPSED = "elapsedSeconds";
    public static final String EXTRA_EXERCISES = "exerciseCount";
    public static final String EXTRA_FEEDBACK = "feedback";

    private static final int LIME = Kit.LIME;
    private static final int INK = 0xFF141416;
    private static final String[] FEEDBACK_OPTIONS = {"Too Easy", "Just Right", "Too Hard"};

    private String workoutTitle;
    private int dayNumber;
    private int elapsedSeconds;
    private int calories;
    private int exerciseCount;
    private String selectedFeedback = "Just Right";
    private boolean receiptMode = true;

    private FrameLayout root;
    private FrameLayout cardHost;
    private LinearLayout activeShareCard;
    private TextView receiptFeelingVal;
    private TextView tabReceipt, tabClassic;
    private final TextView[] feedbackPills = new TextView[FEEDBACK_OPTIONS.length];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtil.edgeToEdge(this);

        Intent in = getIntent();
        workoutTitle = in.getStringExtra(EXTRA_TITLE);
        if (workoutTitle == null || workoutTitle.isEmpty()) workoutTitle = "Full Body Burn";
        dayNumber = in.getIntExtra(EXTRA_DAY, 1);
        elapsedSeconds = Math.max(0, in.getIntExtra(EXTRA_ELAPSED, 0));
        exerciseCount = Math.max(1, in.getIntExtra(EXTRA_EXERCISES, 1));

        int actualForCalc = elapsedSeconds > 0 ? elapsedSeconds : 600;
        int calc = Math.round(actualForCalc / 60f * 8.5f);
        calories = calc > 0 ? calc : 85;

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0D0D0E);
        UiUtil.padForInsets(root, true, true);
        setContentView(root);
        render();
    }

    private int dp(float v) { return Kit.dp(this, v); }

    private void render() {
        root.removeAllViews();

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));

        // Top bar with close icon
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        top.setPadding(dp(20), dp(10), dp(20), dp(6));
        TextView close = Kit.circleIcon(this, Icons.CLOSE_ROUNDED, 20, 38, 0xFF1D1D20, 0x1AFFFFFF);
        close.setOnClickListener(v -> finishWithResult());
        top.addView(close);
        page.addView(top, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(20), dp(4), dp(20), dp(20));

        // Trophy / Check badge
        FrameLayout badge = new FrameLayout(this);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.OVAL);
        badgeBg.setColor(0x24B4F000);
        badgeBg.setStroke(dp(2), LIME);
        badge.setBackground(badgeBg);
        badge.addView(Icons.view(this, Icons.CHECK_CIRCLE_ROUNDED, 40, LIME),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        col.addView(badge, Kit.lp(this, dp(76), dp(76), 0, 2, 0, 12));

        TextView headline = Kit.text(this, "Locked In!", 28, 900, 0xFFFFFFFF);
        headline.setGravity(Gravity.CENTER);
        col.addView(headline);

        TextView sub = Kit.text(this, "You crushed Day " + dayNumber + " • +100 Aura Earned", 13.5f, 600, LIME);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub, Kit.lp(this, -2, -2, 0, 4, 0, 14));

        // Style Switcher: Receipt vs Classic
        LinearLayout switcher = new LinearLayout(this);
        switcher.setBackground(Kit.rounded(this, 0xFF161619, 20, 1, 0x1FFFFFFF));
        switcher.setPadding(dp(4), dp(4), dp(4), dp(4));

        tabReceipt = Kit.text(this, "🧾 Receipt", 12.5f, 800, INK);
        tabReceipt.setGravity(Gravity.CENTER);
        tabReceipt.setPadding(dp(16), dp(8), dp(16), dp(8));
        tabReceipt.setOnClickListener(v -> {
            if (!receiptMode) {
                receiptMode = true;
                mountActiveCard();
            }
        });

        tabClassic = Kit.text(this, "⚡ Classic", 12.5f, 800, 0xB3FFFFFF);
        tabClassic.setGravity(Gravity.CENTER);
        tabClassic.setPadding(dp(16), dp(8), dp(16), dp(8));
        tabClassic.setOnClickListener(v -> {
            if (receiptMode) {
                receiptMode = false;
                mountActiveCard();
            }
        });

        switcher.addView(tabReceipt);
        switcher.addView(tabClassic);
        col.addView(switcher, Kit.lp(this, -2, -2, 0, 0, 0, 16));

        // Card host
        cardHost = new FrameLayout(this);
        col.addView(cardHost, new LinearLayout.LayoutParams(-1, -2));
        mountActiveCard();

        // Feedback section
        TextView fbTitle = Kit.text(this, "How did this workout feel?", 15, 700, 0xFFFFFFFF);
        col.addView(fbTitle, Kit.lp(this, -1, -2, 0, 22, 0, 10));

        LinearLayout fbRow = new LinearLayout(this);
        fbRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < FEEDBACK_OPTIONS.length; i++) {
            final String option = FEEDBACK_OPTIONS[i];
            TextView pill = Kit.text(this, option, 13, 700, 0xFFFFFFFF);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(10), dp(12), dp(10), dp(12));
            pill.setOnClickListener(v -> {
                selectedFeedback = option;
                updateFeedbackPills();
                if (receiptFeelingVal != null) {
                    receiptFeelingVal.setText(selectedFeedback.toUpperCase(Locale.ROOT));
                }
            });
            feedbackPills[i] = pill;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i < FEEDBACK_OPTIONS.length - 1) lp.setMarginEnd(dp(10));
            fbRow.addView(pill, lp);
        }
        updateFeedbackPills();
        col.addView(fbRow, new LinearLayout.LayoutParams(-1, -2));

        sv.addView(col);
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Bottom actions: Share to Story + Done
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(dp(20), dp(12), dp(20), dp(18));

        LinearLayout shareBtn = new LinearLayout(this);
        shareBtn.setGravity(Gravity.CENTER);
        shareBtn.setBackground(Kit.rounded(this, 0xFF1C1C1F, 27, 1, LIME));
        shareBtn.addView(Icons.view(this, Icons.BOLT_ROUNDED, 18, LIME), Kit.lp(this, -2, -2, 0, 0, 5, 0));
        shareBtn.addView(Kit.text(this, "Share Story", 14.5f, 800, LIME));
        shareBtn.setOnClickListener(v -> shareStoryCard());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(54), 1.15f);
        slp.setMarginEnd(dp(10));
        actions.addView(shareBtn, slp);

        LinearLayout doneBtn = new LinearLayout(this);
        doneBtn.setGravity(Gravity.CENTER);
        doneBtn.setBackground(Kit.rounded(this, LIME, 27));
        doneBtn.addView(Kit.text(this, "Done", 16, 800, INK));
        doneBtn.addView(Icons.view(this, Icons.ARROW_FORWARD_ROUNDED, 19, INK), Kit.lp(this, -2, -2, 6, 0, 0, 0));
        doneBtn.setOnClickListener(v -> finishWithResult());
        actions.addView(doneBtn, new LinearLayout.LayoutParams(0, dp(54), 1.25f));

        page.addView(actions, new LinearLayout.LayoutParams(-1, -2));
    }

    private void mountActiveCard() {
        if (cardHost == null) return;
        cardHost.removeAllViews();
        activeShareCard = receiptMode ? buildReceiptCard() : buildClassicCard();
        cardHost.addView(activeShareCard, new FrameLayout.LayoutParams(-1, -2));

        tabReceipt.setBackground(receiptMode ? Kit.rounded(this, LIME, 16) : null);
        tabReceipt.setTextColor(receiptMode ? INK : 0xB3FFFFFF);
        tabClassic.setBackground(!receiptMode ? Kit.rounded(this, LIME, 16) : null);
        tabClassic.setTextColor(!receiptMode ? INK : 0xB3FFFFFF);
    }

    private LinearLayout buildReceiptCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(18));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF141417);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), 0x55A3D223);
        card.setBackground(bg);

        // Brand header
        TextView brand = mono("STRONGLY CLUB", 17, 900, LIME);
        brand.setGravity(Gravity.CENTER);
        brand.setLetterSpacing(0.14f);
        card.addView(brand, new LinearLayout.LayoutParams(-1, -2));

        TextView sub = mono("OFFICIAL WORKOUT RECEIPT", 10.5f, 700, 0x99FFFFFF);
        sub.setGravity(Gravity.CENTER);
        sub.setLetterSpacing(0.08f);
        card.addView(sub, Kit.lp(this, -1, -2, 0, 3, 0, 8));

        String now = new SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US).format(new Date()).toUpperCase(Locale.ROOT);
        TextView stamp = mono(now, 10, 500, 0x66FFFFFF);
        stamp.setGravity(Gravity.CENTER);
        card.addView(stamp, Kit.lp(this, -1, -2, 0, 0, 0, 12));

        card.addView(dashedDivider());

        String athlete = Session.userName() != null && !Session.userName().isEmpty()
                ? Session.userName().toUpperCase(Locale.ROOT)
                : "ATHLETE";
        card.addView(receiptRow("ATHLETE", athlete, 0xFFFFFFFF));
        card.addView(receiptRow("WORKOUT", workoutTitle.toUpperCase(Locale.ROOT), 0xFFFFFFFF));
        card.addView(receiptRow("SESSION", String.format(Locale.US, "DAY %02d", dayNumber), LIME));
        card.addView(receiptRow("DURATION", formatDuration(elapsedSeconds), 0xFFFFFFFF));
        card.addView(receiptRow("CALORIES", calories + " KCAL", 0xFFFFFFFF));
        card.addView(receiptRow("EXERCISES", exerciseCount + " DONE", 0xFFFFFFFF));

        int streak = StreakManager.currentStreak();
        if (streak > 0) {
            card.addView(receiptRow("STREAK", "🔥 " + streak + (streak == 1 ? " DAY" : " DAYS"), LIME));
        }

        LinearLayout feelingRow = receiptRow("FEELING", selectedFeedback.toUpperCase(Locale.ROOT), 0xCCFFFFFF);
        receiptFeelingVal = (TextView) feelingRow.getChildAt(1);
        card.addView(feelingRow);

        card.addView(dashedDivider());

        // Highlight totals
        LinearLayout auraRow = new LinearLayout(this);
        auraRow.setGravity(Gravity.CENTER_VERTICAL);
        auraRow.addView(mono("AURA EARNED", 13, 900, 0xFFFFFFFF), new LinearLayout.LayoutParams(0, -2, 1f));
        auraRow.addView(mono("+100 AURA ⚡", 14, 900, LIME));
        card.addView(auraRow, Kit.lp(this, -1, -2, 0, 4, 0, 6));

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        statusRow.addView(mono("STATUS", 11.5f, 700, 0x8AFFFFFF), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView lockedPill = mono("LOCKED IN 🔒", 10.5f, 900, INK);
        lockedPill.setBackground(Kit.rounded(this, LIME, 8));
        lockedPill.setPadding(dp(8), dp(3), dp(8), dp(3));
        statusRow.addView(lockedPill);
        card.addView(statusRow, Kit.lp(this, -1, -2, 0, 0, 0, 14));

        // Barcode
        card.addView(new BarcodeView(this), new LinearLayout.LayoutParams(-1, dp(34)));

        TextView thanks = mono("THANK YOU FOR SWEATING • #STRONGLY", 9.5f, 600, 0x59FFFFFF);
        thanks.setGravity(Gravity.CENTER);
        thanks.setLetterSpacing(0.06f);
        card.addView(thanks, Kit.lp(this, -1, -2, 0, 8, 0, 0));

        return card;
    }

    private LinearLayout receiptRow(String key, String val, int valColor) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView k = mono(key, 11.5f, 600, 0x80FFFFFF);
        row.addView(k);
        TextView v = mono(val, 11.5f, 800, valColor);
        v.setGravity(Gravity.END);
        v.setSingleLine(true);
        v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.setMarginStart(dp(12));
        row.addView(v, vlp);
        row.setLayoutParams(Kit.lp(this, -1, -2, 0, 0, 0, 7));
        return row;
    }

    private View dashedDivider() {
        TextView line = mono("- - - - - - - - - - - - - - - - - - - - - -", 11, 500, 0x33FFFFFF);
        line.setSingleLine(true);
        line.setGravity(Gravity.CENTER);
        line.setLayoutParams(Kit.lp(this, -1, -2, 0, 2, 0, 10));
        return line;
    }

    private TextView mono(String text, float sp, int weight, int color) {
        TextView tv = Kit.text(this, text, sp, weight, color);
        tv.setTypeface(Typeface.MONOSPACE, weight >= 700 ? Typeface.BOLD : Typeface.NORMAL);
        return tv;
    }

    private LinearLayout buildClassicCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));

        GradientDrawable cardBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF1A2210, 0xFF161619}
        );
        cardBg.setCornerRadius(dp(24));
        cardBg.setStroke(dp(1), 0x55B4F000);
        card.setBackground(cardBg);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = Kit.text(this, "STRONGLY", 15, 900, LIME);
        brand.setLetterSpacing(0.12f);
        header.addView(brand);
        header.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView dayBadge = Kit.text(this, "DAY " + dayNumber, 11, 800, INK);
        dayBadge.setBackground(Kit.rounded(this, LIME, 12));
        dayBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        header.addView(dayBadge);
        card.addView(header, new LinearLayout.LayoutParams(-1, -2));

        TextView titleTv = Kit.text(this, workoutTitle, 22, 800, 0xFFFFFFFF);
        card.addView(titleTv, Kit.lp(this, -1, -2, 0, 12, 0, 18));

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(statBox(Icons.TIMER_OUTLINED, formatDuration(elapsedSeconds), "Duration"),
                new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(0, -2, 1f);
        midLp.setMarginStart(dp(10));
        midLp.setMarginEnd(dp(10));
        stats.addView(statBox(Icons.FIRE_ROUNDED, calories + " kcal", "Calories"), midLp);
        stats.addView(statBox(Icons.FITNESS_CENTER_ROUNDED, String.valueOf(exerciseCount), "Exercises"),
                new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(stats, new LinearLayout.LayoutParams(-1, -2));

        TextView footer = Kit.text(this, "Consistency builds strength. Keep going!", 12, 500, 0x80FFFFFF);
        footer.setGravity(Gravity.CENTER);
        card.addView(footer, Kit.lp(this, -1, -2, 0, 16, 0, 0));
        return card;
    }

    private LinearLayout statBox(int icon, String value, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(8), dp(14), dp(8), dp(14));
        box.setBackground(Kit.rounded(this, 0xFF101012, 16, 1, 0x14FFFFFF));
        box.addView(Icons.view(this, icon, 20, LIME));
        TextView val = Kit.text(this, value, 16, 800, 0xFFFFFFFF);
        box.addView(val, Kit.lp(this, -2, -2, 0, 8, 0, 2));
        TextView lbl = Kit.text(this, label, 11, 500, 0x80FFFFFF);
        box.addView(lbl);
        return box;
    }

    private void updateFeedbackPills() {
        for (int i = 0; i < FEEDBACK_OPTIONS.length; i++) {
            boolean selected = FEEDBACK_OPTIONS[i].equals(selectedFeedback);
            TextView pill = feedbackPills[i];
            if (pill == null) continue;
            pill.setBackground(Kit.rounded(this, selected ? LIME : 0xFF161619, 14, 1, selected ? LIME : 0x1AFFFFFF));
            pill.setTextColor(selected ? INK : 0xCCFFFFFF);
        }
    }

    private void shareStoryCard() {
        String shareText = String.format(Locale.US,
                "Locked in 🔒 Day %d of %s on STRONGLY! (%s • %d kcal • %d exercises • +100 Aura)",
                dayNumber, workoutTitle, formatDuration(elapsedSeconds), calories, exerciseCount);

        Uri imageUri = renderStoryToUri();
        Intent share = new Intent(Intent.ACTION_SEND);
        share.putExtra(Intent.EXTRA_TEXT, shareText);
        if (imageUri != null) {
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, imageUri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            share.setType("text/plain");
        }
        try {
            startActivity(Intent.createChooser(share, "Share Workout Story"));
        } catch (Exception e) {
            Toast.makeText(this, "No app found to share.", Toast.LENGTH_SHORT).show();
        }
    }

    /** Renders a 1080x1920 (9:16) Instagram Story-ready PNG featuring the selected summary card. */
    private Uri renderStoryToUri() {
        if (activeShareCard == null || activeShareCard.getWidth() <= 0 || activeShareCard.getHeight() <= 0) return null;
        try {
            int cw = activeShareCard.getWidth();
            int ch = activeShareCard.getHeight();
            Bitmap cardBmp = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
            Canvas cardCanvas = new Canvas(cardBmp);
            activeShareCard.draw(cardCanvas);

            int sw = 1080;
            int sh = 1920;
            Bitmap story = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(story);

            // Dark gradient background with neon lime top glow
            Paint bgPaint = new Paint();
            bgPaint.setShader(new LinearGradient(0, 0, 0, sh,
                    new int[]{0xFF16200A, 0xFF09090B, 0xFF09090B},
                    new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, sw, sh, bgPaint);

            // Top Story header
            Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            titlePaint.setColor(LIME);
            titlePaint.setTextSize(46f);
            titlePaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            titlePaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("LOCKED IN 🔒", sw / 2f, 220f, titlePaint);

            Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            subPaint.setColor(0xB3FFFFFF);
            subPaint.setTextSize(30f);
            subPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("WORKOUT COMPLETED • STRONGLY", sw / 2f, 275f, subPaint);

            // Scale card cleanly into center
            float targetW = sw - 140f;
            float scale = targetW / cw;
            float drawH = ch * scale;
            float topY = (sh - drawH) / 2f + 30f;

            c.save();
            c.translate(70f, topY);
            c.scale(scale, scale);
            c.drawBitmap(cardBmp, 0, 0, null);
            c.restore();
            cardBmp.recycle();

            // Bottom Story watermark
            Paint footPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            footPaint.setColor(0x80FFFFFF);
            footPaint.setTextSize(26f);
            footPaint.setTypeface(Typeface.MONOSPACE);
            footPaint.setTextAlign(Paint.Align.CENTER);
            c.drawText("STRONGLY • BECOME YOUR STRONGEST", sw / 2f, sh - 120f, footPaint);

            File dir = new File(getCacheDir(), "shared");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "strongly_story_receipt.png");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                story.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            story.recycle();
            return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
        } catch (Exception e) {
            return null;
        }
    }

    private static String formatDuration(int sec) {
        int display = sec > 0 ? sec : 600;
        return String.format(Locale.US, "%02d:%02d", display / 60, display % 60);
    }

    private void finishWithResult() {
        Intent out = new Intent();
        out.putExtra(EXTRA_FEEDBACK, selectedFeedback);
        out.putExtra(EXTRA_ELAPSED, elapsedSeconds);
        setResult(RESULT_OK, out);
        finish();
    }

    @Override
    public void onBackPressed() {
        finishWithResult();
    }

    /** Crisp decorative receipt barcode drawn directly on Canvas. */
    private static final class BarcodeView extends View {
        private static final int[] PATTERN = {3, 1, 2, 1, 4, 2, 1, 3, 1, 2, 3, 1, 1, 4, 2, 1, 2, 3, 1, 2, 1, 4, 1, 3, 2, 1, 3, 2, 1, 2};
        private final Paint paint = new Paint();

        BarcodeView(Context context) {
            super(context);
            paint.setColor(0xCCFFFFFF);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            int totalUnits = 0;
            for (int p : PATTERN) totalUnits += p + 1;
            float unitW = (float) w / totalUnits;
            float x = 0f;
            for (int i = 0; i < PATTERN.length; i++) {
                float barW = PATTERN[i] * unitW;
                paint.setColor(i % 7 == 0 ? Kit.LIME : 0xCCFFFFFF);
                canvas.drawRect(x, 0, x + barW, h, paint);
                x += barW + unitW;
            }
        }
    }
}
