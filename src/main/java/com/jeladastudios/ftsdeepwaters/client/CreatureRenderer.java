package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.creature.CreatureData;
import com.jeladastudios.ftsdeepwaters.creature.SeaCreature;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Draws a species from its GeckoLib model. Light organs go through the glow layer, which shader packs take as emissive;
 * jellies are drawn translucent. A swimmer tips its body up and down with its course.
 */
public final class CreatureRenderer extends GeoEntityRenderer<SeaCreature> {
    private final CreatureData data;

    public CreatureRenderer(EntityRendererProvider.Context context, CreatureData data) {
        super(context, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, data.id)));
        this.data = data;
        this.shadowRadius = data.walker() || data.sessile() ? data.width * 0.45F : data.width * 0.3F;
        if (data.glow) addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(SeaCreature animatable, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return data.translucent ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    @Override
    protected void applyRotations(SeaCreature animatable, PoseStack pose, float ageInTicks, float yaw, float partialTick) {
        super.applyRotations(animatable, pose, ageInTicks, yaw, partialTick);
        if (data.walker() || data.sessile() || !animatable.isInWater()) return;
        float pitch = Mth.lerp(partialTick, animatable.xRotO, animatable.getXRot());
        float half = animatable.getBbHeight() / 2.0F;
        pose.translate(0, half, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(0, -half, 0);
    }

    @Override
    public void scaleModelForRender(float widthScale, float heightScale, PoseStack pose, SeaCreature animatable,
                                    software.bernie.geckolib.cache.object.BakedGeoModel model, boolean isReRender, float partialTick, int light, int overlay) {
        float s = animatable.scale();
        super.scaleModelForRender(widthScale * s, heightScale * s, pose, animatable, model, isReRender, partialTick, light, overlay);
    }
}
