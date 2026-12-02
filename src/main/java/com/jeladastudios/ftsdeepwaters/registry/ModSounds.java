package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, FtsDeepWaters.ID);
    public static final RegistryObject<SoundEvent> INHALE = sound("regulator.inhale");
    public static final RegistryObject<SoundEvent> EXHALE = sound("regulator.exhale");
    public static final RegistryObject<SoundEvent> WHALE_SONG = sound("whale.song");
    public static final RegistryObject<SoundEvent> SONAR_PING = sound("sonar.ping");
    public static final RegistryObject<SoundEvent> METAL_BEEP = sound("sonar.beep");
    public static final RegistryObject<SoundEvent> SIREN_SONG = sound("siren.song");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(FtsDeepWaters.ID, name)));
    }
}
