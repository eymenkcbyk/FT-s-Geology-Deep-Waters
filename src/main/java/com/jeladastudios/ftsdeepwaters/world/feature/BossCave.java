package com.jeladastudios.ftsdeepwaters.world.feature;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.block.KeystoneBlockEntity;
import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/**
 * A guarded cave: a wide tunnel into a submarine slope whose mouth is lined, two blocks deep, with stone that is not the
 * slope's own, set with lights that show it from a long way off in dark water. Over the mouth is the keystone; the first
 * diver to come near wakes the creature that keeps the cave. At the end of the tunnel the roof rises into a dome with
 * air under it, and there the hoard: three chests, the sea's tribute of emeralds, gold and diamonds.
 *
 * Each guardian has its own stone: the siren sea-green prismarine, the kraken amethyst and crying obsidian, the
 * megalodon bone, the sea serpent weathered copper.
 */
public final class BossCave extends Feature<NoneFeatureConfiguration> {
    private record Theme(String guardian, BlockState main, BlockState second, BlockState light) {
    }

    private static final Theme SIREN = new Theme("siren", Blocks.PRISMARINE_BRICKS.defaultBlockState(), Blocks.DARK_PRISMARINE.defaultBlockState(),
            Blocks.SEA_LANTERN.defaultBlockState());
    private static final Theme KRAKEN = new Theme("kraken", Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState(),
            Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
    private static final Theme MEGALODON = new Theme("megalodon", Blocks.BONE_BLOCK.defaultBlockState(), Blocks.CALCITE.defaultBlockState(),
            Blocks.OCHRE_FROGLIGHT.defaultBlockState());
    private static final Theme SERPENT = new Theme("sea_serpent", Blocks.WEATHERED_CUT_COPPER.defaultBlockState(), Blocks.OXIDIZED_COPPER.defaultBlockState(),
            Blocks.VERDANT_FROGLIGHT.defaultBlockState());

    public BossCave() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /**
     * Placed by hand (/place feature): anywhere under water with room for the tunnel, digging towards the highest ground
     * near, or building its own rock round the mouth where there is none. In the world the caves come as structures,
     * at sites {@link #site} picks.
     */
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        int floor = ctx.level().getHeight(Heightmap.Types.OCEAN_FLOOR_WG, ctx.origin().getX(), ctx.origin().getZ()) - 1;
        if (floor > 50 || floor < -200) return false;
        return build(ctx.level(), ctx.random(), ctx.origin(), floor);
    }

    /**
     * Whether a column is a guarded cave's site, from the ground heights alone: the foot of a slope well under the
     * surface, at least eight blocks of rise over ten across; where the rock is too low the cave heaps its own over the mouth.
     */
    public static boolean site(java.util.function.IntBinaryOperator ground, int x, int z) {
        int floor = ground.applyAsInt(x, z);
        // Within reach: from about 180 m (scuba on trimix) down to about 610 m (the hard suit with deep plates).
        if (floor > 45 || floor < 8) return false;
        int best = floor;
        for (int a = 0; a < 16; a++) {
            best = Math.max(best, ground.applyAsInt(x + (int) Math.round(Math.cos(a * Math.PI / 8) * 10), z + (int) Math.round(Math.sin(a * Math.PI / 8) * 10)));
        }
        return best - floor >= 8;
    }

    /** The cave at {@code o}, its mouth on a floor at {@code floor}. */
    public static boolean build(WorldGenLevel level, RandomSource r, BlockPos o, int floor) {
        int bestDx = 0, bestDz = 0, best = floor;
        for (int a = 0; a < 16; a++) {
            int dx = (int) Math.round(Math.cos(a * Math.PI / 8) * 10), dz = (int) Math.round(Math.sin(a * Math.PI / 8) * 10);
            int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX() + dx, o.getZ() + dz) - 1;
            if (h > best) {
                best = h;
                bestDx = dx;
                bestDz = dz;
            }
        }
        if (bestDx == 0 && bestDz == 0) {
            double a = r.nextDouble() * Math.PI * 2;
            bestDx = (int) Math.round(Math.cos(a) * 10);
            bestDz = (int) Math.round(Math.sin(a) * 10);
        }
        Theme theme = theme(r, floor);
        Vec3 dir = new Vec3(bestDx, 0, bestDz).normalize();
        Vec3 mouth = new Vec3(o.getX() + 0.5, floor + 3.0, o.getZ() + 0.5);

        // The tunnel: wide at the mouth, narrowing, winding a little and climbing gently into the rock.
        List<Vec3> path = new ArrayList<>();
        Vec3 p = mouth;
        Vec3 d = dir;
        for (int i = 0; i < 26; i++) {
            path.add(p);
            double turn = (r.nextDouble() - 0.5) * 0.35;
            d = new Vec3(d.x * Math.cos(turn) - d.z * Math.sin(turn), 0.12 + (r.nextDouble() - 0.5) * 0.2, d.x * Math.sin(turn) + d.z * Math.cos(turn)).normalize();
            Vec3 next = p.add(d);
            if (!Wreck.inRegion(o, (int) Math.floor(next.x) - o.getX(), (int) Math.floor(next.z) - o.getZ())) break;
            p = next;
        }
        if (path.size() < 10) return false;
        Vec3 domeAt = path.get(path.size() - 1).add(0, 3, 0);
        hood(level, o, path, floor, domeAt);
        // Line the mouth first, then cut the tunnel through the lining: what is left is a frame round the opening.
        for (int i = 0; i < 4; i++) line(level, o, r, path.get(i), 4.6 - i * 0.3, theme);
        for (int i = 0; i < path.size(); i++) {
            double radius = i < 3 ? 3.4 : Math.max(2.2, 3.2 - i * 0.05);
            SeaCave.carveTo(level, o, path.get(i), radius, Integer.MAX_VALUE);
        }
        Vec3 end = path.get(path.size() - 1);
        Vec3 dome = end.add(0, 3, 0);
        int waterLine = (int) Math.floor(dome.y) - 1;
        SeaCave.carveTo(level, o, dome, 5.0, waterLine);
        SeaCave.carveTo(level, o, end.add(0, 1.0, 0), 3.6, waterLine);
        hoard(level, r, o, dome, waterLine);
        glow(level, r, o, path);

        // The keystone over the mouth, facing out along the way the tunnel came.
        BlockPos key = keystone(level, path);
        if (key != null && level.getBlockEntity(key) instanceof KeystoneBlockEntity ks) {
            ks.guard(theme.guardian(), (int) Math.round(-dir.x), (int) Math.round(-dir.z));
        }
        Finds.record("boss_cave_" + theme.guardian(), BlockPos.containing(mouth));
        // For the checks: a place in the water before the mouth, and the bearing that looks into it.
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        Finds.record("guarded_cave_view_" + Math.round(yaw), BlockPos.containing(mouth.subtract(dir.scale(18)).add(0, 4, 0)));
        return true;
    }

    /** Which creature keeps a cave at this floor: the siren and the sea serpent in the shallows, the kraken in the deep. */
    private static Theme theme(RandomSource r, int floor) {
        if (floor > 28) return r.nextBoolean() ? SIREN : SERPENT;
        if (floor > 18) return r.nextInt(3) == 0 ? SERPENT : MEGALODON;
        return r.nextBoolean() ? KRAKEN : MEGALODON;
    }

    /** Lines the rock round a point of the mouth with the theme's stone, one light in every few blocks. */
    static void line(WorldGenLevel level, BlockPos o, RandomSource r, Vec3 c, double radius, Theme t) {
        int R = (int) Math.ceil(radius);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -R; dx <= R; dx++) {
            for (int dy = -R; dy <= R; dy++) {
                for (int dz = -R; dz <= R; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                    at.set(c.x + dx, c.y + dy, c.z + dz);
                    if (!Wreck.inRegion(o, at.getX() - o.getX(), at.getZ() - o.getZ())) continue;
                    BlockState here = level.getBlockState(at);
                    if (here.isAir() || !here.getFluidState().isEmpty() || here.is(Blocks.BEDROCK)) continue;
                    int h = Math.floorMod(at.getX() * 31 + at.getY() * 17 + at.getZ() * 13, 7);
                    level.setBlock(at, h == 0 ? t.light() : h < 3 ? t.second() : t.main(), 2);
                }
            }
        }
    }

    /**
     * The rock the cave is dug in, wherever there is not enough of it: a knoll heaped over the whole tunnel and the dome
     * at its end, a few blocks of rock round every part of it, carried down to the sea floor so nothing hangs. Against a
     * real slope it only fills the water in front; on a flat floor it stands up as a hill of its own.
     */
    private static void hood(WorldGenLevel level, BlockPos o, List<Vec3> path, int floor, Vec3 dome) {
        // Nothing in front of the mouth: the knoll ends in a face there, and the face is where the cave opens.
        Vec3 mouth = path.get(0);
        Vec3 in = path.get(Math.min(3, path.size() - 1)).subtract(mouth).multiply(1, 0, 1).normalize();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos down = new BlockPos.MutableBlockPos();
        List<Vec3> centres = new ArrayList<>(path);
        centres.add(dome);
        for (int i = 0; i < centres.size(); i++) {
            boolean last = i == centres.size() - 1;
            Vec3 c = last ? dome : centres.get(i).add(0, 1.0, 0);
            double radius = last ? 8.6 : 6.6;
            int R = (int) Math.ceil(radius + 1);
            for (int dx = -R; dx <= R; dx++) {
                for (int dy = -R; dy <= R; dy++) {
                    for (int dz = -R; dz <= R; dz++) {
                        at.set(c.x + dx, c.y + dy, c.z + dz);
                        // A rough surface: the radius wanders by a block from place to place.
                        double rough = radius + (Math.floorMod(at.getX() * 73 + at.getY() * 37 + at.getZ() * 19, 11) - 5) * 0.12;
                        if (dx * dx + dy * dy * 1.25 + dz * dz > rough * rough) continue;
                        if (at.getY() < floor - 1 || !Wreck.inRegion(o, at.getX() - o.getX(), at.getZ() - o.getZ())) continue;
                        if ((at.getX() + 0.5 - mouth.x) * in.x + (at.getZ() + 0.5 - mouth.z) * in.z < 0.5) continue;
                        if (!open(level, at)) continue;
                        Sites.fill(level, at, rock(at));
                        // Down to the floor under it, so the knoll stands on the sea bed and does not overhang.
                        down.set(at).move(0, -1, 0);
                        for (int k = 0; k < 24 && open(level, down); k++) {
                            Sites.fill(level, down, rock(down));
                            down.move(0, -1, 0);
                        }
                    }
                }
            }
        }
    }

    private static boolean open(WorldGenLevel level, BlockPos at) {
        BlockState here = level.getBlockState(at);
        return here.isAir() || !here.getFluidState().isEmpty();
    }

    /** Sea-floor rock: stone with andesite and tuff in it, deepslate below Y 0. */
    private static BlockState rock(BlockPos at) {
        int h = Math.floorMod(at.getX() * 31 + at.getY() * 7 + at.getZ() * 57, 9);
        if (at.getY() < 0) return h < 2 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
        return h < 2 ? Blocks.ANDESITE.defaultBlockState() : h < 3 ? Blocks.TUFF.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    /** Whether there is rock between {@code lo} and {@code hi} blocks over a point. */
    private static boolean roofed(WorldGenLevel level, Vec3 c, int lo, int hi) {
        BlockPos.MutableBlockPos at = BlockPos.containing(c).mutable();
        for (int y = lo; y <= hi; y++) {
            BlockState s = level.getBlockState(at.setY((int) Math.floor(c.y) + y));
            if (s.getFluidState().isEmpty() && !s.isAir()) return true;
        }
        return false;
    }

    /** The keystone: in the roof over the first steps of the tunnel, the first rock above its middle. */
    private static BlockPos keystone(WorldGenLevel level, List<Vec3> path) {
        for (int i = 0; i < 6 && i < path.size(); i++) {
            BlockPos.MutableBlockPos at = BlockPos.containing(path.get(i)).mutable();
            for (int y = 0; y < 8; y++) {
                at.move(0, 1, 0);
                BlockState s = level.getBlockState(at);
                if (!s.getFluidState().isEmpty() || s.isAir()) continue;
                level.setBlock(at, ModBlocks.KEYSTONE.get().defaultBlockState(), 2);
                return at.immutable();
            }
        }
        return null;
    }

    /** Three chests on the ledge where the water meets the air, with sea pickles round them. */
    private static void hoard(WorldGenLevel level, RandomSource r, BlockPos o, Vec3 dome, int waterLine) {
        double a = r.nextDouble() * Math.PI * 2;
        for (int k = 0; k < 3; k++) {
            double t = a + k * 1.0;
            BlockPos at = BlockPos.containing(dome.x + Math.cos(t) * 2.5, waterLine, dome.z + Math.sin(t) * 2.5);
            if (!Wreck.inRegion(o, at.getX() - o.getX(), at.getZ() - o.getZ())) continue;
            level.setBlock(at.below(), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
            level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true), 2);
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, at, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "structure/cave_hoard")));
        }
        for (int k = 0; k < 6; k++) {
            BlockPos at = BlockPos.containing(dome.x + r.nextInt(7) - 3, waterLine - 1, dome.z + r.nextInt(7) - 3);
            if (!Wreck.inRegion(o, at.getX() - o.getX(), at.getZ() - o.getZ())) continue;
            if (level.getBlockState(at).is(Blocks.WATER) && level.getBlockState(at.below()).isSolid()) {
                level.setBlock(at, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + r.nextInt(4)), 2);
            }
        }
    }

    /** Glow lichen and sea pickles along the tunnel's floor, so a diver can find the way in. */
    private static void glow(WorldGenLevel level, RandomSource r, BlockPos o, List<Vec3> path) {
        for (int i = 4; i < path.size(); i += 3) {
            Vec3 c = path.get(i);
            BlockPos.MutableBlockPos at = BlockPos.containing(c).mutable();
            for (int y = 0; y < 4 && level.getBlockState(at.below()).getFluidState().isEmpty() == false; y++) at.move(0, -1, 0);
            if (!Wreck.inRegion(o, at.getX() - o.getX(), at.getZ() - o.getZ())) continue;
            if (level.getBlockState(at).is(Blocks.WATER) && level.getBlockState(at.below()).isSolid()) {
                level.setBlock(at, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 2 + r.nextInt(3)), 2);
            }
        }
    }
}
