package com.example.jetblack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Wspinaczka, macki i przebranie za zielonego moba. */
@Mod.EventBusSubscriber(modid = JetBlackMod.MODID, value = Dist.CLIENT)
public class GooRender {
    private static final ResourceLocation TENTACLE =
            new ResourceLocation(JetBlackMod.MODID, "textures/entity/tentacle.png");

    private record Disguise(CompoundTag tag, LivingEntity entity) {}

    private static final Map<UUID, Disguise> DISGUISES = new HashMap<>();

    static boolean climber(UUID id) {
        if (ClientState.form(id) != Forms.GOO) return false;
        EntityType<?> type = Goo.typeOf(ClientState.mob(id));
        return type == null || type == EntityType.SPIDER || type == EntityType.CAVE_SPIDER;
    }

    private static boolean ceiling(Player player) {
        return !player.onGround()
                && !player.level().noCollision(player, player.getBoundingBox().move(0, 0.2, 0));
    }

    private static Direction wall(Player player) {
        if (player.onGround()) return null;
        AABB box = player.getBoundingBox();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!player.level().noCollision(player, box.move(d.getStepX() * 0.12, 0, d.getStepZ() * 0.12))) return d;
        }
        return null;
    }

    /** Obraca model, gdy siedzi na scianie albo suficie. */
    static void tilt(PoseStack pose, Player player) {
        if (!climber(player.getUUID())) return;
        float height = player.getBbHeight();
        if (ceiling(player)) {
            pose.translate(0, height / 2, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.translate(0, -height / 2, 0);
            return;
        }
        Direction d = wall(player);
        if (d == null) return;
        float half = 0.72F;
        float push = half - player.getBbWidth() / 2;
        pose.translate(-d.getStepX() * push, height / 2, -d.getStepZ() * push);
        pose.mulPose(new Quaternionf().rotationTo(0, -1, 0, d.getStepX(), 0, d.getStepZ()));
        pose.translate(0, -half, 0);
    }

    static void disguise(PoseStack pose, MultiBufferSource buffers, int light, Player player, float pt) {
        CompoundTag tag = ClientState.mob(player.getUUID());
        Disguise d = DISGUISES.get(player.getUUID());
        if (d == null || d.tag() != tag || d.entity().level() != player.level()) {
            EntityType<?> type = Goo.typeOf(tag);
            if (type == null || !(type.create(player.level()) instanceof LivingEntity mob)) return;
            mob.load(tag);
            d = new Disguise(tag, mob);
            DISGUISES.put(player.getUUID(), d);
        }
        LivingEntity mob = d.entity();
        mob.setPos(player.getX(), player.getY(), player.getZ());
        mob.tickCount = player.tickCount;
        mob.yBodyRot = player.yBodyRot;
        mob.yBodyRotO = player.yBodyRotO;
        mob.yHeadRot = player.yHeadRot;
        mob.yHeadRotO = player.yHeadRotO;
        mob.setYRot(player.getYRot());
        mob.yRotO = player.yRotO;
        mob.setXRot(player.getXRot());
        mob.xRotO = player.xRotO;
        mob.swinging = player.swinging;
        mob.attackAnim = player.attackAnim;
        mob.oAttackAnim = player.oAttackAnim;
        mob.setOnGround(player.onGround());

        pose.pushPose();
        if (mob instanceof EnderDragon dragon) {
            // smok bierze obrot z historii lotu, wiec ja wypelniamy
            for (double[] step : dragon.positions) {
                step[0] = Mth.wrapDegrees(player.yBodyRot + 180.0F);
                step[1] = player.getY();
            }
            dragon.oFlapTime = (player.tickCount - 1) * 0.06F;
            dragon.flapTime = player.tickCount * 0.06F;
            pose.scale(0.4F, 0.4F, 0.4F); // mniejszy, zeby nie zaslanial ekranu
        }
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        MultiBufferSource green = type -> new Green(buffers.getBuffer(type));
        dispatcher.setRenderShadow(false);
        dispatcher.render(mob, 0, 0, 0, Mth.rotLerp(pt, player.yRotO, player.getYRot()), pt, pose, green, light);
        dispatcher.setRenderShadow(true);
        pose.popPose();
    }

    /** Barwi wszystko na zielono. */
    private record Green(VertexConsumer to) implements VertexConsumer {
        public VertexConsumer vertex(double x, double y, double z) { to.vertex(x, y, z); return this; }
        public VertexConsumer color(int r, int g, int b, int a) {
            int light = Math.max(r, Math.max(g, b));
            to.color(r / 5, Math.min(255, light / 2 + 110), b / 5, a);
            return this;
        }
        public VertexConsumer uv(float u, float v) { to.uv(u, v); return this; }
        public VertexConsumer overlayCoords(int u, int v) { to.overlayCoords(u, v); return this; }
        public VertexConsumer uv2(int u, int v) { to.uv2(u, v); return this; }
        public VertexConsumer normal(float x, float y, float z) { to.normal(x, y, z); return this; }
        public void endVertex() { to.endVertex(); }
        public void defaultColor(int r, int g, int b, int a) { to.defaultColor(r / 5, g, b / 5, a); }
        public void unsetDefaultColor() { to.unsetDefaultColor(); }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        for (Player player : mc.level.players()) {
            // dopasuj hitbox po wejsciu lub wyjsciu z moba
            boolean has = !ClientState.mob(player.getUUID()).isEmpty();
            boolean had = DISGUISES.containsKey(player.getUUID());
            if (has || had) player.refreshDimensions();
            if (!has) DISGUISES.remove(player.getUUID());
            else {
                Disguise d = DISGUISES.get(player.getUUID());
                if (d != null) {
                    double dx = player.getX() - player.xo, dz = player.getZ() - player.zo;
                    d.entity().walkAnimation.update(Math.min(1.0F, (float) Math.sqrt(dx * dx + dz * dz) * 4), 0.4F);
                }
            }
        }

        // wspinaczka lokalnego gracza
        LocalPlayer me = mc.player;
        if (me == null || !climber(me.getUUID()) || me.getAbilities().flying) return;
        Vec3 motion = me.getDeltaMovement();
        if (me.input.jumping && !me.level().noCollision(me, me.getBoundingBox().move(0, 0.3, 0))) {
            // chodzenie po suficie: trzymaj spacje
            float yaw = me.getYRot() * Mth.DEG_TO_RAD;
            double forward = me.input.forwardImpulse, side = me.input.leftImpulse;
            double x = side * Mth.cos(yaw) - forward * Mth.sin(yaw);
            double z = forward * Mth.cos(yaw) + side * Mth.sin(yaw);
            me.setDeltaMovement(x * 0.18, 0.15, z * 0.18);
        } else if (me.horizontalCollision) {
            me.setDeltaMovement(motion.x, me.input.shiftKeyDown ? 0.0 : 0.22, motion.z);
        }
    }

    // lewy przycisk myszy rzuca trzymany cel
    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null || !event.isAttack() || !ClientState.GRABS.containsKey(me.getUUID())) return;
        Network.CHANNEL.sendToServer(new Network.Action(Network.THROW, 0));
        ClientState.GRABS.remove(me.getUUID());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void tentacles(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ClientState.GRABS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = event.getPartialTick();
        ModelPart segment = mc.getEntityModels().bakeLayer(Lasers.LAYER).getChild("outer");
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutoutNoCull(TENTACLE);
        PoseStack pose = event.getPoseStack();

        ClientState.GRABS.forEach((id, targetId) -> {
            Player player = mc.level.getPlayerByUUID(id);
            Entity target = mc.level.getEntity(targetId);
            if (player == null || target == null) return;
            Vec3 start = player.getPosition(pt).add(0, 0.8, 0);
            Vec3 end = target.getPosition(pt).add(0, target.getBbHeight() * 0.5, 0);
            Vec3 way = end.subtract(start);
            Vec3 side = new Vec3(-way.z, 0, way.x).normalize();
            double time = (player.tickCount + pt) * 0.3;
            for (int arm = -1; arm <= 1; arm++) {
                Vec3 previous = start.add(side.scale(arm * 0.4));
                for (int i = 1; i <= 10; i++) {
                    double t = i / 10.0;
                    double bend = Math.sin(t * Math.PI);
                    Vec3 next = start.add(way.scale(t))
                            .add(side.scale(arm * (0.4 * (1 - t) + 0.7 * bend)))
                            .add(0, bend * (arm == 0 ? 0.6 : 0.1) + Math.sin(time + t * 7 + arm) * 0.12 * bend, 0);
                    Vec3 piece = next.subtract(previous);
                    float width = (float) (0.75 - 0.45 * t);
                    pose.pushPose();
                    pose.translate(previous.x - camera.x, previous.y - camera.y, previous.z - camera.z);
                    pose.mulPose(Axis.YP.rotation((float) Math.atan2(piece.x, piece.z)));
                    pose.mulPose(Axis.XP.rotation((float) -Math.atan2(piece.y, piece.horizontalDistance())));
                    pose.scale(width, width, (float) piece.length() * 1.08F);
                    segment.render(pose, buffers.getBuffer(type),
                            LevelRenderer.getLightColor(mc.level, BlockPos.containing(next)),
                            OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                    previous = next;
                }
            }
        });
        buffers.endBatch(type);
    }
}
