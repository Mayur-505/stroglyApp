package com.strongly.strongly.util;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.strongly.strongly.billing.PremiumService;
import com.strongly.strongly.model.CustomRoutine;
import com.strongly.strongly.net.ApiClient;
import com.strongly.strongly.net.ApiConstants;

import java.util.ArrayList;
import java.util.List;

/** Manages user-created custom workout routines (1 free, unlimited for Premium) and syncs with backend. */
public final class RoutineManager {
    public static final int FREE_LIMIT = 1;
    private static final String KEY_ROUTINES = "custom_routines_json";
    private static final Gson GSON = new Gson();

    private RoutineManager() {}

    public static List<CustomRoutine> getAll() {
        List<CustomRoutine> out = new ArrayList<>();
        String raw = Prefs.getString(KEY_ROUTINES, "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JsonArray arr = GSON.fromJson(raw, JsonArray.class);
            if (arr != null) {
                for (JsonElement el : arr) {
                    if (el.isJsonObject()) {
                        out.add(CustomRoutine.fromJson(el.getAsJsonObject()));
                    }
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static CustomRoutine findById(String id) {
        if (id == null) return null;
        for (CustomRoutine r : getAll()) {
            if (id.equals(r.id)) return r;
        }
        return null;
    }

    public static boolean canCreateNew() {
        return PremiumService.get().isPremium() || getAll().size() < FREE_LIMIT;
    }

    public static void save(CustomRoutine routine) {
        if (routine == null) return;
        List<CustomRoutine> list = getAll();
        int idx = -1;
        for (int i = 0; i < list.size(); i++) {
            if (routine.id.equals(list.get(i).id)) {
                idx = i;
                break;
            }
        }
        if (idx >= 0) {
            list.set(idx, routine);
        } else {
            list.add(0, routine);
        }
        saveAll(list);
        if (Session.isAuthenticated()) {
            ApiClient.get().post(ApiConstants.USER_ROUTINES, routine.toJson(), r -> { });
        }
    }

    public static void delete(String routineId) {
        if (routineId == null) return;
        List<CustomRoutine> list = getAll();
        List<CustomRoutine> kept = new ArrayList<>();
        for (CustomRoutine r : list) {
            if (!routineId.equals(r.id)) kept.add(r);
        }
        saveAll(kept);
        if (Session.isAuthenticated()) {
            ApiClient.get().delete(ApiConstants.USER_ROUTINES + "/" + routineId, r -> { });
        }
    }

    private static void saveAll(List<CustomRoutine> list) {
        JsonArray arr = new JsonArray();
        for (CustomRoutine r : list) arr.add(r.toJson());
        Prefs.putString(KEY_ROUTINES, GSON.toJson(arr));
    }
}
