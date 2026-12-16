package com.example.jetblack;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(JetBlackMod.MODID, "textures/entity/kwarcor.png");
    private static final KeyMapping TRANSFORM = new KeyMapping("key.jetblack.transform",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.jetblack");
    private static AlienModel alien;

    private static AlienModel alien() {
        if (alien == null) {
            alien = new AlienModel(Minecraft.getInstance().getEntityModels().bakeLayer(AlienModel.ALIEN));
        }
        return alien;
    }

    @Mod.EventBusSubscriber(modid = JetBlackMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(TRANSFORM);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(AlienModel.ALIEN, AlienModel::createAlien);
            event.registerLayerDefinition(AlienModel.WRIST, AlienModel::createWrist);
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            alien = null;
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) {
                    ModelPart watch = event.getEntityModels().bakeLayer(AlienModel.WRIST);
                    renderer.addLayer(new WristLayer(renderer, watch));
                }
            }
        }
    }

    @Mod.EventBusSubscriber(modid = JetBlackMod.MODID, value = Dist.CLIENT)
    public static class Game {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            while (TRANSFORM.consumeClick()) {
                if (Minecraft.getInstance().player != null) Network.CHANNEL.sendToServer(new Network.Toggle());
            }
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientState.clear();
        }

        @SubscribeEvent
        public static void renderPlayer(RenderPlayerEvent.Pre event) {
            Player player = event.getEntity();
            if (!ClientState.transformed(player.getUUID())) return;
            event.setCanceled(true);
            if (player.isInvisible()) return;

            float pt = event.getPartialTick();
            float bodyYaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
            float headYaw = Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot);
            AlienModel model = alien();
            model.animate(player.walkAnimation.position(pt), Math.min(1.0F, player.walkAnimation.speed(pt)),
                    Mth.wrapDegrees(headYaw - bodyYaw), Mth.lerp(pt, player.xRotO, player.getXRot()),
                    player.getAttackAnim(pt));

            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            pose.scale(-1.2F, -1.2F, 1.2F);
            pose.translate(0.0F, -1.501F, 0.0F);
            VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            model.root.render(pose, buffer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        // reka w widoku z pierwszej osoby
        @SubscribeEvent
        public static void renderArm(RenderArmEvent event) {
            if (!ClientState.transformed(event.getPlayer().getUUID())) return;
            event.setCanceled(true);
            boolean right = event.getArm() == HumanoidArm.RIGHT;
            ModelPart arm = right ? alien().rightArm : alien().leftArm;
            float x = arm.x;
            arm.x = right ? -5.0F : 5.0F;
            arm.xRot = 0.0F;
            VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            arm.render(event.getPoseStack(), buffer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            arm.x = x;
        }
    }
}
