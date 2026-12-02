package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.dive.DiveState;
import com.jeladastudios.ftsdeepwaters.dive.Diving;
import com.jeladastudios.ftsdeepwaters.dive.Gas;
import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.dive.Tissues;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;

/** Checks of the diving model: against published no-stop times, then a dive by a stand-in player in the world. */
final class DiveProbe {
    private DiveProbe() {
    }

    static void run(ServerLevel level) {
        for (int depth : new int[]{12, 18, 24, 30, 40, 50}) {
            Tissues t = new Tissues();
            log("air at {} m: no-stop {} min (GF 100), {} min (GF 85)", depth,
                    t.noStopTime(Gas.AIR, Pressure.at(depth, Pressure.SURFACE), Pressure.SURFACE, 1.0),
                    t.noStopTime(Gas.AIR, Pressure.at(depth, Pressure.SURFACE), Pressure.SURFACE, 0.85));
        }
        Tissues e = new Tissues();
        log("EAN32 at 30 m: no-stop {} min (GF 85)", e.noStopTime(Gas.EAN32, Pressure.at(30, Pressure.SURFACE), Pressure.SURFACE, 0.85));
        plan("air 40 m x 25 min", Gas.AIR, 40, 25);
        plan("air 30 m x 40 min", Gas.AIR, 30, 40);
        plan("Tx 18/45 60 m x 20 min", Gas.TRIMIX_18_45, 60, 20);

        BlockPos spot = sea(level);
        if (spot == null) {
            log("no water deep enough near spawn for the dive");
            return;
        }
        dive(level, spot, false);
        dive(level, spot, true);
    }

    private static void plan(String name, Gas gas, double depth, double minutes) {
        Tissues t = new Tissues();
        double ambient = Pressure.at(depth, Pressure.SURFACE);
        t.breathe(gas, (Pressure.SURFACE + ambient) / 2, depth / 18.0);
        t.breathe(gas, ambient, minutes);
        Tissues.Plan p = t.plan(gas, depth, Pressure.SURFACE, 0.30, 0.85);
        log("{}: first stop {} m for {} min, {} min to the surface", name, (int) p.stopDepth(), p.stopMinutes(), p.totalMinutes());
    }

    /** Open sea near spawn at least six blocks deep. */
    private static BlockPos sea(ServerLevel level) {
        for (int r = 0; r < 4000; r += 64) {
            for (int a = 0; a < 16; a++) {
                int x = (int) (r * Math.cos(a * Math.PI / 8)), z = (int) (r * Math.sin(a * Math.PI / 8));
                level.getChunk(x >> 4, z >> 4);
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                if (floor < 55 && level.getFluidState(new BlockPos(x, 62, z)).is(FluidTags.WATER)) return new BlockPos(x, floor, z);
            }
        }
        return null;
    }

    /** 25 minutes at 40 m on air, then up: straight to the surface, or with the stops the computer gives. */
    private static void dive(ServerLevel level, BlockPos spot, boolean stops) {
        FakePlayer p = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(("diver" + stops).getBytes()), "diver"));
        p.getPersistentData().remove("fts_deepwaters:dive");
        ItemStack scuba = ScubaSetItem.filled(new ItemStack(ModItems.TWIN_SCUBA.get()), Gas.AIR);
        p.setItemSlot(EquipmentSlot.CHEST, scuba);
        double deepY = 62.9 - 4.0 - 1.62;
        p.setPos(spot.getX() + 0.5, deepY, spot.getZ() + 0.5);
        run(p, 30 * 20);
        double startBar = ScubaSetItem.bar(p.getItemBySlot(EquipmentSlot.CHEST));
        run(p, 25 * 60 * 20);
        DiveState s = DiveState.of(p);
        log("{}: after 25 min at {} m: {} bar left, CNS {}%, gas cost {} bar", stops ? "STOPS" : "DIRECT", String.format(Locale.ROOT, "%.1f", s.lastDepth),
                String.format(Locale.ROOT, "%.0f", ScubaSetItem.bar(p.getItemBySlot(EquipmentSlot.CHEST))), String.format(Locale.ROOT, "%.1f", s.cns),
                String.format(Locale.ROOT, "%.0f", startBar - ScubaSetItem.bar(p.getItemBySlot(EquipmentSlot.CHEST))));
        if (stops) {
            // Up a block at a time, waiting at each depth until the ceiling allows the next: as the computer tells it.
            for (double y = deepY; y < 62.9 - 1.62; y += 0.3) {
                p.setPos(p.getX(), y, p.getZ());
                int guard = 0;
                while (guard++ < 3600) {
                    DiveState now = DiveState.of(p);
                    double nextDepth = Math.max(0, Pressure.depth(p.level(), p.getEyeY(), 62) - 3.0);
                    if (now.tissues.ceiling(0.85) <= Pressure.at(nextDepth, Pressure.SURFACE) + 0.001) break;
                    run(p, 20);
                }
                // 3 m in 20 s: 9 m a minute, the rate taught on every course.
                run(p, 400);
            }
        } else {
            p.setPos(p.getX(), 63.5, p.getZ());
        }
        p.setPos(p.getX(), 63.5, p.getZ());
        for (int m = 0; m <= 30; m += 5) {
            DiveState now = DiveState.of(p);
            log("{}: {} min after surfacing: bubbles {}, over the limit {}", stops ? "STOPS" : "DIRECT", m, String.format(Locale.ROOT, "%.2f", now.bubbles),
                    String.format(Locale.ROOT, "%.2f", now.tissues.supersaturation(Pressure.SURFACE)));
            run(p, 5 * 60 * 20);
        }
    }

    private static void run(FakePlayer p, int ticks) {
        for (int i = 0; i < ticks; i++) {
            p.tickCount++;
            p.baseTick();
            Diving.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        }
    }

    private static void log(String message, Object... args) {
        FtsDeepWaters.LOG.info("DIVE " + message, args);
    }
}
