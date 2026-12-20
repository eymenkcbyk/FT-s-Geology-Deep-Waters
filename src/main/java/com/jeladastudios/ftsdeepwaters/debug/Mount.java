package com.jeladastudios.ftsdeepwaters.debug;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.world.entity.Entity;

/**
 * Seats a stand-in player in a vehicle. NeoForge's fake players refuse to ride (FakePlayer#startRiding returns false),
 * so the probes do what Entity#startRiding does for a real one: set the rider's vehicle and add it to the passengers.
 */
final class Mount {
    private Mount() {
    }

    static void ride(Entity rider, Entity vehicle) {
        try {
            if (rider.isPassenger()) rider.stopRiding();
            Field f = Entity.class.getDeclaredField("vehicle");
            f.setAccessible(true);
            f.set(rider, vehicle);
            Method add = Entity.class.getDeclaredMethod("addPassenger", Entity.class);
            add.setAccessible(true);
            add.invoke(vehicle, rider);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not seat the stand-in player", e);
        }
    }
}
