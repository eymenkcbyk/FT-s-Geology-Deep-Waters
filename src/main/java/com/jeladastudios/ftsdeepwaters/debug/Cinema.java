package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.client.CameraPath;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType;
import com.mojang.blaze3d.platform.GlStateManager;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The trailer's takes and the gallery's pictures, run by the screenshot harness when DEEPWATERS_SHOTS_ONLY names
 * them (k_ for moving takes, p_ for stills). A take sets its scene up, holds the camera at the start of its path while
 * the world and the shader settle, then moves the camera along the path while every frame goes to ffmpeg: 1920x1080
 * at thirty frames a second, by the wall clock. A still is one screenshot from the path's first pose.
 */
final class Cinema {
    private record Take(double seconds, boolean gui, CameraPath.Pose path) {
    }

    private static final Map<String, Take> TAKES = new HashMap<>();
    private static final List<Entity> CAST = new ArrayList<>();
    private static Process ffmpeg;
    private static OutputStream out;
    private static ByteBuffer pixels;
    private static byte[] frame;
    private static int width, height, written;
    private static long began;
    /** The camera's depth in metres at each frame written: the trailer's depth counter is drawn from it. */
    private static StringBuilder depths;
    private static File depthFile;
    private static final int FPS = 30;

    private Cinema() {
    }

    // ------------------------------------------------------------------ the run

    static boolean handles(String scene) {
        return TAKES.containsKey(scene);
    }

    /**
     * Called each tick once the scene's warm-up is over. Starts the take, keeps the player near the camera so the
     * world stays loaded round it, and ends it: true when the scene is finished and the harness may go on.
     */
    static boolean done(String scene, File folder) {
        Take take = TAKES.get(scene);
        Minecraft mc = Minecraft.getInstance();
        if (take.seconds <= 0) {
            Screenshot.grab(folder, scene + ".png", mc.getMainRenderTarget(), c -> FtsDeepWaters.LOG.info("SHOT {}", c.getString()));
            finish();
            return true;
        }
        if (ffmpeg == null) {
            CameraPath.follow(take.path);
            start(new File(folder, scene + ".mp4"));
            return false;
        }
        double t = CameraPath.seconds();
        if (mc.player.tickCount % 10 == 0) {
            double[] p = take.path.at(t);
            ClientShots.server(pl -> pl.teleportTo(pl.serverLevel(), p[0], p[1] - 1.6, p[2], (float) p[3], (float) p[4]));
        }
        if (t < take.seconds) return false;
        stop();
        finish();
        return true;
    }

    private static void finish() {
        CameraPath.stop();
        Minecraft.getInstance().options.hideGui = false;
        ClientShots.server(pl -> {
            for (Entity e : CAST) e.discard();
            CAST.clear();
        });
    }

    // ------------------------------------------------------------------ recording

    static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ffmpeg == null) return;
        int due = (int) Math.floor((System.nanoTime() - began) / 1e9 * FPS) + 1;
        if (due <= written) return;
        var target = Minecraft.getInstance().getMainRenderTarget();
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
        pixels.clear();
        GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        pixels.get(frame);
        double[] cam = CameraPath.now();
        double depth = 0;
        if (cam != null && Minecraft.getInstance().level != null) {
            depth = Math.max(0, com.jeladastudios.ftsdeepwaters.dive.Pressure.depthAt(Minecraft.getInstance().level, new net.minecraft.world.phys.Vec3(cam[0], cam[1], cam[2])));
        }
        try {
            // A slow frame is held for as long as it lasted, so the take keeps the wall clock's time.
            while (written < due) {
                out.write(frame);
                depths.append(written).append(' ').append(String.format(java.util.Locale.ROOT, "%.1f", depth)).append('\n');
                written++;
            }
        } catch (IOException e) {
            FtsDeepWaters.LOG.error("CINEMA ffmpeg pipe broke", e);
            ffmpeg = null;
        }
    }

    private static void start(File file) {
        var target = Minecraft.getInstance().getMainRenderTarget();
        width = target.width;
        height = target.height;
        pixels = BufferUtils.createByteBuffer(width * height * 4);
        frame = new byte[width * height * 4];
        try {
            ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", width + "x" + height,
                    "-r", String.valueOf(FPS), "-i", "-", "-vf", "vflip", "-c:v", "h264_nvenc", "-preset", "p6", "-rc", "vbr", "-cq", "16",
                    "-b:v", "0", "-pix_fmt", "yuv420p", file.getAbsolutePath())
                    .redirectErrorStream(true).redirectOutput(new File(file.getAbsolutePath() + ".log")).start();
        } catch (IOException e) {
            throw new IllegalStateException("ffmpeg", e);
        }
        out = new BufferedOutputStream(ffmpeg.getOutputStream(), 1 << 24);
        written = 0;
        depths = new StringBuilder();
        depthFile = new File(file.getAbsolutePath().replace(".mp4", ".depth"));
        began = System.nanoTime();
        FtsDeepWaters.LOG.info("CINEMA recording {} at {}x{}", file.getName(), width, height);
    }

    private static void stop() {
        try {
            out.close();
            ffmpeg.waitFor();
        } catch (IOException | InterruptedException e) {
            FtsDeepWaters.LOG.error("CINEMA ffmpeg did not close", e);
        }
        FtsDeepWaters.LOG.info("CINEMA wrote {} frames", written);
        try {
            java.nio.file.Files.writeString(depthFile.toPath(), depths.toString());
        } catch (IOException e) {
            FtsDeepWaters.LOG.error("CINEMA depths", e);
        }
        ffmpeg = null;
    }

    // ------------------------------------------------------------------ paths

    /** Smoothly from one pose to another: x, y, z, yaw, pitch. */
    static CameraPath.Pose glide(double seconds, double[] a, double[] b) {
        return t -> {
            double k = ease(t / seconds);
            double[] p = new double[5];
            for (int i = 0; i < 5; i++) p[i] = a[i] + (b[i] - a[i]) * k;
            return p;
        };
    }

    /** Round a point, looking at it: from angle a0 to a1 (degrees), at radius r, rising from y0 to y1 over it. */
    static CameraPath.Pose orbit(double seconds, double cx, double cy, double cz, double r, double a0, double a1, double y0, double y1) {
        return t -> {
            double k = ease(t / seconds);
            double a = Math.toRadians(a0 + (a1 - a0) * k);
            double x = cx + Math.cos(a) * r, z = cz + Math.sin(a) * r, y = y0 + (y1 - y0) * k;
            return look(x, y, z, cx, cy, cz);
        };
    }

    /** From one place to another, always looking at a point. */
    static CameraPath.Pose track(double seconds, double[] from, double[] to, double[] at) {
        return t -> {
            double k = ease(t / seconds);
            return look(from[0] + (to[0] - from[0]) * k, from[1] + (to[1] - from[1]) * k, from[2] + (to[2] - from[2]) * k, at[0], at[1], at[2]);
        };
    }

    static double[] look(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        return new double[]{x, y, z, yaw, pitch};
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ the takes

    /**
     * Adds a take: its setting up runs on the server; the camera holds the path's first pose through `warm` ticks of
     * warm-up, then runs it for `seconds` (a still if 0).
     */
    private static void take(String name, double seconds, boolean gui, int warm, String time, Consumer<ServerPlayer> setUp, CameraPath.Pose path) {
        TAKES.put(name, new Take(seconds, gui, path));
        ClientShots.SCENES.add(new ClientShots.Scene(name, warm, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(null);
            mc.options.hideGui = !gui;
            mc.options.fov().set(60);
            ClientShots.camera(CameraType.FIRST_PERSON);
            ClientShots.command("time set " + time);
            ClientShots.command("weather clear");
            double[] p0 = path.at(0);
            ClientShots.server(pl -> {
                pl.stopRiding();
                // The harness's earlier pictures gave night vision; the takes show the sea as dark as it is.
                pl.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
                // A clean inventory: diving gear worn, the dive computer in the pack, nothing in hand or on the hotbar.
                pl.getInventory().clearContent();
                pl.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.jeladastudios.ftsdeepwaters.registry.ModItems.MASK.get()));
                pl.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, com.jeladastudios.ftsdeepwaters.item.ScubaSetItem.filled(
                        new net.minecraft.world.item.ItemStack(com.jeladastudios.ftsdeepwaters.registry.ModItems.SCUBA.get()), com.jeladastudios.ftsdeepwaters.dive.Gas.AIR));
                pl.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(com.jeladastudios.ftsdeepwaters.registry.ModItems.WETSUIT.get()));
                pl.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(com.jeladastudios.ftsdeepwaters.registry.ModItems.FINS.get()));
                pl.getInventory().setItem(20, new net.minecraft.world.item.ItemStack(com.jeladastudios.ftsdeepwaters.registry.ModItems.DIVE_COMPUTER.get()));
                pl.getInventory().selected = 0;
                pl.setGameMode(gui ? GameType.SURVIVAL : GameType.SPECTATOR);
                pl.teleportTo(pl.serverLevel(), p0[0], p0[1] - 1.6, p0[2], (float) p0[3], (float) p0[4]);
                if (setUp != null) setUp.accept(pl);
            });
            ClientShots.target = new net.minecraft.world.phys.Vec3(p0[0], p0[1] - 1.6, p0[2]);
            CameraPath.follow(s -> p0);
        }, null));
    }

    /** A creature for a take, set where it is wanted: with no mind of its own if it should hold still. */
    private static Entity cast(ServerLevel level, String id, double x, double y, double z, float yaw, boolean still) {
        var type = ModEntities.BY_ID.get(id);
        if (type == null) return null;
        Entity e = type.get().create(level);
        if (e == null) return null;
        e.moveTo(x, y, z, yaw, 0);
        if (e instanceof Mob m) {
            m.setNoAi(still);
            m.setPersistenceRequired();
        }
        level.addFreshEntity(e);
        CAST.add(e);
        return e;
    }

    private static int floor(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    private static Map<String, BlockPos> finds() {
        Map<String, BlockPos> first = new LinkedHashMap<>();
        try {
            for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of("finds.txt"))) {
                String[] f = line.trim().split(" ");
                if (f.length == 4) first.putIfAbsent(f[0], new BlockPos(Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3])));
            }
        } catch (IOException e) {
            FtsDeepWaters.LOG.warn("CINEMA no finds.txt");
        }
        return first;
    }

    /** Every take and still, added to the harness's scenes; the harness keeps those DEEPWATERS_SHOTS_ONLY names. */
    static void add(ServerLevel level) {
        Map<String, BlockPos> f = finds();
        BlockPos lh = f.get("lighthouse");
        BlockPos reef = ClientShots.shallow, abyss = ClientShots.abyss;
        BlockPos galleon = f.get("galleon"), whale = f.get("whale_fall");
        BlockPos cave = null;
        float caveYaw = 0;
        for (var e : f.entrySet()) {
            if (e.getKey().startsWith("guarded_cave_view_")) {
                cave = e.getValue();
                caveYaw = Float.parseFloat(e.getKey().substring("guarded_cave_view_".length()));
                break;
            }
        }
        // The deepest trench of this world's seed, from the depth probe.
        int tx = 28770, tz = -34760;

        if (lh != null) {
            double cx = lh.getX() + 0.5, cz = lh.getZ() + 0.5, cy = lh.getY() - 6;
            take("k01_lighthouse", 8, false, 160, "12600", null, orbit(8, cx, cy, cz, 30, 200, 245, 66, 70));
            take("p01_lighthouse_day", 0, false, 140, "6000", null, s -> look(cx - 24, 65.5, cz - 20, cx, cy + 2, cz));
            take("p02_lighthouse_night", 0, false, 140, "18000", null, s -> look(cx - 26, 66, cz - 18, cx, cy + 4, cz));
        }
        if (reef != null) {
            double x = reef.getX() + 0.5, z = reef.getZ() + 0.5, fy = reef.getY();
            Consumer<ServerPlayer> school = pl -> {
                ServerLevel l = pl.serverLevel();
                for (int i = 0; i < 10; i++) cast(l, i % 2 == 0 ? "anchovy" : "bluefish", x + 4 + i % 4, fy + 3 + (i % 3), z + 10 + i / 3.0, 180, false);
                cast(l, "loggerhead", x + 2, fy + 4, z + 14, 200, false);
                cast(l, "parrotfish", x - 3, fy + 1.5, z + 9, 160, false);
                cast(l, "lionfish", x + 6, fy + 1.2, z + 7, 140, false);
            };
            take("k02_dive", 7, false, 160, "6000", school, glide(7, new double[]{x, 66, z, 0, 20}, new double[]{x + 1, fy + 3, z + 6, 0, 10}));
            take("p03_reef", 0, false, 160, "6000", school, s -> look(x, fy + 3.5, z + 2, x + 3, fy + 3, z + 12));
            take("k05_diver", 6, true, 140, "6000", pl -> {
                pl.setGameMode(GameType.SURVIVAL);
                pl.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100000, 10, false, false));
            }, glide(6, new double[]{x - 6, fy + 9, z - 6, 30, 35}, new double[]{x - 2, fy + 2.5, z - 2, 40, 20}));
        }
        if (galleon != null) {
            double x = galleon.getX() + 0.5, y = galleon.getY(), z = galleon.getZ() + 0.5;
            take("k04_galleon", 8, false, 180, "6000", null, track(8, new double[]{x - 20, y + 18, z - 14}, new double[]{x - 12, y + 13, z + 10}, new double[]{x, y + 1, z}));
            take("p04_galleon", 0, false, 180, "6000", null, s -> look(x - 16, y + 16, z - 12, x, y + 1, z));
        }
        if (cave != null) {
            double x = cave.getX() + 0.5, y = cave.getY(), z = cave.getZ() + 0.5;
            double dx = -Math.sin(Math.toRadians(caveYaw)), dz = Math.cos(Math.toRadians(caveYaw));
            double mx = x + dx * 18, mz = z + dz * 18, my = y - 4;
            float faceOut = caveYaw + 180;
            Consumer<ServerPlayer> guard = pl -> cast(pl.serverLevel(), "megalodon", mx - dx * 6, my + 2, mz - dz * 6, faceOut, false);
            take("k08_cave", 8, false, 180, "6000", guard, track(8, new double[]{x, y + 2, z}, new double[]{x + dx * 7, y, z + dz * 7}, new double[]{mx, my + 1, mz}));
            take("p06_cave", 0, false, 180, "6000", null, s -> look(x + dx * 4, y, z + dz * 4, mx, my + 1, mz));
        }
        if (abyss != null) {
            double x = abyss.getX() + 0.5, y = abyss.getY(), z = abyss.getZ() + 0.5;
            Submarine[] sub = new Submarine[1];
            Consumer<ServerPlayer> bathy = pl -> {
                sub[0] = ClientShots.sub(pl, SubmarineType.BATHYSCAPHE, x, y + 9, z);
                sub[0].setYRot(30);
                sub[0].toggleLamps();
                CAST.add(sub[0]);
            };
            take("k10_bathyscaphe", 8, false, 200, "6000", bathy, orbit(8, x, y + 9, z, 11, 120, 190, y + 13, y + 9));
            take("p08_bathyscaphe", 0, false, 200, "6000", bathy, s -> look(x + 9, y + 11, z - 6, x, y + 9.5, z));
            Consumer<ServerPlayer> deep = pl -> {
                ServerLevel l = pl.serverLevel();
                // A lit bathyscaphe behind the camera: the floodlights fall on the floor ahead.
                Submarine lamp = ClientShots.sub(pl, SubmarineType.BATHYSCAPHE, x - 4, y + 3, z - 6);
                lamp.setYRot(-20);
                lamp.toggleLamps();
                CAST.add(lamp);
                cast(l, "anglerfish", x + 2, y + 2, z + 5, 200, true);
                cast(l, "dumbo_octopus", x - 2, y + 3, z + 7, 160, false);
                cast(l, "sea_pig", x + 1, y + 0.1, z + 6, 180, true);
                cast(l, "sea_pig", x + 2.5, y + 0.1, z + 7, 150, true);
            };
            take("k11_abyss_life", 6, false, 200, "6000", deep, track(6, new double[]{x - 1.5, y + 3.2, z + 1}, new double[]{x + 0.5, y + 2.6, z + 2.6}, new double[]{x + 2, y + 2, z + 5}));
            take("p09_anglerfish", 0, false, 200, "6000", deep, s -> look(x + 0.5, y + 2.6, z + 2.5, x + 2, y + 2.2, z + 5));
            Consumer<ServerPlayer> mid = pl -> {
                ServerLevel l = pl.serverLevel();
                String[] glow = {"lanternfish", "hatchetfish", "atolla", "barreleye", "vampire_squid", "lanternfish", "siphonophore", "lanternfish"};
                for (int i = 0; i < glow.length; i++) cast(l, glow[i], x + (i % 3) * 3 - 3, 0 + (i % 2) * 2, z + 8 + i, 180, false);
            };
            take("k06_twilight", 7, false, 200, "6000", mid, glide(7, new double[]{x, 1, z - 2, 0, 0}, new double[]{x, 1, z + 6, 0, 4}));
            take("p07_twilight", 0, false, 200, "6000", mid, s -> look(x, 1.5, z, x, 1, z + 10));
            Consumer<ServerPlayer> kraken = pl -> {
                Submarine s = ClientShots.sub(pl, SubmarineType.EXPLORER, x, 30, z + 40);
                s.toggleLamps();
                CAST.add(s);
                cast(pl.serverLevel(), "kraken", x + 5, 24, z + 46, 120, false);
            };
            take("k09_kraken", 7, false, 200, "6000", kraken, orbit(7, x + 2, 28, z + 43, 18, 250, 300, 32, 28));
            take("p05_kraken", 0, false, 200, "6000", kraken, s -> look(x - 12, 30, z + 34, x + 3, 27, z + 44));
        }
        if (whale != null) {
            double x = whale.getX() + 0.5, y = whale.getY(), z = whale.getZ() + 0.5;
            take("k14_whale_fall", 6, false, 200, "6000", pl -> {
                ServerLevel l = pl.serverLevel();
                cast(l, "hagfish", x + 1, y + 1, z, 30, false);
                cast(l, "hagfish", x - 1, y + 1, z + 2, 200, false);
                cast(l, "boneweaver", x, y + 0.5, z + 1, 90, true);
            }, orbit(6, x, y, z, 12, 0, 50, y + 8, y + 6));
        }
        {
            int[] floorAt = new int[1];
            ClientShots.server(pl -> floorAt[0] = floor(pl.serverLevel(), tx, tz));
            int fy = floorAt[0];
            double x = tx + 0.5, z = tz + 0.5;
            Consumer<ServerPlayer> lev = pl -> {
                Submarine s = ClientShots.sub(pl, SubmarineType.BATHYSCAPHE, x - 6, fy + 6, z - 6);
                s.toggleLamps();
                CAST.add(s);
                cast(pl.serverLevel(), "leviathan", x + 10, fy + 10, z + 4, 250, false);
            };
            take("k12_leviathan", 8, false, 220, "6000", lev, track(8, new double[]{x - 14, fy + 8, z - 12}, new double[]{x - 10, fy + 12, z - 16}, new double[]{x + 8, fy + 9, z + 4}));
            take("p10_leviathan", 0, false, 220, "6000", lev, s -> look(x - 12, fy + 9, z - 12, x + 8, fy + 9, z + 4));
            Consumer<ServerPlayer> crawl = pl -> {
                Submarine s = ClientShots.sub(pl, SubmarineType.BATHYSCAPHE, x + 4, fy + 5, z - 4);
                s.toggleLamps();
                CAST.add(s);
                cast(pl.serverLevel(), "trench_crawler", x, fy + 0.2, z + 2, 200, true);
            };
            take("k13_trench", 6, false, 220, "6000", crawl, glide(6, new double[]{x - 6, fy + 4, z - 6, -40, 25}, new double[]{x - 3, fy + 3, z - 4, -35, 20}));
            take("p12_trench", 0, false, 220, "6000", crawl, s -> look(x - 5, fy + 4, z - 5, x, fy + 1, z + 2));
        }
    }
}
