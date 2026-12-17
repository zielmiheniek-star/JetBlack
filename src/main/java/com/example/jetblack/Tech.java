package com.example.jetblack;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.*;

/** Moce Criosisiana. */
@Mod.EventBusSubscriber(modid = JetBlackMod.MODID)
public class Tech {
    private static final int BEAM_TICKS = 100; // 5 sekund
    private static final List<Bolt> BOLTS = new ArrayList<>();
    private static final Map<UUID, Integer> BEAMS = new HashMap<>();
    private static final Set<UUID> LEFT_HAND = new HashSet<>();
    private static int nextId;

    private static class Bolt {
        final int id = nextId++;
        final UUID owner;
        final Level level;
        final Vec3 velocity;
        Vec3 pos;
        int life = 30;
        Bolt(ServerPlayer player, Vec3 pos, Vec3 velocity) {
            this.owner = player.getUUID();
            this.level = player.level();
            this.pos = pos;
            this.velocity = velocity;
        }
    }

    private static void send(ServerPlayer player, Object packet) {
        Network.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    private static Vec3 aim(ServerPlayer player, double range) {
        Vec3 start = player.getEyePosition();
        return player.level().clip(new ClipContext(start, start.add(player.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    // Z: pojedynczy pocisk, raz z prawej, raz z lewej reki
    static void shoot(ServerPlayer player) {
        boolean left = !LEFT_HAND.remove(player.getUUID());
        if (!left) LEFT_HAND.add(player.getUUID());
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        Vec3 start = player.position().add(0, 1.3, 0)
                .add(right.scale(left ? -0.4 : 0.4)).add(forward.scale(0.5));
        Vec3 velocity = aim(player, 40).subtract(start).normalize().scale(1.6);
        Bolt bolt = new Bolt(player, start, velocity);
        BOLTS.add(bolt);
        send(player, new Network.Shot(bolt.id, start.x, start.y, start.z, velocity.x, velocity.y, velocity.z));
        sound(player, SoundEvents.BLAZE_SHOOT, 1.6F);
    }

    // X: promienie z reaktora i obu rak przez 5 sekund
    static void beam(ServerPlayer player) {
        BEAMS.put(player.getUUID(), BEAM_TICKS);
        send(player, new Network.BeamState(player.getUUID(), BEAM_TICKS));
        sound(player, SoundEvents.BEACON_ACTIVATE, 2.0F);
    }

    // C: duzy wybuch energii
    static void nova(ServerPlayer player) {
        Vec3 center = player.position().add(0, 1, 0);
        for (LivingEntity target : targets(player, new AABB(center, center).inflate(9))) {
            if (target.distanceTo(player) > 9) continue;
            target.hurt(player.damageSources().playerAttack(player), 22.0F);
            target.knockback(2.0, player.getX() - target.getX(), player.getZ() - target.getZ());
            target.hurtMarked = true;
        }
        ServerLevel level = player.serverLevel();
        level.sendParticles(new DustParticleOptions(new Vector3f(0.2F, 1.0F, 0.3F), 2.5F),
                center.x, center.y, center.z, 300, 3.5, 2.0, 3.5, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        send(player, new Network.Nova(center.x, center.y, center.z));
        sound(player, SoundEvents.GENERIC_EXPLODE, 0.7F);
    }

    static void forget(UUID id) {
        BEAMS.remove(id);
        LEFT_HAND.remove(id);
        BOLTS.removeIf(b -> b.owner.equals(id));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        boolean tech = WatchData.form(player) == Forms.CRIOSISIAN && player.isAlive();

        // zmiana trybu gry kasuje latanie, wiec przywracamy
        if (tech && !player.getAbilities().mayfly) WatchData.refreshFlight(player);

        tickBolts(player);

        Integer left = BEAMS.get(player.getUUID());
        if (left == null) return;
        if (!tech || left <= 0) {
            BEAMS.remove(player.getUUID());
            send(player, new Network.BeamState(player.getUUID(), 0));
            return;
        }
        BEAMS.put(player.getUUID(), left - 1);
        if (left % 10 != 0) return;

        Vec3 start = player.getEyePosition();
        Vec3 end = aim(player, 32);
        for (LivingEntity target : targets(player, new AABB(start, end).inflate(1.0))) {
            AABB box = target.getBoundingBox().inflate(0.5);
            if (box.contains(start) || box.clip(start, end).isPresent()) {
                target.hurt(player.damageSources().playerAttack(player), 6.0F);
            }
        }
        sound(player, SoundEvents.BEACON_AMBIENT, 2.0F);
    }

    private static void tickBolts(ServerPlayer player) {
        for (Iterator<Bolt> it = BOLTS.iterator(); it.hasNext(); ) {
            Bolt bolt = it.next();
            if (!bolt.owner.equals(player.getUUID())) continue;
            if (bolt.level != player.level()) {
                it.remove();
                continue;
            }
            Vec3 next = bolt.pos.add(bolt.velocity);
            Vec3 wall = bolt.level.clip(new ClipContext(bolt.pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            boolean done = wall.distanceToSqr(next) > 0.001 || --bolt.life <= 0;
            for (LivingEntity target : targets(player, new AABB(bolt.pos, wall).inflate(1.0))) {
                AABB box = target.getBoundingBox().inflate(0.3);
                if (box.contains(bolt.pos) || box.clip(bolt.pos, wall).isPresent()) {
                    target.hurt(player.damageSources().playerAttack(player), 7.0F);
                    done = true;
                    break;
                }
            }
            bolt.pos = next;
            if (done) {
                it.remove();
                send(player, new Network.ShotEnd(bolt.id));
            }
        }
    }

    private static List<LivingEntity> targets(ServerPlayer player, AABB box) {
        return player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && !(e instanceof Player other && other.isCreative()));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }
}
