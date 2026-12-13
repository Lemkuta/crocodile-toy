package com.crocodiledentist.game;

import com.crocodiledentist.CrocodileConfig;
import com.crocodiledentist.CrocodileSoundRegistry;
import com.crocodiledentist.block.CrocodileToyBlockEntity;
import com.crocodiledentist.network.BlackoutPacket;
import com.crocodiledentist.network.CrocodileNetworkHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegistryObject;

/** Server-side sounds and visual-only effects. Nothing here deals damage or touches player attributes. */
public final class CrocodileEffectManager {
    private CrocodileEffectManager() {}

    public static void play(Level level, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        float v = (float) (volume * CrocodileConfig.SOUND_VOLUME.get());
        if (v <= 0F) return;
        level.playSound(null, at.x, at.y, at.z, sound.get(), SoundSource.BLOCKS, v, pitch);
    }

    /** Called at the exact tick the jaws snap shut on the victim. */
    public static void playBiteEffects(ServerLevel level, CrocodileToyBlockEntity be) {
        ServerPlayer victim = be.getVictim() == null ? null
                : level.getServer().getPlayerList().getPlayer(be.getVictim());
        Vec3 at = victim != null ? victim.position() : be.getVictimPos();
        if (at == null) at = Vec3.atCenterOf(be.getBlockPos());
        Vec3 face = at.add(0, 1.2, 0);

        play(level, face, CrocodileSoundRegistry.CROC_BITE, 1.4F, 1.0F);
        play(level, face, CrocodileSoundRegistry.SCREAM, 1.5F, 0.95F + level.random.nextFloat() * 0.2F);
        play(level, face, CrocodileSoundRegistry.THUNDER, 1.6F, 1.0F);
        play(level, face, CrocodileSoundRegistry.ELECTRIC, 1.2F, 1.0F);

        if (CrocodileConfig.VISUAL_LIGHTNING.get()) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(at);
                bolt.setVisualOnly(true); // no fire, no damage, no lightning-rod interaction
                level.addFreshEntity(bolt);
            }
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, face.x, face.y, face.z, 40, 0.5, 0.7, 0.5, 0.4);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, face.x, face.y - 0.3, face.z, 8, 0.3, 0.5, 0.3, 0.02);

        if (victim != null) {
            int ticks = CrocodileConfig.BLACKOUT_SECONDS.get() * 20;
            CrocodileNetworkHandler.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> victim),
                    new BlackoutPacket(victim.getUUID(), ticks));
        }
    }
}
