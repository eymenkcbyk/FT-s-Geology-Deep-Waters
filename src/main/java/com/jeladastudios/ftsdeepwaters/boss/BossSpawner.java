package com.jeladastudios.ftsdeepwaters.boss;

import com.jeladastudios.ftsdeepwaters.Config;
import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;

/**
 * Where and when the mythic creatures come. Every ten seconds each player in the sea is weighed against each one's
 * conditions; a chance is drawn; then a long quiet before the next. They come to the player, never to an empty sea.
 */
public final class BossSpawner {
    private static final String LAST = "fts_deepwaters.boss_at", NOISE = "fts_deepwaters.noise_at";

    private BossSpawner() {
    }

    /** A sonar ping or a floodlight: something in the deep may hear it. */
    public static void noise(ServerPlayer p) {
        p.getPersistentData().putLong(NOISE, p.level().getGameTime());
    }

    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 200 != 0) return;
        if (!Config.BOSSES.get() || p.isCreative() || p.isSpectator()) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        long last = p.getPersistentData().getLong(LAST);
        if (last != 0 && now - last < Config.BOSS_COOLDOWN.get() * 1200L && now >= last) return;
        if (!p.isInWater() && !(p.getVehicle() != null && p.getVehicle().isInWater())) return;
        if (!level.getEntitiesOfClass(BossCreature.class, new AABB(p.blockPosition()).inflate(256)).isEmpty()) return;
        String which = choose(p, level, now);
        if (which == null) return;
        if (spawn(p, level, which)) {
            p.getPersistentData().putLong(LAST, now);
            p.displayClientMessage(Component.translatable("boss.fts_deepwaters." + which + ".omen").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC), true);
        }
    }

    /** One of the creatures whose conditions hold here, drawn by its chance; or none. */
    private static String choose(ServerPlayer p, ServerLevel level, long now) {
        double here = Pressure.metresAt(level, p.getY());
        int floorY = level.getHeight(Heightmap.Types.OCEAN_FLOOR, p.getBlockX(), p.getBlockZ());
        double floor = -Pressure.metresAt(level, floorY);
        double depth = -here;
        boolean surface = p.getY() > 57;
        boolean sub = p.getVehicle() instanceof Submarine;
        boolean noisy = now - p.getPersistentData().getLong(NOISE) < 1200 || p.getVehicle() instanceof Submarine s && s.lamps();
        double m = Config.BOSS_CHANCE.get();
        var r = p.getRandom();
        if (surface && level.isThundering() && floor > 100 && r.nextDouble() < 0.012 * m) return "sea_serpent";
        if (surface && floor > 800 && r.nextDouble() < 0.0015 * m) return "kraken";
        if (surface && floor > 15 && floor < 80 && r.nextDouble() < 0.001 * m) return "charybdis";
        if (!sub && floor > 200 && depth < 400 && r.nextDouble() < (p.getHealth() < p.getMaxHealth() * 0.6F ? 0.006 : 0.0008) * m) return "megalodon";
        if (depth > 4500 && sub && r.nextDouble() < (noisy ? 0.008 : 0.002) * m) return "leviathan";
        if (depth > 5000 && p.getY() - floorY < 8 && r.nextDouble() < 0.005 * m) return "trench_crawler";
        if (!sub && depth > 2 && depth < 150 && !level.canSeeSky(p.blockPosition().above(2)) && r.nextDouble() < 0.004 * m) return "siren";
        return null;
    }

    /** Somewhere in open water around the player, at a height that suits the creature, with room for its body. */
    static boolean spawn(ServerPlayer p, ServerLevel level, String id) {
        EntityType<SeaCreature> type = ModEntities.BY_ID.get(id).get();
        var r = p.getRandom();
        for (int tries = 0; tries < 24; tries++) {
            double near = switch (id) {
                case "siren" -> 8;
                case "trench_crawler" -> 18;
                default -> 30;
            };
            double a = r.nextDouble() * Math.PI * 2, d = near + r.nextDouble() * near * 0.4;
            int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
            double y = switch (id) {
                case "sea_serpent" -> 60;
                case "kraken" -> Math.max(floor + 2, 63 - 14 - r.nextInt(10));
                case "charybdis", "trench_crawler" -> floor + 0.1;
                case "siren" -> p.getY() + r.nextInt(3) - 1;
                default -> Mth.clamp(p.getY() + r.nextInt(9) - 4, floor + 2, 60);
            };
            if (!room(level, x, y, z, type)) continue;
            SeaCreature c = type.create(level);
            if (c == null) return false;
            c.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360, 0);
            c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(c);
            return true;
        }
        return false;
    }

    /**
     * A cave's guardian, woken by a player coming near: set as close to {@code at} as there is open water for its body,
     * facing the one who woke it. It ignores the natural spawning's cooldown and settings: the cave was its home.
     */
    public static boolean spawnAt(ServerLevel level, String id, BlockPos at, ServerPlayer waker) {
        var holder = ModEntities.BY_ID.get(id);
        if (holder == null) return false;
        EntityType<SeaCreature> type = holder.get();
        var r = level.getRandom();
        for (int tries = 0; tries < 64; tries++) {
            int spread = tries / 4;
            int x = at.getX() + (tries == 0 ? 0 : r.nextInt(spread * 2 + 1) - spread);
            int z = at.getZ() + (tries == 0 ? 0 : r.nextInt(spread * 2 + 1) - spread);
            double y = at.getY() + (tries == 0 ? 0 : r.nextInt(spread + 1) - spread / 2);
            if (!room(level, x, y, z, type)) continue;
            SeaCreature c = type.create(level);
            if (c == null) return false;
            float yaw = (float) (Mth.atan2(waker.getZ() - z, waker.getX() - x) * (180 / Math.PI)) - 90.0F;
            c.moveTo(x + 0.5, y, z + 0.5, yaw, 0);
            c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.STRUCTURE, null, null);
            c.setTarget(waker);
            level.addFreshEntity(c);
            return true;
        }
        return false;
    }

    private static boolean room(ServerLevel level, int x, double y, int z, EntityType<?> type) {
        int h = (int) Math.ceil(type.getHeight()), w = (int) Math.ceil(type.getWidth() / 2);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy < h; dy += Math.max(1, h / 3)) {
            for (int dx = -w; dx <= w; dx += Math.max(1, w)) {
                for (int dz = -w; dz <= w; dz += Math.max(1, w)) {
                    at.set(x + dx, Mth.floor(y) + dy, z + dz);
                    if (!level.isLoaded(at) || !level.getFluidState(at).is(FluidTags.WATER)) return false;
                }
            }
        }
        return true;
    }
}
