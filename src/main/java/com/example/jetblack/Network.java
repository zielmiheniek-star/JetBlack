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
        CHANNEL.registerMessage(0, Toggle.class, (m, b) -> {}, b -> new Toggle(), Toggle::handle);
        CHANNEL.registerMessage(1, Sync.class, Sync::write, Sync::read, Sync::handle);
    }

    /** Klient -> serwer: nacisnieto klawisz przemiany. */
    public record Toggle() {
        static void handle(Toggle msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) WatchData.toggle(player);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Serwer -> klient: stan zegarka danego gracza. */
    public record Sync(UUID id, boolean wearing, boolean transformed) {
        void write(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeBoolean(wearing);
            buf.writeBoolean(transformed);
        }

        static Sync read(FriendlyByteBuf buf) {
            return new Sync(buf.readUUID(), buf.readBoolean(), buf.readBoolean());
        }

        static void handle(Sync msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> ClientState.set(msg));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void broadcast(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), WatchData.packet(player));
    }
}
