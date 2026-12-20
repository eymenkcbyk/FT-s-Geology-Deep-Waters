package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

public final class ModDamage {
    public static final ResourceKey<DamageType> DECOMPRESSION = key("decompression");
    public static final ResourceKey<DamageType> OXYGEN = key("oxygen_toxicity");
    public static final ResourceKey<DamageType> HYPOXIA = key("hypoxia");
    public static final ResourceKey<DamageType> IMPLOSION = key("implosion");

    private ModDamage() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, name));
    }

    public static DamageSource source(Entity entity, ResourceKey<DamageType> type) {
        return new DamageSource(entity.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }
}
