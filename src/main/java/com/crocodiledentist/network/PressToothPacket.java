package com.crocodiledentist.network;

import com.crocodiledentist.game.CrocodileGameManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** C2S: "I clicked tooth N of the toy at pos". The server validates everything. */
public record PressToothPacket(BlockPos pos, int tooth) {
    public static void encode(PressToothPacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.pos);
        buf.writeVarInt(p.tooth);
    }

    public static PressToothPacket decode(FriendlyByteBuf buf) {
        return new PressToothPacket(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(PressToothPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) CrocodileGameManager.handlePress(sender, p.pos, p.tooth);
        });
        c.setPacketHandled(true);
    }
}
