package com.jeladastudios.ftsdeepwaters.item;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The mod's own data on an item stack (gas, pressure, plating), kept in the stack's custom data component. */
public final class ItemData {
    private ItemData() {
    }

    /** A copy of the stack's data, or null if it has none. */
    @Nullable
    public static CompoundTag get(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    /** Changes the stack's data in place. */
    public static void edit(ItemStack stack, Consumer<CompoundTag> change) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, change);
    }
}
