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
    public static final ModelLayerLocation CRIOSISIAN =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "criosisian"), "main");
    public static final ModelLayerLocation GOO =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "goolocesapien"), "main");
    public static final ModelLayerLocation GIGA =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "gigantamax"), "main");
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

    public static LayerDefinition createCriosisian() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(16, 32).addBox(-2.0F, 0F, -2F, 4.0F, 12F, 4F),
                PartPose.offset(1.9F, 12F, 0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2.0F, 0F, -2F, 4.0F, 12F, 4F),
                PartPose.offset(-1.9F, 12F, 0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("extra1", CubeListBuilder.create()
                .texOffs(40, 34).addBox(-1F, -4F, -1F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(-3F, -8F, -3F, 0.338F, 0.089F, -0.247F));
        head.addOrReplaceChild("extra2", CubeListBuilder.create()
                .texOffs(40, 39).addBox(-1F, -4.0F, -1F, 1F, 4.0F, 1F),
                PartPose.offsetAndRotation(4F, -7.6F, -3F, 0.33F, -0.117F, 0.33F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-4F, 0F, -2F, 8F, 12F, 4F)
                .texOffs(32, 32).addBox(-1F, 1F, -3F, 2F, 4F, 2F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(24, 16).addBox(-3F, -2F, -2F, 4F, 12F, 4F)
                .texOffs(32, 38).addBox(-4F, 6F, -1F, 2F, 4F, 2F)
                .texOffs(40, 16).addBox(-3.5F, 2F, -1F, 2.0F, 4F, 2F),
                PartPose.offset(-5F, 2F, 0F));
        PartDefinition left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-1F, -2F, -2F, 4F, 12F, 4F)
                .texOffs(40, 22).addBox(1.5F, 2F, -1F, 2.0F, 4F, 2F)
                .texOffs(40, 28).addBox(2F, 6F, -1F, 2F, 4F, 2F),
                PartPose.offset(5F, 2F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition createGoo() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-12F, 14F, -13F, 24F, 10F, 29F)
                .texOffs(0, 39).addBox(-11F, 9F, -10F, 20F, 5F, 24F)
                .texOffs(0, 68).addBox(-8F, 1F, -7F, 16F, 8F, 18F), PartPose.ZERO);
        // brak rak i nog: puste czesci, wiec nic sie nie animuje
        for (String name : new String[]{"head", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Tytan 15 blokow wysokosci (240 jednostek); rozmiar zmienia sie skala przy renderowaniu. */
    public static LayerDefinition createGiga() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 156).addBox(-22, -44, -22, 44, 44, 44)
                .texOffs(320, 0).addBox(-18, -70, -5, 10, 26, 10)
                .texOffs(320, 0).addBox(8, -70, -5, 10, 26, 10), PartPose.offset(0, -146, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-50, -100, -28, 100, 100, 56)
                .texOffs(320, 60).addBox(-14, -80, -34, 28, 36, 6)
                .texOffs(336, 110).addBox(-70, -108, -20, 36, 22, 40)
                .texOffs(336, 110).addBox(34, -108, -20, 36, 22, 40), PartPose.offset(0, -46, 0));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(176, 156).addBox(-16, -10, -16, 32, 90, 32), PartPose.offset(-66, -136, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(176, 156).mirror().addBox(-16, -10, -16, 32, 90, 32), PartPose.offset(66, -136, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 280).addBox(-18, 0, -18, 36, 70, 36), PartPose.offset(-24, -46, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 280).mirror().addBox(-18, 0, -18, 36, 70, 36), PartPose.offset(24, -46, 0));
        return LayerDefinition.create(mesh, 512, 512);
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
