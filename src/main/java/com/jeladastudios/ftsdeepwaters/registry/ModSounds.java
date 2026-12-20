package com.jeladastudios.ftsdeepwaters.registry;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(net.minecraft.core.registries.Registries.SOUND_EVENT, FtsDeepWaters.ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> INHALE = sound("regulator.inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXHALE = sound("regulator.exhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_SONG = sound("whale.song");
    public static final DeferredHolder<SoundEvent, SoundEvent> SONAR_PING = sound("sonar.ping");
    public static final DeferredHolder<SoundEvent, SoundEvent> METAL_BEEP = sound("sonar.beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIREN_SONG = sound("siren.song");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, name)));
    }
}
