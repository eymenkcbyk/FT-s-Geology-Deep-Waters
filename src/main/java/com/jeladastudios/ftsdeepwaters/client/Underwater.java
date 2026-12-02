package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.client.particle.MarineSnow;
import com.jeladastudios.ftsdeepwaters.client.particle.PlanktonGlow;
import com.jeladastudios.ftsdeepwaters.client.particle.RegulatorBubble;
import com.jeladastudios.ftsdeepwaters.client.particle.Silt;
import com.jeladastudios.ftsdeepwaters.client.particle.Sprites;
import com.jeladastudios.ftsdeepwaters.dive.Pressure;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.net.DiveSyncPacket;
import com.jeladastudios.ftsdeepwaters.registry.ModSounds;
import com.jeladastudios.ftsdeepwaters.registry.ModTags;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;

/**
 * Under the surface: the colour of the water at each depth, the snow sinking through it, the bubbles divers breathe
 * out, the silt they kick up, and plankton lighting where the water moves at night.
 */
public final class Underwater {
    /** Diffuse attenuation of clear ocean water, per metre, for red, green and blue light. */
    private static final double KR = 0.32, KG = 0.055, KB = 0.022;
    /** The colour daylight takes on in the water once it has been scattered. */
    private static final float TR = 0.10F, TG = 0.42F, TB = 0.62F;
    private static double cameraDepth = -1.0;

    private Underwater() {
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer me = mc.player;
        if (level == null || me == null || mc.isPaused()) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        cameraDepth = camera.getFluidInCamera() == FogType.WATER ? Pressure.depthAt(level, camera.getPosition()) : -1.0;
        twilight = cameraDepth < 0 ? 0 : computeTwilight(level, cameraDepth);
        if (Sprites.snow == null) return;
        RandomSource r = level.random;
        if (cameraDepth >= 0) snow(mc, level, camera.getPosition(), r);
        for (Player p : level.players()) {
            if (p.distanceToSqr(me) < 48 * 48) breathe(mc, level, p, me, r);
        }
        boolean night = isNight(level);
        AABB around = me.getBoundingBox().inflate(24);
        for (Entity e : level.getEntities((Entity) null, around, x -> x instanceof LivingEntity && x.isInWater())) {
            // How far it went since the last tick: what other players and mobs report as motion on the client is unreliable.
            double dx = e.getX() - e.xo, dy = e.getY() - e.yo, dz = e.getZ() - e.zo;
            double speed = Math.sqrt(dx * dx + dz * dz) + Math.abs(dy) * 0.5;
            if (speed > 0.04) silt(level, e, speed, r);
            if (night && speed > 0.03) plankton(level, e, speed, r);
        }
    }

    /** Dark enough for the glow to show: the sky's own brightness, which the client keeps. */
    private static boolean isNight(ClientLevel level) {
        return level.getSkyDarken(1.0F) < 0.45F;
    }

    /** Snow falls everywhere in the sea, thicker in the twilight and the deep where the dead plankton has sunk to. */
    private static void snow(Minecraft mc, ClientLevel level, Vec3 eye, RandomSource r) {
        double rate = 0.25 + 2.5 * Math.min(1.0, cameraDepth / 300.0);
        int n = (int) rate + (r.nextDouble() < rate - (int) rate ? 1 : 0);
        for (int i = 0; i < n; i++) {
            double x = eye.x + (r.nextDouble() - 0.5) * 24, y = eye.y + (r.nextDouble() - 0.5) * 16, z = eye.z + (r.nextDouble() - 0.5) * 24;
            if (!level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER)) continue;
            mc.particleEngine.add(new MarineSnow(level, x, y, z, Sprites.snow));
        }
    }

    /**
     * Four seconds a breath at rest, three swimming hard: in through the demand valve, out through the exhaust in a
     * burst of bubbles by the cheek.
     */
    private static void breathe(Minecraft mc, ClientLevel level, Player p, LocalPlayer me, RandomSource r) {
        if (!(p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ScubaSetItem) || !p.isEyeInFluid(FluidTags.WATER)) return;
        // Inside a submarine's hull, or a hard suit, the diver breathes the cabin's air: nothing goes out into the sea.
        if (p.getVehicle() instanceof com.jeladastudios.ftsdeepwaters.vehicle.Submarine
                || com.jeladastudios.ftsdeepwaters.item.HardSuitItem.worn(p)) return;
        if (p == me) {
            DiveSyncPacket d = ClientDive.now();
            if (d != null && d.bar() <= 0.5F) return;
        } else if (ScubaSetItem.bar(p.getItemBySlot(EquipmentSlot.CHEST)) <= 0.5) {
            return;
        }
        int period = p.isSwimming() && p.isSprinting() ? 60 : 80;
        int phase = (int) ((p.tickCount + p.getId() * 37L) % period);
        int exhale = period / 2 + 4;
        if (p == me) {
            float pitch = 0.92F + r.nextFloat() * 0.12F;
            if (phase == 0) mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.INHALE.get(), pitch, 0.32F));
            if (phase == exhale) mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.EXHALE.get(), pitch, 0.36F));
        } else if (phase == exhale) {
            level.playLocalSound(p.getX(), p.getEyeY(), p.getZ(), ModSounds.EXHALE.get(), SoundSource.PLAYERS, 0.5F, 0.95F + r.nextFloat() * 0.1F, false);
        }
        if (phase >= exhale && phase < exhale + 14) {
            Vec3 look = p.getViewVector(1.0F);
            Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
            int count = phase < exhale + 4 ? 4 : 1 + r.nextInt(2);
            for (int i = 0; i < count; i++) {
                double s = (r.nextBoolean() ? 1 : -1) * 0.22;
                double x = p.getX() + look.x * 0.25 + side.x * s + (r.nextDouble() - 0.5) * 0.08;
                double y = p.getEyeY() - 0.15 + (r.nextDouble() - 0.5) * 0.08;
                double z = p.getZ() + look.z * 0.25 + side.z * s + (r.nextDouble() - 0.5) * 0.08;
                    mc.particleEngine.add(new RegulatorBubble(level, x, y, z, side.x * s * 0.1, 0.02, side.z * s * 0.1, Sprites.bubble));
            }
        }
    }

    /** What moves close over a soft floor stirs it: the faster, the bigger the cloud. Fins kick more. */
    private static void silt(ClientLevel level, Entity e, double speed, RandomSource r) {
        BlockPos feet = e.blockPosition();
        BlockState floor = null;
        BlockPos at = null;
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos b = feet.below(dy);
            BlockState s = level.getBlockState(b);
            if (s.is(ModTags.SILTY)) {
                floor = s;
                at = b;
                break;
            }
            if (!s.getFluidState().is(FluidTags.WATER)) return;
        }
        if (floor == null) return;
        double chance = Math.min(1.0, speed * 6.0) * (e instanceof Player p && p.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof com.jeladastudios.ftsdeepwaters.item.FinsItem ? 1.6 : 1.0);
        if (r.nextDouble() > chance) return;
        int rgb = floor.getMapColor(level, at).col;
        int n = 1 + r.nextInt(2);
        for (int i = 0; i < n; i++) {
            double x = e.getX() + (r.nextDouble() - 0.5) * e.getBbWidth() * 1.5, z = e.getZ() + (r.nextDouble() - 0.5) * e.getBbWidth() * 1.5;
            Minecraft.getInstance().particleEngine.add(new Silt(level, x, at.getY() + 1.05, z, (r.nextDouble() - 0.5) * 0.04,
                    0.01 + r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.04, rgb, Sprites.silt));
        }
    }

    private static void plankton(ClientLevel level, Entity e, double speed, RandomSource r) {
        double depth = Pressure.depthAt(level, e.position());
        if (depth < 0 || depth > 60) return;
        int n = (int) Math.min(5, speed * 40) + (r.nextBoolean() ? 1 : 0);
        for (int i = 0; i < n; i++) {
            double x = e.getX() + (r.nextDouble() - 0.5) * e.getBbWidth() * 2, y = e.getY() + r.nextDouble() * e.getBbHeight(),
                    z = e.getZ() + (r.nextDouble() - 0.5) * e.getBbWidth() * 2;
            Minecraft.getInstance().particleEngine.add(new PlanktonGlow(level, x, y, z, Sprites.glow));
        }
    }

    /**
     * Sunlight loses its red in the first few metres, its green by fifty, and its blue by two hundred: the water goes
     * from turquoise to blue to black. Left to the shader pack when one is on.
     */
    public static void onFogColour(ViewportEvent.ComputeFogColor event) {
        if (event.getCamera().getFluidInCamera() != FogType.WATER || cameraDepth < 0 || Shaders.active()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        double d = cameraDepth * 0.3;
        float sky = level.getSkyDarken((float) event.getPartialTick());
        float lr = (float) Math.exp(-KR * d), lg = (float) Math.exp(-KG * d), lb = (float) Math.exp(-KB * d);
        float r = 0.35F * event.getRed() * lb + 0.65F * TR * lr * sky;
        float g = 0.35F * event.getGreen() * lb + 0.65F * TG * lg * sky;
        float b = 0.35F * event.getBlue() * lb + 0.65F * TB * lb * sky;
        // The config's strength: 0 keeps vanilla's colour, 1 the water's own, past 1 darker still.
        float k = (float) com.jeladastudios.ftsdeepwaters.Config.darkness();
        event.setRed(Math.max(0.0F, event.getRed() + (r - event.getRed()) * k));
        event.setGreen(Math.max(0.0F, event.getGreen() + (g - event.getGreen()) * k));
        event.setBlue(Math.max(0.0F, event.getBlue() + (b - event.getBlue()) * k));
    }

    private static float twilight;

    /**
     * The least brightness anything has at the camera's depth: none in the shallows (the sky's own light still reaches),
     * then daylight's long fade through the twilight zone, gone by a kilometre. Only by day.
     */
    public static float twilight() {
        return twilight;
    }

    private static float computeTwilight(ClientLevel level, double d) {
        if (d < 60 || !Pressure.deep(level)) return 0;
        float sky = Math.max(0, (level.getSkyDarken(1.0F) - 0.2F) / 0.8F);
        double ramp = Math.min(1.0, (d - 60) / 60.0);
        return (float) (0.32 * ramp * Math.exp(-Math.max(0, d - 120) / 300.0)) * sky;
    }

    /** Depth of the camera under the surface in metres, or -1. */
    public static double cameraDepth() {
        return cameraDepth;
    }
}
