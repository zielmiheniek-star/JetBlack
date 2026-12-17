package com.example.jetblack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Modele pociskow, promieni i wybuchu Criosisiana oraz pochylenie w locie. */
@Mod.EventBusSubscriber(modid = JetBlackMod.MODID, value = Dist.CLIENT)
public class TechRender {
    private static final ResourceLocation OUTER =
            new ResourceLocation(JetBlackMod.MODID, "textures/entity/beam_green.png");
    private static final ResourceLocation CORE =
            new ResourceLocation(JetBlackMod.MODID, "textures/entity/beam_green_core.png");
    private static final int LIGHT = 0xF000F0;
    // {poprzednie, obecne} pochylenie w stopniach
    private static final Map<UUID, float[]> LEAN = new HashMap<>();

    static float lean(Player player, float partialTick) {
        float[] l = LEAN.get(player.getUUID());
        return l == null ? 0 : Mth.lerp(partialTick, l[0], l[1]);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        TechState.tick();
        for (Player player : mc.level.players()) {
            float[] l = LEAN.computeIfAbsent(player.getUUID(), id -> new float[2]);
            boolean flying = ClientState.form(player.getUUID()) == Forms.CRIOSISIAN
                    && !player.onGround() && !player.isInWater()
                    && (player != mc.player || player.getAbilities().flying);
            float target = 0;
            if (flying) {
                Vec3 forward = Vec3.directionFromRotation(0, player.yBodyRot);
                double speed = (player.getX() - player.xo) * forward.x + (player.getZ() - player.zo) * forward.z;
                target = (float) Mth.clamp(speed * 140, 0, 75);
            }
            l[0] = l[1];
            l[1] += (target - l[1]) * 0.25F;
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (TechState.SHOTS.isEmpty() && TechState.BEAMS.isEmpty() && TechState.BLASTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = event.getPartialTick();
        ModelPart model = mc.getEntityModels().bakeLayer(Lasers.LAYER);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType outer = RenderType.entityTranslucentEmissive(OUTER);
        RenderType core = RenderType.entityTranslucentEmissive(CORE);
        PoseStack pose = event.getPoseStack();

        // pociski: krotkie kawalki promienia
        for (TechState.Shot s : TechState.SHOTS.values()) {
            double t = s.age + pt;
            Vec3 start = new Vec3(s.x + s.vx * t, s.y + s.vy * t, s.z + s.vz * t);
            Vec3 way = new Vec3(s.vx, s.vy, s.vz).normalize().scale(0.6);
            draw(pose, buffers, model, outer, core, camera, start, start.add(way), 0.8F);
        }

        for (UUID id : TechState.BEAMS.keySet()) {
            Player player = mc.level.getPlayerByUUID(id);
            if (player == null) continue;
            Vec3 feet = player.getPosition(pt);
            float yaw = player.getViewYRot(pt);
            Vec3 forward = Vec3.directionFromRotation(0, yaw);
            Vec3 right = new Vec3(-forward.z, 0, forward.x);
            Vec3 look = player.getViewVector(pt);
            Vec3 eye = player.getEyePosition(pt);
            Vec3 end = mc.level.clip(new ClipContext(eye, eye.add(look.scale(32)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            double angle = Math.toRadians(lean(player, pt));

            // {w bok, w gore, do przodu} wzgledem stop
            double[][] origins = {{0, 1.3, 0.25}, {0.38, 1.38, 0.7}, {-0.38, 1.38, 0.7}};
            for (int i = 0; i < origins.length; i++) {
                double up = origins[i][1] - 0.9;
                double front = origins[i][2];
                double y = 0.9 + up * Math.cos(angle) - front * Math.sin(angle);
                double z = front * Math.cos(angle) + up * Math.sin(angle);
                Vec3 start = feet.add(0, y, 0).add(right.scale(origins[i][0])).add(forward.scale(z));
                draw(pose, buffers, model, outer, core, camera, start, end, i == 0 ? 1.0F : 0.55F);
            }
        }

        // wybuch: obracajace sie rosnace kostki energii
        for (TechState.Blast b : TechState.BLASTS) {
            float t = (b.age + pt) / 16.0F;
            float size = 1.0F + t * 14.0F;
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.translate(b.x - camera.x, b.y - camera.y, b.z - camera.z);
                pose.mulPose(Axis.YP.rotationDegrees(i * 30 + t * 90));
                pose.mulPose(Axis.XP.rotationDegrees(i * 30));
                pose.scale(size * 2.6F, size * 2.6F, size);
                pose.translate(0, 0, -0.5F); // model zaczyna sie w z=0
                if (t < 1.0F) {
                    model.getChild("outer").render(pose, buffers.getBuffer(outer), LIGHT,
                            OverlayTexture.NO_OVERLAY, 1, 1, 1, 0.6F * (1.0F - t));
                }
                pose.popPose();
            }
        }
        buffers.endBatch(core);
        buffers.endBatch(outer);
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, ModelPart model, RenderType outer,
                             RenderType core, Vec3 camera, Vec3 start, Vec3 end, float width) {
        Vec3 way = end.subtract(start);
        pose.pushPose();
        pose.translate(start.x - camera.x, start.y - camera.y, start.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(way.y, way.horizontalDistance())));
        pose.scale(width, width, (float) way.length());
        model.getChild("core").render(pose, buffers.getBuffer(core), LIGHT, OverlayTexture.NO_OVERLAY);
        model.getChild("outer").render(pose, buffers.getBuffer(outer), LIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
