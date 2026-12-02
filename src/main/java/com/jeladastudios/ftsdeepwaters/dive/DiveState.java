package com.jeladastudios.ftsdeepwaters.dive;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** What a diver's body carries from one moment to the next: dissolved gas, oxygen dose, bubbles, warmth. */
public final class DiveState {
    private static final String KEY = "fts_deepwaters:dive";

    public final Tissues tissues = new Tissues();
    /** Percent of the day's oxygen allowance used. */
    public double cns;
    /** Gas come out of solution: past 1 it is felt. */
    public double bubbles;
    /** Body warmth, 100 is normal. */
    public double warmth = 100.0;
    public double maxDepth;
    /** Seconds since the dive began, and since the diver last surfaced. */
    public int diveSeconds;
    public int surfaceSeconds = Integer.MAX_VALUE / 2;
    /** Ticks left while a convulsion keeps the regulator out of the mouth. */
    public int convulsion;
    public double lastDepth;
    public double ascentRate;

    public static DiveState of(Player player) {
        DiveState s = new DiveState();
        CompoundTag root = player.getPersistentData();
        if (root.contains(KEY)) {
            CompoundTag t = root.getCompound(KEY);
            s.tissues.load(t.getCompound("tissues"));
            s.cns = t.getDouble("cns");
            s.bubbles = t.getDouble("bubbles");
            s.warmth = t.contains("warmth") ? t.getDouble("warmth") : 100.0;
            s.maxDepth = t.getDouble("max");
            s.diveSeconds = t.getInt("dive");
            s.surfaceSeconds = t.contains("surface") ? t.getInt("surface") : Integer.MAX_VALUE / 2;
            s.convulsion = t.getInt("convulsion");
            s.lastDepth = t.getDouble("last");
            s.ascentRate = t.getDouble("rate");
        } else {
            s.tissues.reset(Pressure.air(player.level(), player.getY()));
        }
        return s;
    }

    public void save(Player player) {
        CompoundTag t = new CompoundTag();
        t.put("tissues", tissues.save());
        t.putDouble("cns", cns);
        t.putDouble("bubbles", bubbles);
        t.putDouble("warmth", warmth);
        t.putDouble("max", maxDepth);
        t.putInt("dive", diveSeconds);
        t.putInt("surface", surfaceSeconds);
        t.putInt("convulsion", convulsion);
        t.putDouble("last", lastDepth);
        t.putDouble("rate", ascentRate);
        player.getPersistentData().put(KEY, t);
    }
}
