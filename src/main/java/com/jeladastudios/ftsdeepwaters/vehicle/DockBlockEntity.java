package com.jeladastudios.ftsdeepwaters.vehicle;

import com.jeladastudios.ftsdeepwaters.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.wrapper.InvWrapper;

/**
 * A submarine pen's charging post. Charges and repairs any submarine within three blocks. Takes Forge Energy from
 * cables, or burns furnace fuel in its own generator: one coal is most of a charge for an explorer.
 */
public final class DockBlockEntity extends BlockEntity {
    /** Forge Energy a tick the generator makes while it burns. */
    private static final int GENERATOR = 60;
    private final Storage energy = new Storage();
    private final LazyOptional<EnergyStorage> cap = LazyOptional.of(() -> energy);
    public final SimpleContainer fuel = new SimpleContainer(1) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return ForgeHooks.getBurnTime(stack, null) > 0;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            DockBlockEntity.this.setChanged();
        }
    };
    private final LazyOptional<InvWrapper> items = LazyOptional.of(() -> new InvWrapper(fuel));
    private int burn;

    private static final class Storage extends EnergyStorage {
        Storage() {
            super(200_000, 2000, 2000);
        }

        void add(int amount) {
            energy = Math.min(capacity, energy + amount);
        }
    }

    public DockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DOCK.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, DockBlockEntity be) {
        if (be.burn > 0) {
            be.burn--;
            be.energy.add(GENERATOR);
            if (level.getGameTime() % 40 == 0) level.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.5F, 0.8F);
        } else if (be.energy.getEnergyStored() < be.energy.getMaxEnergyStored() - GENERATOR * 200) {
            ItemStack f = be.fuel.getItem(0);
            int t = ForgeHooks.getBurnTime(f, null);
            if (t > 0) {
                be.burn = t;
                ItemStack rest = f.getCraftingRemainingItem();
                f.shrink(1);
                if (f.isEmpty() && !rest.isEmpty()) be.fuel.setItem(0, rest);
                be.setChanged();
            }
        }
        if (level.getGameTime() % 5 != 0) return;
        for (Submarine sub : level.getEntitiesOfClass(Submarine.class, new AABB(pos).inflate(3))) {
            int given = sub.charge(Math.min(be.energy.getEnergyStored(), 4000));
            if (given > 0) {
                be.energy.extractEnergy(given, false);
                be.setChanged();
            }
            if (sub.integrity() < 100 && be.energy.getEnergyStored() > 500) {
                be.energy.extractEnergy(500, false);
                sub.repair(1.0F);
            }
        }
    }

    /** Fuel goes in by hand; an empty hand reads the post's charge and fuel. */
    public void interact(Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (ForgeHooks.getBurnTime(held, null) > 0) {
            ItemStack slot = fuel.getItem(0);
            if (slot.isEmpty()) {
                fuel.setItem(0, held.split(held.getCount()));
            } else if (ItemStack.isSameItemSameTags(slot, held)) {
                int move = Math.min(held.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(move);
                held.shrink(move);
                fuel.setChanged();
            }
            return;
        }
        ItemStack f = fuel.getItem(0);
        player.displayClientMessage(Component.translatable("message.fts_deepwaters.dock.status", energy.getEnergyStored(), energy.getMaxEnergyStored(),
                f.isEmpty() ? "-" : f.getCount() + " " + f.getHoverName().getString(), burn > 0 ? " 🔥" : ""), true);
    }

    public void drop() {
        if (level != null) Containers.dropContents(level, worldPosition, fuel);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Energy", energy.serializeNBT());
        tag.putInt("Burn", burn);
        if (!fuel.getItem(0).isEmpty()) tag.put("Fuel", fuel.getItem(0).save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Energy")) energy.deserializeNBT(tag.get("Energy"));
        burn = tag.getInt("Burn");
        fuel.setItem(0, tag.contains("Fuel") ? ItemStack.of(tag.getCompound("Fuel")) : ItemStack.EMPTY);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> c, @Nullable Direction side) {
        if (c == ForgeCapabilities.ENERGY) return cap.cast();
        if (c == ForgeCapabilities.ITEM_HANDLER) return items.cast();
        return super.getCapability(c, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        cap.invalidate();
        items.invalidate();
    }
}
