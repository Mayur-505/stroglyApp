package com.strongly.strongly.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.Set;

/** Tracks daily workout completion dates in Prefs and computes current streak & weekly dots. */
public final class StreakManager {
    private static final String KEY_DATES = "streak_completed_dates";

    private StreakManager() {}

    public static Set<String> getDates() {
        String raw = Prefs.getString(KEY_DATES, "");
        Set<String> set = new HashSet<>();
        if (raw == null || raw.isEmpty()) return set;
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) set.add(trimmed);
        }
        return set;
    }

    private static void saveDates(Set<String> dates) {
        StringBuilder sb = new StringBuilder();
        for (String d : dates) {
            if (sb.length() > 0) sb.append(',');
            sb.append(d);
        }
        Prefs.putString(KEY_DATES, sb.toString());
    }

    public static void recordToday() {
        Set<String> dates = getDates();
        String today = LocalDate.now().toString();
        if (dates.add(today)) {
            saveDates(dates);
        }
    }

    public static boolean isCompletedToday() {
        return getDates().contains(LocalDate.now().toString());
    }

    public static int currentStreak() {
        Set<String> dates = getDates();
        if (dates.isEmpty()) return 0;
        LocalDate cursor = LocalDate.now();
        if (!dates.contains(cursor.toString())) {
            cursor = cursor.minusDays(1);
            if (!dates.contains(cursor.toString())) return 0;
        }
        int count = 0;
        while (dates.contains(cursor.toString())) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    /** Returns 7 booleans for Sun..Sat of the current week. */
    public static boolean[] currentWeekStatuses() {
        Set<String> dates = getDates();
        LocalDate sunday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        boolean[] out = new boolean[7];
        for (int i = 0; i < 7; i++) {
            out[i] = dates.contains(sunday.plusDays(i).toString());
        }
        return out;
    }
}
