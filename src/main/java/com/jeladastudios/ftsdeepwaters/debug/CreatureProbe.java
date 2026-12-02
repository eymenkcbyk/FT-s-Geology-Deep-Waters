package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.creature.CreatureData;
import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * Lets every species live for half a minute in one deep column of sea, then reports: did it move, did it keep to its
 * depth, did a school stay together, did anything die or throw.
 */
final class CreatureProbe {
    private static final int TICKS = 600;
    private static final Map<String, List<SeaCreature>> SPAWNED = new HashMap<>();
    private static final Map<SeaCreature, Vec3> START = new HashMap<>();
    private static final Map<SeaCreature, int[]> INBAND = new HashMap<>();
    private static int ticks;
    private static MinecraftServer server;

    private CreatureProbe() {
    }

    static void start(MinecraftServer s) {
        server = s;
        ServerLevel level = s.overworld();
        int[] spot = Probe.find(-4200);
        if (spot == null) {
            log("no abyssal column found");
            s.halt(false);
            return;
        }
        ChunkPos centre = new ChunkPos(spot[0] >> 4, spot[1] >> 4);
        for (int i = -9; i <= 9; i++) for (int j = -9; j <= 9; j++) {
            level.setChunkForced(centre.x + i, centre.z + j, true);
            level.getChunk(centre.x + i, centre.z + j);
        }
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, spot[0], spot[1]);
        log("column at {},{} floor Y {}", spot[0], spot[1], floor);
        spawnRules(level, spot, floor);
        int k = 0;
        for (CreatureData d : CreatureData.all().values()) {
            List<SeaCreature> list = new ArrayList<>();
            int count = Math.max(1, Math.min(d.group[1], 12));
            double ox = spot[0] + ((k % 11) - 5) * 12, oz = spot[1] + ((k / 11) - 5) * 12;
            int here = level.getHeight(Heightmap.Types.OCEAN_FLOOR, (int) ox, (int) oz);
            double y = d.walker() || d.sessile() ? here + 0.05 : Math.max(here + 3, (Math.min(61, d.top()) + Math.max(here + 2, d.bottom())) / 2.0);
            if (d.has("surface")) y = 62.2;
            for (int n = 0; n < count; n++) {
                SeaCreature c = ModEntities.BY_ID.get(d.id).get().create(level);
                double cx = ox + (n % 4) * 1.2, cz = oz + (n % 3) * 1.2;
                double cy = d.walker() || d.sessile() ? level.getHeight(Heightmap.Types.OCEAN_FLOOR, (int) Math.floor(cx), (int) Math.floor(cz)) + 0.05 : y + (n / 4) * 0.8;
                c.moveTo(cx, cy, cz, n * 30, 0);
                c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.COMMAND, null, null);
                level.addFreshEntity(c);
                list.add(c);
                START.put(c, c.position());
                INBAND.put(c, new int[2]);
            }
            SPAWNED.put(d.id, list);
            k++;
        }
        log("spawned {} species", SPAWNED.size());
        MinecraftForge.EVENT_BUS.addListener(CreatureProbe::tick);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getEntity() instanceof SeaCreature c) log("  died: {} at Y {} from {}", c.data().id, f(c.getY()), e.getSource().getMsgId());
        });
    }

    /** Where natural spawning would put each species in this column: the Y of every position the rule accepts. */
    private static void spawnRules(ServerLevel level, int[] spot, int floor) {
        for (CreatureData d : CreatureData.all().values()) {
            var type = ModEntities.BY_ID.get(d.id).get();
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, ok = 0;
            for (int y = floor; y <= 62; y++) {
                BlockPos p = new BlockPos(spot[0], y, spot[1]);
                if (SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, p, level.random)) {
                    ok++;
                    lo = Math.min(lo, y);
                    hi = Math.max(hi, y);
                }
            }
            log("  spawn rule {}: band {}..{}, accepted {} heights {}", d.id, d.top(), d.bottom(), ok, ok == 0 ? "-" : lo + ".." + hi);
        }
    }

    private static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        if (ticks % 20 == 0) {
            START.forEach((c, at) -> {
                if (!c.isAlive()) return;
                int[] band = c.band();
                int[] n = INBAND.get(c);
                n[1]++;
                if (c.getY() <= band[0] + 1 && c.getY() >= band[1] - 1) n[0]++;
            });
        }
        if (ticks < TICKS) return;
        for (CreatureData d : CreatureData.all().values()) {
            List<SeaCreature> list = SPAWNED.get(d.id);
            int alive = 0;
            double moved = 0, inBand = 0, spread = 0, ymin = 1e9, ymax = -1e9;
            for (SeaCreature c : list) {
                if (!c.isAlive()) continue;
                alive++;
                moved += c.position().distanceTo(START.get(c));
                int[] n = INBAND.get(c);
                inBand += n[1] == 0 ? 0 : (double) n[0] / n[1];
                ymin = Math.min(ymin, c.getY());
                ymax = Math.max(ymax, c.getY());
                double nearest = 1e9;
                for (SeaCreature o : list) if (o != c && o.isAlive()) nearest = Math.min(nearest, o.distanceTo(c));
                if (nearest < 1e9) spread += nearest;
            }
            log("{}: {}/{} alive, moved {} blocks, {}% of time in band {}..{}, now Y {}..{}{}", d.id, alive, list.size(),
                    f(alive == 0 ? 0 : moved / alive), f(alive == 0 ? 0 : 100 * inBand / alive), d.top(), d.bottom(), f(ymin), f(ymax),
                    list.size() > 1 && alive > 1 ? ", nearest mate " + f(spread / alive) : "");
        }
        server.halt(false);
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static void log(String message, Object... args) {
        FtsDeepWaters.LOG.info("CREATURES " + message, args);
    }
}
