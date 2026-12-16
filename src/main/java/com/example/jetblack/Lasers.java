package com.example.jetblack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Rysuje model lasera od klaty do celu. */
public class Lasers {
    static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(JetBlackMod.MODID, "laser"), "main");
    private static final ResourceLocation OUTER =
            new ResourceLocation(JetBlackMod.MODID, "textures/entity/laser.png");
    private static final ResourceLocation CORE =
            new ResourceLocation(JetBlackMod.MODID, "textures/entity/laser_core.png");
    private static final List<Laser> ACTIVE = new ArrayList<>();

    private static class Laser {
        final Vec3 start, end;
        int ticks = 12;
        Laser(Vec3 start, Vec3 end) { this.start = start; this.end = end; }
    }

    // tylko zapis danych, bez klas klienta, bo wywolywane z pakietu
    static void add(Network.Beam b) {
        ACTIVE.add(new Laser(new Vec3(b.x1(), b.y1(), b.z1()), new Vec3(b.x2(), b.y2(), b.z2())));
    }

    static void clear() { ACTIVE.clear(); }

    @Mod.EventBusSubscriber(modid = JetBlackMod.MODID, value = Dist.CLIENT)
    public static class Render {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END && !Minecraft.getInstance().isPaused()) {
                ACTIVE.removeIf(l -> --l.ticks <= 0);
            }
        }

        @SubscribeEvent
        public static void render(RenderLevelStageEvent event) {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            ModelPart model = mc.getEntityModels().bakeLayer(LAYER);
            Vec3 camera = event.getCamera().getPosition();
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            RenderType outer = RenderType.entityTranslucentEmissive(OUTER);
            RenderType core = RenderType.entityTranslucentEmissive(CORE);
            PoseStack pose = event.getPoseStack();

            for (Laser laser : ACTIVE) {
                Vec3 way = laser.end.subtract(laser.start);
                float width = Math.min(1.0F, laser.ticks / 6.0F) * 1.3F;
                pose.pushPose();
                pose.translate(laser.start.x - camera.x, laser.start.y - camera.y, laser.start.z - camera.z);
                pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
                pose.mulPose(Axis.XP.rotation((float) -Math.atan2(way.y, way.horizontalDistance())));
                // model ma dlugosc 1 bloku, wiec skala Z = dlugosc promienia
                pose.scale(width, width, (float) way.length());
                model.getChild("core").render(pose, buffers.getBuffer(core), 0xF000F0, OverlayTexture.NO_OVERLAY);
                model.getChild("outer").render(pose, buffers.getBuffer(outer), 0xF000F0, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            buffers.endBatch(core);
            buffers.endBatch(outer);
        }
    }
}
