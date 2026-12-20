package com.jeladastudios.ftsdeepwaters.block;

import com.jeladastudios.ftsdeepwaters.boss.BossSpawner;
import com.jeladastudios.ftsdeepwaters.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a cave's keystone remembers: which creature guards the cave, which way its mouth faces, and whether it has woken.
 * When a player in survival comes within {@link #WAKE} blocks, the guardian is set in the water before the mouth.
 */
public final class KeystoneBlockEntity extends BlockEntity {
    private static final int WAKE = 22;
    private String guardian = "siren";
    private int faceX, faceZ = 1;
    private boolean woken;

    public KeystoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KEYSTONE.get(), pos, state);
    }

    /** Set when the cave is generated. */
    public void guard(String id, int dx, int dz) {
        guardian = id;
        faceX = dx;
        faceZ = dz;
        setChanged();
    }

    public String guardian() {
        return guardian;
    }

    /** The water before the cave's mouth, where the guardian is set. */
    public BlockPos before() {
        return worldPosition.offset(faceX * 13, -1, faceZ * 13);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, KeystoneBlockEntity be) {
        if (be.woken || level.getGameTime() % 20 != (pos.asLong() & 15) || !(level instanceof ServerLevel server)) return;
        ServerPlayer near = null;
        for (ServerPlayer p : server.players()) {
            if (p.isCreative() || p.isSpectator() || p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > WAKE * WAKE) continue;
            near = p;
            break;
        }
        if (near == null) return;
        if (BossSpawner.spawnAt(server, be.guardian, be.before(), near)) {
            be.woken = true;
            be.setChanged();
            near.displayClientMessage(Component.translatable("boss.fts_deepwaters." + be.guardian + ".guardian")
                    .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC), true);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Guardian", guardian);
        tag.putInt("FaceX", faceX);
        tag.putInt("FaceZ", faceZ);
        tag.putBoolean("Woken", woken);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        guardian = tag.getString("Guardian");
        if (guardian.isEmpty()) guardian = "siren";
        faceX = tag.getInt("FaceX");
        faceZ = tag.getInt("FaceZ");
        woken = tag.getBoolean("Woken");
    }
}
