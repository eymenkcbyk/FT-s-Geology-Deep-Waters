package com.jeladastudios.ftsdeepwaters.world.feature;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The three ships: an ancient galley with its cargo of amphorae, a galleon, and an iron steamship. */
public final class Ships {
    private Ships() {
    }

    static ResourceLocation loot(String name) {
        return ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "wreck/" + name);
    }

    /** Half the beam at a height and a station: narrow at the keel, fine at the bow, fuller at the stern. */
    static double halfBeam(Wreck.Size s, double x, double y, double fullness) {
        double t = Wreck.clamp01(y / s.height());
        double w = s.beam() / 2 * (fullness + (1 - fullness) * Math.sqrt(t));
        double bow = (x - s.length() * 0.15) / (s.length() * 0.35);
        if (bow > 0) w *= Math.sqrt(Math.max(0, 1 - bow * bow));
        double stern = (-x - s.length() * 0.35) / (s.length() * 0.15);
        if (stern > 0) w *= Math.max(0, 1 - stern * 0.5);
        return w;
    }

    static boolean hullShell(Wreck.Size s, double x, double y, double z, double fullness) {
        if (y < 0 || y > s.height() + 0.5 || Math.abs(x) > s.length() / 2) return false;
        double w = halfBeam(s, x, y, fullness);
        if (w <= 0.3) return false;
        double az = Math.abs(z);
        return az <= w + 0.5 && (az >= w - 0.6 || y < 1.0);
    }

    static boolean hullInside(Wreck.Size s, double x, double y, double z, double fullness) {
        if (y < 0.5 || y > s.height() + 0.5 || Math.abs(x) > s.length() / 2) return false;
        return Math.abs(z) < halfBeam(s, x, y, fullness) - 0.6;
    }

    static BlockState axis(BlockState log, Direction.Axis a) {
        return log.hasProperty(RotatedPillarBlock.AXIS) ? log.setValue(RotatedPillarBlock.AXIS, a) : log;
    }

    /** A Mediterranean trading galley, sunk two thousand years ago: an open hull full of amphorae, mostly rotted away. */
    public static final class Galley extends Wreck {
        public Galley() {
            super("galley", 58, 20);
        }

        @Override
        protected Size size(RandomSource r) {
            return new Size(12 + r.nextInt(6), 4 + r.nextInt(2), 3);
        }

        @Nullable
        @Override
        protected BlockState at(Size s, double x, double y, double z, RandomSource r) {
            if (Math.abs(z) < 0.5 && y >= 0 && y < 1 && Math.abs(x) < s.length() / 2) return axis(Blocks.STRIPPED_OAK_LOG.defaultBlockState(), Direction.Axis.X);
            if (!hullShell(s, x, y, z, 0.35)) return null;
            return Math.floorMod((int) Math.floor(x), 3) == 0 ? axis(Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), Direction.Axis.Y) : Blocks.SPRUCE_PLANKS.defaultBlockState();
        }

        @Override
        protected boolean inside(Size s, double x, double y, double z) {
            return hullInside(s, x, y, z, 0.35);
        }

        @Override
        protected double decay(double y) {
            return 0.42;
        }

        @Override
        protected void fittings(Size s, Placer put, RandomSource r) {
            for (double x = -s.length() / 2 + 2; x < s.length() / 2 - 2; x += 1) {
                for (double z = -1; z <= 1; z += 1) {
                    if (r.nextFloat() < 0.55F) put.block(x, 1.5, z, Blocks.DECORATED_POT.defaultBlockState());
                }
            }
            put.block(s.length() / 2 + 0.5, 0.5, 0, Blocks.OXIDIZED_COPPER.defaultBlockState());
        }

        @Override
        protected void around(WorldGenLevel level, BlockPos centre, Size s, RandomSource r) {
            finds(level, centre, (int) (s.length() / 2) + 3, 6 + r.nextInt(5), loot("ancient_finds"), r);
        }
    }

    /** A galleon: decks, an aftcastle with the captain's cabin, cannon at the ports and a fallen mast. */
    public static final class Galleon extends Wreck {
        public Galleon() {
            super("galleon", 55, -40);
        }

        @Override
        protected Size size(RandomSource r) {
            return new Size(22 + r.nextInt(7), 7, 5 + r.nextInt(2));
        }

        @Nullable
        @Override
        protected BlockState at(Size s, double x, double y, double z, RandomSource r) {
            double L = s.length();
            boolean castle = x < -L / 2 + L * 0.25;
            double deck = s.height();
            double castleTop = deck + 3;
            if (Math.abs(z) < 0.5 && y >= 0 && y < 1 && Math.abs(x) < L / 2) return axis(Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), Direction.Axis.X);
            double w = halfBeam(s, x, Math.min(y, deck), 0.45);
            if (castle && y > deck && y <= castleTop && x > -L / 2) {
                if (Math.abs(z) <= w + 0.5 && (Math.abs(z) >= w - 0.6 || x < -L / 2 + 1 || x > -L / 2 + L * 0.25 - 1)) {
                    return y > deck + 1 && y < deck + 2 && Math.floorMod((int) Math.floor(x), 2) == 0 ? Blocks.GLASS_PANE.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState();
                }
                if (y > castleTop - 1 && Math.abs(z) < w) return Blocks.SPRUCE_PLANKS.defaultBlockState();
                return null;
            }
            if (y > deck - 1 && y <= deck && Math.abs(z) < w && Math.abs(x) < L / 2 - 1) return Blocks.SPRUCE_PLANKS.defaultBlockState();
            if (y > deck - 3 && y <= deck - 2 && Math.abs(z) < w && Math.abs(x) < L / 2 - 2) return Blocks.SPRUCE_PLANKS.defaultBlockState();
            if (Math.abs(x - L * 0.05) < 0.6 && Math.abs(z) < 0.6 && y > 0 && y < deck + 3) return axis(Blocks.DARK_OAK_LOG.defaultBlockState(), Direction.Axis.Y);
            if (!hullShell(s, x, y, z, 0.45)) return null;
            if (Math.floorMod((int) Math.floor(x), 3) == 0) return axis(Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), Direction.Axis.Y);
            return Blocks.DARK_OAK_PLANKS.defaultBlockState();
        }

        @Override
        protected boolean inside(Size s, double x, double y, double z) {
            return hullInside(s, x, y, z, 0.45);
        }

        @Override
        protected double decay(double y) {
            return y > 20 ? 0.3 : 0.18;
        }

        @Override
        protected void fittings(Size s, Placer put, RandomSource r) {
            double L = s.length();
            put.chest(-L / 2 + 2.5, s.height() + 1.5, 0, loot("galleon_captain"));
            put.chest(-2, 1.5, 0.5, loot("galleon_hold"));
            if (r.nextBoolean()) put.chest(4, 1.5, -0.5, loot("galleon_hold"));
            for (double x = -L / 2 + L * 0.3; x < L / 2 - 4; x += 3) {
                double w = halfBeam(s, x, s.height() - 2.5, 0.45) - 1.2;
                put.block(x, s.height() - 2.5, w, axis(Blocks.POLISHED_BASALT.defaultBlockState(), Direction.Axis.Z));
                put.block(x, s.height() - 2.5, -w, axis(Blocks.POLISHED_BASALT.defaultBlockState(), Direction.Axis.Z));
            }
            // The mainmast came down across the deck and over the side.
            double angle = r.nextBoolean() ? 1 : -1;
            for (int i = 0; i < 14; i++) {
                put.block(L * 0.05 + i * 0.35, s.height() + 1.5 - i * 0.12, angle * i * 0.9, axis(Blocks.DARK_OAK_LOG.defaultBlockState(), Direction.Axis.Z));
            }
            put.block(L / 2 - 1, 1.5, 0, Blocks.ANVIL.defaultBlockState());
        }

        @Override
        protected void around(WorldGenLevel level, BlockPos centre, Size s, RandomSource r) {
            finds(level, centre, (int) (s.length() / 2) + 2, 3 + r.nextInt(4), loot("galleon_spill"), r);
        }
    }

    /** An iron steamship of the last century: rust-red plates, portholes, a funnel and a boiler, its propeller in the mud. */
    public static final class Steamship extends Wreck {
        public Steamship() {
            super("steamship", 50, -200);
        }

        @Override
        protected Size size(RandomSource r) {
            return new Size(26 + r.nextInt(5), 8, 7);
        }

        private static BlockState plate(double x, double y, double z) {
            long h = (long) Math.floor(x) * 31 + (long) Math.floor(y) * 17 + (long) Math.floor(z) * 7;
            return switch ((int) Math.floorMod(h, 7)) {
                case 0 -> Blocks.BROWN_TERRACOTTA.defaultBlockState();
                case 1 -> Blocks.IRON_BLOCK.defaultBlockState();
                default -> Blocks.RAW_IRON_BLOCK.defaultBlockState();
            };
        }

        @Nullable
        @Override
        protected BlockState at(Size s, double x, double y, double z, RandomSource r) {
            double L = s.length(), H = s.height();
            double w = halfBeam(s, x, Math.min(y, H), 0.7);
            boolean house = Math.abs(x) < L * 0.15 && y > H && y <= H + 3 && Math.abs(z) < w - 1;
            if (house) {
                boolean wall = Math.abs(Math.abs(z) - (w - 1.5)) < 0.5 || Math.abs(Math.abs(x) - L * 0.15 + 0.5) < 0.5;
                if (y > H + 2.5) return Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
                if (wall) return y > H + 1 && y < H + 2 && Math.floorMod((int) Math.floor(x + z), 2) == 0 ? Blocks.GLASS_PANE.defaultBlockState() : Blocks.WHITE_TERRACOTTA.defaultBlockState();
                return null;
            }
            double fx = x - L * 0.05, fy = y - (H + 3);
            if (fy >= 0 && fy < 6 && fx * fx + z * z < 2.3) return fy > 4 ? Blocks.RED_TERRACOTTA.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
            if (y > H - 1 && y <= H && Math.abs(z) < w && Math.abs(x) < L / 2 - 0.5) return Blocks.POLISHED_ANDESITE.defaultBlockState();
            double bx = x + L * 0.15;
            if (Math.abs(bx) < 2.5 && (y - 2.5) * (y - 2.5) + z * z < 3.2 && y > 0.5) return Blocks.RAW_IRON_BLOCK.defaultBlockState();
            if (!hullShell(s, x, y, z, 0.7)) return null;
            if (Math.abs(y - (H - 2)) < 0.5 && Math.floorMod((int) Math.floor(x), 3) == 0 && Math.abs(z) > 1) return Blocks.GLASS_PANE.defaultBlockState();
            return plate(x, y, z);
        }

        @Override
        protected boolean inside(Size s, double x, double y, double z) {
            return hullInside(s, x, y, z, 0.7);
        }

        @Override
        protected double decay(double y) {
            return 0.12;
        }

        @Override
        protected void fittings(Size s, Placer put, RandomSource r) {
            double L = s.length();
            put.chest(0, s.height() + 0.5, 0, loot("steamship_bridge"));
            put.chest(-L * 0.15 + 3.5, 1.5, 0, loot("steamship_hold"));
            put.block(-L * 0.15 + 3.5, 1.5, 1, Blocks.BARREL.defaultBlockState());
            for (int i = -1; i <= 1; i++) put.block(-L / 2 - 0.5, 1.5 + i, i, Blocks.OXIDIZED_COPPER.defaultBlockState());
        }
    }
}
