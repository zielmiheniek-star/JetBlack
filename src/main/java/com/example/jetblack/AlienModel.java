package com.example.jetblack;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class AlienModel {
    public static final ModelLayerLocation ALIEN =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "kwarcor"), "main");
    public static final ModelLayerLocation FURKOT =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "furkot"), "main");
    public static final ModelLayerLocation KAMILOUS =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "kamilous"), "main");
    public static final ModelLayerLocation WRIST =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "wrist"), "main");

    public final ModelPart root, head, rightArm, leftArm, rightLeg, leftLeg;

    public AlienModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createAlien() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(48, 24).addBox(-1.5F, -13, -1.5F, 3, 8, 3), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-7, 0, -4, 14, 14, 8), PartPose.ZERO);
        body.addOrReplaceChild("crystal_right", CubeListBuilder.create()
                .texOffs(48, 24).addBox(-1.5F, -8, -1.5F, 3, 8, 3),
                PartPose.offsetAndRotation(-4, 3, 4, -0.6F, 0, -0.4F));
        body.addOrReplaceChild("crystal_left", CubeListBuilder.create()
                .texOffs(48, 24).addBox(-1.5F, -8, -1.5F, 3, 8, 3),
                PartPose.offsetAndRotation(4, 3, 4, -0.6F, 0, 0.4F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-3, -2, -3, 6, 18, 6), PartPose.offset(-10, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 24).mirror().addBox(-3, -2, -3, 6, 18, 6), PartPose.offset(10, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(24, 24).addBox(-3, 0, -3, 6, 10, 6), PartPose.offset(-4, 14, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(24, 24).mirror().addBox(-3, 0, -3, 6, 10, 6), PartPose.offset(4, 14, 0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition createFurkot() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(40, 16).addBox(-3, -14, -2, 1, 6, 1)
                .texOffs(40, 16).addBox(2, -14, -2, 1, 6, 1), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4, 0, -2, 8, 12, 4), PartPose.ZERO);
        body.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(24, 16).addBox(-6, 0, 0, 6, 14, 1),
                PartPose.offsetAndRotation(-1, 0, 2, 0.3F, -0.5F, 0.35F));
        body.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(24, 16).mirror().addBox(0, 0, 0, 6, 14, 1),
                PartPose.offsetAndRotation(1, 0, 2, 0.3F, 0.5F, -0.35F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-1.5F, -1, -1.5F, 3, 12, 3), PartPose.offset(-5.5F, 1, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 16).mirror().addBox(-1.5F, -1, -1.5F, 3, 12, 3), PartPose.offset(5.5F, 1, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(12, 16).addBox(-1.5F, 0, -1.5F, 3, 12, 3), PartPose.offset(-2, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(12, 16).mirror().addBox(-1.5F, 0, -1.5F, 3, 12, 3), PartPose.offset(2, 12, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition createKamilous() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-4F, -8F, -4F, 8F, 8F, 8F), PartPose.offset(0F, -19F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-33F, -15F, -15F, 67F, 27F, 30F), PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 57).addBox(-2F, -2F, -2F, 4F, 12F, 4F), PartPose.offset(-35F, -9F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(48, 57).addBox(-1F, -2F, -2F, 4F, 12F, 4F), PartPose.offset(35F, -9F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(64, 57).addBox(-2.0F, 0F, -2F, 4.0F, 12F, 4F), PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-2.0F, 0F, -2F, 4.0F, 12F, 4F), PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition createLaser() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("outer", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, -3, 0, 6, 6, 16), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -1.5F, 0, 3, 3, 16), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    public static LayerDefinition createWrist() {
        MeshDefinition mesh = new MeshDefinition();
        // pozycja na przedramieniu lewej reki gracza
        mesh.getRoot().addOrReplaceChild("watch", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, 5, -2.5F, 5, 3, 5), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 16);
    }

    public void animate(float swing, float amount, float headYaw, float headPitch, float attack) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float step = Mth.cos(swing * 0.66F) * amount;
        rightLeg.xRot = step * 1.2F;
        leftLeg.xRot = -step * 1.2F;
        rightArm.xRot = -step - Mth.sin(attack * Mth.PI) * 1.8F;
        leftArm.xRot = step;
    }
}
