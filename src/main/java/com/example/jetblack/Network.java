package com.example.jetblack;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public class Network {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(JetBlackMod.MODID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static void init() {
        CHANNEL.registerMessage(0, Action.class, Action::write, Action::read, Action::handle);
        CHANNEL.registerMessage(2, Cooldown.class, Cooldown::write, Cooldown::read, Cooldown::handle);
        CHANNEL.registerMessage(3, Beam.class, Beam::write, Beam::read, Beam::handle);
        CHANNEL.registerMessage(4, Shot.class, Shot::write, Shot::read, Shot::handle);
        CHANNEL.registerMessage(5, ShotEnd.class, ShotEnd::write, ShotEnd::read, ShotEnd::handle);
        CHANNEL.registerMessage(6, BeamState.class, BeamState::write, BeamState::read, BeamState::handle);
        CHANNEL.registerMessage(7, Nova.class, Nova::write, Nova::read, Nova::handle);
        CHANNEL.registerMessage(8, Tentacle.class, Tentacle::write, Tentacle::read, Tentacle::handle);
        CHANNEL.registerMessage(9, Size.class, Size::write, Size::read, Size::handle);
        CHANNEL.registerMessage(1, Sync.class, Sync::write, Sync::read, Sync::handle);
    }

    public static final int TOGGLE = 0;
    public static final int SELECT = 1;
    public static final int ABILITY = 2;
    public static final int THROW = 3;
    public static final int SIZE = 4;

    /** Klient -> serwer: przemiana, wybor kosmity albo atak. */
    public record Action(int type, int value) {
        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(type);
            buf.writeVarInt(value);
        }

        static Action read(FriendlyByteBuf buf) {
            return new Action(buf.readVarInt(), buf.readVarInt());
        }

        static void handle(Action msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                if (msg.type() == TOGGLE) WatchData.toggle(player);
                else if (msg.type() == SELECT) WatchData.select(player, msg.value());
                else if (msg.type() == ABILITY) Abilities.use(player, msg.value());
                else if (msg.type() == THROW) Goo.throwTarget(player);
                else if (msg.type() == SIZE) Giga.cycle(player);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record Cooldown(int form, int slot, int ticks) {
        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(form);
            buf.writeVarInt(slot);
            buf.writeVarInt(ticks);
        }

        static Cooldown read(FriendlyByteBuf buf) {
            return new Cooldown(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        static void handle(Cooldown msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> ClientState.cooldown(msg));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Serwer -> klient: stan zegarka danego gracza. */
    public record Sync(UUID id, boolean wearing, int form, net.minecraft.nbt.CompoundTag mob) {
        void write(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeBoolean(wearing);
            buf.writeVarInt(form);
            buf.writeNbt(mob);
        }

        static Sync read(FriendlyByteBuf buf) {
            return new Sync(buf.readUUID(), buf.readBoolean(), buf.readVarInt(), buf.readNbt());
        }

        static void handle(Sync msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> ClientState.set(msg));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Beam(double x1, double y1, double z1, double x2, double y2, double z2) {
        void write(FriendlyByteBuf b) {
            b.writeDouble(x1); b.writeDouble(y1); b.writeDouble(z1);
            b.writeDouble(x2); b.writeDouble(y2); b.writeDouble(z2);
        }

        static Beam read(FriendlyByteBuf b) {
            return new Beam(b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble());
        }

        static void handle(Beam msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> Lasers.add(msg));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Shot(int id, double x, double y, double z, double vx, double vy, double vz) {
        void write(FriendlyByteBuf b) { b.writeVarInt(id); b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); b.writeDouble(vx); b.writeDouble(vy); b.writeDouble(vz); }
        static Shot read(FriendlyByteBuf b) { return new Shot(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble()); }
        static void handle(Shot msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> TechState.SHOTS.put(msg.id(), new TechState.Shot(msg)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record ShotEnd(int id) {
        void write(FriendlyByteBuf b) { b.writeVarInt(id); }
        static ShotEnd read(FriendlyByteBuf b) { return new ShotEnd(b.readVarInt()); }
        static void handle(ShotEnd msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> TechState.SHOTS.remove(msg.id()));
            ctx.get().setPacketHandled(true);
        }
    }

    public record BeamState(UUID id, int ticks) {
        void write(FriendlyByteBuf b) { b.writeUUID(id); b.writeVarInt(ticks); }
        static BeamState read(FriendlyByteBuf b) { return new BeamState(b.readUUID(), b.readVarInt()); }
        static void handle(BeamState msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> TechState.beam(msg));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Nova(double x, double y, double z) {
        void write(FriendlyByteBuf b) { b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); }
        static Nova read(FriendlyByteBuf b) { return new Nova(b.readDouble(), b.readDouble(), b.readDouble()); }
        static void handle(Nova msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> TechState.BLASTS.add(new TechState.Blast(msg)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Tentacle(UUID id, int target) {
        void write(FriendlyByteBuf b) { b.writeUUID(id); b.writeVarInt(target); }
        static Tentacle read(FriendlyByteBuf b) { return new Tentacle(b.readUUID(), b.readVarInt()); }
        static void handle(Tentacle msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> ClientState.tentacle(msg));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Size(UUID id, int stage) {
        void write(FriendlyByteBuf b) { b.writeUUID(id); b.writeVarInt(stage); }
        static Size read(FriendlyByteBuf b) { return new Size(b.readUUID(), b.readVarInt()); }
        static void handle(Size msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> ClientState.SIZES.put(msg.id(), msg.stage()));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void broadcast(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), WatchData.packet(player));
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new Size(player.getUUID(), Giga.stage(player)));
    }
}
