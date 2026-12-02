package com.jeladastudios.ftsdeepwaters.dive;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

/** A breathing mix, by the fraction of oxygen and helium in it; the rest is nitrogen. */
public record Gas(double oxygen, double helium) {
    public static final Gas AIR = new Gas(0.21, 0.0);
    public static final Gas EAN32 = new Gas(0.32, 0.0);
    public static final Gas TRIMIX_18_45 = new Gas(0.18, 0.45);

    public double nitrogen() {
        return 1.0 - oxygen - helium;
    }

    /** The deepest it is breathed at, in metres, with the oxygen kept under {@code ppo2} bar. */
    public double maxDepth(double ppo2) {
        return (ppo2 / oxygen - Pressure.SURFACE) * 10.0;
    }

    /** The shallowest it keeps a diver awake: oxygen over 0.16 bar. */
    public double minDepth() {
        return Math.max(0.0, (0.16 / oxygen - Pressure.SURFACE) * 10.0);
    }

    public boolean isAir() {
        return Math.abs(oxygen - 0.21) < 0.005 && helium < 0.005;
    }

    /** The name a diver writes on the cylinder: Air, EAN32, Tx 18/45. */
    public String label() {
        if (isAir()) return "Air";
        int o = (int) Math.round(oxygen * 100), h = (int) Math.round(helium * 100);
        if (h == 0) return "EAN" + o;
        if (o + h >= 99) return String.format(Locale.ROOT, "Hx %d/%d", o, h);
        return String.format(Locale.ROOT, "Tx %d/%d", o, h);
    }

    /** The same mix, to the percent. */
    public boolean same(Gas o) {
        return Math.abs(oxygen - o.oxygen) < 0.005 && Math.abs(helium - o.helium) < 0.005;
    }

    /** The label as the player reads it: "Air" in their language, the others as divers write them. */
    public net.minecraft.network.chat.Component name() {
        return isAir() ? net.minecraft.network.chat.Component.translatable("gas.fts_deepwaters.air") : net.minecraft.network.chat.Component.literal(label());
    }

    /** The mixes the compressor blends, in the order its selector steps through them. */
    public static final Gas[] BLENDS = {AIR, EAN32, TRIMIX_18_45};

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putDouble("o2", oxygen);
        t.putDouble("he", helium);
        return t;
    }

    public static Gas load(CompoundTag t) {
        return t.contains("o2") ? new Gas(t.getDouble("o2"), t.getDouble("he")) : AIR;
    }
}
