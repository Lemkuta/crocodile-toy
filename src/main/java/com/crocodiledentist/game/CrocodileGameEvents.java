package com.crocodiledentist.game;

import com.crocodiledentist.CrocodileDentistMod;
import com.crocodiledentist.block.CrocodileToyBlock;
import com.crocodiledentist.block.CrocodileToyBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Blocks breaking the toy while it is in use or animating (also covers creative instant-break). */
@Mod.EventBusSubscriber(modid = CrocodileDentistMod.MODID)
public final class CrocodileGameEvents {
    private CrocodileGameEvents() {}

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getState().getBlock() instanceof CrocodileToyBlock)) return;
        if (level.getBlockEntity(event.getPos()) instanceof CrocodileToyBlockEntity be && !be.canBeBroken()) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.crocodiledentist.cannot_break"), true);
            }
        }
    }
}
