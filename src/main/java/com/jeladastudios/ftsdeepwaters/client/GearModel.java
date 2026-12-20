package com.jeladastudios.ftsdeepwaters.client;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * The dive gear on a body: a mask and snorkel on the face, cylinders on the back, fins past the toes. The base cubes
 * of the humanoid model carry the suit and the harness; the gear itself stands out from them.
 */
public final class GearModel extends HumanoidModel<LivingEntity> {
    /** Close to the skin: the suit and the fins. */
    public static final ModelLayerLocation INNER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "gear"), "inner");
    /** Over the suit: the mask and the harness. */
    public static final ModelLayerLocation OUTER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "gear"), "outer");

    /** The atmospheric diving suit: a whole humanoid of thick cubes with a domed helmet and thrusters. */
    public static final ModelLayerLocation HARD_SUIT = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, "gear"), "hard_suit");

    final ModelPart mask, snorkel, tank, twin, leftFin, rightFin;

    public static LayerDefinition hardSuit() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(1.6F), 0.0F);
        PartDefinition root = mesh.getRoot();
        root.getChild("head").addOrReplaceChild("mask", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-6.0F, -12.0F, -6.0F, 12, 12, 12, new CubeDeformation(0.6F)), PartPose.ZERO);
        root.getChild("head").addOrReplaceChild("snorkel", CubeListBuilder.create(), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("tank", CubeListBuilder.create()
                .texOffs(48, 32).addBox(-4.0F, 1.0F, 3.5F, 3, 9, 3)
                .texOffs(48, 32).addBox(1.0F, 1.0F, 3.5F, 3, 9, 3), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("twin", CubeListBuilder.create(), PartPose.ZERO);
        root.getChild("left_leg").addOrReplaceChild("fin", CubeListBuilder.create(), PartPose.ZERO);
        root.getChild("right_leg").addOrReplaceChild("fin", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    public GearModel(ModelPart root) {
        super(root);
        mask = head.getChild("mask");
        snorkel = head.getChild("snorkel");
        tank = body.getChild("tank");
        twin = body.getChild("twin");
        leftFin = leftLeg.getChild("fin");
        rightFin = rightLeg.getChild("fin");
    }

    public static LayerDefinition create(float inflate) {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(inflate), 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("mask", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.5F, -6.6F, -5.6F, 9, 4, 2)
                .texOffs(0, 38).addBox(-4.6F, -6.0F, -4.4F, 9.2F, 1, 9.0F, new CubeDeformation(0.05F)), PartPose.ZERO);
        head.addOrReplaceChild("snorkel", CubeListBuilder.create()
                .texOffs(40, 32).addBox(4.3F, -11.0F, -3.5F, 1, 9, 1)
                .texOffs(44, 32).addBox(1.5F, -2.5F, -5.4F, 3, 1, 1)
                .texOffs(44, 34).addBox(4.3F, -11.8F, -3.5F, 1, 1, 1, new CubeDeformation(0.15F)), PartPose.ZERO);
        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild("tank", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-2.5F, 0.5F, 2.6F, 5, 11, 5)
                .texOffs(20, 48).addBox(-1.0F, -1.5F, 4.1F, 2, 2, 2)
                .texOffs(28, 48).addBox(-3.5F, -1.0F, 4.6F, 2, 1, 1), PartPose.ZERO);
        body.addOrReplaceChild("twin", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-4.6F, 0.5F, 2.6F, 4, 11, 4)
                .texOffs(0, 48).addBox(0.6F, 0.5F, 2.6F, 4, 11, 4)
                .texOffs(20, 48).addBox(-3.5F, -1.5F, 3.6F, 7, 2, 2), PartPose.ZERO);
        CubeListBuilder fin = CubeListBuilder.create()
                .texOffs(32, 52).addBox(-2.5F, 9.5F, -2.5F, 5, 3, 5, new CubeDeformation(0.2F))
                .texOffs(32, 42).addBox(-2.6F, 11.6F, -11.0F, 5.2F, 1, 9);
        root.getChild("left_leg").addOrReplaceChild("fin", fin, PartPose.ZERO);
        root.getChild("right_leg").addOrReplaceChild("fin", fin, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Only what one piece of gear draws: its own parts, and the base cubes it paints. */
    public void show(String piece) {
        if (piece.equals("hard_suit")) {
            mask.visible = tank.visible = true;
            snorkel.visible = twin.visible = leftFin.visible = rightFin.visible = false;
            head.skipDraw = true;
            hat.skipDraw = true;
            body.skipDraw = leftArm.skipDraw = rightArm.skipDraw = leftLeg.skipDraw = rightLeg.skipDraw = false;
            head.visible = body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = true;
            return;
        }
        mask.visible = snorkel.visible = piece.equals("mask");
        tank.visible = piece.equals("scuba_set");
        twin.visible = piece.equals("twin_scuba_set");
        leftFin.visible = rightFin.visible = piece.equals("fins");
        boolean suit = piece.equals("wetsuit");
        boolean harness = piece.startsWith("scuba") || piece.startsWith("twin");
        head.skipDraw = true;
        hat.skipDraw = true;
        body.skipDraw = !(suit || harness);
        leftArm.skipDraw = rightArm.skipDraw = !suit;
        leftLeg.skipDraw = rightLeg.skipDraw = !suit;
    }
}
