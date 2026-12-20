package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.vehicle.SubInput;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The cabin round a submarine's pilot, seen from inside in first person. The back half is riveted steel; the front half
 * is glass on every side, below and overhead included, held in brass frames, so the pilot looks out as from a diving
 * sphere. In the middle stands the control column, which leans with the keys: forward and back, left and right, and
 * rises or sinks a little with ascent and descent.
 *
 * Everything is laid out round the pilot's eye in the hull's own frame: +Z ahead, +Y up, +X to the left.
 */
public final class Cockpit {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "textures/entity/cockpit.png");
    /** The cabin's walls round the eye: half its width, its floor and roof, its back and its nose. */
    private static final float HALF = 1.1F, FLOOR = -1.05F, ROOF = 0.85F, BACK = -1.3F, NOSE = 1.6F;
    /** Where the steel ends and the glass begins. */
    private static final float GLASS = 0.2F;
    private static final float RIB = 0.05F;

    /** The column's lean, eased towards the keys so it moves like a lever and not a switch. */
    private static float pitch, roll, lift;

    private Cockpit() {
    }

    public static void render(Submarine sub, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) return;
        ease(me);
        pose.pushPose();
        // The renderer's pose stands at the hull's position: move it to the pilot's eye, then turn it with the hull.
        Vec3 eye = me.getEyePosition(partialTick).subtract(sub.getPosition(partialTick));
        pose.translate(eye.x, eye.y, eye.z);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, sub.yRotO, sub.getYRot())));

        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        hull(pose, solid, light);
        frames(pose, solid, light);
        console(pose, solid, light);
        column(pose, solid, light);
        // The panes are drawn cut out with the frames: only their edges and glints show. A blended pane would write
        // depth and the sea's surface, drawn after the entities, would vanish behind it.
        glass(pose, solid, light);
        waterMask(sub, me, partialTick, pose, buffers);
        pose.popPose();
    }

    /**
     * Afloat, the cabin's floor is below the sea's surface and the surface would run through the cabin. As a boat does,
     * a mask is laid over the surface within the cabin's walls: the water there is not drawn, the cabin stays dry.
     */
    private static void waterMask(Submarine sub, LocalPlayer me, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        var level = me.level();
        Vec3 eye = me.getEyePosition(partialTick);
        net.minecraft.core.BlockPos.MutableBlockPos at = new net.minecraft.core.BlockPos.MutableBlockPos();
        double surface = Double.NaN;
        for (int y = (int) Math.floor(eye.y + ROOF) + 1; y >= (int) Math.floor(eye.y + FLOOR) - 1; y--) {
            at.set(eye.x, y, eye.z);
            var fluid = level.getFluidState(at);
            if (fluid.is(net.minecraft.tags.FluidTags.WATER) && !level.getFluidState(at.above()).is(net.minecraft.tags.FluidTags.WATER)) {
                surface = y + fluid.getHeight(level, at);
                break;
            }
        }
        if (Double.isNaN(surface)) return;
        float h = (float) (surface - eye.y) + 0.002F;
        if (h <= FLOOR || h >= ROOF) return;
        VertexConsumer mask = buffers.getBuffer(RenderType.waterMask());
        Matrix4f m = pose.last().pose();
        mask.addVertex(m, -HALF, h, BACK);
        mask.addVertex(m, HALF, h, BACK);
        mask.addVertex(m, HALF, h, NOSE);
        mask.addVertex(m, -HALF, h, NOSE);
    }

    private static void ease(LocalPlayer me) {
        float fwd = me.input == null ? 0 : me.input.forwardImpulse;
        float side = me.input == null ? 0 : me.input.leftImpulse;
        float up = SubInput.ascend ? 1 : SubInput.descend ? -1 : 0;
        float k = Math.min(1.0F, Minecraft.getInstance().getTimer().getRealtimeDeltaTicks() * 0.35F);
        pitch += (fwd * 14.0F - pitch) * k;
        roll += (side * 18.0F - roll) * k;
        lift += (up * 0.06F - lift) * k;
    }

    /** The steel back half: back wall, the rear of both sides, roof and the grated floor. */
    private static void hull(PoseStack pose, VertexConsumer v, int light) {
        int steel = 0, grating = 4;
        quad(pose, v, light, steel, new float[]{-HALF, FLOOR, BACK}, new float[]{HALF, FLOOR, BACK}, new float[]{HALF, ROOF, BACK}, new float[]{-HALF, ROOF, BACK});
        quad(pose, v, light, steel, new float[]{HALF, FLOOR, BACK}, new float[]{HALF, FLOOR, GLASS}, new float[]{HALF, ROOF, GLASS}, new float[]{HALF, ROOF, BACK});
        quad(pose, v, light, steel, new float[]{-HALF, FLOOR, GLASS}, new float[]{-HALF, FLOOR, BACK}, new float[]{-HALF, ROOF, BACK}, new float[]{-HALF, ROOF, GLASS});
        quad(pose, v, light, steel, new float[]{-HALF, ROOF, BACK}, new float[]{HALF, ROOF, BACK}, new float[]{HALF, ROOF, GLASS}, new float[]{-HALF, ROOF, GLASS});
        quad(pose, v, light, grating, new float[]{-HALF, FLOOR, GLASS}, new float[]{HALF, FLOOR, GLASS}, new float[]{HALF, FLOOR, BACK}, new float[]{-HALF, FLOOR, BACK});
    }

    /** The front half: a pane of glass on each of its five sides. */
    private static void glass(PoseStack pose, VertexConsumer v, int light) {
        int g = 2;
        quad(pose, v, light, g, new float[]{HALF, FLOOR, NOSE}, new float[]{-HALF, FLOOR, NOSE}, new float[]{-HALF, ROOF, NOSE}, new float[]{HALF, ROOF, NOSE});
        quad(pose, v, light, g, new float[]{-HALF, ROOF, GLASS}, new float[]{HALF, ROOF, GLASS}, new float[]{HALF, ROOF, NOSE}, new float[]{-HALF, ROOF, NOSE});
        quad(pose, v, light, g, new float[]{-HALF, FLOOR, NOSE}, new float[]{HALF, FLOOR, NOSE}, new float[]{HALF, FLOOR, GLASS}, new float[]{-HALF, FLOOR, GLASS});
        quad(pose, v, light, g, new float[]{HALF, FLOOR, GLASS}, new float[]{HALF, FLOOR, NOSE}, new float[]{HALF, ROOF, NOSE}, new float[]{HALF, ROOF, GLASS});
        quad(pose, v, light, g, new float[]{-HALF, FLOOR, NOSE}, new float[]{-HALF, FLOOR, GLASS}, new float[]{-HALF, ROOF, GLASS}, new float[]{-HALF, ROOF, NOSE});
    }

    /** Brass round every pane: the ring where the glass meets the steel, the edges out to the nose, and a mullion ahead. */
    private static void frames(PoseStack pose, VertexConsumer v, int light) {
        int b = 1;
        for (float z : new float[]{GLASS, NOSE}) {
            box(pose, v, light, b, -HALF, ROOF - RIB, z - RIB, HALF, ROOF + RIB, z + RIB);
            box(pose, v, light, b, -HALF, FLOOR - RIB, z - RIB, HALF, FLOOR + RIB, z + RIB);
            box(pose, v, light, b, HALF - RIB, FLOOR, z - RIB, HALF + RIB, ROOF, z + RIB);
            box(pose, v, light, b, -HALF - RIB, FLOOR, z - RIB, -HALF + RIB, ROOF, z + RIB);
        }
        for (float x : new float[]{-HALF, HALF}) {
            box(pose, v, light, b, x - RIB, ROOF - RIB, GLASS, x + RIB, ROOF + RIB, NOSE);
            box(pose, v, light, b, x - RIB, FLOOR - RIB, GLASS, x + RIB, FLOOR + RIB, NOSE);
        }
        box(pose, v, light, b, -RIB * 0.6F, FLOOR, NOSE - RIB, RIB * 0.6F, ROOF, NOSE + RIB);
        float mid = (GLASS + NOSE) / 2;
        box(pose, v, light, b, -HALF, ROOF - RIB * 0.6F, mid - RIB * 0.6F, HALF, ROOF + RIB * 0.6F, mid + RIB * 0.6F);
    }

    /** A low console in the nose, with two gauges on its top. */
    private static void console(PoseStack pose, VertexConsumer v, int light) {
        box(pose, v, light, 5, -0.55F, FLOOR, 0.95F, 0.55F, -0.78F, 1.3F);
        float y = -0.775F;
        quad(pose, v, light, 7, new float[]{-0.48F, y, 1.02F}, new float[]{-0.22F, y, 1.02F}, new float[]{-0.22F, y, 1.28F}, new float[]{-0.48F, y, 1.28F});
        quad(pose, v, light, 7, new float[]{0.22F, y, 1.02F}, new float[]{0.48F, y, 1.02F}, new float[]{0.48F, y, 1.28F}, new float[]{0.22F, y, 1.28F});
    }

    /** The control column: a steel shaft from a pivot in the floor, a rubber grip with a red cap on top. */
    private static void column(PoseStack pose, VertexConsumer v, int light) {
        pose.pushPose();
        // Far enough ahead and tall enough that its grip stands in the bottom of the view when the pilot looks ahead.
        pose.translate(0.0F, FLOOR + 0.08F + lift, 0.72F);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(-roll));
        box(pose, v, light, 6, -0.03F, 0.0F, -0.03F, 0.03F, 0.4F, 0.03F);
        box(pose, v, light, 3, -0.05F, 0.4F, -0.05F, 0.05F, 0.55F, 0.05F);
        pose.popPose();
        // The boot the column stands in.
        box(pose, v, light, 0, -0.14F, FLOOR, 0.58F, 0.14F, FLOOR + 0.1F, 0.86F);
    }

    private static void box(PoseStack pose, VertexConsumer v, int light, int tile, float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(pose, v, light, tile, new float[]{x0, y0, z0}, new float[]{x1, y0, z0}, new float[]{x1, y1, z0}, new float[]{x0, y1, z0});
        quad(pose, v, light, tile, new float[]{x1, y0, z1}, new float[]{x0, y0, z1}, new float[]{x0, y1, z1}, new float[]{x1, y1, z1});
        quad(pose, v, light, tile, new float[]{x0, y0, z1}, new float[]{x0, y0, z0}, new float[]{x0, y1, z0}, new float[]{x0, y1, z1});
        quad(pose, v, light, tile, new float[]{x1, y0, z0}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x1, y1, z0});
        quad(pose, v, light, tile, new float[]{x0, y1, z0}, new float[]{x1, y1, z0}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1});
        quad(pose, v, light, tile, new float[]{x0, y0, z1}, new float[]{x1, y0, z1}, new float[]{x1, y0, z0}, new float[]{x0, y0, z0});
    }

    /** One four-cornered face, textured with one 16-pixel tile of the 64x32 sheet (tiles 0-3 on the top row, 4-7 below). */
    private static void quad(PoseStack pose, VertexConsumer v, int light, int tile, float[] a, float[] b, float[] c, float[] d) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float u0 = (tile % 4) * 0.25F, v0 = (tile / 4) * 0.5F, u1 = u0 + 0.25F, v1 = v0 + 0.5F;
        float ex = b[0] - a[0], ey = b[1] - a[1], ez = b[2] - a[2];
        float fx = d[0] - a[0], fy = d[1] - a[1], fz = d[2] - a[2];
        float nx = ey * fz - ez * fy, ny = ez * fx - ex * fz, nz = ex * fy - ey * fx;
        float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 0) {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        vertex(v, m, n, a, u0, v1, nx, ny, nz, light);
        vertex(v, m, n, b, u1, v1, nx, ny, nz, light);
        vertex(v, m, n, c, u1, v0, nx, ny, nz, light);
        vertex(v, m, n, d, u0, v0, nx, ny, nz, light);
    }

    private static void vertex(VertexConsumer v, Matrix4f m, Matrix3f n, float[] p, float u, float w, float nx, float ny, float nz, int light) {
        org.joml.Vector3f nn = n.transform(new org.joml.Vector3f(nx, ny, nz)).normalize();
        v.addVertex(m, p[0], p[1], p[2]).setColor(255, 255, 255, 255).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nn.x, nn.y, nn.z);
    }
}
