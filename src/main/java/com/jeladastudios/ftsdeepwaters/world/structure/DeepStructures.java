package com.jeladastudios.ftsdeepwaters.world.structure;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.world.feature.BossCave;
import com.jeladastudios.ftsdeepwaters.world.feature.Lighthouse;
import com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator;
import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * The lighthouse and the guarded cave as structures, so that /locate finds them. Where one may stand is judged from
 * Geology's ground heights before any chunk is made; the building itself is the feature's, done when the chunk at its
 * middle is decorated, reaching a chunk out on every side as the features do.
 */
public final class DeepStructures {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, FtsDeepWaters.ID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, FtsDeepWaters.ID);

    public static final DeferredHolder<StructureType<?>, StructureType<Site>> LIGHTHOUSE = TYPES.register("lighthouse", () -> () -> Site.LIGHTHOUSE_CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<Site>> GUARDED_CAVE = TYPES.register("guarded_cave", () -> () -> Site.CAVE_CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("site", () -> (StructurePieceType.ContextlessType) SitePiece::new);

    private DeepStructures() {
    }

    /** One kind of site: which build it is and how a column is judged for it. */
    public static final class Site extends Structure {
        static final com.mojang.serialization.MapCodec<Site> LIGHTHOUSE_CODEC = simpleCodec(s -> new Site(s, "lighthouse"));
        static final com.mojang.serialization.MapCodec<Site> CAVE_CODEC = simpleCodec(s -> new Site(s, "guarded_cave"));
        private final String kind;

        Site(StructureSettings settings, String kind) {
            super(settings);
            this.kind = kind;
        }

        @Override
        protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
            if (!(ctx.chunkGenerator() instanceof ReliefChunkGenerator)) return Optional.empty();
            IntBinaryOperator ground = ReliefChunkGenerator::top;
            ChunkPos c = ctx.chunkPos();
            // A grid of sixteen points over the chunk: the first that will do.
            for (int k = 0; k < 16; k++) {
                int x = c.getMinBlockX() + 2 + (k % 4) * 4, z = c.getMinBlockZ() + 2 + (k / 4) * 4;
                boolean ok = kind.equals("lighthouse") ? Lighthouse.site(ground, x, z) : BossCave.site(ground, x, z);
                if (!ok) continue;
                BlockPos at = new BlockPos(x, ground.applyAsInt(x, z), z);
                return Optional.of(new GenerationStub(at, b -> b.addPiece(new SitePiece(kind, at))));
            }
            return Optional.empty();
        }

        @Override
        public StructureType<?> type() {
            return kind.equals("lighthouse") ? LIGHTHOUSE.get() : GUARDED_CAVE.get();
        }
    }

    /** The one piece of a site: a box over the three chunks round it each way, built once from its middle chunk. */
    public static final class SitePiece extends StructurePiece {
        private final String kind;
        private final BlockPos at;

        SitePiece(String kind, BlockPos at) {
            super(PIECE.get(), 0, box(at));
            this.kind = kind;
            this.at = at;
        }

        public SitePiece(CompoundTag tag) {
            super(PIECE.get(), tag);
            this.kind = tag.getString("Kind");
            this.at = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
        }

        private static BoundingBox box(BlockPos at) {
            ChunkPos c = new ChunkPos(at);
            return new BoundingBox(c.getMinBlockX() - 16, at.getY() - 48, c.getMinBlockZ() - 16, c.getMaxBlockX() + 16, Math.max(at.getY() + 64, 100), c.getMaxBlockZ() + 16);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putString("Kind", kind);
            tag.putInt("X", at.getX());
            tag.putInt("Y", at.getY());
            tag.putInt("Z", at.getZ());
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box,
                                ChunkPos chunk, BlockPos pivot) {
            if (!chunk.equals(new ChunkPos(at))) return;
            RandomSource r = RandomSource.create(level.getSeed() ^ at.asLong() * 0x9E3779B97F4A7C15L);
            int floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, at.getX(), at.getZ()) - 1;
            if (kind.equals("lighthouse")) Lighthouse.build(level, r, at, floor);
            else BossCave.build(level, r, at, floor);
        }
    }
}
