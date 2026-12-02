package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.boss.BossCreature;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

/**
 * Each mythic creature against a stand-in player, in a boat, a submarine or the water as its fight wants, far enough
 * apart not to meet: does it find its prey, close in, strike; are hulls hurt; does damage gating hold; do trophies drop.
 */
final class BossProbe {
    private static final int TICKS = 900;
    private static final List<Fight> FIGHTS = new ArrayList<>();
    private static final Map<String, Integer> HITS = new HashMap<>();
    private static int ticks;
    private static MinecraftServer server;

    private record Fight(String id, BossCreature boss, FakePlayer player, Entity shell) {
    }

    private BossProbe() {
    }

    static void start(MinecraftServer s) {
        server = s;
        ServerLevel level = s.overworld();
        level.setWeatherParameters(0, 12000, true, true);
        int[] open = Probe.find(-1500), deep = Probe.find(-4200);
        BossCreature.onStrike = (b, e) -> HITS.merge(b.data().id + " struck " + (e instanceof FakePlayer ? "player" : e.getType().toShortString()), 1, Integer::sum);
        log("open sea at {},{}; deep at {}", open[0] + "," + open[1], deep == null ? "none" : deep[0] + "," + deep[1], "");
        int k = 0;
        for (String id : List.of("kraken", "megalodon", "sea_serpent", "charybdis", "siren")) {
            int x = open[0] + k * 320, z = open[1];
            force(level, x, z);
            String shell = switch (id) {
                case "kraken", "sea_serpent" -> "boat";
                case "charybdis" -> "boat";
                default -> "swim";
            };
            double y = shell.equals("boat") ? 62.6 : 50;
            FIGHTS.add(fight(level, id, x, y, z, shell));
            k++;
        }
        if (deep != null) {
            int floor;
            for (String id : List.of("leviathan", "trench_crawler")) {
                int x = deep[0] + (id.equals("leviathan") ? 0 : 320), z = deep[1];
                force(level, x, z);
                floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                FIGHTS.add(fight(level, id, x, floor + 3, z, "sub"));
            }
        }
        MinecraftForge.EVENT_BUS.addListener((LivingAttackEvent e) -> {
            if (e.getSource().getEntity() instanceof BossCreature b) HITS.merge(b.data().id + (e.getEntity() instanceof FakePlayer ? " on player" : " on " + e.getEntity().getType().toShortString()), 1, Integer::sum);
        });
        MinecraftForge.EVENT_BUS.addListener(BossProbe::tick);
    }

    private static void force(ServerLevel level, int x, int z) {
        ChunkPos c = new ChunkPos(x >> 4, z >> 4);
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) level.setChunkForced(c.x + i, c.z + j, true);
    }

    private static Fight fight(ServerLevel level, String id, double x, double y, double z, String how) {
        FakePlayer p = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(id.getBytes()), "p_" + id));
        p.moveTo(x + 0.5, y, z + 0.5, 0, 0);
        level.addNewPlayer(p);
        Entity shell = p;
        if (how.equals("boat")) {
            Boat b = new Boat(level, x + 0.5, 62.5, z + 0.5);
            level.addFreshEntity(b);
            p.startRiding(b, true);
            shell = b;
        } else if (how.equals("sub")) {
            Submarine sub = ModEntities.SUBMARINE_TYPES.get(SubmarineType.BATHYSCAPHE).get().create(level);
            sub.moveTo(x + 0.5, y, z + 0.5, 0, 0);
            sub.inventory.setItem(Submarine.HULL0, new ItemStack(ModItems.DEEP_PRESSURE_PLATE.get()));
            sub.inventory.setItem(Submarine.HULL1, new ItemStack(ModItems.LEVIATHAN_SCALE.get()));
            level.addFreshEntity(sub);
            p.startRiding(sub, true);
            if (id.equals("trench_crawler")) sub.toggleLamps();
            shell = sub;
        }
        EntityType<?> type = ModEntities.BY_ID.get(id).get();
        BossCreature b = (BossCreature) type.create(level);
        double by = id.equals("sea_serpent") ? 60 : id.equals("charybdis") ? 40 : id.equals("kraken") ? 48 : y;
        b.moveTo(x + (id.equals("trench_crawler") ? 8.5 : 14.5), by, z + 0.5, 0, 0);
        b.finalizeSpawn(level, level.getCurrentDifficultyAt(b.blockPosition()), MobSpawnType.COMMAND, null, null);
        level.addFreshEntity(b);
        log("{}: boss at Y {}, prey {} at Y {}", id, f(by), how, f(y));
        return new Fight(id, b, p, shell);
    }

    private static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        for (Fight f : FIGHTS) if (f.player.getVehicle() == null) f.player.baseTick();
        if (ticks % 150 == 0) {
            for (Fight f : FIGHTS) {
                String shell = f.shell instanceof Submarine sub ? "hull " + f(sub.integrity()) + "%" : f.shell instanceof Boat bt ? (bt.isAlive() ? "boat afloat" : "boat broken") : "swimming";
                log("t{} {}: clock {} wet {} ticking {} noAI {} prey {} move {}", ticks, f.id, f.boss.clock, f.boss.isInWater(), server.overworld().isPositionEntityTicking(f.boss.blockPosition()),
                        f.boss.isNoAi(), f.boss.prey(96) != null, f.boss.getMoveControl().hasWanted() + " free " + server.overworld().noCollision(f.boss) + " v " + f.boss.getDeltaMovement()
                        + " floor " + server.overworld().getHeight(Heightmap.Types.OCEAN_FLOOR, f.boss.getBlockX(), f.boss.getBlockZ()) + (f.shell instanceof Submarine s ? " sub energy " + s.energy() + " rating " + s.rating() : ""));
                log("t{} {}: {} hp {}/{}, dist {}, Y {}, phase {}, prey {} {}", ticks, f.id, f.boss.isAlive() ? "alive" : "GONE", f(f.boss.getHealth()), f(f.boss.getMaxHealth()),
                        f(f.boss.distanceTo(f.player)), f(f.boss.getY()), f.boss.phase, shell, f.player.getVehicle() == null && f.shell != f.player ? "(thrown out)" : "");
            }
        }
        if (ticks < TICKS) return;
        HITS.forEach((k, v) -> log("hits: {} x{}", k, v));
        ServerLevel level = server.overworld();
        for (Fight f : FIGHTS) {
            if (!f.boss.isAlive()) continue;
            float before = f.boss.getHealth();
            f.boss.invulnerableTime = 0;
            f.boss.hurt(level.damageSources().playerAttack(f.player), 10);
            float plain = before - f.boss.getHealth();
            log("{}: a plain 10-point blow took {}", f.id, f(plain));
            f.boss.hurt(level.damageSources().playerAttack(f.player), 1e6F);
        }
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END || ++ticks < TICKS + 5) return;
            for (Fight f : FIGHTS) {
                List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(f.boss.blockPosition()).inflate(12));
                StringBuilder sb = new StringBuilder();
                for (ItemEntity d : drops) sb.append(d.getItem().getCount()).append(' ').append(d.getItem().getItem()).append(", ");
                log("{}: dead {}, drops {}", f.id, !f.boss.isAlive(), sb);
                boolean spawned = com.jeladastudios.ftsdeepwaters.boss.BossSpawnerAccess.spawn(f.player, level, f.id);
                log("{}: spawner placed one near the player: {}", f.id, spawned);
            }
            server.halt(false);
        });
        ticks = TICKS;
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static void log(String message, Object... args) {
        FtsDeepWaters.LOG.info("BOSSES " + message, args);
    }
}
