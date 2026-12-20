package com.jeladastudios.ftsdeepwaters.world.feature;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/**
 * A ship lying on the sea floor. The design says what block stands at each point of the ship's own frame (x along the
 * keel to the bow, y up from the keel, z across); this places it turned to a random heading, heeled over, sunk into the
 * sediment, sometimes broken in two, and rotted as much as its age and the water allow. Every world block in reach is
 * mapped back into the ship's frame, so a turned hull keeps no holes but the ones the sea made.
 */
public abstract class Wreck extends Feature<NoneFeatureConfiguration> {
    protected final String name;
    private final int floorTop, floorBottom;

    protected Wreck(String name, int floorTop, int floorBottom) {
        super(NoneFeatureConfiguration.CODEC);
        this.name = name;
        this.floorTop = floorTop;
        this.floorBottom = floorBottom;
    }

    /** One ship's measures, drawn for this wreck. */
    protected record Size(double length, double beam, double height) {
    }

    /** What stands at a point of the hull, or null for nothing (water). */
    @Nullable
    protected abstract BlockState at(Size s, double x, double y, double z, RandomSource r);

    /** Whether a point is inside the hull, where the sea, not the sediment, has to be. */
    protected abstract boolean inside(Size s, double x, double y, double z);

    protected abstract Size size(RandomSource r);

    /** How much of the timber or plate the sea has taken: 0 none, 1 all. */
    protected abstract double decay(double depthY);

    /** Things set at fixed places of the ship: chests, pots, anchors. */
    protected abstract void fittings(Size s, Placer put, RandomSource r);

    /** Extra things round the wreck: finds in the sediment, cargo spilled. */
    protected void around(WorldGenLevel level, BlockPos centre, Size s, RandomSource r) {
    }

    public interface Placer {
        void block(double x, double y, double z, BlockState state);

        void chest(double x, double y, double z, ResourceLocation loot);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos origin = ctx.origin();
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX(), origin.getZ()) - 1;
        if (floor > floorTop || floor < floorBottom) return false;
        if (!level.getFluidState(new BlockPos(origin.getX(), floor + 6, origin.getZ())).is(FluidTags.WATER)) return false;
        Size s = size(r);
        double yaw = r.nextDouble() * Math.PI * 2;
        double roll = Math.toRadians((r.nextDouble() * 2 - 1) * 28);
        double pitch = Math.toRadians((r.nextDouble() * 2 - 1) * 6);
        double bury = 1 + r.nextInt(3) + (s.beam > 6 ? 1 : 0);
        boolean broken = r.nextFloat() < 0.4F;
        double split = (r.nextDouble() * 0.3 + 0.3) * s.length - s.length / 2;
        double yaw2 = yaw + Math.toRadians((r.nextDouble() * 2 - 1) * 35), roll2 = Math.toRadians((r.nextDouble() * 2 - 1) * 40);
        Vec3 pivot = new Vec3(origin.getX() + 0.5, floor + 1 - bury, origin.getZ() + 0.5);
        double gap = 2 + r.nextInt(3);
        Frame first = new Frame(pivot, yaw, roll, pitch);
        Frame second = broken ? new Frame(pivot.add(Math.cos(yaw) * gap * 2, -0.5, Math.sin(yaw) * gap * 2), yaw2, roll2, pitch) : first;
        double decay = decay(floor);
        int reach = (int) Math.ceil(s.length / 2 + 3 + (broken ? gap * 2 : 0));
        int top = (int) Math.ceil(floor + s.height + 6);
        int bottom = (int) Math.floor(floor - bury - 2);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int wx = -reach; wx <= reach; wx++) {
            for (int wz = -reach; wz <= reach; wz++) {
                if (!inRegion(origin, wx, wz)) continue;
                for (int wy = bottom; wy <= top; wy++) {
                    at.set(origin.getX() + wx, wy, origin.getZ() + wz);
                    Vec3 w = new Vec3(at.getX() + 0.5, wy + 0.5, at.getZ() + 0.5);
                    Vec3 l = first.toLocal(w);
                    if (broken && l.x > split) {
                        l = second.toLocal(w);
                        if (l.x <= split + 0.5) continue;
                    } else if (broken && l.x > split - 0.5) {
                        continue;
                    }
                    BlockState state = at(s, l.x, l.y, l.z, r);
                    boolean below = wy <= floor;
                    if (state != null) {
                        if (rot(at, decay, below)) {
                            if (!below && inside(s, l.x, l.y, l.z)) level.setBlock(at, Blocks.WATER.defaultBlockState(), 2);
                            continue;
                        }
                        level.setBlock(at, wet(state, below), 2);
                    } else if (!below && inside(s, l.x, l.y, l.z) && !level.getBlockState(at).getFluidState().is(FluidTags.WATER)) {
                        level.setBlock(at, Blocks.WATER.defaultBlockState(), 2);
                    }
                }
            }
        }
        List<Runnable> deferred = new ArrayList<>();
        Placer put = new Placer() {
            private BlockPos where(double x, double y, double z) {
                Frame f = broken && x > split ? second : first;
                return BlockPos.containing(f.toWorld(new Vec3(x, y, z)));
            }

            @Override
            public void block(double x, double y, double z, BlockState state) {
                BlockPos p = where(x, y, z);
                if (inRegion(origin, p.getX() - origin.getX(), p.getZ() - origin.getZ())) deferred.add(() -> level.setBlock(p, wet(state, p.getY() <= floor), 2));
            }

            @Override
            public void chest(double x, double y, double z, ResourceLocation loot) {
                BlockPos p = where(x, y, z);
                if (!inRegion(origin, p.getX() - origin.getX(), p.getZ() - origin.getZ())) return;
                deferred.add(() -> {
                    Direction facing = Direction.from2DDataValue(r.nextInt(4));
                    level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, facing)
                            .setValue(net.minecraft.world.level.block.ChestBlock.WATERLOGGED, true), 2);
                    net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, p, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, loot));
                });
            }
        };
        fittings(s, put, r);
        deferred.forEach(Runnable::run);
        around(level, origin.atY(floor), s, r);
        Finds.record(name, origin.atY(floor));
        return true;
    }

    /** Under water a block that can hold water does. */
    static BlockState wet(BlockState state, boolean buried) {
        return !buried && state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
                ? state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true) : state;
    }

    /** A feature may only write into its own chunk and the ring round it. */
    static boolean inRegion(BlockPos origin, int dx, int dz) {
        int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
        int x = (origin.getX() + dx) >> 4, z = (origin.getZ() + dz) >> 4;
        return Math.abs(x - cx) <= 1 && Math.abs(z - cz) <= 1;
    }

    private static boolean rot(BlockPos at, double decay, boolean buried) {
        long h = Mth.getSeed(at.getX(), at.getY(), at.getZ());
        double v = ((h >>> 16) & 0xFFFF) / 65536.0;
        return v < (buried ? decay * 0.2 : decay);
    }

    /** Sets suspicious sand or gravel holding finds in the sediment round a point. */
    protected static void finds(WorldGenLevel level, BlockPos centre, int radius, int count, ResourceLocation loot, RandomSource r) {
        for (int i = 0; i < count; i++) {
            int x = centre.getX() + r.nextInt(radius * 2 + 1) - radius, z = centre.getZ() + r.nextInt(radius * 2 + 1) - radius;
            if (!inRegion(centre, x - centre.getX(), z - centre.getZ())) continue;
            BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, z);
            BlockState was = level.getBlockState(p);
            BlockState put = was.is(Blocks.GRAVEL) ? Blocks.SUSPICIOUS_GRAVEL.defaultBlockState() : Blocks.SUSPICIOUS_SAND.defaultBlockState();
            level.setBlock(p, put, 2);
            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof BrushableBlockEntity b) b.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, loot), r.nextLong());
        }
    }

    /** A turned, heeled and tilted frame round a pivot on the floor. */
    static final class Frame {
        private final Vec3 pivot;
        private final double cy, sy, cr, sr, cp, sp;

        Frame(Vec3 pivot, double yaw, double roll, double pitch) {
            this.pivot = pivot;
            this.cy = Math.cos(yaw);
            this.sy = Math.sin(yaw);
            this.cr = Math.cos(roll);
            this.sr = Math.sin(roll);
            this.cp = Math.cos(pitch);
            this.sp = Math.sin(pitch);
        }

        Vec3 toLocal(Vec3 w) {
            double dx = w.x - pivot.x, dy = w.y - pivot.y, dz = w.z - pivot.z;
            double x = dx * cy + dz * sy, z = -dx * sy + dz * cy, y = dy;
            double x2 = x * cp + y * sp, y2 = -x * sp + y * cp;
            double y3 = y2 * cr + z * sr, z3 = -y2 * sr + z * cr;
            return new Vec3(x2, y3, z3);
        }

        Vec3 toWorld(Vec3 l) {
            double y2 = l.y * cr - l.z * sr, z = l.y * sr + l.z * cr;
            double x = l.x * cp - y2 * sp, y = l.x * sp + y2 * cp;
            double dx = x * cy - z * sy, dz = x * sy + z * cy;
            return new Vec3(pivot.x + dx, pivot.y + y, pivot.z + dz);
        }
    }

    protected static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    public static Codec<NoneFeatureConfiguration> codec() {
        return NoneFeatureConfiguration.CODEC;
    }
}
