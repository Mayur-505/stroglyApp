package com.strongly.strongly.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;

/** A user-created custom workout routine composed of selected Exercise items. */
public class CustomRoutine {
    public final String id;
    public final String title;
    public final ArrayList<PlanModels.Exercise> exercises;

    public CustomRoutine(String id, String title, ArrayList<PlanModels.Exercise> exercises) {
        this.id = id;
        this.title = title;
        this.exercises = exercises != null ? exercises : new ArrayList<>();
    }

    public int estimatedMinutes() {
        int totalSec = 0;
        for (PlanModels.Exercise e : exercises) {
            totalSec += parseSeconds(e.duration);
        }
        return Math.max(1, Math.round(totalSec / 60f));
    }

    private static int parseSeconds(String dur) {
        if (dur == null) return 30;
        String lower = dur.toLowerCase();
        String digits = lower.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 30;
        try {
            int n = Integer.parseInt(digits);
            if (lower.contains("min")) return n * 60;
            if (lower.contains("s") || lower.contains("sec")) return n;
            return Math.max(15, n * 3); // reps -> ~3s per rep
        } catch (Exception e) {
            return 30;
        }
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("title", title);
        JsonArray arr = new JsonArray();
        for (PlanModels.Exercise e : exercises) {
            JsonObject eo = new JsonObject();
            eo.addProperty("id", e.id);
            eo.addProperty("title", e.title);
            eo.addProperty("targetArea", e.targetArea);
            eo.addProperty("imagePath", e.imagePath);
            eo.addProperty("imagePathEnd", e.imagePathEnd);
            eo.addProperty("videoUrl", e.videoUrl);
            eo.addProperty("duration", e.duration);
            JsonArray inst = new JsonArray();
            for (String s : e.instructions) inst.add(s);
            eo.add("instructions", inst);
            JsonArray tips = new JsonArray();
            for (String s : e.keyTips) tips.add(s);
            eo.add("keyTips", tips);
            arr.add(eo);
        }
        o.add("exercises", arr);
        return o;
    }

    public static CustomRoutine fromJson(JsonObject o) {
        String id = o.has("id") && !o.get("id").isJsonNull() ? o.get("id").getAsString() : "";
        String title = o.has("title") && !o.get("title").isJsonNull() ? o.get("title").getAsString() : "Custom Routine";
        ArrayList<PlanModels.Exercise> list = new ArrayList<>();
        if (o.has("exercises") && o.get("exercises").isJsonArray()) {
            for (JsonElement el : o.getAsJsonArray("exercises")) {
                if (el.isJsonObject()) {
                    list.add(PlanModels.Exercise.fromJson(el.getAsJsonObject()));
                }
            }
        }
        return new CustomRoutine(id, title, list);
    }
}
