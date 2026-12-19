package com.example.jetblack;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = JetBlackMod.MODID)
public class WatchData {
    private static final String WEARING = "jetblack_watch";
    private static final String FORM = "jetblack_form";
    private static final String SELECTED = "jetblack_selected";

    private static final UUID HEALTH = UUID.fromString("7c1f0a52-3b8e-4f3a-9a41-1d2b6c7e8f01");
    private static final UUID DAMAGE = UUID.fromString("7c1f0a52-3b8e-4f3a-9a41-1d2b6c7e8f02");
    private static final UUID SPEED = UUID.fromString("7c1f0a52-3b8e-4f3a-9a41-1d2b6c7e8f04");
    private static final UUID ATTACK_SPEED = UUID.fromString("7c1f0a52-3b8e-4f3a-9a41-1d2b6c7e8f05");
    private static final UUID KNOCKBACK = UUID.fromString("7c1f0a52-3b8e-4f3a-9a41-1d2b6c7e8f03");

    // PERSISTED_NBT_TAG przetrwa smierc i ponowne wejscie do swiata
    static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static boolean wearing(Player player) {
        return data(player).getBoolean(WEARING);
    }

    public static void equip(ServerPlayer player) {
        data(player).putBoolean(WEARING, true);
        sound(player);
        player.displayClientMessage(Component.translatable("message.jetblack.equipped"), false);
        Network.broadcast(player);
    }

    public static int form(Player player) {
        return data(player).getInt(FORM);
    }

    public static void toggle(ServerPlayer player) {
        if (!wearing(player)) return;
        int selected = Math.max(Forms.KWARCOR, data(player).getInt(SELECTED));
        change(player, form(player) == Forms.HUMAN ? selected : Forms.HUMAN);
    }

    public static void select(ServerPlayer player, int form) {
        if (!wearing(player) || form < Forms.HUMAN || form > Forms.GIGA) return;
        if (form != Forms.HUMAN) data(player).putInt(SELECTED, form);
        change(player, form);
    }

    private static void change(ServerPlayer player, int form) {
        if (!player.isAlive() || form(player) == form) return;
        Goo.release(player);
        data(player).putInt(FORM, form);
        applyStats(player);
        if (form == Forms.KWARCOR) player.heal(20.0F);
        if (form == Forms.KAMILOUS) player.heal(30.0F);
        if (form == Forms.CRIOSISIAN) player.heal(20.0F);
        if (form == Forms.GOO) player.heal(10.0F);
        if (form == Forms.GIGA) player.heal(40.0F);
        player.refreshDimensions();
        sound(player);
        Network.broadcast(player);
    }

    static Network.Sync packet(ServerPlayer player) {
        return new Network.Sync(player.getUUID(), wearing(player), form(player),
                data(player).getCompound(Goo.MOB).copy());
    }

    private static void sound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 1.0F, 1.6F);
    }

    private static void applyStats(ServerPlayer player) {
        boolean crystal = form(player) == Forms.KWARCOR;
        boolean fast = form(player) == Forms.FURKOT;
        boolean heavy = form(player) == Forms.KAMILOUS;
        boolean tech = form(player) == Forms.CRIOSISIAN;
        refreshFlight(player);
        Goo.applyStats(player);
        Giga.apply(player);
        AttributeModifier.Operation add = AttributeModifier.Operation.ADDITION;
        modifier(player, Attributes.MAX_HEALTH, HEALTH, heavy ? 30.0 : 20.0, add, crystal || heavy || tech);
        modifier(player, Attributes.ATTACK_DAMAGE, DAMAGE, heavy ? 10.0 : 8.0, add, crystal || heavy || tech);
        modifier(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK, heavy ? 1.0 : 0.8, add, crystal || heavy || tech);
        modifier(player, Attributes.MOVEMENT_SPEED, SPEED, heavy ? -0.15 : 0.8, AttributeModifier.Operation.MULTIPLY_TOTAL, fast || heavy);
        modifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED, 2.0, add, fast);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    // latanie dla Criosisiana; zabieramy tylko to, co sami dalismy
    static void refreshFlight(ServerPlayer player) {
        boolean given = data(player).getBoolean("jetblack_flight");
        if (form(player) == Forms.CRIOSISIAN
                || Goo.flyer(Goo.typeOf(data(player).getCompound(Goo.MOB)))) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                data(player).putBoolean("jetblack_flight", true);
            }
            player.onUpdateAbilities();
        } else if (given) {
            data(player).remove("jetblack_flight");
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    private static void modifier(ServerPlayer player, Attribute attribute, UUID id, double amount,
                                 AttributeModifier.Operation operation, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (on) {
            instance.addTransientModifier(new AttributeModifier(id, "Astrolit", amount, operation));
        }
    }

    private static void refresh(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            applyStats(serverPlayer);
            Network.broadcast(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) { refresh(event.getEntity()); }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) { refresh(event.getEntity()); }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) { refresh(event.getEntity()); }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            Network.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> viewer), packet(target));
            Network.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> viewer),
                    new Network.Size(target.getUUID(), Giga.stage(target)));
        }
    }
}
