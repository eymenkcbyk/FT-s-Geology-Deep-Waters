package com.jeladastudios.ftsdeepwaters.world.feature;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/**
 * A drowned cave: a tunnel winding into the rock of a submarine slope from its foot, ending in a chamber whose roof
 * holds a pocket of air. A diver can surface in it, and some never left: now and then their gear is still there.
 */
public final class SeaCave extends Feature<NoneFeatureConfiguration> {
    public SeaCave() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ()) - 1;
        if (floor > 56 || floor < -60) return false;
        // Into the slope: towards the highest floor within eight blocks, which must stand well above this one.
        int bestDx = 0, bestDz = 0, best = floor;
        for (int a = 0; a < 16; a++) {
            int dx = (int) Math.round(Math.cos(a * Math.PI / 8) * 8), dz = (int) Math.round(Math.sin(a * Math.PI / 8) * 8);
            int h = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX() + dx, o.getZ() + dz) - 1;
            if (h > best) {
                best = h;
                bestDx = dx;
                bestDz = dz;
            }
        }
        if (best - floor < 6) return false;
        Vec3 dir = new Vec3(bestDx, 0, bestDz).normalize();
        Vec3 p = new Vec3(o.getX() + 0.5, floor + 2.0, o.getZ() + 0.5);
        double radius = 2.0 + r.nextDouble();
        int steps = 22 + r.nextInt(10);
        for (int i = 0; i < steps; i++) {
            carve(level, o, p, radius, Integer.MAX_VALUE);
            double turn = (r.nextDouble() - 0.5) * 0.6;
            dir = new Vec3(dir.x * Math.cos(turn) - dir.z * Math.sin(turn), (r.nextDouble() - 0.5) * 0.5, dir.x * Math.sin(turn) + dir.z * Math.cos(turn)).normalize();
            Vec3 next = p.add(dir);
            if (!Wreck.inRegion(o, (int) next.x - o.getX(), (int) next.z - o.getZ())) break;
            p = next;
            radius = Math.max(1.6, Math.min(3.2, radius + (r.nextDouble() - 0.5) * 0.4));
        }
        // The chamber: a dome rising above the tunnel; everything above the water line in it is air.
        Vec3 chamber = p.add(0, 3, 0);
        int waterLine = (int) Math.floor(chamber.y) - 1;
        carve(level, o, chamber, 4.2, waterLine);
        carve(level, o, p.add(0, 1.5, 0), 3.0, waterLine);
        BlockPos ledge = BlockPos.containing(chamber.x, waterLine, chamber.z);
        // Only where this chunk's generation may write: the chamber's carving is clipped the same way.
        if (r.nextFloat() < 0.35F && Wreck.inRegion(o, ledge.getX() - o.getX(), ledge.getZ() - o.getZ())) {
            level.setBlock(ledge, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true), 2);
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, ledge, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "wreck/lost_diver")));
        }
        Finds.record("sea_cave", BlockPos.containing(chamber));
        return true;
    }

    /** Hollows a ball of rock at {@code c}: water up to {@code waterLine}, air above it. Shared with the guarded caves. */
    static void carveTo(WorldGenLevel level, BlockPos o, Vec3 c, double radius, int waterLine) {
        carve(level, o, c, radius, waterLine);
    }

    private static void carve(WorldGenLevel level, BlockPos o, Vec3 c, double radius, int waterLine) {
        int R = (int) Math.ceil(radius);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -R; dx <= R; dx++) {
            for (int dy = -R; dy <= R; dy++) {
                for (int dz = -R; dz <= R; dz++) {
                    if (dx * dx + dy * dy * 1.4 + dz * dz > radius * radius) continue;
                    at.set(c.x + dx, c.y + dy, c.z + dz);
                    if (!Wreck.inRegion(o, at.getX() - o.getX(), at.getZ() - o.getZ()) || level.getBlockState(at).is(Blocks.BEDROCK)) continue;
                    level.setBlock(at, at.getY() > waterLine ? Blocks.CAVE_AIR.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
                }
            }
        }
    }
}
