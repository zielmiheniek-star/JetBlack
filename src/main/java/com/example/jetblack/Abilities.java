package com.example.jetblack;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = JetBlackMod.MODID)
public class Abilities {
    private static final Map<UUID, long[][]> READY = new HashMap<>();
    private static final ParticleOptions CRYSTAL = new DustParticleOptions(new Vector3f(0.65F, 0.45F, 0.95F), 1.3F);

    public static void use(ServerPlayer player, int slot) {
        int form = WatchData.form(player);
        if (form == Forms.HUMAN || slot < 0 || slot > 2 || !player.isAlive() || player.isSpectator()) return;

        long now = player.level().getGameTime();
        long[][] ready = READY.computeIfAbsent(player.getUUID(), id -> new long[Forms.COUNT][3]);
        if (now < ready[form][slot]) return;
        if (form == Forms.GOO) {
            // czas odnowienia tylko wtedy, gdy ruch sie udal
            int ticks = Goo.use(player, slot);
            if (ticks > 0) {
                ready[form][slot] = now + ticks;
                Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new Network.Cooldown(form, slot, ticks));
            }
            return;
        }
        ready[form][slot] = now + Forms.COOLDOWNS[form][slot];
        Network.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Network.Cooldown(form, slot, Forms.COOLDOWNS[form][slot]));

        if (form == Forms.KWARCOR) {
            if (slot == 0) shards(player);
            else if (slot == 1) slam(player);
            else shield(player);
        } else if (form == Forms.KAMILOUS) {
            if (slot == 0) Gravity.pull(player);
            else if (slot == 1) Gravity.burst(player);
            else Gravity.beam(player);
        } else if (form == Forms.GIGA) {
            if (slot == 0) Giga.stomp(player);
            else if (slot == 1) Giga.eyeBeam(player);
            else Giga.leap(player);
        } else if (form == Forms.CRIOSISIAN) {
            if (slot == 0) Tech.shoot(player);
            else if (slot == 1) Tech.beam(player);
            else Tech.nova(player);
        } else {
            if (slot == 0) dash(player);
            else if (slot == 1) whirlwind(player);
            else boost(player);
        }
    }

    // Z: trzy kryształowe odłamki
    private static void shards(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (float angle : new float[]{-6, 0, 6}) {
            Vec3 direction = Vec3.directionFromRotation(player.getXRot(), player.getYRot() + angle);
            Vec3 start = player.getEyePosition();
            Vec3 end = level.clip(new ClipContext(start, start.add(direction.scale(20)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            double length = start.distanceTo(end);
            for (double d = 1.0; d <= length; d += 0.5) {
                Vec3 point = start.add(direction.scale(d));
                level.sendParticles(CRYSTAL, point.x, point.y, point.z, 1, 0, 0, 0, 0);
                List<LivingEntity> hit = targets(player, new AABB(point, point).inflate(0.5));
                if (!hit.isEmpty()) {
                    hit.get(0).hurt(player.damageSources().playerAttack(player), 6.0F);
                    break;
                }
            }
        }
        sound(player, SoundEvents.AMETHYST_BLOCK_BREAK);
    }

    // X: uderzenie w ziemię, kryształowa fala
    private static void slam(ServerPlayer player) {
        ParticleOptions debris = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState());
        for (int radius = 2; radius <= 6; radius += 2) {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                player.serverLevel().sendParticles(debris, player.getX() + Math.cos(a) * radius,
                        player.getY() + 0.2, player.getZ() + Math.sin(a) * radius, 4, 0.2, 0.3, 0.2, 0.1);
            }
        }
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(6, 2, 6))) {
            target.hurt(player.damageSources().playerAttack(player), 10.0F);
            target.setDeltaMovement(target.getDeltaMovement().add(0, 0.8, 0));
            target.hurtMarked = true;
        }
        sound(player, SoundEvents.GENERIC_EXPLODE);
    }

    // C: kryształowa tarcza
    private static void shield(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 2));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1));
        player.serverLevel().sendParticles(CRYSTAL, player.getX(), player.getY() + 1.2, player.getZ(),
                80, 0.8, 1.0, 0.8, 0);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME);
    }

    // Z: zryw do przodu
    private static void dash(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        for (LivingEntity target : targets(player,
                player.getBoundingBox().expandTowards(flat.scale(7)).inflate(0.8))) {
            target.hurt(player.damageSources().playerAttack(player), 6.0F);
        }
        player.setDeltaMovement(flat.x * 2.5, 0.35, flat.z * 2.5);
        player.hurtMarked = true;
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1, player.getZ(),
                20, 0.3, 0.5, 0.3, 0.05);
        sound(player, SoundEvents.PHANTOM_FLAP);
    }

    // X: wir powietrza odpychający wrogów
    private static void whirlwind(ServerPlayer player) {
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(4, 1, 4))) {
            target.hurt(player.damageSources().playerAttack(player), 5.0F);
            target.knockback(1.5, player.getX() - target.getX(), player.getZ() - target.getZ());
            target.hurtMarked = true;
        }
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 10;
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX() + Math.cos(a) * 2.5,
                    player.getY() + i * 0.05, player.getZ() + Math.sin(a) * 2.5, 1, 0, 0, 0, 0);
        }
        sound(player, SoundEvents.PHANTOM_SWOOP);
    }

    // C: turbo
    private static void boost(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 160, 2));
        sound(player, SoundEvents.BEACON_POWER_SELECT);
    }

    private static List<LivingEntity> targets(ServerPlayer player, AABB box) {
        return player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator());
    }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // kosmici nie dostają obrażeń od upadku
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && WatchData.form(player) != Forms.HUMAN
                && !Goo.takesFallDamage(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        READY.remove(event.getEntity().getUUID());
        Gravity.forget(event.getEntity().getUUID());
        Tech.forget(event.getEntity().getUUID());
        Goo.forget(event.getEntity().getUUID());
        Giga.forget(event.getEntity().getUUID());
    }
}
