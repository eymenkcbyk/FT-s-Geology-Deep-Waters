package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.vehicle.SubmarineMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, FtsDeepWaters.ID);
    public static final DeferredHolder<MenuType<?>, MenuType<com.jeladastudios.ftsdeepwaters.block.CompressorMenu>> COMPRESSOR = MENUS.register("compressor",
            () -> IMenuTypeExtension.create(com.jeladastudios.ftsdeepwaters.block.CompressorMenu::fromNetwork));
    public static final DeferredHolder<MenuType<?>, MenuType<SubmarineMenu>> SUBMARINE = MENUS.register("submarine", () -> IMenuTypeExtension.create(SubmarineMenu::fromNetwork));

    private ModMenus() {
    }
}
