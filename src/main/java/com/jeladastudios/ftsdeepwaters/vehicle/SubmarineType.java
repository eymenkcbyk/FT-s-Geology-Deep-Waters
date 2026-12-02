package com.jeladastudios.ftsdeepwaters.vehicle;

/**
 * The three submarines. Depths are in metres: what the hull is good for as built, and the most its strongest plates
 * can take. A bathyscaphe's float of petrol and its steel sphere take it to the bottom of a trench.
 */
public enum SubmarineType {
    EXPLORER("explorer_submarine", 2, 300, 1000, 1.0, 0.7, 120_000, 0, 2.4F, 1.7F),
    WORKER("work_submarine", 4, 1000, 3000, 0.7, 0.6, 240_000, 18, 3.2F, 2.3F),
    BATHYSCAPHE("bathyscaphe", 3, 3000, 7000, 0.3, 1.3, 180_000, 0, 3.0F, 3.4F);

    public final String id;
    public final int seats;
    public final int baseDepth;
    public final int maxDepth;
    public final double speed;
    public final double vertical;
    public final int battery;
    public final int cargo;
    public final float width;
    public final float height;

    SubmarineType(String id, int seats, int baseDepth, int maxDepth, double speed, double vertical, int battery, int cargo, float width, float height) {
        this.id = id;
        this.seats = seats;
        this.baseDepth = baseDepth;
        this.maxDepth = maxDepth;
        this.speed = speed;
        this.vertical = vertical;
        this.battery = battery;
        this.cargo = cargo;
        this.width = width;
        this.height = height;
    }
}
