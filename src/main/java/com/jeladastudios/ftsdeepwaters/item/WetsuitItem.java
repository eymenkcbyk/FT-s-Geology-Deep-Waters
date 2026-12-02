package com.jeladastudios.ftsdeepwaters.item;

/** A neoprene suit: a thin layer of water warmed by the body and kept there. */
public final class WetsuitItem extends GearItem {
    private final double insulation;

    public WetsuitItem(double insulation, String texture, Properties properties) {
        super(DiveGear.NEOPRENE, Type.LEGGINGS, texture, properties);
        this.insulation = insulation;
    }

    public double insulation() {
        return insulation;
    }
}
