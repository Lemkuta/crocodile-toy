package com.crocodiledentist.network;

import com.crocodiledentist.CrocodileDentistMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class CrocodileNetworkHandler {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CrocodileDentistMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private CrocodileNetworkHandler() {}

    public static void register() {
        int id = 0;
        // client -> server
        CHANNEL.registerMessage(id++, PressToothPacket.class, PressToothPacket::encode, PressToothPacket::decode, PressToothPacket::handle);
        CHANNEL.registerMessage(id++, ViewPacket.class, ViewPacket::encode, ViewPacket::decode, ViewPacket::handle);
        // server -> client
        CHANNEL.registerMessage(id++, OpenScreenPacket.class, OpenScreenPacket::encode, OpenScreenPacket::decode, OpenScreenPacket::handle);
        CHANNEL.registerMessage(id++, BlackoutPacket.class, BlackoutPacket::encode, BlackoutPacket::decode, BlackoutPacket::handle);
    }
}
