package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.vehicle.DivingBell;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public final class VehicleRenderers {
    private VehicleRenderers() {
    }

    /** A submarine: its brass and glass, its lamps glowing when lit. */
    public static final class SubmarineRenderer extends GeoEntityRenderer<Submarine> {
        public SubmarineRenderer(EntityRendererProvider.Context ctx, String id) {
            super(ctx, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, id)));
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
            this.shadowRadius = 1.0F;
        }

        /** From inside, in first person, the hull would fill the view: the crew sees the cabin round them instead. */
        @Override
        public void render(Submarine sub, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.options.getCameraType().isFirstPerson() && mc.player != null && mc.player.getVehicle() == sub) {
                Cockpit.render(sub, partialTick, pose, buffers, light);
                return;
            }
            super.render(sub, yaw, partialTick, pose, buffers, light);
        }

        @Override
        public RenderType getRenderType(Submarine sub, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
            return RenderType.entityTranslucent(texture);
        }

        @Override
        protected void applyRotations(Submarine sub, PoseStack pose, float age, float yaw, float partialTick) {
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, sub.yRotO, sub.getYRot())));
        }
    }

    /** A diving bell, and its cable up to the ship or the quay. */
    public static final class BellRenderer extends GeoEntityRenderer<DivingBell> {
        public BellRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "diving_bell")));
            this.shadowRadius = 0.8F;
        }

        @Override
        public void render(DivingBell bell, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(bell, yaw, partialTick, pose, buffers, light);
            Vec3 at = bell.getPosition(partialTick);
            Vec3 top = bell.anchor().subtract(at);
            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            Matrix4f m = pose.last().pose();
            float y0 = bell.getBbHeight();
            var normal = top.subtract(0, y0, 0).normalize();
            lines.addVertex(m, 0, y0, 0).setColor(40, 34, 28, 255).setNormal(pose.last(), (float) normal.x, (float) normal.y, (float) normal.z);
            lines.addVertex(m, (float) top.x, (float) top.y, (float) top.z).setColor(40, 34, 28, 255).setNormal(pose.last(), (float) normal.x, (float) normal.y, (float) normal.z);
        }

        @Override
        public boolean shouldRender(DivingBell bell, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
            return true;
        }
    }
}
