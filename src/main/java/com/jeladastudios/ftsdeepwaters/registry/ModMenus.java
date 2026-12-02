package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.vehicle.SubmarineMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, FtsDeepWaters.ID);
    public static final RegistryObject<MenuType<com.jeladastudios.ftsdeepwaters.block.CompressorMenu>> COMPRESSOR = MENUS.register("compressor",
            () -> IForgeMenuType.create(com.jeladastudios.ftsdeepwaters.block.CompressorMenu::fromNetwork));
    public static final RegistryObject<MenuType<SubmarineMenu>> SUBMARINE = MENUS.register("submarine", () -> IForgeMenuType.create(SubmarineMenu::fromNetwork));

    private ModMenus() {
    }
}
