package com.example.jetblack;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Plynna zmiana rozmiaru Gigantamaxa i odswiezanie hitboxa. */
@Mod.EventBusSubscriber(modid = JetBlackMod.MODID, value = Dist.CLIENT)
public class GigaClient {
    private static final Map<UUID, float[]> SHOWN = new HashMap<>();
    private static final Map<UUID, Integer> LAST = new HashMap<>();

    static float height(UUID id, float partialTick) {
        float[] s = SHOWN.get(id);
        return s == null ? (float) Giga.HEIGHTS[0] : Mth.lerp(partialTick, s[0], s[1]);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        for (Player player : mc.level.players()) {
            UUID id = player.getUUID();
            boolean on = ClientState.form(id) == Forms.GIGA;
            int key = on ? ClientState.size(id) + 1 : 0;
            Integer previous = LAST.put(id, key);
            if (previous == null || previous != key) player.refreshDimensions();
            if (on) {
                float target = (float) Giga.HEIGHTS[ClientState.size(id)];
                float[] s = SHOWN.computeIfAbsent(id, k -> new float[]{target, target});
                s[0] = s[1];
                s[1] += (target - s[1]) * 0.2F;
            } else {
                SHOWN.remove(id);
            }
        }
    }
}
