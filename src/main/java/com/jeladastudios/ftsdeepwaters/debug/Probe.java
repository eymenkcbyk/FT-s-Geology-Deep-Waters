package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.world.DeepWorld;
import com.jeladastudios.ftsgeology.worldgen.relief.Relief;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefGround;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * A check of the deep world from a headless server, run when the environment has DEEPWATERS_PROBE set: it looks for
 * the deepest sea within reach, generates it and a piece of land, writes what stands in their columns and stops.
 */
public final class Probe {
    private static final TagKey<Block> ORES = BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", "ores"));

    private static final int[] BANDS = {-4300, -4600, -5000, -5500, -6000, -6500};

    private Probe() {
    }

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Probe::onServerStarted);
    }

    public static void onServerStarted(ServerStartedEvent event) {
        if (System.getenv("DEEPWATERS_PROBE") == null) return;
        MinecraftServer server = event.getServer();
        if (System.getenv("DEEPWATERS_PROBE_VEHICLES") != null) {
            VehicleProbe.start(server);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_BOSSES") != null) {
            BossProbe.start(server);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_CREATURES") != null) {
            CreatureProbe.start(server);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_BENCH") != null) {
            try {
                BenchProbe.run(server);
            } catch (Throwable t) {
                FtsDeepWaters.LOG.error("BENCH failed", t);
            }
            server.halt(false);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_CATCHUP") != null) {
            CatchUpProbe.start(server);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_REVIEW") != null) {
            ReviewProbe.start(server);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_FLUIDS") != null) {
            String[] xz = System.getenv("DEEPWATERS_PROBE_SPOT").split(",");
            FluidProbe.start(server, Integer.parseInt(xz[0].trim()), Integer.parseInt(xz[1].trim()));
            return;
        }
        try {
            run(server);
        } catch (Throwable t) {
            FtsDeepWaters.LOG.error("PROBE failed", t);
        }
        server.halt(false);
    }

    private static void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        log("world: minY={} height={} deep={} relief={} generator={}", level.getMinBuildHeight(), level.getHeight(), DeepWorld.active(), Relief.active(),
                level.getChunkSource().getGenerator().getClass().getSimpleName());
        log("registry dimension type: {}", level.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE).getKey(level.dimensionType()));
        if (System.getenv("DEEPWATERS_PROBE_FEATURES") != null) {
            features(level);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_ONLY_DIVE") != null) {
            DiveProbe.run(level);
            return;
        }
        if (System.getenv("DEEPWATERS_PROBE_UNDERGROUND") != null) {
            UndergroundProbe.run(level);
            return;
        }
        String spot = System.getenv("DEEPWATERS_PROBE_SPOT");
        if (spot != null) {
            String[] xz = spot.split(",");
            int x = Integer.parseInt(xz[0].trim()), z = Integer.parseInt(xz[1].trim());
            spot(level, x, z, System.getenv().getOrDefault("DEEPWATERS_PROBE_OUT", "."));
            return;
        }
        String at = System.getenv("DEEPWATERS_PROBE_AT");
        if (at != null) {
            String[] xz = at.split(",");
            int x = Integer.parseInt(xz[0].trim()), z = Integer.parseInt(xz[1].trim());
            log("at {},{}: ground {}", x, z, String.format("%.1f", ReliefGround.groundAt(x, z)));
            for (double y : new double[]{33, -100, -287, -400, -480, -495, -503}) {
                log("  mapping: Y {} is {} m, and back Y {}", y, (int) DeepWorld.metres(y), String.format("%.2f", DeepWorld.blocks(DeepWorld.metres(y))));
            }
            log("  mapping: 6800 m is Y {}, 11000 m is Y {}", String.format("%.1f", DeepWorld.blocks(-6800)), String.format("%.1f", DeepWorld.blocks(-11000)));
            area(level, "TRENCH", x, z);
            return;
        }
        long seed = Relief.seed();
        double[] fields = new double[12];
        double[] classes = new double[5];
        int reach = Integer.parseInt(System.getenv().getOrDefault("DEEPWATERS_PROBE_REACH", "40000"));
        int step = 250;
        double deepest = Double.MAX_VALUE;
        int dx = 0, dz = 0, lx = Integer.MAX_VALUE, lz = 0;
        TreeMap<Integer, Integer> hist = new TreeMap<>();
        int sea = 0, all = 0;
        int[] below = new int[BANDS.length];
        long t0 = System.nanoTime();
        for (int x = -reach; x <= reach; x += step) {
            for (int z = -reach; z <= reach; z += step) {
                double m = ReliefGround.metres(seed, Relief.params(), x, z, fields, classes);
                all++;
                for (int b = 0; b < BANDS.length; b++) if (m < BANDS[b]) below[b]++;
                if (m < 0) {
                    sea++;
                    hist.merge((int) Math.floor(DeepWorld.blocks(m) / 50.0) * 50, 1, Integer::sum);
                }
                if (m < deepest) {
                    deepest = m;
                    dx = x;
                    dz = z;
                }
                if (m > 150 && m < 400 && (long) x * x + (long) z * z < (long) lx * lx + (long) lz * lz) {
                    lx = x;
                    lz = z;
                }
            }
        }
        log("scan: {} points to {} blocks out in {} ms, {}% sea", all, reach, (System.nanoTime() - t0) / 1000000, 100 * sea / all);
        for (Map.Entry<Integer, Integer> e : hist.entrySet()) {
            log("  sea floor Y {}..{}: {}%", e.getKey(), e.getKey() + 49, String.format("%.1f", 100.0 * e.getValue() / sea));
        }
        for (int b = 0; b < BANDS.length; b++) {
            log("  deeper than {} m: {} points ({}% of the sea)", -BANDS[b], below[b], String.format("%.2f", 100.0 * below[b] / Math.max(1, sea)));
        }
        for (int x = dx - step; x <= dx + step; x += 10) {
            for (int z = dz - step; z <= dz + step; z += 10) {
                double m = ReliefGround.metres(seed, Relief.params(), x, z, fields, classes);
                if (m < deepest) {
                    deepest = m;
                    dx = x;
                    dz = z;
                }
            }
        }
        log("deepest: {} m at {},{} -> Y {} by the mapping, ground {}", (int) deepest, dx, dz, String.format("%.1f", DeepWorld.blocks(deepest)),
                String.format("%.1f", ReliefGround.groundAt(dx, dz)));
        log("mapping round trip: y=-300 -> {} m -> y {}", (int) DeepWorld.metres(-300), DeepWorld.blocks(DeepWorld.metres(-300)));

        area(level, "TRENCH", dx, dz);
        if (lx != Integer.MAX_VALUE) area(level, "LAND", lx, lz);
        for (double target : new double[]{-4200, -3000, -1200}) {
            int[] p = find(target);
            if (p != null) area(level, "FLOOR" + (int) -target, p[0], p[1]);
        }
        String map = System.getenv("DEEPWATERS_PROBE_MAP");
        if (map != null) {
            int[] p = find(-4200);
            if (p != null) map(level, p[0], p[1], 384, map + "/abyss.png");
            p = find(-1500);
            if (p != null) map(level, p[0], p[1], 384, map + "/slope.png");
            p = find(-5600);
            if (p != null) map(level, p[0], p[1], 384, map + "/trench.png");
        }
        if (System.getenv("DEEPWATERS_PROBE_MONUMENT") != null) monument(level);
        if (System.getenv("DEEPWATERS_PROBE_DIVE") != null) DiveProbe.run(level);
    }

    private static void area(ServerLevel level, String name, int x, int z) {
        long t0 = System.nanoTime();
        int cx = x >> 4, cz = z >> 4;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                level.getChunk(cx + i, cz + j);
            }
        }
        log("{}: 9 chunks at {},{} in {} ms (with their neighbours)", name, x, z, (System.nanoTime() - t0) / 1000000);
        column(level, name, x, z);
        TreeMap<Integer, Integer> ores = new TreeMap<>();
        TreeMap<String, Integer> kinds = new TreeMap<>();
        int lowestRock = Integer.MAX_VALUE, lowestOre = Integer.MAX_VALUE, air = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int bx = (cx - 1) << 4; bx < (cx + 2) << 4; bx++) {
            for (int bz = (cz - 1) << 4; bz < (cz + 2) << 4; bz++) {
                for (int y = level.getMinBuildHeight(); y < 64; y++) {
                    BlockState s = level.getBlockState(at.set(bx, y, bz));
                    if (s.is(ORES)) {
                        ores.merge(Math.floorDiv(y, 32) * 32, 1, Integer::sum);
                        kinds.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString(), 1, Integer::sum);
                        lowestOre = Math.min(lowestOre, y);
                    }
                    if (s.isAir() && y < -64) air++;
                    if (!s.isAir() && s.getFluidState().isEmpty() && !s.is(net.minecraft.world.level.block.Blocks.BEDROCK)) lowestRock = Math.min(lowestRock, y);
                }
            }
        }
        TreeMap<String, Integer> tops = new TreeMap<>();
        int fmin = Integer.MAX_VALUE, fmax = Integer.MIN_VALUE, steps = 0;
        double sum = 0, sq = 0;
        int cols = 0;
        for (int bx = (cx - 1) << 4; bx < (cx + 2) << 4; bx++) {
            int prev = Integer.MIN_VALUE;
            for (int bz = (cz - 1) << 4; bz < (cz + 2) << 4; bz++) {
                int y = 62;
                while (y > level.getMinBuildHeight() && (level.getBlockState(at.set(bx, y, bz)).isAir() || !level.getBlockState(at).getFluidState().isEmpty())) y--;
                tops.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.set(bx, y, bz)).getBlock()).getPath(), 1, Integer::sum);
                fmin = Math.min(fmin, y);
                fmax = Math.max(fmax, y);
                sum += y;
                sq += (double) y * y;
                cols++;
                if (prev != Integer.MIN_VALUE && prev != y) steps++;
                prev = y;
            }
        }
        double mean = sum / cols;
        log("{}: floor Y {}..{}, mean {}, spread {}, {}% of neighbouring columns differ", name, fmin, fmax, String.format("%.1f", mean),
                String.format("%.1f", Math.sqrt(Math.max(0, sq / cols - mean * mean))), 100 * steps / cols);
        log("{}: floor blocks {}", name, tops);
        log("{}: lowest rock that is not bedrock Y={}, lowest ore Y={}, air below -64: {} blocks", name, lowestRock, lowestOre == Integer.MAX_VALUE ? "none" : lowestOre, air);
        log("{}: ores by height {}", name, ores);
        log("{}: ores by kind {}", name, kinds);
    }

    /** A shaded map of the sea floor around x, z: the colour of each floor block, lit from the north-west. */
    /** One place in detail: a map, the planned against the made floor, and what lies under the floor. */
    private static void spot(ServerLevel level, int x, int z, String out) {
        int r = 10;
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) level.getChunk((x >> 4) + i, (z >> 4) + j);
        long t0 = System.nanoTime();
        map(level, x, z, 320, out + "/spot.png");
        log("SPOT generated {} chunks in {} ms", (2 * r + 1) * (2 * r + 1), (System.nanoTime() - t0) / 1000000);
        // A slice down through the ground along x: what the rock looks like in a cliff.
        int h = 300;
        java.awt.image.BufferedImage slice = new java.awt.image.BufferedImage(320, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        BlockPos.MutableBlockPos sp = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 320; i++) {
            for (int j = 0; j < h; j++) {
                var st = level.getBlockState(sp.set(x - 160 + i, 70 - j * 2, z));
                int col = st.isAir() ? 0xBFD8F0 : !st.getFluidState().isEmpty() ? 0x2A4C8C : st.getMapColor(level, sp).col;
                slice.setRGB(i, j, col);
            }
        }
        try {
            javax.imageio.ImageIO.write(slice, "png", new java.io.File(out + "/slice.png"));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        TreeMap<String, Integer> under = new TreeMap<>(), top = new TreeMap<>();
        int worst = 0, wx = 0, wz = 0, jumps = 0;
        for (int bx = x - 150; bx < x + 150; bx += 1) {
            for (int bz = z - 150; bz < z + 150; bz += 3) {
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, bx, bz) - 1;
                int planned = com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator.top(bx, bz);
                if (Math.abs(y - planned) > worst) { worst = Math.abs(y - planned); wx = bx; wz = bz; }
                int ny = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, bx + 1, bz) - 1;
                if (Math.abs(ny - y) > 12) jumps++;
                top.merge(String.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.set(bx, y, bz)).getBlock())), 1, Integer::sum);
                for (int d = 1; d <= 40; d++) {
                    under.merge(d / 10 * 10 + ":" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.set(bx, y - d, bz)).getBlock()), 1, Integer::sum);
                }
            }
        }
        log("SPOT {},{}: worst planned/made floor gap {} at {},{}; neighbour jumps >12 blocks: {}", x, z, worst, wx, wz, jumps);
        top.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(12).forEach(e -> log("  top {} x{}", e.getKey(), e.getValue()));
        under.entrySet().stream().filter(e -> e.getValue() > 200).forEach(e -> log("  under {} x{}", e.getKey(), e.getValue()));
        for (int[] line : new int[][]{{x - 160, z, 1, 0}, {x, z - 160, 0, 1}, {x - 160, z - 160, 1, 1}}) {
            StringBuilder t = new StringBuilder();
            for (int k = 0; k < 320; k += 4) {
                int bx = line[0] + line[2] * k, bz = line[1] + line[3] * k;
                int made = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, bx, bz) - 1;
                int planned = com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator.top(bx, bz);
                t.append(made).append(made != planned ? "(" + planned + ")" : "").append(' ');
            }
            log("  TRANSECT from {},{} step {},{}x4: {}", line[0], line[1], line[2], line[3], t);
        }
        for (int[] c : new int[][]{{x - 160, z}, {x - 100, z}, {x + 80, z}, {x, z + 100}}) {
            StringBuilder t = new StringBuilder();
            String last = null;
            int run = 0, from = 70;
            for (int y = 70; y >= -200; y--) {
                String b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.set(c[0], y, c[1])).getBlock()).getPath();
                if (!b.equals(last)) {
                    if (last != null) t.append(last).append(' ').append(from).append("..").append(y + 1).append(", ");
                    last = b;
                    from = y;
                }
            }
            t.append(last).append(' ').append(from).append("..-200");
            log("  STACK {},{}: {}", c[0], c[1], t);
        }
        {
            long rs = com.jeladastudios.ftsgeology.worldgen.terrain.TerrainContext.seed();
            var params = com.jeladastudios.ftsgeology.worldgen.terrain.TerrainContext.params();
            for (int[] c : new int[][]{{x, z}, {x - 40, z}, {x + 60, z + 30}, {x - 2000, z - 2000}, {x + 3000, z}}) {
                var column = com.jeladastudios.ftsgeology.worldgen.lithology.Lithology.column(rs, params, c[0], c[1]);
                int g = com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator.top(c[0], c[1]);
                StringBuilder t = new StringBuilder();
                for (int y = g; y > g - 200; y -= 10) t.append(com.jeladastudios.ftsgeology.worldgen.lithology.Lithology.rockAt(rs, column, c[0], y, c[1], g)).append(' ');
                log("  LITHO {},{} ground {} setting {}: {}", c[0], c[1], g, column.setting(), t);
            }
        }
        {
            // Holes in the sea: air, or water that is not a source, below sea level in columns that are sea.
            java.util.TreeMap<String, Integer> holes = new java.util.TreeMap<>();
            int columns = 0, holed = 0;
            for (int bx = x - 120; bx < x + 120; bx++) {
                for (int bz = z - 120; bz < z + 120; bz++) {
                    if (!level.getFluidState(at.set(bx, 62, bz)).is(net.minecraft.tags.FluidTags.WATER) && !level.getBlockState(at).isAir()) continue;
                    int floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, bx, bz);
                    boolean any = false;
                    for (int y = 62; y >= floor; y--) {
                        var st = level.getBlockState(at.set(bx, y, bz));
                        var fl = st.getFluidState();
                        String k = null;
                        if (st.isAir()) k = "air";
                        else if (fl.is(net.minecraft.tags.FluidTags.WATER) && !fl.isSource()) k = "flowing";
                        if (k != null) {
                            holes.merge(k + " y" + (y / 8 * 8) + " " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.set(bx, y + 1, bz)).getBlock()).getPath(), 1, Integer::sum);
                            any = true;
                        }
                    }
                    columns++;
                    if (any) holed++;
                }
            }
            log("  HOLES {} of {} sea columns", holed, columns);
            // Air anywhere under sea level that touches sea water: where a finite-water mod drains the sea.
            java.util.TreeMap<String, Integer> leaks = new java.util.TreeMap<>();
            int leaking = 0;
            for (int bx = x - 120; bx < x + 120; bx++) {
                for (int bz = z - 120; bz < z + 120; bz++) {
                    for (int y = 61; y > -320; y--) {
                        var st = level.getBlockState(at.set(bx, y, bz));
                        if (!st.isAir()) continue;
                        boolean wet = false;
                        for (var d : net.minecraft.core.Direction.values()) {
                            if (level.getFluidState(at.set(bx, y, bz).move(d)).is(net.minecraft.tags.FluidTags.WATER)) wet = true;
                        }
                        if (!wet) continue;
                        leaking++;
                        String what = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
                        leaks.merge(what + " y" + Math.floorDiv(y, 20) * 20, 1, Integer::sum);
                        if (leaking <= 8) log("  LEAK at {},{},{} {}", bx, y, bz, what);
                    }
                }
            }
            log("  LEAKS {} air cells touching water below sea level", leaking);
            leaks.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(15).forEach(e -> log("  LEAK {} x{}", e.getKey(), e.getValue()));
            holes.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25).forEach(e -> log("  HOLE {} x{}", e.getKey(), e.getValue()));
        }
        StringBuilder col = new StringBuilder();
        int y0 = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
        for (int d = 0; d < 60; d++) col.append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.set(x, y0 - d, z)).getBlock()).getPath()).append(d % 6 == 5 ? "\n    " : " ");
        log("  column at floor Y {} ({} m):\n    {}", y0, (int) DeepWorld.metres(y0), col);
    }

    private static void map(ServerLevel level, int x, int z, int size, String file) {
        long t0 = System.nanoTime();
        int x0 = x - size / 2, z0 = z - size / 2;
        int[] h = new int[size * size];
        int[] c = new int[size * size];
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                int bx = x0 + i, bz = z0 + j;
                int y = 62;
                while (y > level.getMinBuildHeight() && (level.getBlockState(at.set(bx, y, bz)).isAir() || !level.getBlockState(at).getFluidState().isEmpty())) y--;
                h[j * size + i] = y;
                c[j * size + i] = level.getBlockState(at.set(bx, y, bz)).getMapColor(level, at).col;
            }
        }
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_RGB);
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int v : h) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                int k = j * size + i;
                int west = h[j * size + Math.max(0, i - 1)], north = h[Math.max(0, j - 1) * size + i];
                double light = 1.0 + 0.11 * ((h[k] - west) + (h[k] - north));
                light = Math.max(0.45, Math.min(1.5, light)) * (0.75 + 0.25 * (h[k] - lo) / Math.max(1.0, hi - lo));
                int col = c[k];
                int r = (int) Math.min(255, ((col >> 16) & 255) * light), g = (int) Math.min(255, ((col >> 8) & 255) * light), b = (int) Math.min(255, (col & 255) * light);
                img.setRGB(i, j, r << 16 | g << 8 | b);
            }
        }
        try {
            javax.imageio.ImageIO.write(img, "png", new java.io.File(file));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        log("MAP {}: {}x{} at {},{}, floor Y {}..{}, {} ms", file, size, size, x, z, lo, hi, (System.nanoTime() - t0) / 1000000);
    }

    /** Generates two regions, one on the slope and one on the abyssal plain, and counts what the sea floor features made. */
    private static void features(ServerLevel level) {
        long t0 = System.nanoTime();
        int chunks = 0;
        for (double target : new double[]{-60, -250, -800, -4200}) {
            int[] p = target == -60 ? findTop(46, 58) : find(target);
            if (p == null) continue;
            int cx = p[0] >> 4, cz = p[1] >> 4;
            for (int i = -12; i < 12; i++) for (int j = -12; j < 12; j++) {
                level.getChunk(cx + i, cz + j);
                chunks++;
            }
            int fy = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, p[0], p[1]);
            log("region at {},{} ({} m) done; floor Y {}, biome there {}, at sea level {}", p[0], p[1], (int) target, fy,
                    level.getBiome(new BlockPos(p[0], fy, p[1])).unwrapKey().map(k -> k.location().toString()).orElse("?"),
                    level.getBiome(new BlockPos(p[0], 60, p[1])).unwrapKey().map(k -> k.location().toString()).orElse("?"));
        }
        log("{} chunks in {} s", chunks, (System.nanoTime() - t0) / 1000000000L);
        StringBuilder out = new StringBuilder();
        com.jeladastudios.ftsdeepwaters.world.feature.Finds.PLACED.forEach((what, list) -> {
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
            for (BlockPos b : list) {
                lo = Math.min(lo, b.getY());
                hi = Math.max(hi, b.getY());
                out.append(what).append(' ').append(b.getX()).append(' ').append(b.getY()).append(' ').append(b.getZ()).append('\n');
            }
            log("  {}: {} placed, floor Y {}..{}", what, list.size(), lo, hi);
        });
        // /locate: the nearest of each new structure from the world's middle, as the command finds it.
        for (String id : new String[]{"lighthouse", "guarded_cave"}) {
            var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            var holder = reg.getHolder(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, id)));
            if (holder.isEmpty()) {
                log("  LOCATE {}: not registered", id);
                continue;
            }
            long t1 = System.nanoTime();
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), BlockPos.ZERO, 100, false);
            log("  LOCATE {}: {} ({} ms)", id, found == null ? "none within 100 chunks" : found.getFirst().toShortString(), (System.nanoTime() - t1) / 1000000);
            if (found != null) {
                // Make the chunks there and see that it was built where /locate pointed.
                BlockPos f = found.getFirst();
                for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) level.getChunk((f.getX() >> 4) + i, (f.getZ() >> 4) + j);
                String key = id.equals("lighthouse") ? "lighthouse" : "boss_cave_";
                double near = Double.MAX_VALUE;
                for (var e : com.jeladastudios.ftsdeepwaters.world.feature.Finds.PLACED.entrySet()) {
                    if (!e.getKey().startsWith(key)) continue;
                    for (BlockPos b : e.getValue()) near = Math.min(near, Math.sqrt(Math.pow(b.getX() - f.getX(), 2) + Math.pow(b.getZ() - f.getZ(), 2)));
                }
                log("  LOCATE {}: built nearest {} blocks from where it pointed", id, near == Double.MAX_VALUE ? "none" : String.format(java.util.Locale.ROOT, "%.0f", near));
            }
        }
        // /place feature by hand at ordinary spots: a shelf near the coast, and a plain deep floor with no slope.
        for (String[] t : new String[][]{{"lighthouse", "40", "56"}, {"guarded_cave", "-40", "-10"}}) {
            int[] spot = findTop(Integer.parseInt(t[1]), Integer.parseInt(t[2]));
            if (spot == null) continue;
            for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) level.getChunk((spot[0] >> 4) + i, (spot[1] >> 4) + j);
            var cf = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, t[0]));
            BlockPos at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, new BlockPos(spot[0], 0, spot[1]));
            boolean ok = cf != null && cf.place(level, level.getChunkSource().getGenerator(), level.getRandom(), at);
            log("  PLACE {} at {}: {}", t[0], at.toShortString(), ok);
        }
        // Each guarded cave's keystone: there, set to its guardian, and able to wake it in the water before the mouth.
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        com.jeladastudios.ftsdeepwaters.world.feature.Finds.PLACED.forEach((what, list) -> {
            if (!what.startsWith("boss_cave_")) return;
            for (BlockPos mouth : list) {
                BlockPos key = null;
                for (BlockPos b : BlockPos.betweenClosed(mouth.offset(-6, -2, -6), mouth.offset(6, 10, 6))) {
                    if (level.getBlockState(b).is(com.jeladastudios.ftsdeepwaters.registry.ModBlocks.KEYSTONE.get())) {
                        key = b.immutable();
                        break;
                    }
                }
                if (key == null || !(level.getBlockEntity(key) instanceof com.jeladastudios.ftsdeepwaters.block.KeystoneBlockEntity ks)) {
                    log("  KEYSTONE {} at {}: missing", what, mouth);
                    continue;
                }
                fake.moveTo(key.getX() + 0.5, key.getY(), key.getZ() + 0.5);
                boolean woke = com.jeladastudios.ftsdeepwaters.boss.BossSpawner.spawnAt(level, ks.guardian(), ks.before(), fake);
                var boss = level.getEntitiesOfClass(com.jeladastudios.ftsdeepwaters.boss.BossCreature.class, new net.minecraft.world.phys.AABB(key).inflate(30));
                log("  KEYSTONE {} at {}: guardian {}, woke {}, bosses near {}", what, key, ks.guardian(), woke,
                        boss.stream().map(b -> b.getType().toShortString() + "@" + b.blockPosition().toShortString()).toList());
                boss.forEach(net.minecraft.world.entity.Entity::discard);
            }
        });
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("finds.txt"), out.toString());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** A place whose ground, as generated, lies between two heights: found without making any chunk. */
    static int[] findTop(int lo, int hi) {
        for (int r = 500; r < 60000; r += 250) {
            for (int a = 0; a < 48; a++) {
                int x = (int) (r * Math.cos(a * Math.PI / 24)), z = (int) (r * Math.sin(a * Math.PI / 24));
                int t = com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator.top(x, z);
                if (t >= lo && t <= hi) return new int[]{x, z};
            }
        }
        return null;
    }

    static int[] find(double target) {
        double[] fields = new double[12];
        double[] classes = new double[5];
        for (int r = 2000; r < 60000; r += 1500) {
            for (int a = 0; a < 24; a++) {
                int x = (int) (r * Math.cos(a * Math.PI / 12)), z = (int) (r * Math.sin(a * Math.PI / 12));
                double m = ReliefGround.metres(Relief.seed(), Relief.params(), x, z, fields, classes);
                if (Math.abs(m - target) < 150) return new int[]{x, z};
            }
        }
        return null;
    }

    private static void monument(ServerLevel level) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var holder = registry.getHolder(net.minecraft.world.level.levelgen.structure.BuiltinStructures.OCEAN_MONUMENT);
        if (holder.isEmpty()) return;
        long t0 = System.nanoTime();
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), BlockPos.ZERO, 40, false);
        if (found == null) {
            log("MONUMENT: none within 40 chunks ({} ms)", (System.nanoTime() - t0) / 1000000);
            return;
        }
        BlockPos at = found.getFirst();
        log("MONUMENT: at {} ({} ms)", at, (System.nanoTime() - t0) / 1000000);
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) level.getChunk(cx + i, cz + j);
        int lowest = Integer.MAX_VALUE, blocks = 0, minFloor = Integer.MAX_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = at.getX() - 40; x <= at.getX() + 40; x++) {
            for (int z = at.getZ() - 40; z <= at.getZ() + 40; z++) {
                for (int y = 60; y > level.getMinBuildHeight(); y--) {
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("prismarine")) {
                        blocks++;
                        lowest = Math.min(lowest, y);
                    } else if (y < 39 && !s.isAir() && s.getFluidState().isEmpty()) {
                        minFloor = Math.min(minFloor, y);
                        break;
                    }
                }
            }
        }
        log("MONUMENT: {} prismarine blocks, lowest Y={}, lowest floor under it Y={}", blocks, lowest, minFloor);
    }

    private static void column(ServerLevel level, String name, int x, int z) {
        StringBuilder out = new StringBuilder();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        String run = null;
        int from = 0;
        for (int y = 70; y >= level.getMinBuildHeight(); y--) {
            String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at.set(x, y, z)).getBlock()).getPath();
            if (!id.equals(run)) {
                if (run != null) out.append(run).append(' ').append(from).append("..").append(y + 1).append(" | ");
                run = id;
                from = y;
            }
        }
        out.append(run).append(' ').append(from).append("..").append(level.getMinBuildHeight());
        log("{}: column at {},{}: {}", name, x, z, out);
    }

    private static void log(String message, Object... args) {
        FtsDeepWaters.LOG.info("PROBE " + message, args);
    }
}
