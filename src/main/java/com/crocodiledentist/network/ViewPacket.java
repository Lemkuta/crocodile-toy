package com.crocodiledentist.network;

import com.crocodiledentist.game.CrocodileGameManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** C2S: GUI heartbeat (open = true, every ~2 s) or GUI closed (open = false). Used to block breaking. */
public record ViewPacket(BlockPos pos, boolean open) {
    public static void encode(ViewPacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.pos);
        buf.writeBoolean(p.open);
    }

    public static ViewPacket decode(FriendlyByteBuf buf) {
        return new ViewPacket(buf.readBlockPos(), buf.readBoolean());
    }

    public static void handle(ViewPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) CrocodileGameManager.handleView(sender, p.pos, p.open);
        });
        c.setPacketHandled(true);
    }
}
