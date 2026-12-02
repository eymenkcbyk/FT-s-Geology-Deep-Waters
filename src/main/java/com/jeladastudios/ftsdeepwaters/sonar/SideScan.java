package com.jeladastudios.ftsdeepwaters.sonar;

import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import com.jeladastudios.ftsdeepwaters.net.Net;
import com.jeladastudios.ftsdeepwaters.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A side-scan sonar's picture: a strip of sea floor ahead of the player, each cell as bright as the slope facing the
 * sound is steep, hard things (wood, metal, bone, pottery) bright, the shadows they throw dark, and large animals in
 * the water as blobs. Worked out on the server, which knows where the floor is; sent to the player as an image.
 */
public final class SideScan {
    public static final int ACROSS = 96, ALONG = 64;
    private static final int AHEAD = 52;

    private SideScan() {
    }

    public static void ping(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        com.jeladastudios.ftsdeepwaters.boss.BossSpawner.noise(player);
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        double sx = -fz, sz = fx;
        byte[] image = new byte[ACROSS * ALONG];
        int[] floor = new int[ACROSS * ALONG];
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int a = 0; a < ALONG; a++) {
            for (int c = 0; c < ACROSS; c++) {
                double along = AHEAD - a * (AHEAD + 12.0) / ALONG, across = c - ACROSS / 2.0;
                int x = Mth.floor(player.getX() + fx * along + sx * across), z = Mth.floor(player.getZ() + fz * along + sz * across);
                floor[a * ACROSS + c] = level.isLoaded(at.set(x, 0, z)) ? level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1 : Integer.MIN_VALUE;
            }
        }
        for (int a = 0; a < ALONG; a++) {
            for (int c = 0; c < ACROSS; c++) {
                int k = a * ACROSS + c;
                int h = floor[k];
                if (h == Integer.MIN_VALUE) continue;
                // Sound comes from the track, so slopes facing the middle answer bright and the far side of a rise lies in shadow.
                int toward = c < ACROSS / 2 ? 1 : -1;
                int inner = floor[a * ACROSS + Mth.clamp(c + toward, 0, ACROSS - 1)];
                double slope = inner == Integer.MIN_VALUE ? 0 : h - inner;
                double v = 0.42 + 0.09 * slope;
                double range = Math.abs(c - ACROSS / 2.0);
                v *= 0.75 + 0.25 * (1 - range / (ACROSS / 2.0));
                if (range < 2) v = 0.05;
                int x = Mth.floor(player.getX() + fx * (AHEAD - a * (AHEAD + 12.0) / ALONG) + sx * (c - ACROSS / 2.0));
                int z = Mth.floor(player.getZ() + fz * (AHEAD - a * (AHEAD + 12.0) / ALONG) + sz * (c - ACROSS / 2.0));
                if (level.getBlockState(at.set(x, h, z)).is(ModTags.SONAR_HARD) || level.getBlockState(at.set(x, h - 1, z)).is(ModTags.SONAR_HARD)) v = 1.0;
                v += (level.random.nextFloat() - 0.5F) * 0.08F;
                image[k] = (byte) Mth.clamp((int) (v * 255), 0, 255);
            }
        }
        Vec3 here = player.position();
        AABB box = new AABB(here, here).inflate(AHEAD + 4, 400, AHEAD + 4);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != player && x.isInWater() && x.getBbWidth() >= 0.8F)) {
            Vec3 d = e.position().subtract(here);
            double along = d.x * fx + d.z * fz, across = d.x * sx + d.z * sz;
            int a = (int) Math.round((AHEAD - along) / ((AHEAD + 12.0) / ALONG)), c = (int) Math.round(across + ACROSS / 2.0);
            int r = Math.max(1, (int) (e.getBbWidth()));
            for (int i = -r; i <= r; i++) {
                for (int j = -r; j <= r; j++) {
                    if (a + i < 0 || a + i >= ALONG || c + j < 0 || c + j >= ACROSS || i * i + j * j > r * r) continue;
                    image[(a + i) * ACROSS + c + j] = (byte) 235;
                }
            }
        }
        Net.toPlayer(player, new SideScanPacket(image));
        stir(level, here);
    }

    /** A ping in the water: schools turn from it, the curious come to look. */
    private static void stir(ServerLevel level, Vec3 at) {
        for (SeaCreature c : level.getEntitiesOfClass(SeaCreature.class, new AABB(at, at).inflate(32))) {
            if (c.data().has("curious") || c.data().has("lure")) {
                c.getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.6);
            } else if ("school".equals(c.data().archetype)) {
                Vec3 away = c.position().subtract(at).normalize().scale(10);
                c.getMoveControl().setWantedPosition(c.getX() + away.x, c.getY() + away.y * 0.3, c.getZ() + away.z, 1.6);
            }
        }
    }
}
