package com.example.jetblack;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;

/** Moce Goolocesapiena: macki i wchodzenie w moby. */
@Mod.EventBusSubscriber(modid = JetBlackMod.MODID)
public class Goo {
    static final String MOB = "jetblack_mob";
    private static final String OLD_HEALTH = "jetblack_hp";
    private static final Set<EntityType<?>> FLYERS = Set.of(EntityType.BAT, EntityType.BEE, EntityType.PARROT,
            EntityType.PHANTOM, EntityType.GHAST, EntityType.BLAZE, EntityType.VEX, EntityType.ALLAY, EntityType.WITHER,
            EntityType.ENDER_DRAGON);
    private static final String DRAGON_ID = "jetblack_dragon";
    private static final Set<EntityType<?>> SOFT_LANDING = Set.of(EntityType.CHICKEN, EntityType.IRON_GOLEM,
            EntityType.SLIME, EntityType.MAGMA_CUBE, EntityType.CAT, EntityType.OCELOT, EntityType.SNOW_GOLEM);
    private static final Set<EntityType<?>> SUN_PROOF = Set.of(EntityType.HUSK, EntityType.WITHER,
            EntityType.WITHER_SKELETON, EntityType.ZOMBIFIED_PIGLIN, EntityType.ZOGLIN,
            EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE);
    private static final UUID[] IDS = new UUID[5];
    static {
        for (int i = 0; i < IDS.length; i++) IDS[i] = UUID.fromString("9a2e4c10-55aa-4b7d-8c31-00000000000" + i);
    }

    private record Grab(LivingEntity target, long until) {}

    private static final Map<UUID, Grab> GRABS = new HashMap<>();

    /** Zwraca czas odnowienia w tickach albo 0, gdy nic sie nie stalo. */
    static int use(ServerPlayer player, int slot) {
        if (possessing(player)) {
            if (slot == 0) return mobPower(player);
            if (slot == 2) { release(player); return 40; }
            return 0;
        }
        if (slot == 0) return grab(player);
        if (slot == 1) return slam(player);
        return possess(player);
    }

    static boolean possessing(Player player) {
        return WatchData.data(player).contains(MOB);
    }

    static EntityType<?> typeOf(CompoundTag mob) {
        return mob == null || mob.isEmpty() ? null : EntityType.byString(mob.getString("id")).orElse(null);
    }

    static boolean flyer(EntityType<?> type) { return type != null && FLYERS.contains(type); }

    // smok jest ogromny, wiec sprawdzamy kazda jego czesc, z wiekszej odleglosci
    private static EnderDragon dragonInSight(ServerPlayer player) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(20));
        for (EnderDragon dragon : player.level().getEntitiesOfClass(EnderDragon.class,
                player.getBoundingBox().inflate(32))) {
            for (var part : dragon.getParts()) {
                AABB box = part.getBoundingBox().inflate(0.5);
                if (box.contains(start) || box.clip(start, end).isPresent()) return dragon;
            }
        }
        return null;
    }

    private static LivingEntity lookingAt(ServerPlayer player, double range) {
        Vec3 start = player.getEyePosition();
        Vec3 end = player.level().clip(new ClipContext(start, start.add(player.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        return targets(player, new AABB(start, end).inflate(1.0)).stream()
                .filter(e -> e.getBoundingBox().inflate(0.6).clip(start, end).isPresent()
                        || e.getBoundingBox().contains(start))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .orElse(null);
    }

    private static List<LivingEntity> targets(ServerPlayer player, AABB box) {
        return player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && !(e instanceof Player other && other.isCreative()));
    }

    // ---------- macki ----------

    private static int grab(ServerPlayer player) {
        if (GRABS.containsKey(player.getUUID())) return 0;
        LivingEntity target = lookingAt(player, 8);
        if (target == null || target instanceof EnderDragon) return 0;
        target.stopRiding();
        GRABS.put(player.getUUID(), new Grab(target, player.level().getGameTime() + 100));
        showGrab(player, target.getId());
        sound(player, SoundEvents.SLIME_ATTACK);
        return 40;
    }

    private static void showGrab(ServerPlayer player, int targetId) {
        Network.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new Network.Tentacle(player.getUUID(), targetId));
    }

    private static LivingEntity letGo(ServerPlayer player) {
        Grab grab = GRABS.remove(player.getUUID());
        if (grab == null) return null;
        showGrab(player, -1);
        return grab.target().isAlive() && grab.target().level() == player.level() ? grab.target() : null;
    }

    // lewy przycisk myszy podczas trzymania
    static void throwTarget(ServerPlayer player) {
        LivingEntity target = letGo(player);
        if (target == null) return;
        target.hurt(player.damageSources().playerAttack(player), 8.0F);
        target.setDeltaMovement(player.getLookAngle().scale(2.2).add(0, 0.4, 0));
        target.hurtMarked = true;
        sound(player, SoundEvents.SLIME_JUMP);
    }

    // combo: uderzenie trzymanym celem o ziemie
    private static int slam(ServerPlayer player) {
        LivingEntity target = letGo(player);
        if (target == null) return 0;
        Vec3 from = target.position();
        Vec3 ground = player.level().clip(new ClipContext(from.add(0, 0.5, 0), from.add(0, -8, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        target.teleportTo(ground.x, ground.y, ground.z);
        target.hurt(player.damageSources().playerAttack(player), 16.0F);
        for (LivingEntity near : targets(player, new AABB(ground, ground).inflate(3))) {
            if (near != target) near.hurt(player.damageSources().playerAttack(player), 7.0F);
        }
        player.serverLevel().sendParticles(ParticleTypes.ITEM_SLIME, ground.x, ground.y + 0.2, ground.z,
                80, 1.5, 0.3, 1.5, 0.2);
        player.serverLevel().sendParticles(ParticleTypes.EXPLOSION, ground.x, ground.y + 0.5, ground.z,
                3, 0.5, 0.2, 0.5, 0);
        sound(player, SoundEvents.GENERIC_EXPLODE);
        return 20;
    }

    // ---------- wchodzenie w moba ----------

    private static int possess(ServerPlayer player) {
        EnderDragon dragon = dragonInSight(player);
        LivingEntity target = dragon != null ? dragon : lookingAt(player, 8);
        if (!(target instanceof Mob mob) || mob.getHealth() <= 0) return 0;
        // smoka da sie przejac tylko, gdy jest mocno oslabiony
        if (mob instanceof EnderDragon && mob.getHealth() > mob.getMaxHealth() * 0.25F) {
            player.displayClientMessage(Component.translatable("message.jetblack.dragon_too_strong",
                    (int) Math.ceil(mob.getHealth()), (int) (mob.getMaxHealth() * 0.25F)), true);
            return 0;
        }
        letGo(player);
        mob.stopRiding();
        mob.ejectPassengers();
        CompoundTag saved = new CompoundTag();
        if (!mob.saveAsPassenger(saved)) return 0;
        if (mob instanceof EnderDragon) WatchData.data(player).putUUID(DRAGON_ID, mob.getUUID());
        saved.remove("UUID");
        saved.remove("Passengers");
        CompoundTag data = WatchData.data(player);
        data.put(MOB, saved);
        data.putFloat(OLD_HEALTH, player.getHealth());
        float health = mob.getHealth();
        Vec3 pos = mob.position();
        mob.discard();
        // do smoka nie przenosimy gracza, bo wisi wysoko w powietrzu
        if (!(mob instanceof EnderDragon)) player.teleportTo(pos.x, pos.y, pos.z);
        changed(player);
        player.setHealth(Math.min(health, player.getMaxHealth()));
        sound(player, SoundEvents.SLIME_SQUISH);
        return 40;
    }

    /** Wyjscie z moba - mob wraca do swiata. */
    static void release(ServerPlayer player) {
        CompoundTag data = WatchData.data(player);
        if (!data.contains(MOB)) return;
        CompoundTag saved = data.getCompound(MOB).copy();
        float health = Math.max(1.0F, player.getHealth());
        float old = data.getFloat(OLD_HEALTH);
        data.remove(MOB);
        data.remove(OLD_HEALTH);
        UUID dragonId = data.hasUUID(DRAGON_ID) ? data.getUUID(DRAGON_ID) : null;
        data.remove(DRAGON_ID);
        EntityType.create(saved, player.level()).ifPresent(entity -> {
            entity.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
            if (entity instanceof Mob mob) {
                mob.setHealth(Math.min(health, mob.getMaxHealth()));
                mob.setPersistenceRequired();
                mob.clearFire();
            }
            if (entity instanceof EnderDragon dragon && dragonId != null) {
                dragon.setUUID(dragonId);
                EndDragonFight fight = player.serverLevel().getDragonFight();
                if (fight != null) dragon.setDragonFight(fight);
                dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            }
            player.level().addFreshEntity(entity);
        });
        changed(player);
        if (player.isAlive()) player.setHealth(Math.max(1.0F, Math.min(old, player.getMaxHealth())));
        sound(player, SoundEvents.SLIME_SQUISH);
    }

    private static void changed(ServerPlayer player) {
        applyStats(player);
        WatchData.refreshFlight(player);
        player.refreshDimensions();
        Network.broadcast(player);
    }

    static void applyStats(ServerPlayer player) {
        double health = 0, damage = 0, speed = 0, armor = 0, knockback = 0;
        if (WatchData.form(player) == Forms.GOO) {
            health = 10;
            EntityType<?> type = typeOf(WatchData.data(player).getCompound(MOB));
            if (type != null && type.create(player.level()) instanceof LivingEntity mob) {
                health = value(mob, Attributes.MAX_HEALTH, 20) - 20;
                damage = value(mob, Attributes.ATTACK_DAMAGE, 1) - 1;
                speed = Math.max(-0.4, Math.min(0.4, value(mob, Attributes.MOVEMENT_SPEED, 0.25) / 0.25 - 1));
                armor = value(mob, Attributes.ARMOR, 0);
                knockback = value(mob, Attributes.KNOCKBACK_RESISTANCE, 0);
                if (type == EntityType.ENDER_DRAGON) damage = 10;
            }
        }
        set(player, Attributes.MAX_HEALTH, IDS[0], health, AttributeModifier.Operation.ADDITION);
        set(player, Attributes.ATTACK_DAMAGE, IDS[1], damage, AttributeModifier.Operation.ADDITION);
        set(player, Attributes.MOVEMENT_SPEED, IDS[2], speed, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(player, Attributes.ARMOR, IDS[3], armor, AttributeModifier.Operation.ADDITION);
        set(player, Attributes.KNOCKBACK_RESISTANCE, IDS[4], knockback, AttributeModifier.Operation.ADDITION);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static double value(LivingEntity mob, Attribute attribute, double fallback) {
        AttributeInstance instance = mob.getAttribute(attribute);
        return instance == null ? fallback : instance.getValue();
    }

    private static void set(ServerPlayer player, Attribute attribute, UUID id, double amount,
                            AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, "Goo", amount, operation));
    }

    private static int mobPower(ServerPlayer player) {
        EntityType<?> type = typeOf(WatchData.data(player).getCompound(MOB));
        if (type == null) return 0;
        Level level = player.level();
        Vec3 look = player.getLookAngle();
        Vec3 from = player.getEyePosition().add(look.scale(1.2));
        Entity shot = null;
        SoundEvent sound = SoundEvents.BLAZE_SHOOT;
        if (type == EntityType.SKELETON || type == EntityType.STRAY || type == EntityType.PILLAGER
                || type == EntityType.PIGLIN) {
            Arrow arrow = new Arrow(level, player);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 3.0F, 1.0F);
            level.addFreshEntity(arrow);
            sound = SoundEvents.SKELETON_SHOOT;
        } else if (type == EntityType.SNOW_GOLEM) {
            Snowball ball = new Snowball(level, player);
            ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.8F, 1.0F);
            level.addFreshEntity(ball);
            sound = SoundEvents.SNOW_GOLEM_SHOOT;
        } else if (type == EntityType.BLAZE) {
            shot = new SmallFireball(level, player, look.x, look.y, look.z);
        } else if (type == EntityType.GHAST) {
            shot = new LargeFireball(level, player, look.x, look.y, look.z, 1);
            sound = SoundEvents.GHAST_SHOOT;
        } else if (type == EntityType.WITHER) {
            shot = new WitherSkull(level, player, look.x, look.y, look.z);
            sound = SoundEvents.WITHER_SHOOT;
        } else if (type == EntityType.ENDER_DRAGON) {
            shot = new DragonFireball(level, player, look.x, look.y, look.z);
            sound = SoundEvents.ENDER_DRAGON_SHOOT;
        } else if (type == EntityType.CREEPER) {
            level.explode(player, player.getX(), player.getY() + 0.5, player.getZ(), 3.5F,
                    Level.ExplosionInteraction.NONE);
            return 200;
        } else if (type == EntityType.ENDERMAN) {
            Vec3 to = level.clip(new ClipContext(player.getEyePosition(),
                    player.getEyePosition().add(look.scale(32)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation()
                    .subtract(look.scale(1.0));
            player.teleportTo(to.x, to.y, to.z);
            sound = SoundEvents.ENDERMAN_TELEPORT;
        } else if (type == EntityType.WARDEN) {
            for (double d = 1; d <= 15; d += 1) {
                Vec3 p = player.getEyePosition().add(look.scale(d));
                player.serverLevel().sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            Vec3 end = player.getEyePosition().add(look.scale(15));
            for (LivingEntity e : targets(player, new AABB(player.getEyePosition(), end).inflate(1))) {
                if (e.getBoundingBox().inflate(0.5).clip(player.getEyePosition(), end).isPresent()) {
                    e.hurt(player.damageSources().sonicBoom(player), 15.0F);
                }
            }
            sound = SoundEvents.WARDEN_SONIC_BOOM;
        } else {
            // pozostale moby: skok na cel
            player.setDeltaMovement(look.x * 1.2, 0.6, look.z * 1.2);
            player.hurtMarked = true;
            sound = SoundEvents.SLIME_JUMP;
        }
        if (shot != null) {
            shot.setPos(from.x, from.y, from.z);
            level.addFreshEntity(shot);
        }
        sound(player, sound);
        return 40;
    }

    // ---------- cechy i slabosci ----------

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        boolean goo = WatchData.form(player) == Forms.GOO && player.isAlive();

        Grab grab = GRABS.get(player.getUUID());
        if (grab != null) {
            LivingEntity target = grab.target();
            if (!goo || !target.isAlive() || target.level() != player.level()
                    || player.level().getGameTime() > grab.until()) {
                letGo(player);
            } else {
                Vec3 look = player.getLookAngle();
                Vec3 hold = player.getEyePosition().add(look.scale(2.8)).add(0, -0.5, 0);
                // nie wciagamy celu w sciane
                hold = player.level().clip(new ClipContext(player.getEyePosition(), hold,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
                target.teleportTo(hold.x, hold.y, hold.z);
                target.setDeltaMovement(Vec3.ZERO);
                target.hurtMarked = true;
                target.fallDistance = 0;
            }
        }

        if (!goo || !possessing(player)) return;
        CompoundTag saved = WatchData.data(player).getCompound(MOB);
        EntityType<?> type = typeOf(saved);
        if (type == null || !(type.create(player.level()) instanceof LivingEntity mob)) return;
        if (flyer(type) && !player.getAbilities().mayfly) WatchData.refreshFlight(player);
        // walka ze smokiem musi go "widziec", inaczej gra stworzy nowego po minucie
        CompoundTag own = WatchData.data(player);
        EndDragonFight fight = player.serverLevel().getDragonFight();
        if (fight != null && own.hasUUID(DRAGON_ID) && player.tickCount % 20 == 0
                && mob instanceof EnderDragon stand) {
            stand.setUUID(own.getUUID(DRAGON_ID));
            stand.setHealth(Math.max(1.0F, player.getHealth()));
            fight.updateDragon(stand);
        }
        if (mob.fireImmune()) player.clearFire();
        if (mob.canBreatheUnderwater()) player.setAirSupply(player.getMaxAirSupply());
        if (player.tickCount % 20 != 0 || player.isCreative() || player.isSpectator()) return;

        Level level = player.level();
        if (mob.getMobType() == MobType.UNDEAD && !SUN_PROOF.contains(type) && level.isDay() && !level.isRaining()
                && !player.isInWater() && level.canSeeSky(player.blockPosition().above())
                && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            player.setSecondsOnFire(4);
        }
        if (mob.isSensitiveToWater() && player.isInWaterRainOrBubble()) {
            player.hurt(player.damageSources().drown(), 2.0F);
        }
        if (mob.getMobType() == MobType.WATER && !player.isInWaterRainOrBubble()
                && type != EntityType.TURTLE && type != EntityType.AXOLOTL) {
            player.hurt(player.damageSources().dryOut(), 2.0F);
        }
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getSource().is(DamageTypeTags.IS_FIRE)) return;
        EntityType<?> type = typeOf(WatchData.data(player).getCompound(MOB));
        if (type != null && type.fireImmune()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && possessing(player)) release(player);
    }

    static boolean takesFallDamage(ServerPlayer player) {
        EntityType<?> type = typeOf(WatchData.data(player).getCompound(MOB));
        return type != null && !flyer(type) && !SOFT_LANDING.contains(type);
    }

    // hitbox jak u moba (bez gigantow, zeby nie utknac)
    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player) || !player.isAddedToWorld()) return;
        CompoundTag saved = player.level().isClientSide
                ? ClientState.mob(player.getUUID()) : WatchData.data(player).getCompound(MOB);
        EntityType<?> type = typeOf(saved);
        if (type == null || type.getWidth() > 2.0F || type.getHeight() > 3.0F) return;
        event.setNewSize(type.getDimensions());
        event.setNewEyeHeight(type.getHeight() * 0.85F);
    }

    static void forget(UUID id) { GRABS.remove(id); }

    private static void sound(ServerPlayer player, SoundEvent sound) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
