package com.jeladastudios.ftsdeepwaters.creature;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One species, as tools/creatures.py describes it: its size, its depth, how it behaves. Read from the mod's own jar at
 * start-up, before the registries, so every species gets its entity type.
 */
public final class CreatureData {
    public String id;
    public String name;
    public String plan;
    public String archetype;
    public String zone;
    /** Block heights of the shallow and the deep end of its range. */
    public int[] y;
    public int[] metres;
    public float width;
    public float height;
    public double health;
    public double speed;
    public double damage;
    /** 0 shy, 1 defends itself, 2 hunts other creatures, 3 hunts divers too. */
    public int aggression;
    public int[] group;
    public List<String> abilities;
    public boolean prey;
    public String climate;
    public String size;
    public boolean glow;
    public boolean translucent;
    public int[] egg;
    public List<String> animations;
    /** The model's own extent in blocks: length along the body, height, width. */
    public float length;
    public float model_height;
    public float model_width;
    /** A mythic creature or the trench crawler: spawned by its own rules, fought under a boss bar. */
    public boolean boss;
    private transient Set<String> abilitySet;

    private static volatile Map<String, CreatureData> all;

    public static Map<String, CreatureData> all() {
        Map<String, CreatureData> m = all;
        return m != null ? m : load();
    }

    private static synchronized Map<String, CreatureData> load() {
        if (all == null) {
            try (InputStream in = CreatureData.class.getResourceAsStream("/fts_deepwaters/creatures.json")) {
                List<CreatureData> list = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<List<CreatureData>>() {
                }.getType());
                Map<String, CreatureData> map = new LinkedHashMap<>();
                for (CreatureData d : list) map.put(d.id, d);
                all = map;
            } catch (Exception e) {
                throw new IllegalStateException("fts_deepwaters: creatures.json is missing or broken", e);
            }
        }
        return all;
    }

    public boolean has(String ability) {
        if (abilitySet == null) abilitySet = Set.copyOf(abilities);
        return abilitySet.contains(ability);
    }

    public boolean hasAnimation(String name) {
        return animations.contains(name);
    }

    /** The shallow (higher) end of its band. */
    public int top() {
        return y[0];
    }

    public int bottom() {
        return y[1];
    }

    public boolean walker() {
        return has("walker");
    }

    public boolean sessile() {
        return has("sessile");
    }

    /** Lives on or near the floor: spawns only close above it. */
    public boolean nearFloor() {
        return walker() || sessile() || has("ambush") || has("bury") || has("home") || has("scavenger") || "benthic".equals(archetype);
    }

    /** A rough order of size, for who can eat whom. */
    public int sizeRank() {
        return switch (size) {
            case "S" -> 0;
            case "M" -> 1;
            case "L" -> 2;
            default -> 3;
        };
    }
}
