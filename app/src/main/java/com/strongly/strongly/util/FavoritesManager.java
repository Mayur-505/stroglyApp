package com.strongly.strongly.util;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.strongly.strongly.model.CategoryWorkoutItem;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Stores user's favorite/saved workouts locally in Prefs and syncs toggles with backend. */
public final class FavoritesManager {
    private static final String KEY_FAVORITES = "favorite_workouts_json";
    private static final Gson GSON = new Gson();

    private FavoritesManager() {}

    public static List<CategoryWorkoutItem> getAll() {
        List<CategoryWorkoutItem> out = new ArrayList<>();
        String raw = Prefs.getString(KEY_FAVORITES, "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JsonArray arr = GSON.fromJson(raw, JsonArray.class);
            if (arr != null) {
                for (JsonElement el : arr) {
                    if (el.isJsonObject()) {
                        out.add(fromSavedJson(el.getAsJsonObject()));
                    }
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static Set<String> getFavoriteIds() {
        Set<String> ids = new HashSet<>();
        for (CategoryWorkoutItem item : getAll()) {
            if (item.id != null && !item.id.isEmpty()) ids.add(item.id);
        }
        return ids;
    }

    public static boolean isFavorite(String id) {
        if (id == null || id.isEmpty()) return false;
        return getFavoriteIds().contains(id);
    }

    /** Toggles a workout in favorites and returns the new favorite state. */
    public static boolean toggle(CategoryWorkoutItem item) {
        if (item == null || item.id == null || item.id.isEmpty()) return false;
        List<CategoryWorkoutItem> list = getAll();
        int found = -1;
        for (int i = 0; i < list.size(); i++) {
            if (item.id.equals(list.get(i).id)) {
                found = i;
                break;
            }
        }
        boolean nowFav;
        if (found >= 0) {
            list.remove(found);
            nowFav = false;
        } else {
            list.add(0, item);
            nowFav = true;
        }
        saveAll(list);
        syncToggle(item.id);
        return nowFav;
    }

    public static boolean togglePlan(String planId, String title, String heroImage, String duration) {
        return toggle(new CategoryWorkoutItem(
                planId,
                title != null ? title : "Workout Plan",
                "Saved",
                6,
                duration != null && !duration.isEmpty() ? duration : "20 min",
                heroImage != null ? heroImage : "assets/images/featured_workout.jpg",
                true
        ));
    }

    private static void saveAll(List<CategoryWorkoutItem> list) {
        JsonArray arr = new JsonArray();
        for (CategoryWorkoutItem it : list) {
            JsonObject o = new JsonObject();
            o.addProperty("id", it.id);
            o.addProperty("title", it.title);
            o.addProperty("category", it.category);
            o.addProperty("levels", it.levels);
            o.addProperty("duration", it.duration);
            o.addProperty("imagePath", it.imagePath);
            o.addProperty("isFree", it.isFree);
            arr.add(o);
        }
        Prefs.putString(KEY_FAVORITES, GSON.toJson(arr));
    }

    private static CategoryWorkoutItem fromSavedJson(JsonObject o) {
        String id = o.has("id") ? o.get("id").getAsString() : "";
        String title = o.has("title") ? o.get("title").getAsString() : "";
        String cat = o.has("category") ? o.get("category").getAsString() : "Saved";
        int levels = o.has("levels") ? o.get("levels").getAsInt() : 6;
        String dur = o.has("duration") ? o.get("duration").getAsString() : "20 min";
        String img = o.has("imagePath") ? o.get("imagePath").getAsString() : "assets/images/featured_workout.jpg";
        boolean free = !o.has("isFree") || o.get("isFree").getAsBoolean();
        return new CategoryWorkoutItem(id, title, cat, levels, dur, img, free);
    }

    private static void syncToggle(String workoutId) {
        if (!Session.isAuthenticated()) return;
        JsonObject body = new JsonObject();
        body.addProperty("workoutId", workoutId);
        ApiClient.get().post(ApiConstants.TOGGLE_FAVORITE, body, r -> { });
    }
}
