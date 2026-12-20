package com.jeladastudios.ftsdeepwaters.world.feature;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A lighthouse on a skerry: a knot of rock breaking the surface in open water, far from any shore, and on it a white
 * tower with red bands. A door at its foot, a ladder up the inside wall, a gallery with an iron rail round the top and
 * a glass lamp room under a weathered copper cap, its lamp burning. The keeper's things are in a chest on the ground
 * floor; sometimes another stands by the lamp.
 */
public final class Lighthouse extends Feature<NoneFeatureConfiguration> {
    private static final int SEA = 62;
    /** The tower's outer radius, and how tall its shaft stands from the rock to the gallery. */
    private static final double TOWER = 3.2;

    public Lighthouse() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /**
     * Placed by hand (/place feature): wherever there is sea a few blocks deep under the spot. In the world the
     * lighthouses come as structures, at sites {@link #site} picks.
     */
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        int floor = floor(ctx.level(), ctx.origin().getX(), ctx.origin().getZ());
        if (floor < 20 || floor > SEA - 2) return false;
        build(ctx.level(), ctx.random(), ctx.origin(), floor);
        return true;
    }

    /**
     * Whether a column is a lighthouse's site, judged from the ground heights alone before anything is generated: a sea
     * a few fathoms deep, and nothing but sea for 22 blocks round it, a skerry and not a headland.
     */
    public static boolean site(java.util.function.IntBinaryOperator ground, int x, int z) {
        int floor = ground.applyAsInt(x, z);
        if (floor < 34 || floor > 57) return false;
        for (int a = 0; a < 12; a++) {
            double t = a * Math.PI / 6;
            if (ground.applyAsInt(x + (int) Math.round(Math.cos(t) * 22), z + (int) Math.round(Math.sin(t) * 22)) > SEA - 3) return false;
        }
        return true;
    }

    /** The skerry and the lighthouse on it, round {@code o}, over a sea floor at {@code floor}. */
    public static void build(WorldGenLevel level, RandomSource r, BlockPos o, int floor) {
        int rock = rock(level, r, o, floor);
        int base = rock + 1;
        int height = 15 + r.nextInt(4);
        tower(level, r, o, base, height);
    }

    private static int floor(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
    }

    /** The skerry: rock heaped from the sea floor, a broad shoulder under water and a low knot above it. Its top. */
    private static int rock(WorldGenLevel level, RandomSource r, BlockPos o, int floor) {
        double radius = 6.0 + r.nextDouble() * 2.0;
        double lean = r.nextDouble() * Math.PI * 2;
        int top = SEA + 2 + r.nextInt(2);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int reach = (int) Math.ceil(radius) + 6;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (!Wreck.inRegion(o, dx, dz)) continue;
                // A little longer one way than the other, and ragged at the edge.
                double ang = Math.atan2(dz, dx) - lean;
                double edge = radius * (1.0 + 0.22 * Math.cos(ang) + 0.12 * Math.sin(3 * ang + lean)) + r.nextDouble() * 0.7;
                double d = Math.sqrt(dx * dx + dz * dz);
                int bottom = floor(level, o.getX() + dx, o.getZ() + dz);
                // Above the sea the rock is a low dome; under it the flanks spread out to the floor.
                int crown = d <= edge ? (int) Math.round(top - 2.6 * Math.pow(d / edge, 2)) : (int) Math.round(SEA - (d - edge) * 2.2);
                if (crown <= bottom) continue;
                for (int y = bottom + 1; y <= crown; y++) {
                    at.set(o.getX() + dx, y, o.getZ() + dz);
                    Sites.fill(level, at, stone(r, y, crown));
                }
            }
        }
        // The landing stage the tower stands on: dressed stone, flat.
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx * dx + dz * dz > 17) continue;
                at.set(o.getX() + dx, top, o.getZ() + dz);
                level.setBlock(at, r.nextInt(5) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), 2);
                for (int y = top + 1; y <= top + 4; y++) level.setBlock(at.setY(y), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return top;
    }

    private static BlockState stone(RandomSource r, int y, int crown) {
        if (y == crown && y > SEA) {
            int k = r.nextInt(10);
            return k < 2 ? Blocks.GRAVEL.defaultBlockState() : k < 4 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
        if (y >= SEA - 1 && y <= SEA + 1 && r.nextInt(3) == 0) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        int k = r.nextInt(12);
        return k < 3 ? Blocks.ANDESITE.defaultBlockState() : k < 4 ? Blocks.TUFF.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    private static void tower(WorldGenLevel level, RandomSource r, BlockPos o, int base, int height) {
        Direction door = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        Direction ladderWall = door.getOpposite();
        int gallery = base + height;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > TOWER + 0.5) continue;
                boolean wall = d > TOWER - 1.0;
                for (int y = base; y < gallery; y++) {
                    at.set(o.getX() + dx, y, o.getZ() + dz);
                    BlockState s;
                    if (!wall) s = y == base ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    else s = band(y - base);
                    level.setBlock(at, s, 2);
                }
                // The gallery floor, and the rim round it a step out from the wall.
                at.set(o.getX() + dx, gallery, o.getZ() + dz);
                level.setBlock(at, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
            }
        }
        // The gallery: a ring of slabs a step beyond the wall, and an iron rail round its edge, joined bar to bar.
        java.util.Set<BlockPos> rail = new java.util.HashSet<>();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= TOWER + 0.5 || d > TOWER + 1.9) continue;
                at.set(o.getX() + dx, gallery, o.getZ() + dz);
                level.setBlock(at, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), 2);
                if (d > TOWER + 1.2) rail.add(at.above().immutable());
            }
        }
        for (BlockPos b : rail) level.setBlock(b, joined(Blocks.IRON_BARS.defaultBlockState(), rail, b), 2);
        // Windows up the shaft, a quarter turn apart, each a little higher than the last.
        Direction w = door;
        for (int y = base + 4; y < gallery - 1; y += 3) {
            w = w.getClockWise();
            if (w == ladderWall) continue;
            BlockPos win = o.offset(w.getStepX() * 3, y, w.getStepZ() * 3).atY(y);
            // Set into the wall: joined to the stone on either side of it.
            Direction a = w.getClockWise();
            level.setBlock(win, Blocks.GLASS_PANE.defaultBlockState().setValue(side(a), true).setValue(side(a.getOpposite()), true), 2);
        }
        // The door, and a step down to the landing.
        BlockPos d0 = o.offset(door.getStepX() * 3, 0, door.getStepZ() * 3).atY(base + 1);
        BlockState dr = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, door);
        level.setBlock(d0, dr.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
        level.setBlock(d0.above(), dr.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        // The doorsill stands a step above the landing.
        level.setBlock(d0.relative(door).below(), Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.StairBlock.FACING, door.getOpposite()), 2);
        // The ladder, on the wall across from the door, from the floor to a hatch in the gallery.
        BlockPos lad = o.offset(ladderWall.getStepX() * 2, 0, ladderWall.getStepZ() * 2);
        for (int y = base + 1; y <= gallery; y++) {
            level.setBlock(lad.atY(y), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, door), 2);
        }
        // The keeper's ground floor: a chest, a barrel, a lantern.
        Direction side = door.getClockWise();
        BlockPos chest = o.offset(side.getStepX() * 2, 0, side.getStepZ() * 2).atY(base + 1);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side.getOpposite()), 2);
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, chest, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "structure/lighthouse_keeper")));
        BlockPos other = o.offset(side.getOpposite().getStepX() * 2, 0, side.getOpposite().getStepZ() * 2).atY(base + 1);
        level.setBlock(other, Blocks.BARREL.defaultBlockState(), 2);
        level.setBlock(o.atY(gallery - 1), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);

        lampRoom(level, r, o, gallery + 1, door);
        Finds.record("lighthouse", o.atY(gallery));
    }

    /** White with a red band every few courses, the bands wider towards the foot. */
    private static BlockState band(int course) {
        boolean red = course % 6 >= 4;
        return red ? Blocks.RED_TERRACOTTA.defaultBlockState() : Blocks.WHITE_TERRACOTTA.defaultBlockState();
    }

    /** The lamp room: a ring of glass round the lamp, and over it a weathered copper cap with a rod. */
    /**
     * The lamp room: as wide as the tower and four courses tall, so it shows over the gallery from the sea. Glass all
     * round, a weathered copper cap with a rod, and the lamp in the middle. The ladder comes up through its floor; one
     * pane on the far side is left out for the way onto the gallery.
     */
    private static void lampRoom(WorldGenLevel level, RandomSource r, BlockPos o, int y0, Direction door) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > TOWER + 0.5) continue;
                boolean rim = d > TOWER - 1.0;
                for (int y = y0; y < y0 + 4; y++) {
                    at.set(o.getX() + dx, y, o.getZ() + dz);
                    level.setBlock(at, rim ? Blocks.GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
                at.set(o.getX() + dx, y0 + 4, o.getZ() + dz);
                level.setBlock(at, rim ? Blocks.WEATHERED_CUT_COPPER_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)
                        : Blocks.WEATHERED_CUT_COPPER.defaultBlockState(), 2);
                if (d <= 1.5) {
                    at.set(o.getX() + dx, y0 + 5, o.getZ() + dz);
                    level.setBlock(at, Blocks.WEATHERED_CUT_COPPER_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), 2);
                }
            }
        }
        // Out onto the gallery: the pane on the door's side, two courses high.
        for (int y = y0; y < y0 + 2; y++) level.setBlock(o.offset(door.getStepX() * 3, 0, door.getStepZ() * 3).atY(y), Blocks.AIR.defaultBlockState(), 2);
        // The lamp: a column of sea lantern and glowstone, with a sea lantern to each side but the ladder's.
        Direction ladder = door.getOpposite();
        level.setBlock(o.atY(y0), Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
        level.setBlock(o.atY(y0 + 1), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(o.atY(y0 + 2), Blocks.GLOWSTONE.defaultBlockState(), 2);
        level.setBlock(o.atY(y0 + 3), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        for (Direction s2 : Direction.Plane.HORIZONTAL) {
            if (s2 == ladder || s2 == door) continue;
            level.setBlock(o.relative(s2).atY(y0 + 2), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        }
        level.setBlock(o.atY(y0 + 6), Blocks.LIGHTNING_ROD.defaultBlockState(), 2);
        if (r.nextFloat() < 0.4F) {
            Direction s = ladder.getClockWise();
            BlockPos c = o.offset(s.getStepX() * 2, 0, s.getStepZ() * 2).atY(y0);
            level.setBlock(c, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, s.getOpposite()), 2);
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, c, net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "structure/lighthouse_lamp")));
        }
    }

    private static net.minecraft.world.level.block.state.properties.BooleanProperty side(Direction d) {
        return net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d);
    }

    /** A pane or bar joined to whichever of its four neighbours are in {@code set}. */
    private static BlockState joined(BlockState s, java.util.Set<BlockPos> set, BlockPos at) {
        for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(side(d), set.contains(at.relative(d)));
        return s;
    }
}
