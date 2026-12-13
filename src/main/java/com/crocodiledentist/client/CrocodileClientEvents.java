package com.crocodiledentist.client;

import com.crocodiledentist.CrocodileDentistMod;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class CrocodileClientEvents {
    private CrocodileClientEvents() {}

    /** MOD bus: register the block entity renderer. */
    @Mod.EventBusSubscriber(modid = CrocodileDentistMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(CrocodileDentistMod.CROCODILE_TOY_BE.get(), CrocodileToyRenderer::new);
        }
    }

    /** FORGE bus: blackout rendering + cleanup. */
    @Mod.EventBusSubscriber(modid = CrocodileDentistMod.MODID, value = Dist.CLIENT)
    public static final class ForgeBus {
        private static boolean rendering = false;

        @SuppressWarnings({"unchecked", "rawtypes"})
        @SubscribeEvent
        public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
            if (rendering || !(event.getEntity() instanceof Player player)) return;
            if (!ClientBlackoutTracker.isBlack(player.getUUID())) return;

            // Re-render the same player through a darkening buffer, then cancel the original draw.
            rendering = true;
            try {
                float yaw = Mth.rotLerp(event.getPartialTick(), player.yRotO, player.getYRot());
                ((EntityRenderer) event.getRenderer()).render(player, yaw, event.getPartialTick(), event.getPoseStack(),
                        new BlackoutBufferSource(event.getMultiBufferSource()), event.getPackedLight());
            } finally {
                rendering = false;
            }
            event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientBlackoutTracker.clear();
        }
    }
}
