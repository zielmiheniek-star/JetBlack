package com.example.jetblack;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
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
    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.jetblack." + name, InputConstants.Type.KEYSYM, code, "key.categories.jetblack");
    }

    private static final KeyMapping TRANSFORM = key("transform", GLFW.GLFW_KEY_R);
    static final KeyMapping WHEEL = key("wheel", GLFW.GLFW_KEY_V);
    private static final KeyMapping SIZE_KEY = key("size", GLFW.GLFW_KEY_Y);
    private static final KeyMapping[] ATTACKS = {
            key("attack1", GLFW.GLFW_KEY_Z), key("attack2", GLFW.GLFW_KEY_X), key("attack3", GLFW.GLFW_KEY_C)};
    private static final AlienModel[] MODELS = new AlienModel[Forms.COUNT];

    private static AlienModel model(int form) {
        if (MODELS[form] == null) {
            MODELS[form] = new AlienModel(Minecraft.getInstance().getEntityModels()
                    .bakeLayer(form == Forms.FURKOT ? AlienModel.FURKOT
                            : form == Forms.KAMILOUS ? AlienModel.KAMILOUS
                            : form == Forms.CRIOSISIAN ? AlienModel.CRIOSISIAN
                            : form == Forms.GOO ? AlienModel.GOO
                            : form == Forms.GIGA ? AlienModel.GIGA : AlienModel.ALIEN));
        }
        return MODELS[form];
    }

    private static ResourceLocation texture(int form) {
        return new ResourceLocation(JetBlackMod.MODID, "textures/entity/" + Forms.NAMES[form] + ".png");
    }

    // pasek atakow w prawym dolnym rogu
    private static void hud(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int form = ClientState.form(mc.player.getUUID());
        if (form == Forms.HUMAN) return;
        for (int slot = 0; slot < 3; slot++) {
            int x = width - 118;
            int y = height - 74 + slot * 22;
            int left = ClientState.remaining(form, slot);
            g.fill(x, y, x + 114, y + 20, 0xB0301050);
            g.fill(x, y, x + 20, y + 20, left > 0 ? 0xFF555555 : 0xFF9B5DE5);
            String letter = left > 0 ? String.valueOf((left + 19) / 20)
                    : ATTACKS[slot].getTranslatedKeyMessage().getString();
            g.drawCenteredString(mc.font, letter, x + 10, y + 6, 0xFFFFFF);
            g.drawString(mc.font, Component.translatable("ability.jetblack."
                            + (form == Forms.GOO && !ClientState.mob(mc.player.getUUID()).isEmpty()
                            ? "possessed" : Forms.NAMES[form]) + "." + slot),
                    x + 25, y + 6, left > 0 ? 0xAAAAAA : 0xFFFFFF);
        }
    }

    @Mod.EventBusSubscriber(modid = JetBlackMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(TRANSFORM);
            event.register(WHEEL);
            event.register(SIZE_KEY);
            for (KeyMapping attack : ATTACKS) event.register(attack);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("abilities", (gui, graphics, partialTick, width, height) ->
                    hud(graphics, width, height));
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(AlienModel.ALIEN, AlienModel::createAlien);
            event.registerLayerDefinition(AlienModel.FURKOT, AlienModel::createFurkot);
            event.registerLayerDefinition(AlienModel.KAMILOUS, AlienModel::createKamilous);
            event.registerLayerDefinition(AlienModel.CRIOSISIAN, AlienModel::createCriosisian);
            event.registerLayerDefinition(AlienModel.GOO, AlienModel::createGoo);
            event.registerLayerDefinition(AlienModel.GIGA, AlienModel::createGiga);
            event.registerLayerDefinition(Lasers.LAYER, AlienModel::createLaser);
            event.registerLayerDefinition(AlienModel.WRIST, AlienModel::createWrist);
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            java.util.Arrays.fill(MODELS, null);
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
                Network.CHANNEL.sendToServer(new Network.Action(Network.TOGGLE, 0));
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.isPaused()) return;
            ClientState.tick();
            while (WHEEL.consumeClick()) {
                if (ClientState.wearing(mc.player.getUUID())) mc.setScreen(new AlienWheelScreen());
            }
            while (SIZE_KEY.consumeClick()) {
                if (ClientState.form(mc.player.getUUID()) == Forms.GIGA) {
                    Network.CHANNEL.sendToServer(new Network.Action(Network.SIZE, 0));
                }
            }
            for (int slot = 0; slot < ATTACKS.length; slot++) {
                while (ATTACKS[slot].consumeClick()) {
                    Network.CHANNEL.sendToServer(new Network.Action(Network.ABILITY, slot));
                }
            }
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientState.clear();
        }

        @SubscribeEvent
        public static void renderPlayer(RenderPlayerEvent.Pre event) {
            Player player = event.getEntity();
            int form = ClientState.form(player.getUUID());
            if (form == Forms.HUMAN) return;
            event.setCanceled(true);
            if (player.isInvisible()) return;

            float pt = event.getPartialTick();
            if (form == Forms.GOO && !ClientState.mob(player.getUUID()).isEmpty()) {
                event.getPoseStack().pushPose();
                GooRender.tilt(event.getPoseStack(), player);
                GooRender.disguise(event.getPoseStack(), event.getMultiBufferSource(),
                        event.getPackedLight(), player, pt);
                event.getPoseStack().popPose();
                return;
            }
            float bodyYaw = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
            float headYaw = Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot);
            AlienModel model = model(form);
            model.animate(player.walkAnimation.position(pt) * (form == Forms.GIGA ? 0.5F : 1.0F), Math.min(1.0F, player.walkAnimation.speed(pt)),
                    Mth.wrapDegrees(headYaw - bodyYaw), Mth.lerp(pt, player.xRotO, player.getXRot()),
                    player.getAttackAnim(pt));

            boolean beaming = TechState.BEAMS.containsKey(player.getUUID());
            if (beaming) {
                // cialo obraca sie tam, gdzie celuje
                bodyYaw = player.getViewYRot(pt);
                model.head.yRot = 0;
            }
            float lean = TechRender.lean(player, pt);
            if (lean > 5) {
                float still = 1.0F - Math.min(1.0F, lean / 30.0F);
                model.rightLeg.xRot *= still;
                model.leftLeg.xRot *= still;
                model.rightArm.xRot = model.rightArm.xRot * still + 0.25F * (1.0F - still);
                model.leftArm.xRot = model.leftArm.xRot * still + 0.25F * (1.0F - still);
                model.head.xRot -= lean * Mth.DEG_TO_RAD * 0.8F;
            }
            if (beaming) {
                // obie rece w gore, w strone celu
                float aim = (player.getViewXRot(pt) - 90.0F - lean) * Mth.DEG_TO_RAD;
                model.rightArm.xRot = aim;
                model.leftArm.xRot = aim;
            }

            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            GooRender.tilt(pose, player);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            pose.translate(0.0F, 0.9F, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(-lean));
            pose.translate(0.0F, -0.9F, 0.0F);
            float size = form == Forms.KWARCOR ? 1.2F
                    : form == Forms.GIGA ? GigaClient.height(player.getUUID(), pt) / 15.0F : 1.0F;
            pose.scale(-size, -size, size);
            pose.translate(0.0F, -1.501F, 0.0F);
            VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(texture(form)));
            model.root.render(pose, buffer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        // reka w widoku z pierwszej osoby
        @SubscribeEvent
        public static void renderArm(RenderArmEvent event) {
            int form = ClientState.form(event.getPlayer().getUUID());
            if (form == Forms.HUMAN) return;
            event.setCanceled(true);
            if (form == Forms.GIGA) return; // gigantyczna reka nie miesci sie na ekranie
            boolean right = event.getArm() == HumanoidArm.RIGHT;
            ModelPart arm = right ? model(form).rightArm : model(form).leftArm;
            float x = arm.x;
            float y = arm.y;
            arm.y = 2.0F;
            arm.x = right ? -5.0F : 5.0F;
            arm.xRot = 0.0F;
            VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(texture(form)));
            arm.render(event.getPoseStack(), buffer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            arm.x = x;
            arm.y = y;
        }
    }
}
