package com.jeladastudios.ftsdeepwaters.world;

import com.jeladastudios.ftsgeology.worldgen.lithology.Lithology;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/** Geology's rock names to blocks: Geology's own table when it can be read, else the same blocks looked up by name. */
final class Rocks {
    private static volatile Map<Lithology.Rock, BlockState> table;

    private Rocks() {
    }

    static BlockState state(Lithology.Rock r) {
        Map<Lithology.Rock, BlockState> t = table;
        if (t == null) t = build();
        return t.get(r);
    }

    private static synchronized Map<Lithology.Rock, BlockState> build() {
        if (table != null) return table;
        Map<Lithology.Rock, BlockState> t = new EnumMap<>(Lithology.Rock.class);
        try {
            Class<?> states = Class.forName("com.jeladastudios.ftsgeology.worldgen.lithology.LithologyRule$States");
            var f = states.getDeclaredField("ALL");
            f.setAccessible(true);
            BlockState[] all = (BlockState[]) f.get(null);
            for (Lithology.Rock r : Lithology.Rock.values()) if (r.ordinal() < all.length && all[r.ordinal()] != null) t.put(r, all[r.ordinal()]);
        } catch (ReflectiveOperationException | RuntimeException e) {
            t.clear();
        }
        for (Lithology.Rock r : Lithology.Rock.values()) {
            if (r == Lithology.Rock.KEEP || t.containsKey(r)) continue;
            String name = switch (r) {
                case RED_BEDS -> "minecraft:red_sandstone";
                case CALCITE -> "minecraft:calcite";
                default -> null;
            };
            Block b = null;
            String path = r.name().toLowerCase(java.util.Locale.ROOT);
            for (String id : name != null ? new String[]{name} : new String[]{"fts_geology:" + path, "minecraft:" + path}) {
                Block c = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
                if (c != null && c != Blocks.AIR) {
                    b = c;
                    break;
                }
            }
            if (b != null) t.put(r, b.defaultBlockState());
        }
        table = t;
        return t;
    }
}
