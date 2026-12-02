package com.jeladastudios.ftsdeepwaters.item;

/** Mask and snorkel: the eye sees under water through air, and a diver face down at the surface breathes. */
public final class MaskItem extends GearItem {
    public MaskItem(Properties properties) {
        super(DiveGear.GLASS_AND_RUBBER, Type.HELMET, "mask", properties);
    }
}
