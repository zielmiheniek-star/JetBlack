package com.example.jetblack;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Moce Kamilousa. */
@Mod.EventBusSubscriber(modid = JetBlackMod.MODID)
public class Gravity {
    private static final ParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.15F, 0.55F, 1.0F), 1.8F);
    private static final ParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.08F, 0.08F), 2.5F);
    private static final Map<UUID, Well> WELLS = new HashMap<>();

    // przyciaganie trwa 2 s, a punkt pamietany jest 5 s na combo z wybuchem
    private record Well(ServerLevel level, Vec3 center, long start) {}

    static void forget(UUID id) { WELLS.remove(id); }

    // punkt, na ktory patrzy gracz (albo koniec zasiegu)
    private static Vec3 aim(ServerPlayer player, double range) {
        Vec3 start = player.getEyePosition();
        return player.level().clip(new ClipContext(start, start.add(player.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    static void pull(ServerPlayer player) {
        Vec3 center = aim(player, 14).add(0, 1, 0);
        WELLS.put(player.getUUID(), new Well(player.serverLevel(), center, player.level().getGameTime()));
        sound(player, center, SoundEvents.BEACON_AMBIENT, 2.0F);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Well well = WELLS.get(player.getUUID());
        if (well == null) return;
        long age = well.level().getGameTime() - well.start();
        if (age > 100 || well.level() != player.level() || WatchData.form(player) != Forms.KAMILOUS) {
            WELLS.remove(player.getUUID());
            return;
        }
        if (age > 40) return;

        Vec3 c = well.center();
        for (LivingEntity target : targets(player, c, 9)) {
            Vec3 way = c.subtract(target.position().add(0, target.getBbHeight() / 2, 0));
            double speed = Math.min(0.6, way.length() * 0.25);
            target.setDeltaMovement(way.normalize().scale(speed));
            target.hurtMarked = true;
            target.fallDistance = 0;
        }
        // niebieska kurczaca sie kula
        double radius = 3.0 - (age % 10) * 0.28;
        for (int i = 0; i < 20; i++) {
            Vec3 dir = new Vec3(player.getRandom().nextGaussian(), player.getRandom().nextGaussian(),
                    player.getRandom().nextGaussian()).normalize().scale(radius);
            well.level().sendParticles(BLUE, c.x + dir.x, c.y + dir.y, c.z + dir.z, 1, 0, 0, 0, 0);
        }
    }

    // czerwony wybuch; po przyciaganiu (combo) jest silniejszy
    static void burst(ServerPlayer player) {
        Well well = WELLS.remove(player.getUUID());
        boolean combo = well != null && well.level() == player.level();
        Vec3 c = combo ? well.center() : aim(player, 14);
        for (LivingEntity target : targets(player, c, 6)) {
            target.hurt(player.damageSources().playerAttack(player), combo ? 18.0F : 9.0F);
            Vec3 away = target.position().subtract(c).normalize().scale(1.2);
            target.setDeltaMovement(away.x, 0.6, away.z);
            target.hurtMarked = true;
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(RED, c.x, c.y, c.z, combo ? 400 : 150, 2.0, 1.5, 2.0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        sound(player, c, SoundEvents.GENERIC_EXPLODE, 0.8F);
    }

    // laser z niebieskiego znaku na klacie
    static void beam(ServerPlayer player) {
        Vec3 forward = Vec3.directionFromRotation(0, player.yBodyRot);
        Vec3 chest = player.position().add(forward.scale(1.1)).add(0, 2.3, 0);
        Vec3 target = aim(player, 32);
        Vec3 way = target.subtract(chest);
        double length = way.length();
        Vec3 dir = way.normalize();
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(chest, target).inflate(1.0), e -> valid(player, e))) {
            AABB box = entity.getBoundingBox().inflate(0.4);
            if (box.contains(chest) || box.clip(chest, chest.add(dir.scale(length + 0.5))).isPresent()) {
                entity.hurt(player.damageSources().playerAttack(player), 16.0F);
                entity.knockback(1.0, -dir.x, -dir.z);
                entity.hurtMarked = true;
            }
        }
        Network.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new Network.Beam(chest.x, chest.y, chest.z, target.x, target.y, target.z));
        sound(player, chest, SoundEvents.WARDEN_SONIC_BOOM, 1.3F);
    }

    private static boolean valid(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && !e.isSpectator()
                && !(e instanceof Player other && other.isCreative());
    }

    private static List<LivingEntity> targets(ServerPlayer player, Vec3 center, double radius) {
        return player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius),
                e -> valid(player, e) && e.position().distanceTo(center) <= radius);
    }

    private static void sound(ServerPlayer player, Vec3 at, net.minecraft.sounds.SoundEvent sound, float pitch) {
        player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
