package com.example.jetblack;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Gigantamax: tytan o zmiennym rozmiarze (klawisz Y). */
@Mod.EventBusSubscriber(modid = JetBlackMod.MODID)
public class Giga {
    /** Wysokosci w blokach: Y przelacza po kolei i wraca na poczatek. */
    static final double[] HEIGHTS = {15.0, 7.0, 1.8};
    private static final String SIZE = "jetblack_size";
    private static final UUID[] IDS = new UUID[7];
    static {
        for (int i = 0; i < IDS.length; i++) IDS[i] = UUID.fromString("5b7e1d20-77cc-4e19-9a05-00000000000" + i);
    }
    private static final Map<UUID, Long> LEAPS = new HashMap<>();

    static int stage(Player player) {
        return Math.min(HEIGHTS.length - 1, Math.max(0, WatchData.data(player).getInt(SIZE)));
    }

    static void forget(UUID id) { LEAPS.remove(id); }

    // ---------- rozmiar ----------

    static void cycle(ServerPlayer player) {
        if (WatchData.form(player) != Forms.GIGA || !player.isAlive()) return;
        WatchData.data(player).putInt(SIZE, (stage(player) + 1) % HEIGHTS.length);
        apply(player);
        player.serverLevel().sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.2, player.getZ(),
                40, HEIGHTS[stage(player)] * 0.2, 0.3, HEIGHTS[stage(player)] * 0.2, 0.05);
        sound(player, SoundEvents.WARDEN_EMERGE, 1.0F);
        Network.broadcast(player);
    }

    /** Cechy zalezne od rozmiaru; poza ta forma wszystko jest zdejmowane. */
    static void apply(ServerPlayer player) {
        boolean on = WatchData.form(player) == Forms.GIGA;
        double h = HEIGHTS[stage(player)];
        double s = h / 15.0;
        AttributeModifier.Operation add = AttributeModifier.Operation.ADDITION;
        set(player, Attributes.MAX_HEALTH, IDS[0], 10 + 70 * s, add, on);
        set(player, Attributes.ATTACK_DAMAGE, IDS[1], 3 + 10 * s, add, on);
        set(player, Attributes.KNOCKBACK_RESISTANCE, IDS[2], 1.0, add, on);
        set(player, Attributes.MOVEMENT_SPEED, IDS[3], 0.6 * s, AttributeModifier.Operation.MULTIPLY_TOTAL, on);
        set(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), IDS[4], Math.min(h * 0.3, 4.0), add, on);
        set(player, ForgeMod.BLOCK_REACH.get(), IDS[5], h * 0.7, add, on);
        set(player, ForgeMod.ENTITY_REACH.get(), IDS[6], h * 0.7, add, on);
        player.refreshDimensions();
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void set(ServerPlayer player, Attribute attribute, UUID id, double amount,
                            AttributeModifier.Operation operation, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (on) instance.addTransientModifier(new AttributeModifier(id, "Gigantamax", amount, operation));
    }

    // ---------- ataki ----------

    // Z: miażdżący tupnięcie
    static void stomp(ServerPlayer player) {
        double h = HEIGHTS[stage(player)];
        double radius = h * 0.5 + 3;
        for (LivingEntity target : around(player, radius)) {
            target.hurt(player.damageSources().playerAttack(player), (float) (8 + h));
            target.setDeltaMovement(target.getDeltaMovement().add(0, 0.9, 0));
            target.hurtMarked = true;
        }
        ring(player, radius);
        sound(player, SoundEvents.GENERIC_EXPLODE, 0.6F);
    }

    // X: laser z oczu
    static void eyeBeam(ServerPlayer player) {
        double h = HEIGHTS[stage(player)];
        Vec3 look = player.getLookAngle();
        Vec3 start = player.getEyePosition().add(look.scale(h * 0.09));
        Vec3 end = player.level().clip(new ClipContext(start, start.add(look.scale(64)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(start, end).inflate(1.5), e -> valid(player, e))) {
            AABB box = target.getBoundingBox().inflate(0.6);
            if (box.contains(start) || box.clip(start, end).isPresent()) {
                target.hurt(player.damageSources().playerAttack(player), (float) (10 + h));
                target.setSecondsOnFire(4);
            }
        }
        Network.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new Network.Beam(start.x, start.y, start.z, end.x, end.y, end.z));
        sound(player, SoundEvents.WARDEN_SONIC_BOOM, 0.7F);
    }

    // C: skok, a po wyladowaniu wielkie uderzenie
    static void leap(ServerPlayer player) {
        double s = HEIGHTS[stage(player)] / 15.0;
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        player.setDeltaMovement(flat.x * (0.6 + 0.7 * s), 0.7 + 0.8 * s, flat.z * (0.6 + 0.7 * s));
        player.hurtMarked = true;
        LEAPS.put(player.getUUID(), player.level().getGameTime());
        sound(player, SoundEvents.RAVAGER_ROAR, 0.6F);
    }

    private static void slam(ServerPlayer player) {
        double h = HEIGHTS[stage(player)];
        double radius = h * 0.8 + 4;
        for (LivingEntity target : around(player, radius)) {
            target.hurt(player.damageSources().playerAttack(player), (float) (12 + h * 1.2));
            Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(1.0);
            target.setDeltaMovement(away.x, 0.8, away.z);
            target.hurtMarked = true;
        }
        ring(player, radius);
        player.serverLevel().sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 0.5,
                player.getZ(), 1, 0, 0, 0, 0);
        sound(player, SoundEvents.GENERIC_EXPLODE, 0.5F);
    }

    private static boolean valid(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player other && other.isCreative());
    }

    private static List<LivingEntity> around(ServerPlayer player, double radius) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 3, radius),
                e -> valid(player, e) && Math.hypot(e.getX() - player.getX(), e.getZ() - player.getZ()) <= radius);
    }

    private static void ring(ServerPlayer player, double radius) {
        ServerLevel level = player.serverLevel();
        ParticleOptions rock = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState());
        int count = (int) Math.min(100, 24 + radius * 3);
        for (double r = 2; r <= radius; r += Math.max(2, radius / 5)) {
            for (int i = 0; i < count; i++) {
                double a = i * 2 * Math.PI / count;
                level.sendParticles(rock, player.getX() + Math.cos(a) * r, player.getY() + 0.2,
                        player.getZ() + Math.sin(a) * r, 2, 0.2, 0.3, 0.2, 0.05);
            }
        }
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 2.0F, pitch);
    }

    // ---------- zdarzenia ----------

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Long start = LEAPS.get(player.getUUID());
        if (start == null) return;
        long age = player.level().getGameTime() - start;
        if (WatchData.form(player) != Forms.GIGA || !player.isAlive() || age > 200) {
            LEAPS.remove(player.getUUID());
        } else if (age > 5 && player.onGround()) {
            LEAPS.remove(player.getUUID());
            slam(player);
        }
    }

    // tytan nie dusi sie w scianach po zmianie rozmiaru
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && WatchData.form(player) == Forms.GIGA
                && event.getSource().is(DamageTypes.IN_WALL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player) || !player.isAddedToWorld()) return;
        UUID id = player.getUUID();
        boolean client = player.level().isClientSide;
        if ((client ? ClientState.form(id) : WatchData.form(player)) != Forms.GIGA) return;
        double h = HEIGHTS[client ? ClientState.size(id) : stage(player)];
        event.setNewSize(EntityDimensions.scalable((float) (h * 0.33), (float) h));
        event.setNewEyeHeight((float) (h * 0.8));
    }
}
