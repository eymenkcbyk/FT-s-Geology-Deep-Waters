package com.jeladastudios.ftsdeepwaters.mixin;

import com.jeladastudios.ftsdeepwaters.vehicle.DivingBell;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In third person, aboard a submarine or the bell, the camera stands back far enough to see the whole hull, and the mouse wheel moves it. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    private static double fts_deepwaters$zoom() {
        return com.jeladastudios.ftsdeepwaters.client.VehicleClient.zoom();
    }

    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float fts_deepwaters$standBack(float distance) {
        Entity e = ((Camera) (Object) this).getEntity();
        Entity v = e == null ? null : e.getVehicle();
        // The mouse wheel moves it in and out from there, never closer than a step from the hull.
        if (v instanceof Submarine sub) return (float) Math.max(sub.getBbWidth() * 0.8, distance + 2.0 + sub.getBbWidth() * 1.3 + fts_deepwaters$zoom());
        if (v instanceof DivingBell) return (float) Math.max(2.0, distance + 3.0 + fts_deepwaters$zoom());
        return distance;
    }

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    /** The trailer's and the gallery's camera path, when the development harness sets one; never in play. */
    @Inject(method = "setup", at = @At("RETURN"))
    private void fts_deepwaters$path(net.minecraft.world.level.BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        double[] p = com.jeladastudios.ftsdeepwaters.client.CameraPath.now();
        if (p == null) return;
        setRotation((float) p[3], (float) p[4]);
        setPosition(p[0], p[1], p[2]);
    }
}
