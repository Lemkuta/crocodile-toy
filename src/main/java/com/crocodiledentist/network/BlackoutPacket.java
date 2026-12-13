package com.crocodiledentist.network;

import com.crocodiledentist.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** S2C: render this player black for N ticks (client-side visual only; no server state changes). */
public record BlackoutPacket(UUID player, int ticks) {
    public static void encode(BlackoutPacket p, FriendlyByteBuf buf) {
        buf.writeUUID(p.player);
        buf.writeVarInt(p.ticks);
    }

    public static BlackoutPacket decode(FriendlyByteBuf buf) {
        return new BlackoutPacket(buf.readUUID(), buf.readVarInt());
    }

    public static void handle(BlackoutPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.blackout(p.player, p.ticks)));
        c.setPacketHandled(true);
    }
}
