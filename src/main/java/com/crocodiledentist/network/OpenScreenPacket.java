package com.crocodiledentist.network;

import com.crocodiledentist.client.ClientPacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** S2C: open the toy GUI. */
public record OpenScreenPacket(BlockPos pos) {
    public static void encode(OpenScreenPacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.pos);
    }

    public static OpenScreenPacket decode(FriendlyByteBuf buf) {
        return new OpenScreenPacket(buf.readBlockPos());
    }

    public static void handle(OpenScreenPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openScreen(p.pos)));
        c.setPacketHandled(true);
    }
}
