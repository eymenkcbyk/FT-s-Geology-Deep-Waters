package com.jeladastudios.ftsdeepwaters.block;

import com.jeladastudios.ftsdeepwaters.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;

/** The compressor's screen: the cylinder on the whip, the engine's fuel, and the player's inventory, laid out like a furnace. */
public final class CompressorMenu extends AbstractContainerMenu {
    public static final int CYLINDER_X = 56, CYLINDER_Y = 17, FUEL_X = 56, FUEL_Y = 53, CARTRIDGE_X = 26, CARTRIDGE_Y = 17;
    private final Container container;
    public final ContainerData data;
    private final BlockPos pos;

    public CompressorMenu(int id, Inventory inv, Container container, ContainerData data, BlockPos pos) {
        super(ModMenus.COMPRESSOR.get(), id);
        this.container = container;
        this.data = data;
        this.pos = pos;
        addSlot(new Slot(container, CompressorBlockEntity.CYLINDER, CYLINDER_X, CYLINDER_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof com.jeladastudios.ftsdeepwaters.item.Cylinder;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(container, CompressorBlockEntity.FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeHooks.getBurnTime(stack, null) > 0;
            }
        });
        addSlot(new Slot(container, CompressorBlockEntity.CARTRIDGE, CARTRIDGE_X, CARTRIDGE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CompressorBlockEntity.isCartridge(stack);
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
        addDataSlots(data);
    }

    public static CompressorMenu fromNetwork(int id, Inventory inv, FriendlyByteBuf buf) {
        return new CompressorMenu(id, inv, new SimpleContainer(3), new SimpleContainerData(7), buf.readBlockPos());
    }

    public int energy() {
        return data.get(0);
    }

    /** How much of the fuel's burn is left, 0..1. */
    public float flame() {
        int total = data.get(2);
        return total <= 0 ? 0 : (float) data.get(1) / total;
    }

    public float bar() {
        return data.get(3) / 10.0F;
    }

    public boolean intake() {
        return data.get(4) == 1;
    }

    public com.jeladastudios.ftsdeepwaters.dive.Gas blend() {
        return com.jeladastudios.ftsdeepwaters.dive.Gas.BLENDS[Math.floorMod(data.get(5), com.jeladastudios.ftsdeepwaters.dive.Gas.BLENDS.length)];
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player.level().getBlockEntity(pos) instanceof CompressorBlockEntity be) {
            be.button(id);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof com.jeladastudios.ftsdeepwaters.item.Cylinder) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (CompressorBlockEntity.isCartridge(stack)) {
            if (!moveItemStackTo(stack, 2, 3, false)) return ItemStack.EMPTY;
        } else if (ForgeHooks.getBurnTime(stack, null) > 0) {
            if (!moveItemStackTo(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
