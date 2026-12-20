package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.Config;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The Create World screen opens on Deep Waters where Geology would open it on its relief world. */
@Mixin(targets = "com.jeladastudios.ftsgeology.client.ReliefByDefault", remap = false)
public abstract class DeepByDefaultClientMixin {
    private static final ResourceKey<WorldPreset> DEEP = ResourceKey.create(Registries.WORLD_PRESET, ResourceLocation.fromNamespaceAndPath("fts_deepwaters", "deep_waters"));

    @Redirect(method = "apply", at = @At(value = "FIELD", target = "Lcom/jeladastudios/ftsgeology/client/ReliefByDefault;RELIEF:Lnet/minecraft/resources/ResourceKey;"))
    private static ResourceKey<WorldPreset> fts_deepwaters$deep() {
        boolean deep;
        try {
            deep = Config.DEEP_BY_DEFAULT.get();
        } catch (IllegalStateException notLoaded) {
            deep = true;
        }
        return deep ? DEEP : ResourceKey.create(Registries.WORLD_PRESET, ResourceLocation.fromNamespaceAndPath("fts_geology", "geology_relief"));
    }
}
