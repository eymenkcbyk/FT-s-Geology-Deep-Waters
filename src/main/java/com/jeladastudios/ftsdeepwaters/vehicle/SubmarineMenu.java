package com.jeladastudios.ftsdeepwaters.vehicle;

import com.jeladastudios.ftsdeepwaters.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The submarine's fitting-out: its part slots, its hold for a work submarine, and the player's inventory. */
public final class SubmarineMenu extends AbstractContainerMenu {
    private final Container container;
    public final Submarine sub;
    public final int cargo;

    /** Where each part slot sits on the screen, in slot order. */
    public static final int[][] PART_XY = {{12, 26}, {12, 56}, {54, 26}, {96, 26}, {96, 56}, {138, 26}, {138, 56}, {54, 56}};
    /** A work submarine's drill-bit slot, at the right of the depth line. */
    public static final int[] DRILL_XY = {152, 68};
    public static final Upgrades.Slot[] PART_KIND = {Upgrades.Slot.HULL, Upgrades.Slot.HULL, Upgrades.Slot.MOTOR, Upgrades.Slot.BATTERY,
            Upgrades.Slot.BATTERY, Upgrades.Slot.SONAR, Upgrades.Slot.LIGHTS, Upgrades.Slot.SCRUBBER};

    public SubmarineMenu(int id, Inventory inv, Submarine sub) {
        super(ModMenus.SUBMARINE.get(), id);
        this.sub = sub;
        this.container = sub.inventory;
        this.cargo = sub.kind.cargo;
        for (int i = 0; i < Submarine.PARTS; i++) {
            Upgrades.Slot kind = PART_KIND[i];
            addSlot(new Slot(container, i, PART_XY[i][0], PART_XY[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Upgrades.fits(kind, stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        int top = 90;
        for (int i = 0; i < cargo; i++) addSlot(new Slot(container, Submarine.PARTS + i, 8 + (i % 9) * 18, top + (i / 9) * 18));
        if (cargo > 0) {
            addSlot(new Slot(container, sub.drillSlot(), DRILL_XY[0], DRILL_XY[1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Upgrades.fits(Upgrades.Slot.DRILL, stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        int inv0 = inventoryTop();
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, inv0 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, inv0 + 58));
    }

    public static SubmarineMenu fromNetwork(int id, Inventory inv, FriendlyByteBuf buf) {
        int entity = buf.readVarInt();
        if (inv.player.level().getEntity(entity) instanceof Submarine s) return new SubmarineMenu(id, inv, s);
        throw new IllegalStateException("no submarine " + entity);
    }

    public int inventoryTop() {
        return 90 + (cargo > 0 ? 2 * 18 + 6 : 0) + 14;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        // The sub's own slots: its parts, its hold, and a work submarine's drill bit after the hold.
        int drill = cargo > 0 ? Submarine.PARTS + cargo : -1;
        int own = Submarine.PARTS + cargo + (cargo > 0 ? 1 : 0);
        if (index < own) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int i = 0; i < Submarine.PARTS && !moved; i++) {
                if (!slots.get(i).hasItem() && slots.get(i).mayPlace(stack)) moved = moveItemStackTo(stack, i, i + 1, false);
            }
            if (!moved && drill >= 0 && !slots.get(drill).hasItem() && slots.get(drill).mayPlace(stack)) moved = moveItemStackTo(stack, drill, drill + 1, false);
            if (!moved && (cargo == 0 || !moveItemStackTo(stack, Submarine.PARTS, Submarine.PARTS + cargo, false))) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return sub.isAlive() && player.distanceTo(sub) < 8;
    }
}
